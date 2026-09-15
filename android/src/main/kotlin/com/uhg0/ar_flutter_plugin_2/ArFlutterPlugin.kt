package com.uhg0.ar_flutter_plugin_2

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.google.ar.core.ArCoreApk
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.embedding.engine.plugins.activity.ActivityAware
import io.flutter.embedding.engine.plugins.activity.ActivityPluginBinding
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel

class ArFlutterPlugin: FlutterPlugin, ActivityAware, MethodChannel.MethodCallHandler {
    private var activity: Activity? = null
    private var lifecycle: Lifecycle? = null
    private var flutterPluginBinding: FlutterPlugin.FlutterPluginBinding? = null

    // The plugin-level channel. The Dart side declares
    // MethodChannel('ar_flutter_plugin_2') and iOS registers a handler for it,
    // but Android never did, so every call threw MissingPluginException. It
    // now also answers an ARCore availability probe an app can run *before*
    // deciding whether to build an ARView at all -- the per-view channels only
    // exist once a view is created, and on a phone without ARCore that view
    // is a live camera feed that never tracks.
    private var pluginChannel: MethodChannel? = null
    private var applicationContext: Context? = null

    override fun onAttachedToEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        flutterPluginBinding = binding
        applicationContext = binding.applicationContext
        pluginChannel = MethodChannel(binding.binaryMessenger, "ar_flutter_plugin_2").also {
            it.setMethodCallHandler(this)
        }
    }

    override fun onDetachedFromEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        pluginChannel?.setMethodCallHandler(null)
        pluginChannel = null
        applicationContext = null
        flutterPluginBinding = null
    }

    override fun onMethodCall(call: MethodCall, result: MethodChannel.Result) {
        when (call.method) {
            "getPlatformVersion" -> result.success("Android ${Build.VERSION.RELEASE}")
            "checkArCoreAvailability" -> checkArCoreAvailability(result, attemptsLeft = 10)
            "requestArCoreInstall" -> requestArCoreInstall(result)
            else -> result.notImplemented()
        }
    }

    /**
     * ArCoreApk.checkAvailability, answered as the enum's name
     * (SUPPORTED_INSTALLED, UNSUPPORTED_DEVICE_NOT_CAPABLE, ...). With Google
     * Play Services for AR installed the answer is immediate and local. Without
     * it ARCore may have to ask Play whether the device is on its list and
     * returns the transient UNKNOWN_CHECKING meanwhile; ARCore's guidance is to
     * re-query every 200 ms, so this retries for up to about two seconds and
     * then hands Dart whatever it has. Dart reads any UNKNOWN_* as "not here",
     * which is right: an installed ARCore never produces one.
     */
    private fun checkArCoreAvailability(result: MethodChannel.Result, attemptsLeft: Int) {
        val context = applicationContext
        if (context == null) {
            result.error("NO_CONTEXT", "Plugin is not attached to an engine", null)
            return
        }
        val availability = try {
            ArCoreApk.getInstance().checkAvailability(context)
        } catch (e: Exception) {
            result.error("ARCORE_CHECK_FAILED", "${e.javaClass.simpleName}: ${e.message}", null)
            return
        }
        if (availability.isTransient && attemptsLeft > 0) {
            Handler(Looper.getMainLooper()).postDelayed(
                { checkArCoreAvailability(result, attemptsLeft - 1) },
                200,
            )
            return
        }
        result.success(availability.name)
    }

    /**
     * ArCoreApk.requestInstall with userRequestedInstall = true,
     * i.e. the user tapped an install/update offer. Answers the InstallStatus
     * name: INSTALLED means it was there after all; INSTALL_REQUESTED means the
     * Play Store flow is now in front of the app, and the caller should ask
     * checkArCoreAvailability again when the activity resumes. A declined or
     * impossible install arrives as an error -- ARCore throws for both.
     */
    private fun requestArCoreInstall(result: MethodChannel.Result) {
        val activity = activity
        if (activity == null) {
            result.error("NO_ACTIVITY", "Plugin is not attached to an activity", null)
            return
        }
        try {
            val status = ArCoreApk.getInstance().requestInstall(activity, true)
            result.success(status.name)
        } catch (e: Exception) {
            result.error("ARCORE_INSTALL_FAILED", "${e.javaClass.simpleName}: ${e.message}", null)
        }
    }

    override fun onAttachedToActivity(binding: ActivityPluginBinding) {
        activity = binding.activity
        lifecycle = (activity as LifecycleOwner).lifecycle
        
        // Enregistrer la factory une fois que nous avons l'activité et le lifecycle
        flutterPluginBinding?.let { flutterBinding ->
            flutterBinding.platformViewRegistry.registerViewFactory(
                "ar_flutter_plugin_2",
                ArViewFactory(
                    messenger = flutterBinding.binaryMessenger,
                    activity = activity!!,
                    lifecycle = lifecycle!!
                )
            )
        }
    }

    override fun onDetachedFromActivityForConfigChanges() {
        activity = null
        lifecycle = null
    }

    override fun onReattachedToActivityForConfigChanges(binding: ActivityPluginBinding) {
        activity = binding.activity
        lifecycle = (activity as LifecycleOwner).lifecycle
        
        // Réenregistrer la factory après les changements de configuration
        flutterPluginBinding?.let { flutterBinding ->
            flutterBinding.platformViewRegistry.registerViewFactory(
                "ar_flutter_plugin_2",
                ArViewFactory(
                    messenger = flutterBinding.binaryMessenger,
                    activity = activity!!,
                    lifecycle = lifecycle!!
                )
            )
        }
    }

    override fun onDetachedFromActivity() {
        activity = null
        lifecycle = null
    }
}

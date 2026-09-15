import Flutter
import UIKit

public class SwiftArFlutterPlugin: NSObject, FlutterPlugin {
  public static func register(with registrar: FlutterPluginRegistrar) {
    let channel = FlutterMethodChannel(name: "ar_flutter_plugin_2", binaryMessenger: registrar.messenger())
    let instance = SwiftArFlutterPlugin()
    registrar.addMethodCallDelegate(instance, channel: channel)
    
    let factory = IosARViewFactory(messenger: registrar.messenger())
    registrar.register(factory, withId: "ar_flutter_plugin_2")
  }

  public func handle(_ call: FlutterMethodCall, result: @escaping FlutterResult) {
    switch call.method {
    case "getPlatformVersion":
      result("iOS " + UIDevice.current.systemVersion)
    // The ARCore availability probe added for Android (see ArFlutterPlugin.kt).
    // ARKit is part of iOS rather than a separate install, so there is nothing
    // to check here and the answers are fixed; the methods exist so the
    // channel's contract is the same on both platforms.
    case "checkArCoreAvailability":
      result("SUPPORTED_INSTALLED")
    case "requestArCoreInstall":
      result("INSTALLED")
    default:
      result(FlutterMethodNotImplemented)
    }
  }

}

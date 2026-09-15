export 'package:ar_flutter_plugin_2/widgets/ar_view.dart';

import 'dart:async';

import 'package:flutter/services.dart';

class ArFlutterPlugin {
  static const MethodChannel _channel =
      const MethodChannel('ar_flutter_plugin_2');

  /// Private constructor to prevent accidental instantiation of the Plugin using the implicit default constructor
  ArFlutterPlugin._();

  static Future<String> get platformVersion async {
    final String version = await _channel.invokeMethod('getPlatformVersion');
    return version;
  }

  // ARCore availability, askable before any ARView exists. Android answers
  // from ArCoreApk (ArFlutterPlugin.kt); iOS answers with fixed "installed"
  // values because ARKit ships with the OS. Both return ARCore's enum names
  // rather than a typed value so the plugin's surface stays small and the
  // app decides what each state means for it.

  /// One of ArCoreApk.Availability's names: `SUPPORTED_INSTALLED`,
  /// `SUPPORTED_NOT_INSTALLED`, `SUPPORTED_APK_TOO_OLD`,
  /// `UNSUPPORTED_DEVICE_NOT_CAPABLE`, `UNKNOWN_ERROR`, `UNKNOWN_TIMED_OUT`
  /// (or `UNKNOWN_CHECKING` if the native side gave up waiting).
  static Future<String> checkArCoreAvailability() async {
    final String? name =
        await _channel.invokeMethod<String>('checkArCoreAvailability');
    return name ?? 'UNKNOWN_ERROR';
  }

  /// Sends the user to install or update Google Play Services for AR.
  /// Returns `INSTALLED` or `INSTALL_REQUESTED`; throws a [PlatformException]
  /// when the device cannot run ARCore or the user declined.
  static Future<String> requestArCoreInstall() async {
    final String? status =
        await _channel.invokeMethod<String>('requestArCoreInstall');
    return status ?? 'INSTALL_REQUESTED';
  }
}

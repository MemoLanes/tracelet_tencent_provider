# tracelet_tencent_provider

Use Tencent Location SDK for [Tracelet](https://github.com/MemoLanes/Tracelet) on Android. The provider returns WGS84 coordinates and supports one-time and continuous location requests.

## Install

Requires Android API 26+, compile SDK 36 and Java 17. Add both packages to your app’s `pubspec.yaml`. The app selects the Tracelet SDK version.

```yaml
dependencies:
  tracelet:
    git:
      url: https://github.com/MemoLanes/Tracelet.git
      ref: v3.8.10-memolanes-fa4067e5
      path: packages/tracelet
  tracelet_tencent_provider:
    git:
      url: https://github.com/MemoLanes/tracelet_tencent_provider.git
      ref: main
```

## Configure

Register your app’s package name and signing certificate with Tencent Location Service. After obtaining user consent, configure the Android key before calling `Tracelet.ready()`.

```dart
import 'package:tracelet/tracelet.dart' as tl;
import 'package:tracelet_tencent_provider/tracelet_tencent_provider.dart';

await TraceletTencentProvider.configure(androidApiKey: androidKey);
await tl.Tracelet.ready(config);
await tl.Tracelet.requestLocationAuthorization();
```

Once permission is granted, call `tl.Tracelet.getCurrentPosition()` for a single fix or `tl.Tracelet.start()` to record continuously.

The plugin saves the key for background use and initializes Tencent on the first location request. To change the key after that, restart the app process first.

Passive requests and batched delivery are unsupported.

[Run the Android example](example/README.md)

import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:tracelet_tencent_provider/tracelet_tencent_provider.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  const channel = MethodChannel('tracelet_tencent_provider');
  final calls = <MethodCall>[];

  setUp(() {
    debugDefaultTargetPlatformOverride = TargetPlatform.android;
    calls.clear();
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, (call) async {
          calls.add(call);
          if (call.method == 'getStatus') {
            return <String, Object>{
              'registered': true,
              'configured': true,
              'initialized': false,
              'continuousSubscriptions': 2,
              'singleRequests': 1,
            };
          }
          return null;
        });
  });

  tearDown(() {
    debugDefaultTargetPlatformOverride = null;
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, null);
  });

  test('configuration forwards only a trimmed key', () async {
    await TraceletTencentProvider.configure(androidApiKey: ' example-key ');
    expect(calls.single.method, 'configure');
    expect(calls.single.arguments, {'androidApiKey': 'example-key'});
  });

  test('blank keys are rejected before invoking native code', () async {
    await expectLater(
      TraceletTencentProvider.configure(androidApiKey: ' '),
      throwsArgumentError,
    );
    expect(calls, isEmpty);
  });

  test(
    'status exposes registration and active requests without credentials',
    () async {
      final status = await TraceletTencentProvider.getStatus();
      expect(status.registered, isTrue);
      expect(status.configured, isTrue);
      expect(status.initialized, isFalse);
      expect(status.continuousSubscriptions, 2);
      expect(status.singleRequests, 1);
    },
  );

  test('native failures propagate to the app', () async {
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, (_) async {
          throw PlatformException(
            code: 'ADAPTER_STATE',
            message: 'Provider replaced',
          );
        });
    await expectLater(
      TraceletTencentProvider.configure(androidApiKey: 'key'),
      throwsA(
        isA<PlatformException>().having((e) => e.code, 'code', 'ADAPTER_STATE'),
      ),
    );
  });

  test('a missing status response is an error', () async {
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, (_) async => null);
    await expectLater(TraceletTencentProvider.getStatus(), throwsStateError);
  });

  test('iOS does not claim provider injection support', () async {
    debugDefaultTargetPlatformOverride = TargetPlatform.iOS;
    await expectLater(
      TraceletTencentProvider.configure(androidApiKey: 'key'),
      throwsUnsupportedError,
    );
    await expectLater(
      TraceletTencentProvider.getStatus(),
      throwsUnsupportedError,
    );
    expect(calls, isEmpty);
  });
}


import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

import 'package:flutter_client/screens/login_screen.dart';

void main() {
  setUp(() {
    // Sử dụng màn hình đủ cao để hiển thị giao diện đăng nhập.
  });

  testWidgets(
    'Hiển thị đầy đủ giao diện đăng nhập',
    (WidgetTester tester) async {
      tester.view.physicalSize = const Size(800, 1000);
      tester.view.devicePixelRatio = 1;
      addTearDown(tester.view.resetPhysicalSize);
      addTearDown(tester.view.resetDevicePixelRatio);

      await tester.pumpWidget(
        const MaterialApp(
          home: LoginScreen(),
        ),
      );

      expect(find.text('LEMON TREE'), findsOneWidget);
      expect(find.text('ĐẶT SUẤT ĂN CÔNG NGHIỆP'), findsOneWidget);
      expect(find.text('Chào mừng trở lại!'), findsOneWidget);
      expect(
        find.text('Đăng nhập để quản lý suất ăn của bạn.'),
        findsOneWidget,
      );
      expect(find.text('Mã công nhân'), findsOneWidget);
      expect(find.text('Nhà máy'), findsOneWidget);
      expect(find.text('Mật khẩu'), findsOneWidget);
      expect(find.text('ĐĂNG NHẬP'), findsOneWidget);
    },
  );

  testWidgets(
    'Hiển thị lỗi khi bỏ trống thông tin đăng nhập',
    (WidgetTester tester) async {
      tester.view.physicalSize = const Size(800, 1000);
      tester.view.devicePixelRatio = 1;
      addTearDown(tester.view.resetPhysicalSize);
      addTearDown(tester.view.resetDevicePixelRatio);

      await tester.pumpWidget(
        const MaterialApp(
          home: LoginScreen(),
        ),
      );

      final loginButton = find.text('ĐĂNG NHẬP');

      await tester.ensureVisible(loginButton);
      await tester.tap(loginButton);
      await tester.pumpAndSettle();

      expect(find.text('Vui lòng nhập mã công nhân'), findsOneWidget);
      expect(find.text('Vui lòng chọn nhà máy'), findsOneWidget);
      expect(find.text('Vui lòng nhập mật khẩu'), findsOneWidget);
    },
  );
}

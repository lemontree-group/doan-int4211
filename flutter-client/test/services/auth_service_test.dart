import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'package:flutter_client/services/api_client.dart';
import 'package:flutter_client/services/auth_service.dart';
import 'package:flutter_client/utils/api_config.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  late AuthService authService;

  setUp(() {
    SharedPreferences.setMockInitialValues({});
  });

  group('AuthService - Đăng nhập', () {
    test('Đăng nhập thành công và lưu token, user', () async {
      late http.Request capturedRequest;

      final mockClient = MockClient((request) async {
        capturedRequest = request;

        return http.Response(
          jsonEncode({
            'success': true,
            'data': {
              'token': 'test-jwt-token',
              'user': {
                'ma_tk': 1,
                'ma_cn': 10,
                'ma_nha_may': 'NM01',
                'vai_tro': 'CONG_NHAN',
              },
            },
          }),
          200,
          headers: {'content-type': 'application/json'},
        );
      });

      authService = AuthService(apiClient: ApiClient(client: mockClient));

      final user = await authService.loginWorker(
        maCongNhan: 'nv001',
        maNhaMay: 'nm01',
        matKhau: '123456',
      );

      expect(capturedRequest.method, 'POST');
      expect(
        capturedRequest.url.toString(),
        '${ApiConfig.baseUrl}${ApiConfig.workerLogin}',
      );

      final requestBody =
          jsonDecode(capturedRequest.body) as Map<String, dynamic>;

      expect(requestBody['maCongNhan'], 'NM01-NV001');
      expect(requestBody['maNhaMay'], 'NM01');
      expect(requestBody['matKhau'], '123456');

      expect(user['ma_cn'], 10);
      expect(user['ma_nha_may'], 'NM01');

      expect(await authService.getToken(), 'test-jwt-token');
      expect(await authService.getUser(), user);

      mockClient.close();
    });

    test('Không thêm tiền tố nhà máy nếu mã đã có tiền tố', () async {
      late http.Request capturedRequest;

      final mockClient = MockClient((request) async {
        capturedRequest = request;

        return http.Response(
          jsonEncode({
            'success': true,
            'data': {
              'token': 'test-token',
              'user': {'ma_cn': 10},
            },
          }),
          200,
        );
      });

      authService = AuthService(apiClient: ApiClient(client: mockClient));

      await authService.loginWorker(
        maCongNhan: 'nm01-nv001',
        maNhaMay: 'nm01',
        matKhau: '123456',
      );

      final requestBody =
          jsonDecode(capturedRequest.body) as Map<String, dynamic>;

      expect(requestBody['maCongNhan'], 'NM01-NV001');

      mockClient.close();
    });

    test('Báo lỗi khi Backend không trả về token', () async {
      final mockClient = MockClient((request) async {
        return http.Response(
          jsonEncode({
            'success': true,
            'data': {
              'user': {'ma_cn': 10},
            },
          }),
          200,
        );
      });

      authService = AuthService(apiClient: ApiClient(client: mockClient));

      await expectLater(
        authService.loginWorker(
          maCongNhan: 'NV001',
          maNhaMay: 'NM01',
          matKhau: '123456',
        ),
        throwsA(isA<Exception>()),
      );

      expect(await authService.getToken(), isNull);
      expect(await authService.getUser(), isNull);

      mockClient.close();
    });
  });

  group('AuthService - Đăng xuất', () {
    test('Xóa token và thông tin người dùng', () async {
      SharedPreferences.setMockInitialValues({
        'token': 'test-jwt-token',
        'user': jsonEncode({'ma_cn': 10, 'ma_nha_may': 'NM01'}),
      });

      authService = AuthService(
        apiClient: ApiClient(
          client: MockClient((request) async {
            return http.Response('{}', 200);
          }),
        ),
      );

      expect(await authService.getToken(), 'test-jwt-token');
      expect(await authService.getUser(), isNotNull);

      await authService.logout();

      expect(await authService.getToken(), isNull);
      expect(await authService.getUser(), isNull);
    });
  });

  group('AuthService - Khôi phục phiên', () {
    test('Không gọi API khi chưa có token', () async {
      var requestCalled = false;

      final mockClient = MockClient((request) async {
        requestCalled = true;
        return http.Response('{}', 200);
      });

      authService = AuthService(apiClient: ApiClient(client: mockClient));

      final user = await authService.restoreSession();

      expect(user, isNull);
      expect(requestCalled, isFalse);

      mockClient.close();
    });

    test('Khôi phục phiên thành công với token hợp lệ', () async {
      const token = 'valid-test-token';

      final savedUser = {
        'ma_cn': 10,
        'ma_nha_may': 'NM01',
        'vai_tro': 'CONG_NHAN',
      };

      SharedPreferences.setMockInitialValues({
        'token': token,
        'user': jsonEncode(savedUser),
      });

      final mockClient = MockClient((request) async {
        expect(request.method, 'GET');
        expect(
          request.url.toString(),
          '${ApiConfig.baseUrl}${ApiConfig.currentUser}',
        );
        expect(request.headers['Authorization'], 'Bearer $token');

        return http.Response(
          jsonEncode({'success': true, 'data': savedUser}),
          200,
        );
      });

      authService = AuthService(apiClient: ApiClient(client: mockClient));

      final user = await authService.restoreSession();

      expect(user, savedUser);
      expect(await authService.getToken(), token);

      mockClient.close();
    });

    test('Xóa phiên khi Backend trả về HTTP 401', () async {
      SharedPreferences.setMockInitialValues({
        'token': 'expired-token',
        'user': jsonEncode({'ma_cn': 10}),
      });

      final mockClient = MockClient((request) async {
        return http.Response.bytes(
          utf8.encode(
            jsonEncode({
              'success': false,
              'message': 'Token không hợp lệ hoặc đã hết hạn.',
            }),
          ),
          401,
          headers: {'content-type': 'application/json; charset=utf-8'},
        );
      });

      authService = AuthService(apiClient: ApiClient(client: mockClient));

      final user = await authService.restoreSession();

      expect(user, isNull);
      expect(await authService.getToken(), isNull);
      expect(await authService.getUser(), isNull);

      mockClient.close();
    });

    test('Giữ phiên khi Backend gặp lỗi HTTP 500', () async {
      const token = 'temporary-test-token';

      SharedPreferences.setMockInitialValues({
        'token': token,
        'user': jsonEncode({'ma_cn': 10}),
      });

      final mockClient = MockClient((request) async {
        return http.Response.bytes(
          utf8.encode(
            jsonEncode({
              'success': false,
              'message': 'Máy chủ đang gặp sự cố.',
            }),
          ),
          500,
          headers: {'content-type': 'application/json; charset=utf-8'},
        );
      });

      authService = AuthService(apiClient: ApiClient(client: mockClient));

      await expectLater(
        authService.restoreSession(),
        throwsA(isA<ApiException>()),
      );

      expect(await authService.getToken(), token);
      expect(await authService.getUser(), isNotNull);

      mockClient.close();
    });

    test('Xóa phiên khi thông tin user đã lưu bị hỏng', () async {
      SharedPreferences.setMockInitialValues({
        'token': 'valid-token',
        'user': '{invalid-json',
      });

      final mockClient = MockClient((request) async {
        return http.Response(jsonEncode({'success': true}), 200);
      });

      authService = AuthService(apiClient: ApiClient(client: mockClient));

      final user = await authService.restoreSession();

      expect(user, isNull);
      expect(await authService.getToken(), isNull);
      expect(await authService.getUser(), isNull);

      mockClient.close();
    });

    test('Xóa phiên khi có token nhưng không có user đã lưu', () async {
      SharedPreferences.setMockInitialValues({'token': 'valid-token'});

      final mockClient = MockClient((request) async {
        return http.Response(jsonEncode({'success': true}), 200);
      });

      authService = AuthService(apiClient: ApiClient(client: mockClient));

      final user = await authService.restoreSession();

      expect(user, isNull);
      expect(await authService.getToken(), isNull);

      mockClient.close();
    });
  });
}

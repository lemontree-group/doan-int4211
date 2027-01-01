import 'dart:convert';

import 'package:flutter/foundation.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../utils/api_config.dart';
import 'api_client.dart';

class AuthService {
  AuthService({ApiClient? apiClient}) : _apiClient = apiClient ?? ApiClient();

  final ApiClient _apiClient;

  // Đăng nhập bằng tài khoản công nhân.
  Future<Map<String, dynamic>> loginWorker({
    required String maCongNhan,
    required String maNhaMay,
    required String matKhau,
  }) async {
    final uri = Uri.parse('${ApiConfig.baseUrl}${ApiConfig.workerLogin}');

    final normalizedMaNhaMay = maNhaMay.trim().toUpperCase();
    final normalizedMaCongNhan = maCongNhan.trim().toUpperCase();

    final maCongNhanApi =
        normalizedMaCongNhan.startsWith('$normalizedMaNhaMay-')
        ? normalizedMaCongNhan
        : '$normalizedMaNhaMay-$normalizedMaCongNhan';

    try {
      final data = await _apiClient.request(
        method: 'POST',
        uri: uri,
        body: {
          'maCongNhan': maCongNhanApi,
          'maNhaMay': normalizedMaNhaMay,
          'matKhau': matKhau,
        },
        timeout: const Duration(seconds: 15),
      );

      if (data['success'] != true || data['data'] is! Map) {
        throw Exception(
          data['message'] ?? 'Dữ liệu đăng nhập từ máy chủ không hợp lệ.',
        );
      }

      final responseData = Map<String, dynamic>.from(data['data']);
      final token = responseData['token'];
      final responseUser = responseData['user'];

      if (token is! String || token.isEmpty || responseUser is! Map) {
        throw Exception('Dữ liệu đăng nhập từ máy chủ không hợp lệ.');
      }

      final user = Map<String, dynamic>.from(responseUser);

      final prefs = await SharedPreferences.getInstance();

      await prefs.setString('token', token);
      await prefs.setString('user', jsonEncode(user));

      debugPrint('LOGIN: Đăng nhập thành công.');

      return user;
    } on ApiException catch (error) {
      final retryAfter = error.retryAfter;

      if (error.statusCode == 429 &&
          retryAfter != null &&
          retryAfter.inSeconds > 0) {
        throw Exception(
          'Máy chủ đang giới hạn số lượng yêu cầu. '
          'Bạn vui lòng thử lại sau ${retryAfter.inSeconds} giây.',
        );
      }

      if (error.statusCode == 429) {
        throw Exception(
          'Máy chủ đang giới hạn số lượng yêu cầu. '
          'Bạn vui lòng chờ một lúc rồi thử lại.',
        );
      }

      rethrow;
    }
  }

  // Lấy JWT Token đã lưu.
  Future<String?> getToken() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString('token');
  }

  // Lấy thông tin công nhân đã lưu.
  Future<Map<String, dynamic>?> getUser() async {
    final prefs = await SharedPreferences.getInstance();
    final userJson = prefs.getString('user');

    if (userJson == null) {
      return null;
    }

    try {
      final decoded = jsonDecode(userJson);

      if (decoded is Map<String, dynamic>) {
        return decoded;
      }

      return null;
    } on FormatException {
      return null;
    }
  }

  // Kiểm tra và khôi phục phiên đăng nhập.
  Future<Map<String, dynamic>?> restoreSession() async {
    try {
      final token = await getToken();

      if (token == null || token.isEmpty) {
        debugPrint('RESTORE SESSION: Không tìm thấy token.');
        return null;
      }

      final uri = Uri.parse('${ApiConfig.baseUrl}${ApiConfig.currentUser}');

      final data = await _apiClient.request(
        method: 'GET',
        uri: uri,
        headers: {'Authorization': 'Bearer $token'},
        timeout: const Duration(seconds: 15),
      );

      if (data['success'] == true) {
        final user = await getUser();

        if (user != null) {
          debugPrint('RESTORE USER KEYS: ${user.keys.toList()}');
        }

        if (user == null) {
          debugPrint(
            'RESTORE SESSION: Thông tin người dùng đã lưu không hợp lệ.',
          );

          await logout();
          return null;
        }

        debugPrint('RESTORE SESSION: Khôi phục phiên thành công.');

        return user;
      }

      throw Exception(data['message'] ?? 'Không thể xác thực phiên đăng nhập.');
    } on ApiException catch (error, stackTrace) {
      debugPrint('RESTORE SESSION ERROR: $error');

      // Chỉ xóa phiên khi server xác nhận token không hợp lệ.
      if (error.statusCode == 401) {
        debugPrint('RESTORE SESSION: Token không hợp lệ hoặc đã hết hạn.');

        await logout();
        return null;
      }

      // Các lỗi khác không làm mất phiên đăng nhập.
      debugPrint('RESTORE SESSION STACK: $stackTrace');
      rethrow;
    } catch (error, stackTrace) {
      debugPrint('RESTORE SESSION ERROR: $error');
      debugPrint('RESTORE SESSION STACK: $stackTrace');
      rethrow;
    }
  }

  // Đăng xuất.
  Future<void> logout() async {
    final prefs = await SharedPreferences.getInstance();

    await prefs.remove('token');
    await prefs.remove('user');
  }
}

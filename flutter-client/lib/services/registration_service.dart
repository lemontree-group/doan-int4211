
import 'package:flutter/foundation.dart';

import 'api_client.dart';
import 'auth_service.dart';
import '../utils/api_config.dart';

class RegistrationService {
  RegistrationService({
    AuthService? authService,
    ApiClient? apiClient,
  })  : _authService = authService ?? AuthService(),
        _apiClient = apiClient ?? ApiClient();

  final AuthService _authService;
  final ApiClient _apiClient;

  // Lấy token đăng nhập.
  Future<String> _getToken() async {
    final token = await _authService.getToken();

    if (token == null || token.isEmpty) {
      throw Exception(
        'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.',
      );
    }

    return token;
  }

  // Tạo headers dùng chung.
  Future<Map<String, String>> _getHeaders() async {
    final token = await _getToken();

    return {
      'Authorization': 'Bearer $token',
    };
  }

  // Gửi request và kiểm tra phản hồi nghiệp vụ.
  Future<Map<String, dynamic>> _sendRequest({
    required String method,
    required Uri uri,
    Map<String, dynamic>? body,
  }) async {
    final data = await _apiClient.request(
      method: method,
      uri: uri,
      headers: await _getHeaders(),
      body: body,
      timeout: const Duration(seconds: 20),
    );

    if (data['success'] != true) {
      throw Exception(
        data['message'] ??
            'Không thể thực hiện yêu cầu đăng ký suất ăn.',
      );
    }

    return data;
  }

  // Đăng ký nhiều món ăn trong cùng một ngày.
  Future<Map<String, dynamic>> createRegistration({
    required List<int> thucDonNgayIds,
  }) async {
    if (thucDonNgayIds.isEmpty) {
      throw Exception('Vui lòng chọn ít nhất một món ăn.');
    }

    final uri = Uri.parse(
      '${ApiConfig.baseUrl}${ApiConfig.registration}',
    );

    return _sendRequest(
      method: 'POST',
      uri: uri,
      body: {
        'thuc_don_ngay_ids': thucDonNgayIds,
      },
    );
  }

  // Thay đổi danh sách món đã đăng ký.
  Future<Map<String, dynamic>> updateRegistrationItems({
    required int registrationId,
    required List<int> thucDonNgayIds,
  }) async {
    if (thucDonNgayIds.isEmpty) {
      throw Exception('Vui lòng chọn ít nhất một món ăn.');
    }

    final uri = Uri.parse(
      '${ApiConfig.baseUrl}${ApiConfig.registration}/$registrationId/items',
    );

    return _sendRequest(
      method: 'PUT',
      uri: uri,
      body: {
        'thuc_don_ngay_ids': thucDonNgayIds,
      },
    );
  }

  // Lấy danh sách đăng ký.
  Future<List<Map<String, dynamic>>> getRegistrations() async {
    final uri = Uri.parse(
      '${ApiConfig.baseUrl}${ApiConfig.registration}',
    );

    final result = await _sendRequest(
      method: 'GET',
      uri: uri,
    );

    final rawRegistrations = result['data'];

    if (rawRegistrations is! List) {
      throw Exception(
        'Dữ liệu danh sách đăng ký từ máy chủ không hợp lệ.',
      );
    }

    final registrations = <Map<String, dynamic>>[];

    for (final item in rawRegistrations) {
      if (item is! Map) {
        throw Exception(
          'Một mục trong danh sách đăng ký không hợp lệ.',
        );
      }

      final registration = Map<String, dynamic>.from(item);
      final meals = registration['cac_mon'];

      final mealIds = meals is List
          ? meals.map((meal) {
              if (meal is Map) {
                return meal['thuc_don_ngay_id'];
              }

              return null;
            }).toList()
          : <dynamic>[];

      debugPrint(
        '[REGISTRATION ITEM] '
        'id=${registration['id']} | '
        'date=${registration['ngay_ap_dung']} | '
        'status=${registration['trang_thai']} | '
        'mealIds=$mealIds',
      );

      registrations.add(registration);
    }

    return registrations;
  }

  // Xem chi tiết đăng ký.
  Future<Map<String, dynamic>> getRegistrationById(int id) async {
    final uri = Uri.parse(
      '${ApiConfig.baseUrl}${ApiConfig.registration}/$id',
    );

    return _sendRequest(
      method: 'GET',
      uri: uri,
    );
  }

  // Hủy đăng ký.
  Future<Map<String, dynamic>> cancelRegistration(int id) async {
    final uri = Uri.parse(
      '${ApiConfig.baseUrl}${ApiConfig.registration}/$id',
    );

    return _sendRequest(
      method: 'DELETE',
      uri: uri,
    );
  }
}

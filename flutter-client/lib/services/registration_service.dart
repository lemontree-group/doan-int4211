import 'dart:convert';

import 'package:http/http.dart' as http;

import 'auth_service.dart';
import '../utils/api_config.dart';

class RegistrationService {
  final AuthService _authService = AuthService();

  // Lấy token đăng nhập
  Future<String> _getToken() async {
    final token = await _authService.getToken();

    if (token == null || token.isEmpty) {
      throw Exception('Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.');
    }

    return token;
  }

  // Tạo headers dùng chung
  Future<Map<String, String>> _getHeaders() async {
    final token = await _getToken();

    return {
      'Content-Type': 'application/json',
      'Authorization': 'Bearer $token',
    };
  }

  // Đăng ký suất ăn
  Future<Map<String, dynamic>> createRegistration({
    required int maMenu,
    required String loaiSuat,
  }) async {
    final uri = Uri.parse('${ApiConfig.baseUrl}${ApiConfig.registration}');

    final response = await http.post(
      uri,
      headers: await _getHeaders(),
      body: jsonEncode({'ma_menu': maMenu, 'loai_suat': loaiSuat}),
    );

    return _handleResponse(response);
  }

  // Lấy danh sách đăng ký
  Future<List<Map<String, dynamic>>> getRegistrations() async {
    final uri = Uri.parse('${ApiConfig.baseUrl}${ApiConfig.registration}');

    final response = await http.get(uri, headers: await _getHeaders());

    final result = _handleResponse(response);
    final registrations = result['data'] as List<dynamic>;

    return registrations
        .map((item) => Map<String, dynamic>.from(item))
        .toList();
  }

  // Xem chi tiết đăng ký
  Future<Map<String, dynamic>> getRegistrationById(int id) async {
    final uri = Uri.parse('${ApiConfig.baseUrl}${ApiConfig.registration}/$id');

    final response = await http.get(uri, headers: await _getHeaders());

    return _handleResponse(response);
  }

  // Hủy đăng ký
  Future<Map<String, dynamic>> cancelRegistration(int id) async {
    final uri = Uri.parse('${ApiConfig.baseUrl}${ApiConfig.registration}/$id');

    final response = await http.delete(uri, headers: await _getHeaders());

    return _handleResponse(response);
  }

  // Xử lý phản hồi chung
  Map<String, dynamic> _handleResponse(http.Response response) {
    final data = jsonDecode(response.body);

    if (response.statusCode >= 200 &&
        response.statusCode < 300 &&
        data['success'] == true) {
      return Map<String, dynamic>.from(data);
    }

    if (response.statusCode == 401 || response.statusCode == 403) {
      throw Exception(
        data['message'] ??
            'Phiên đăng nhập không hợp lệ hoặc bạn không có quyền thực hiện.',
      );
    }

    throw Exception(
      data['message'] ?? 'Không thể thực hiện yêu cầu đăng ký suất ăn.',
    );
  }
}

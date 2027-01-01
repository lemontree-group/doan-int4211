import 'package:flutter/foundation.dart';

import 'api_client.dart';
import 'auth_service.dart';
import '../utils/api_config.dart';

class FeedbackService {
  FeedbackService({AuthService? authService, ApiClient? apiClient})
    : _authService = authService ?? AuthService(),
      _apiClient = apiClient ?? ApiClient();

  final AuthService _authService;
  final ApiClient _apiClient;

  Future<Map<String, dynamic>> createFeedback({
    required String content,
    required String severity,
  }) async {
    final trimmedContent = content.trim();

    if (trimmedContent.isEmpty) {
      throw Exception('Vui lòng nhập nội dung phản ánh.');
    }

    if (trimmedContent.length > 5000) {
      throw Exception('Nội dung phản ánh không được vượt quá 5000 ký tự.');
    }

    const validSeverities = ['THAP', 'TRUNG_BINH', 'CAO', 'KHAN_CAP'];

    if (!validSeverities.contains(severity)) {
      throw Exception('Mức độ phản ánh không hợp lệ.');
    }

    final token = await _authService.getToken();

    if (token == null || token.isEmpty) {
      throw Exception('Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.');
    }

    final uri = Uri.parse('${ApiConfig.baseUrl}${ApiConfig.feedback}');

    final result = await _apiClient.request(
      method: 'POST',
      uri: uri,
      headers: {'Authorization': 'Bearer $token'},
      body: {'noi_dung': trimmedContent, 'muc_do': severity},
      timeout: const Duration(seconds: 20),
    );

    if (result['success'] != true) {
      throw Exception(result['message'] ?? 'Không thể gửi phản ánh.');
    }

    debugPrint('[FEEDBACK] Gửi phản ánh thành công.');

    return result;
  }
}

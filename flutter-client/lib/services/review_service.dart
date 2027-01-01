import 'package:flutter/foundation.dart';

import 'api_client.dart';
import 'auth_service.dart';
import '../utils/api_config.dart';

class ReviewService {
  ReviewService({AuthService? authService, ApiClient? apiClient})
    : _authService = authService ?? AuthService(),
      _apiClient = apiClient ?? ApiClient();

  final AuthService _authService;
  final ApiClient _apiClient;

  Future<String> _getToken() async {
    final token = await _authService.getToken();

    if (token == null || token.isEmpty) {
      throw Exception('Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.');
    }

    return token;
  }

  Future<Map<String, dynamic>> _sendRequest({
    required String method,
    required Uri uri,
    Map<String, dynamic>? body,
  }) async {
    final token = await _getToken();

    final data = await _apiClient.request(
      method: method,
      uri: uri,
      headers: {'Authorization': 'Bearer $token'},
      body: body,
      timeout: const Duration(seconds: 20),
    );

    if (data['success'] != true) {
      throw Exception(data['message'] ?? 'Không thể xử lý đánh giá suất ăn.');
    }

    return data;
  }

  /// Gửi đánh giá cho một phiếu đã nhận suất ăn.
  Future<Map<String, dynamic>> createReview({
    required int registrationId,
    required int rating,
    String? content,
  }) async {
    if (registrationId <= 0) {
      throw Exception('Mã phiếu đăng ký không hợp lệ.');
    }

    if (rating < 1 || rating > 5) {
      throw Exception('Số sao phải từ 1 đến 5.');
    }

    final trimmedContent = content?.trim();

    if (trimmedContent != null && trimmedContent.length > 5000) {
      throw Exception('Nội dung đánh giá không được vượt quá 5000 ký tự.');
    }

    final uri = Uri.parse('${ApiConfig.baseUrl}/api/reviews');

    return _sendRequest(
      method: 'POST',
      uri: uri,
      body: {
        'dang_ky_suat_id': registrationId,
        'so_sao': rating,
        'noi_dung': trimmedContent == null || trimmedContent.isEmpty
            ? null
            : trimmedContent,
        'anh_url': null,
      },
    );
  }

  /// Lấy danh sách đánh giá của công nhân đang đăng nhập.
  Future<List<Map<String, dynamic>>> getMyReviews() async {
    final uri = Uri.parse('${ApiConfig.baseUrl}/api/reviews/my');

    final result = await _sendRequest(method: 'GET', uri: uri);

    final rawReviews = result['data'];

    if (rawReviews is! List) {
      throw Exception('Dữ liệu đánh giá từ máy chủ không hợp lệ.');
    }

    final reviews = <Map<String, dynamic>>[];

    for (final item in rawReviews) {
      if (item is! Map) {
        continue;
      }

      reviews.add(Map<String, dynamic>.from(item));
    }

    debugPrint('[REVIEW] Đã tải ${reviews.length} đánh giá.');

    return reviews;
  }
}

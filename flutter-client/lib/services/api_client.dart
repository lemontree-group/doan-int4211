
import 'dart:async';
import 'dart:convert';
import 'dart:io';

import 'package:flutter/foundation.dart';
import 'package:http/http.dart' as http;

/// Lỗi chuẩn hóa từ API.
class ApiException implements Exception {
  final int? statusCode;
  final String message;
  final Duration? retryAfter;

  const ApiException({
    this.statusCode,
    required this.message,
    this.retryAfter,
  });

  @override
  String toString() => message;
}

/// Tầng HTTP dùng chung cho các service.
class ApiClient {
  ApiClient({http.Client? client})
      : _client = client ?? http.Client();

  final http.Client _client;

  static const Duration defaultTimeout = Duration(seconds: 20);

  Future<Map<String, dynamic>> request({
    required String method,
    required Uri uri,
    Map<String, String>? headers,
    Map<String, dynamic>? body,
    Duration timeout = defaultTimeout,
  }) async {
    final normalizedMethod = method.toUpperCase();

    final requestHeaders = <String, String>{
      'Accept': 'application/json',
      ...?headers,
    };

    if (body != null) {
      requestHeaders['Content-Type'] = 'application/json';
    }

    final stopwatch = Stopwatch()..start();

    try {
      late http.Response response;

      switch (normalizedMethod) {
        case 'GET':
          response = await _client
              .get(uri, headers: requestHeaders)
              .timeout(timeout);
          break;

        case 'POST':
          response = await _client
              .post(
                uri,
                headers: requestHeaders,
                body: body == null ? null : jsonEncode(body),
              )
              .timeout(timeout);
          break;

        case 'PUT':
          response = await _client
              .put(
                uri,
                headers: requestHeaders,
                body: body == null ? null : jsonEncode(body),
              )
              .timeout(timeout);
          break;

        case 'DELETE':
          response = await _client
              .delete(uri, headers: requestHeaders)
              .timeout(timeout);
          break;

        default:
          throw ArgumentError(
            'HTTP method không được hỗ trợ: $method',
          );
      }

      debugPrint(
        '[API] $normalizedMethod $uri '
        '| Status: ${response.statusCode} '
        '| ${stopwatch.elapsedMilliseconds}ms',
      );

      // Xử lý HTTP error trước khi giải mã JSON.
      if (response.statusCode < 200 ||
          response.statusCode >= 300) {
        final errorData = _tryDecodeJson(response.body);

        throw ApiException(
          statusCode: response.statusCode,
          message: _getErrorMessage(
            response.statusCode,
            errorData ?? <String, dynamic>{},
          ),
          retryAfter: _getRetryAfter(response.headers),
        );
      }

      return _decodeSuccessBody(response);
    } on ApiException {
      rethrow;
    } on TimeoutException {
      throw const ApiException(
        message:
            'Kết nối đến máy chủ quá thời gian chờ. Vui lòng thử lại.',
      );
    } on SocketException {
      throw const ApiException(
        message:
            'Không thể kết nối đến máy chủ. Vui lòng kiểm tra Internet.',
      );
    } on http.ClientException {
      throw const ApiException(
        message: 'Lỗi kết nối đến máy chủ. Vui lòng thử lại.',
      );
    } on IOException {
      throw const ApiException(
        message:
            'Lỗi kết nối bảo mật hoặc truyền dữ liệu đến máy chủ.',
      );
    } finally {
      stopwatch.stop();
    }
  }

  /// Giải mã JSON khi HTTP thành công.
  Map<String, dynamic> _decodeSuccessBody(
    http.Response response,
  ) {
    if (response.body.trim().isEmpty) {
      return <String, dynamic>{};
    }

    final decoded = _tryDecodeJson(response.body);

    if (decoded == null) {
      throw ApiException(
        statusCode: response.statusCode,
        message: 'Máy chủ trả về dữ liệu không hợp lệ.',
      );
    }

    return decoded;
  }

  /// Giải mã JSON an toàn.
  ///
  /// Trả về null nếu JSON sai định dạng hoặc không phải object.
  Map<String, dynamic>? _tryDecodeJson(String body) {
    if (body.trim().isEmpty) {
      return null;
    }

    try {
      final decoded = jsonDecode(body);

      if (decoded is Map<String, dynamic>) {
        return decoded;
      }

      return null;
    } on FormatException {
      return null;
    }
  }

  /// Lấy thông báo lỗi phù hợp với HTTP status.
  String _getErrorMessage(
    int statusCode,
    Map<String, dynamic> data,
  ) {
    final serverMessage = data['message'];

    if (serverMessage is String &&
        serverMessage.trim().isNotEmpty) {
      return serverMessage;
    }

    switch (statusCode) {
      case 400:
        return 'Yêu cầu không hợp lệ.';
      case 401:
        return 'Phiên đăng nhập không hợp lệ hoặc đã hết hạn.';
      case 403:
        return 'Bạn không có quyền thực hiện thao tác này.';
      case 404:
        return 'Không tìm thấy dữ liệu yêu cầu.';
      case 408:
        return 'Yêu cầu đã hết thời gian chờ.';
      case 409:
        return 'Dữ liệu bị xung đột. Vui lòng kiểm tra lại.';
      case 422:
        return 'Dữ liệu gửi lên không hợp lệ.';
      case 429:
        return 'Bạn đang gửi yêu cầu quá nhanh. Vui lòng thử lại sau.';
      default:
        if (statusCode >= 500) {
          return 'Máy chủ đang gặp sự cố. Vui lòng thử lại sau.';
        }

        return 'Không thể thực hiện yêu cầu (HTTP $statusCode).';
    }
  }

  /// Đọc Retry-After dạng số giây hoặc HTTP date.
  Duration? _getRetryAfter(Map<String, String> headers) {
    String? value;

    for (final entry in headers.entries) {
      if (entry.key.toLowerCase() == 'retry-after') {
        value = entry.value;
        break;
      }
    }

    if (value == null || value.trim().isEmpty) {
      return null;
    }

    final seconds = int.tryParse(value.trim());

    if (seconds != null && seconds >= 0) {
      return Duration(seconds: seconds);
    }

    try {
      final retryDate = HttpDate.parse(value);
      final difference = retryDate.difference(DateTime.now());

      return difference.isNegative
          ? Duration.zero
          : difference;
    } on FormatException {
      return null;
    }
  }

  void close() {
    _client.close();
  }
}

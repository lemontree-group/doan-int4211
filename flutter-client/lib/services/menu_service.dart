
import 'package:flutter/foundation.dart';

import 'api_client.dart';
import 'auth_service.dart';
import '../utils/api_config.dart';

class MenuService {
  MenuService({
    AuthService? authService,
    ApiClient? apiClient,
  })  : _authService = authService ?? AuthService(),
        _apiClient = apiClient ?? ApiClient();

  final AuthService _authService;
  final ApiClient _apiClient;

  Future<List<Map<String, dynamic>>> getMenus({
    String? tuNgay,
    String? denNgay,
  }) async {
    final totalWatch = Stopwatch()..start();

    try {
      final tokenWatch = Stopwatch()..start();

      final token = await _authService.getToken();

      tokenWatch.stop();

      debugPrint(
        '[MENU] Lay token: ${tokenWatch.elapsedMilliseconds} ms',
      );

      if (token == null || token.isEmpty) {
        throw Exception(
          'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.',
        );
      }

      final queryParameters = <String, String>{};

      if (tuNgay != null && tuNgay.isNotEmpty) {
        queryParameters['tuNgay'] = tuNgay;
      }

      if (denNgay != null && denNgay.isNotEmpty) {
        queryParameters['denNgay'] = denNgay;
      }

      final uri = Uri.parse(
        '${ApiConfig.baseUrl}${ApiConfig.menus}',
      ).replace(
        queryParameters:
            queryParameters.isEmpty ? null : queryParameters,
      );

      debugPrint('[MENU] Bat dau goi API: $uri');

      final apiWatch = Stopwatch()..start();

      final data = await _apiClient.request(
        method: 'GET',
        uri: uri,
        headers: {
          'Authorization': 'Bearer $token',
        },
        timeout: const Duration(seconds: 20),
      );

      apiWatch.stop();

      debugPrint(
        '[MENU] API response: ${apiWatch.elapsedMilliseconds} ms',
      );

      if (data['success'] != true) {
        throw Exception(
          data['message'] ?? 'Không thể tải danh sách thực đơn.',
        );
      }

      final rawMenus = data['data'];

      if (rawMenus is! List) {
        throw Exception(
          'Dữ liệu danh sách thực đơn từ máy chủ không hợp lệ.',
        );
      }

      debugPrint('[MENU] So luong thuc don: ${rawMenus.length}');

      for (final menu in rawMenus) {
        if (menu is! Map) {
          continue;
        }

        final menuMap = Map<String, dynamic>.from(menu);
        final cacLoaiSuat = menuMap['cac_loai_suat'];

        debugPrint(
          '[MENU LOCK] Ngay: ${menuMap['ngay_ap_dung']} | '
          'Thoi diem chot: ${menuMap['thoi_diem_chot']}',
        );

        if (cacLoaiSuat is Map) {
          for (final entry in cacLoaiSuat.entries) {
            final meals = entry.value;

            if (meals is List) {
              for (final meal in meals) {
                if (meal is Map) {
                  debugPrint(
                    '[MENU LOCK] ${entry.key} | '
                    '${meal['ten_mon']} | '
                    'ID: ${meal['thuc_don_ngay_id']} | '
                    'da_khoa: ${meal['da_khoa']}',
                  );
                }
              }
            }
          }
        }
      }

      final mapWatch = Stopwatch()..start();

      final result = rawMenus
          .map((menu) {
            if (menu is! Map) {
              throw Exception(
                'Một mục trong danh sách thực đơn không hợp lệ.',
              );
            }

            return Map<String, dynamic>.from(menu);
          })
          .toList();

      mapWatch.stop();

      debugPrint(
        '[MENU] Map danh sach: ${mapWatch.elapsedMilliseconds} ms',
      );

      totalWatch.stop();

      debugPrint(
        '[MENU] Tong thoi gian: ${totalWatch.elapsedMilliseconds} ms',
      );

      return result;
    } on ApiException catch (error) {
      debugPrint('[MENU] Loi API: $error');

      if (error.statusCode == 401) {
        throw Exception(
          'Phiên đăng nhập không hợp lệ hoặc đã hết hạn. '
          'Vui lòng đăng nhập lại.',
        );
      }

      if (error.statusCode == 403) {
        throw Exception(
          'Bạn không có quyền truy cập thực đơn.',
        );
      }

      rethrow;
    } catch (error) {
      debugPrint('[MENU] Loi: $error');

      debugPrint(
        '[MENU] Tong thoi gian truoc loi: '
        '${totalWatch.elapsedMilliseconds} ms',
      );

      rethrow;
    }
  }
}

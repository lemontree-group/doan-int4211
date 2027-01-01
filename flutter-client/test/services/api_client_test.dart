import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

import 'package:flutter_client/services/api_client.dart';

void main() {
  group('ApiClient', () {
    const uri = 'https://example.com/api/test';

    test('GET gửi đúng method và headers', () async {
      late http.Request capturedRequest;

      final client = ApiClient(
        client: MockClient((request) async {
          capturedRequest = request;

          return http.Response('{"success":true,"data":[]}', 200);
        }),
      );

      final result = await client.request(
        method: 'GET',
        uri: Uri.parse(uri),
        headers: {'Authorization': 'Bearer test-token'},
      );

      expect(capturedRequest.method, 'GET');
      expect(capturedRequest.headers['Authorization'], 'Bearer test-token');
      expect(capturedRequest.headers['Accept'], 'application/json');
      expect(result['success'], true);

      client.close();
    });

    test('POST gửi đúng JSON body', () async {
      late http.Request capturedRequest;

      final client = ApiClient(
        client: MockClient((request) async {
          capturedRequest = request;

          return http.Response('{"success":true}', 200);
        }),
      );

      await client.request(
        method: 'POST',
        uri: Uri.parse(uri),
        body: {
          'thuc_don_ngay_ids': [1, 2],
        },
      );

      expect(capturedRequest.method, 'POST');
      expect(capturedRequest.headers['Content-Type'], 'application/json');
      expect(jsonDecode(capturedRequest.body), {
        'thuc_don_ngay_ids': [1, 2],
      });

      client.close();
    });

    test('PUT gửi đúng JSON body', () async {
      late http.Request capturedRequest;

      final client = ApiClient(
        client: MockClient((request) async {
          capturedRequest = request;

          return http.Response('{"success":true}', 200);
        }),
      );

      await client.request(
        method: 'PUT',
        uri: Uri.parse(uri),
        body: {'name': 'Updated'},
      );

      expect(capturedRequest.method, 'PUT');
      expect(jsonDecode(capturedRequest.body), {'name': 'Updated'});

      client.close();
    });

    test('DELETE gửi đúng method', () async {
      late http.Request capturedRequest;

      final client = ApiClient(
        client: MockClient((request) async {
          capturedRequest = request;

          return http.Response('{"success":true}', 200);
        }),
      );

      await client.request(method: 'DELETE', uri: Uri.parse(uri));

      expect(capturedRequest.method, 'DELETE');

      client.close();
    });

    test('JSON response hợp lệ được giải mã', () async {
      final client = ApiClient(
        client: MockClient((request) async {
          return http.Response('{"success":true,"data":{"id":10}}', 200);
        }),
      );

      final result = await client.request(method: 'GET', uri: Uri.parse(uri));

      expect(result['success'], true);
      expect(result['data']['id'], 10);

      client.close();
    });

    test('HTTP 204 với body rỗng trả về Map rỗng', () async {
      final client = ApiClient(
        client: MockClient((request) async {
          return http.Response('', 204);
        }),
      );

      final result = await client.request(method: 'GET', uri: Uri.parse(uri));

      expect(result, isEmpty);

      client.close();
    });

    test('HTTP 401 giữ thông báo từ Backend', () async {
      final client = ApiClient(
        client: MockClient((request) async {
          return http.Response.bytes(
            utf8.encode('{"message":"Token đã hết hạn"}'),
            401,
            headers: {'content-type': 'application/json; charset=utf-8'},
          );
        }),
      );

      expect(
        () => client.request(method: 'GET', uri: Uri.parse(uri)),
        throwsA(
          isA<ApiException>()
              .having((e) => e.statusCode, 'statusCode', 401)
              .having((e) => e.message, 'message', 'Token đã hết hạn'),
        ),
      );

      client.close();
    });

    test('HTTP 403 trả về thông báo quyền truy cập', () async {
      final client = ApiClient(
        client: MockClient((request) async {
          return http.Response('', 403);
        }),
      );

      expect(
        () => client.request(method: 'GET', uri: Uri.parse(uri)),
        throwsA(
          isA<ApiException>().having((e) => e.statusCode, 'statusCode', 403),
        ),
      );

      client.close();
    });

    test('HTTP 429 với HTML vẫn giữ status và Retry-After', () async {
      final client = ApiClient(
        client: MockClient((request) async {
          return http.Response(
            '<html>Too many requests</html>',
            429,
            headers: {'retry-after': '30'},
          );
        }),
      );

      try {
        await client.request(method: 'GET', uri: Uri.parse(uri));

        fail('Phải phát sinh ApiException');
      } on ApiException catch (error) {
        expect(error.statusCode, 429);
        expect(error.retryAfter, const Duration(seconds: 30));
        expect(error.message, contains('quá nhanh'));
      }

      client.close();
    });

    test('HTTP 500 với HTML trả về lỗi máy chủ', () async {
      final client = ApiClient(
        client: MockClient((request) async {
          return http.Response('<html>Internal Server Error</html>', 500);
        }),
      );

      expect(
        () => client.request(method: 'GET', uri: Uri.parse(uri)),
        throwsA(
          isA<ApiException>()
              .having((e) => e.statusCode, 'statusCode', 500)
              .having(
                (e) => e.message,
                'message',
                contains('Máy chủ đang gặp sự cố'),
              ),
        ),
      );

      client.close();
    });

    test('HTTP 400 ưu tiên message từ Backend', () async {
      final client = ApiClient(
        client: MockClient((request) async {
          return http.Response.bytes(
            utf8.encode('{"message":"Danh sách món không hợp lệ"}'),
            400,
            headers: {'content-type': 'application/json; charset=utf-8'},
          );
        }),
      );

      expect(
        () => client.request(method: 'POST', uri: Uri.parse(uri)),
        throwsA(
          isA<ApiException>().having(
            (e) => e.message,
            'message',
            'Danh sách món không hợp lệ',
          ),
        ),
      );

      client.close();
    });

    test('HTTP thành công nhưng JSON sai định dạng', () async {
      final client = ApiClient(
        client: MockClient((request) async {
          return http.Response('<html>Not JSON</html>', 200);
        }),
      );

      expect(
        () => client.request(method: 'GET', uri: Uri.parse(uri)),
        throwsA(
          isA<ApiException>().having(
            (e) => e.message,
            'message',
            contains('dữ liệu không hợp lệ'),
          ),
        ),
      );

      client.close();
    });

    test('HTTP thành công nhưng JSON không phải object', () async {
      final client = ApiClient(
        client: MockClient((request) async {
          return http.Response('[1,2,3]', 200);
        }),
      );

      expect(
        () => client.request(method: 'GET', uri: Uri.parse(uri)),
        throwsA(isA<ApiException>()),
      );

      client.close();
    });

    test('Timeout được chuyển thành ApiException', () async {
      final client = ApiClient(
        client: MockClient((request) async {
          await Future<void>.delayed(const Duration(milliseconds: 100));

          return http.Response('{"success":true}', 200);
        }),
      );

      expect(
        () => client.request(
          method: 'GET',
          uri: Uri.parse(uri),
          timeout: const Duration(milliseconds: 10),
        ),
        throwsA(
          isA<ApiException>().having(
            (e) => e.message,
            'message',
            contains('quá thời gian chờ'),
          ),
        ),
      );

      client.close();
    });

    test('HTTP method không được hỗ trợ', () async {
      final client = ApiClient(
        client: MockClient((request) async {
          return http.Response('{}', 200);
        }),
      );

      expect(
        () => client.request(method: 'PATCH', uri: Uri.parse(uri)),
        throwsArgumentError,
      );

      client.close();
    });
  });
}

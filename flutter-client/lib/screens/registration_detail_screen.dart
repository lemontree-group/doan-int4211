import 'package:flutter/material.dart';
import 'package:qr_flutter/qr_flutter.dart';

import '../services/registration_service.dart';

class RegistrationDetailScreen extends StatefulWidget {
  final int registrationId;

  const RegistrationDetailScreen({super.key, required this.registrationId});

  @override
  State<RegistrationDetailScreen> createState() =>
      _RegistrationDetailScreenState();
}

class _RegistrationDetailScreenState extends State<RegistrationDetailScreen> {
  final RegistrationService _registrationService = RegistrationService();

  Map<String, dynamic>? _registration;
  bool _isLoading = true;
  String? _errorMessage;

  @override
  void initState() {
    super.initState();
    _loadDetail();
  }

  Future<void> _loadDetail() async {
    setState(() {
      _isLoading = true;
      _errorMessage = null;
    });

    try {
      final response = await _registrationService.getRegistrationById(
        widget.registrationId,
      );

      if (!mounted) return;

      final data = response['data'];

      if (data is! Map) {
        throw Exception('Dữ liệu chi tiết đăng ký không hợp lệ.');
      }

      setState(() {
        _registration = Map<String, dynamic>.from(data);
        _isLoading = false;
      });
    } catch (error) {
      if (!mounted) return;

      setState(() {
        _errorMessage = error.toString().replaceFirst('Exception: ', '');
        _isLoading = false;
      });
    }
  }

  String _formatDate(dynamic value) {
    if (value == null) return 'Chưa có thông tin';

    final date = DateTime.tryParse(value.toString());
    if (date == null) return value.toString();

    return '${date.day.toString().padLeft(2, '0')}/'
        '${date.month.toString().padLeft(2, '0')}/'
        '${date.year}';
  }

  String _formatDateTime(dynamic value) {
    if (value == null) return 'Chưa có thông tin';

    final date = DateTime.tryParse(value.toString());
    if (date == null) return value.toString();

    final localDate = date.toLocal();

    return '${_formatDate(localDate.toIso8601String())} '
        '${localDate.hour.toString().padLeft(2, '0')}:'
        '${localDate.minute.toString().padLeft(2, '0')}';
  }

  String _status(dynamic value) {
    switch (value?.toString()) {
      case 'DANG_KY':
        return 'Đang đăng ký';
      case 'DA_DANG_KY':
        return 'Đang đăng ký';
      case 'DA_HUY':
        return 'Đã hủy';
      case 'DA_NHAN':
        return 'Đã nhận';
      default:
        return value?.toString() ?? 'Chưa xác định';
    }
  }

  Color _statusColor(dynamic value) {
    switch (value?.toString()) {
      case 'DANG_KY':
      case 'DA_DANG_KY':
        return Colors.green;
      case 'DA_HUY':
        return Colors.red;
      case 'DA_NHAN':
        return Colors.blue;
      default:
        return Colors.grey;
    }
  }

  String _mealType(dynamic value) {
    switch (value?.toString()) {
      case 'THUONG':
        return 'Suất thường';
      case 'CHAY':
        return 'Suất chay';
      default:
        return 'Chưa xác định';
    }
  }

  String _historyAction(dynamic value) {
    switch (value?.toString()) {
      case 'KHOI_TAO_DU_LIEU_CU':
        return 'Khởi tạo dữ liệu cũ';
      case 'DANG_KY':
        return 'Đăng ký suất ăn';
      case 'DANG_KY_LAI':
        return 'Đăng ký lại';
      case 'THAY_DOI_MON':
        return 'Thay đổi món ăn';
      case 'HUY_DANG_KY':
        return 'Hủy đăng ký';
      case 'XAC_NHAN_NHAN':
      case 'XAC_NHAN_NHAN_SUAT':
        return 'Xác nhận nhận suất ăn';
      case 'DIEU_CHINH_XAC_NHAN':
        return 'Điều chỉnh xác nhận nhận suất ăn';
      default:
        return value?.toString() ?? 'Sự kiện khác';
    }
  }

  String _performerLabel(dynamic value) {
    switch (value?.toString()) {
      case 'HE_THONG':
        return 'Hệ thống';
      case 'CONG_NHAN':
        return 'Công nhân';
      case 'QUAN_LY_NHA_MAY':
      case 'QUAN_LY':
        return 'Quản lý nhà máy';
      case 'NHAN_VIEN_CAN_TIN':
        return 'Nhân viên căn tin';
      case 'QUAN_TRI_HE_THONG':
        return 'Quản trị hệ thống';
      default:
        return value?.toString() ?? 'Chưa xác định';
    }
  }

  Widget _buildSectionTitle(String title, IconData icon) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 12),
      child: Row(
        children: [
          Icon(icon, color: Colors.blue),
          const SizedBox(width: 8),
          Text(
            title,
            style: const TextStyle(fontSize: 17, fontWeight: FontWeight.bold),
          ),
        ],
      ),
    );
  }

  Widget _buildInfoRow(String label, dynamic value) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 6),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          SizedBox(
            width: 135,
            child: Text(label, style: const TextStyle(color: Colors.black54)),
          ),
          Expanded(
            child: Text(
              value?.toString().trim().isNotEmpty == true
                  ? value.toString()
                  : 'Chưa có thông tin',
              style: const TextStyle(fontWeight: FontWeight.w500),
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildStatusRow(dynamic status) {
    final color = _statusColor(status);

    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 6),
      child: Row(
        children: [
          const SizedBox(
            width: 135,
            child: Text('Trạng thái', style: TextStyle(color: Colors.black54)),
          ),
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
            decoration: BoxDecoration(
              color: color.withValues(alpha: 0.12),
              borderRadius: BorderRadius.circular(20),
            ),
            child: Text(
              _status(status),
              style: TextStyle(color: color, fontWeight: FontWeight.bold),
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildQrCard(Map<String, dynamic> item) {
    final qrCode = item['ma_qr']?.toString();

    return Card(
      elevation: 2,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
      child: Padding(
        padding: const EdgeInsets.all(20),
        child: Column(
          children: [
            const Text(
              'MÃ QR NHẬN SUẤT ĂN',
              style: TextStyle(
                fontSize: 16,
                fontWeight: FontWeight.bold,
                color: Colors.blue,
              ),
            ),
            const SizedBox(height: 12),
            if (qrCode != null && qrCode.trim().isNotEmpty)
              Container(
                padding: const EdgeInsets.all(12),
                color: Colors.white,
                child: QrImageView(
                  data: qrCode,
                  version: QrVersions.auto,
                  size: 220,
                  errorCorrectionLevel: QrErrorCorrectLevel.H,
                  backgroundColor: Colors.white,
                ),
              )
            else
              const Padding(
                padding: EdgeInsets.all(30),
                child: Text('Phiếu chưa có mã QR'),
              ),
            const SizedBox(height: 12),
            SelectableText(
              qrCode ?? 'Chưa có mã QR',
              textAlign: TextAlign.center,
              style: const TextStyle(
                fontWeight: FontWeight.bold,
                fontSize: 16,
                letterSpacing: 1,
              ),
            ),
            const SizedBox(height: 8),
            const Text(
              'Đưa mã QR này cho nhân viên căn tin để xác nhận nhận suất ăn.',
              textAlign: TextAlign.center,
              style: TextStyle(color: Colors.black54),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildMeals(Map<String, dynamic> item) {
    final meals = item['cac_mon'] is List
        ? item['cac_mon'] as List
        : <dynamic>[];

    if (meals.isEmpty) {
      return const Text('Chưa có thông tin món ăn.');
    }

    return Column(
      children: meals.asMap().entries.map((entry) {
        final meal = entry.value is Map
            ? Map<String, dynamic>.from(entry.value as Map)
            : <String, dynamic>{};

        final type = meal['loai_mon'];

        return ListTile(
          contentPadding: EdgeInsets.zero,
          leading: CircleAvatar(
            backgroundColor: Colors.blue.withValues(alpha: 0.1),
            child: Text('${entry.key + 1}'),
          ),
          title: Text(
            meal['ten_mon']?.toString() ?? 'Chưa có tên món',
            style: const TextStyle(fontWeight: FontWeight.w600),
          ),
          subtitle: Text(_mealType(type)),
          trailing: Icon(
            type == 'CHAY' ? Icons.eco : Icons.restaurant,
            color: type == 'CHAY' ? Colors.green : Colors.orange,
          ),
        );
      }).toList(),
    );
  }

  Widget _buildHistory(Map<String, dynamic> item) {
    final history = item['lich_su'] is List
        ? item['lich_su'] as List
        : <dynamic>[];

    if (history.isEmpty) {
      return const Text('Chưa có lịch sử thay đổi.');
    }

    return Column(
      children: history.map((event) {
        final record = event is Map
            ? Map<String, dynamic>.from(event)
            : <String, dynamic>{};

        final note = record['ghi_chu']?.toString();
        final performer = record['loai_nguoi_thuc_hien']?.toString();

        final oldStatus = record['trang_thai_cu'];
        final newStatus = record['trang_thai_moi'];

        return Padding(
          padding: const EdgeInsets.only(bottom: 14),
          child: Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Padding(
                padding: EdgeInsets.only(top: 3),
                child: Icon(Icons.history, color: Colors.blue, size: 20),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      _historyAction(record['hanh_dong']),
                      style: const TextStyle(
                        fontWeight: FontWeight.bold,
                        fontSize: 16,
                      ),
                    ),
                    const SizedBox(height: 4),
                    Text(
                      _formatDateTime(record['thoi_diem']),
                      style: const TextStyle(
                        color: Colors.black54,
                        fontSize: 14,
                      ),
                    ),
                    if (oldStatus != newStatus &&
                        (oldStatus != null || newStatus != null))
                      Padding(
                        padding: const EdgeInsets.only(top: 4),
                        child: Text(
                          oldStatus == null
                              ? 'Trạng thái: ${_status(newStatus)}'
                              : newStatus == null
                              ? 'Trạng thái: ${_status(oldStatus)}'
                              : 'Trạng thái: ${_status(oldStatus)}'
                                    ' → ${_status(newStatus)}',
                          style: const TextStyle(fontSize: 14),
                        ),
                      ),
                    if (performer != null && performer.isNotEmpty)
                      Padding(
                        padding: const EdgeInsets.only(top: 4),
                        child: Text(
                          'Người thực hiện: ${_performerLabel(performer)}',
                          style: const TextStyle(fontSize: 14),
                        ),
                      ),
                    if (note != null && note.isNotEmpty)
                      Padding(
                        padding: const EdgeInsets.only(top: 4),
                        child: Text(
                          'Ghi chú: $note',
                          style: const TextStyle(fontSize: 14),
                        ),
                      ),
                  ],
                ),
              ),
            ],
          ),
        );
      }).toList(),
    );
  }

  Widget _buildContent(Map<String, dynamic> item) {
    final status = item['trang_thai'];

    return RefreshIndicator(
      onRefresh: _loadDetail,
      child: ListView(
        physics: const AlwaysScrollableScrollPhysics(),
        padding: const EdgeInsets.all(16),
        children: [
          _buildQrCard(item),
          const SizedBox(height: 16),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _buildSectionTitle('Thông tin đăng ký', Icons.receipt_long),
                  _buildInfoRow('Mã đăng ký', item['ma_dang_ky'] ?? item['id']),
                  _buildInfoRow('Ngày ăn', _formatDate(item['ngay_ap_dung'])),
                  _buildInfoRow('Nhà máy', item['ten_nha_may']),
                  _buildInfoRow('Mã nhà máy', item['ma_nha_may']),
                  _buildStatusRow(status),
                ],
              ),
            ),
          ),
          const SizedBox(height: 16),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _buildSectionTitle('Danh sách món ăn', Icons.restaurant_menu),
                  _buildMeals(item),
                ],
              ),
            ),
          ),
          const SizedBox(height: 16),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _buildSectionTitle('Thời gian', Icons.access_time),
                  _buildInfoRow(
                    'Đăng ký ban đầu',
                    _formatDateTime(
                      item['thoi_gian_dang_ky'] ?? item['created_at'],
                    ),
                  ),
                  if (item['thoi_gian_cap_nhat_mon'] != null)
                    _buildInfoRow(
                      'Cập nhật món',
                      _formatDateTime(item['thoi_gian_cap_nhat_mon']),
                    ),
                  if (status == 'DA_HUY')
                    _buildInfoRow(
                      'Thời gian hủy',
                      _formatDateTime(item['thoi_gian_huy']),
                    ),
                  if (status == 'DA_NHAN')
                    _buildInfoRow(
                      'Thời gian nhận',
                      _formatDateTime(
                        item['thoi_gian_nhan'] ?? item['da_nhan_luc'],
                      ),
                    ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 16),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _buildSectionTitle('Lịch sử phiếu', Icons.history),
                  _buildHistory(item),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Chi tiết đăng ký'),
        backgroundColor: Colors.blue,
        foregroundColor: Colors.white,
        actions: [
          IconButton(
            onPressed: _isLoading ? null : _loadDetail,
            icon: const Icon(Icons.refresh),
            tooltip: 'Làm mới',
          ),
        ],
      ),
      body: _isLoading
          ? const Center(child: CircularProgressIndicator())
          : _errorMessage != null
          ? Center(
              child: Padding(
                padding: const EdgeInsets.all(24),
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    const Icon(
                      Icons.error_outline,
                      color: Colors.red,
                      size: 48,
                    ),
                    const SizedBox(height: 12),
                    Text(_errorMessage!, textAlign: TextAlign.center),
                    const SizedBox(height: 16),
                    ElevatedButton.icon(
                      onPressed: _loadDetail,
                      icon: const Icon(Icons.refresh),
                      label: const Text('Thử lại'),
                    ),
                  ],
                ),
              ),
            )
          : _registration == null
          ? const Center(child: Text('Không có dữ liệu đăng ký.'))
          : _buildContent(_registration!),
    );
  }
}

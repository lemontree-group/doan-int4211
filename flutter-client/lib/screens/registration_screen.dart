
import 'package:flutter/material.dart';

import '../services/registration_service.dart';

class RegistrationScreen extends StatefulWidget {
  const RegistrationScreen({super.key});

  @override
  State<RegistrationScreen> createState() => _RegistrationScreenState();
}

class _RegistrationScreenState extends State<RegistrationScreen> {
  final RegistrationService _registrationService = RegistrationService();

  List<Map<String, dynamic>> _registrations = [];
  bool _isLoading = true;
  String? _errorMessage;

  @override
  void initState() {
    super.initState();
    _loadRegistrations();
  }

  Future<void> _loadRegistrations() async {
    setState(() {
      _isLoading = true;
      _errorMessage = null;
    });

    try {
      final registrations =
          await _registrationService.getRegistrations();

      if (!mounted) return;

      setState(() {
        _registrations = registrations;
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

  String _mealType(dynamic value) {
    switch (value?.toString()) {
      case 'THUONG':
        return 'Suất ăn thường';
      case 'CHAY':
        return 'Suất ăn chay';
      default:
        return value?.toString() ?? 'Chưa xác định';
    }
  }

  String _status(dynamic value) {
    switch (value?.toString()) {
      case 'DA_DANG_KY':
        return 'Đã đăng ký';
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

  Widget _buildRegistrationCard(Map<String, dynamic> item) {
    final status = item['trang_thai'];
    final canCancel = status == 'DA_DANG_KY';

    return Card(
      margin: const EdgeInsets.only(bottom: 14),
      elevation: 2,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(14),
      ),
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Expanded(
                  child: Text(
                    'Ngày ${_formatDate(item['ngay_ap_dung'])}',
                    style: const TextStyle(
                      fontSize: 17,
                      fontWeight: FontWeight.bold,
                    ),
                  ),
                ),
                Container(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 10,
                    vertical: 5,
                  ),
                  decoration: BoxDecoration(
                    color: _statusColor(status).withValues(alpha: 0.12),
                    borderRadius: BorderRadius.circular(20),
                  ),
                  child: Text(
                    _status(status),
                    style: TextStyle(
                      color: _statusColor(status),
                      fontWeight: FontWeight.bold,
                      fontSize: 12,
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 12),
            _buildInfoRow(
              Icons.restaurant,
              'Loại suất',
              _mealType(item['loai_suat']),
            ),
            _buildInfoRow(
              Icons.factory,
              'Nhà máy',
              item['ten_nha_may']?.toString() ?? 'Chưa có thông tin',
            ),
            _buildInfoRow(
              Icons.confirmation_number,
              'Mã đăng ký',
              item['ma_dang_ky']?.toString() ?? '',
            ),
            _buildInfoRow(
              Icons.access_time,
              'Thời gian đăng ký',
              _formatDate(item['thoi_gian_dang_ky']),
            ),
            if (item['ghi_chu'] != null &&
                item['ghi_chu'].toString().isNotEmpty)
              _buildInfoRow(
                Icons.notes,
                'Ghi chú',
                item['ghi_chu'].toString(),
              ),
            if (canCancel) ...[
              const SizedBox(height: 12),
              SizedBox(
                width: double.infinity,
                child: OutlinedButton.icon(
                  onPressed: () => _confirmCancel(item),
                  icon: const Icon(Icons.cancel_outlined),
                  label: const Text('Hủy đăng ký'),
                  style: OutlinedButton.styleFrom(
                    foregroundColor: Colors.red,
                  ),
                ),
              ),
            ],
          ],
        ),
      ),
    );
  }

  Widget _buildInfoRow(IconData icon, String label, String value) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 5),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Icon(icon, size: 19, color: Colors.blueGrey),
          const SizedBox(width: 10),
          SizedBox(
            width: 115,
            child: Text(
              label,
              style: const TextStyle(color: Colors.black54),
            ),
          ),
          Expanded(
            child: Text(
              value,
              style: const TextStyle(fontWeight: FontWeight.w500),
            ),
          ),
        ],
      ),
    );
  }

  Future<void> _confirmCancel(Map<String, dynamic> item) async {
    final id = int.tryParse(item['ma_dang_ky'].toString());
    if (id == null) return;

    final confirmed = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Xác nhận hủy'),
        content: const Text(
          'Em có chắc chắn muốn hủy đăng ký suất ăn này không?',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: const Text('Không'),
          ),
          ElevatedButton(
            onPressed: () => Navigator.pop(context, true),
            style: ElevatedButton.styleFrom(
              backgroundColor: Colors.red,
              foregroundColor: Colors.white,
            ),
            child: const Text('Đồng ý hủy'),
          ),
        ],
      ),
    );

    if (confirmed != true || !mounted) return;

    try {
      await _registrationService.cancelRegistration(id);

      if (!mounted) return;

      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Hủy đăng ký thành công'),
          backgroundColor: Colors.green,
        ),
      );

      await _loadRegistrations();
    } catch (error) {
      if (!mounted) return;

      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            error.toString().replaceFirst('Exception: ', ''),
          ),
          backgroundColor: Colors.red,
        ),
      );
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Đăng ký của tôi'),
        backgroundColor: Colors.blue,
        foregroundColor: Colors.white,
        actions: [
          IconButton(
            onPressed: _isLoading ? null : _loadRegistrations,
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
                        Text(
                          _errorMessage!,
                          textAlign: TextAlign.center,
                        ),
                        const SizedBox(height: 16),
                        ElevatedButton.icon(
                          onPressed: _loadRegistrations,
                          icon: const Icon(Icons.refresh),
                          label: const Text('Thử lại'),
                        ),
                      ],
                    ),
                  ),
                )
              : _registrations.isEmpty
                  ? const Center(
                      child: Column(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Icon(
                            Icons.receipt_long_outlined,
                            size: 64,
                            color: Colors.grey,
                          ),
                          SizedBox(height: 12),
                          Text(
                            'Em chưa có đăng ký suất ăn nào',
                            style: TextStyle(
                              fontSize: 16,
                              color: Colors.grey,
                            ),
                          ),
                        ],
                      ),
                    )
                  : RefreshIndicator(
                      onRefresh: _loadRegistrations,
                      child: ListView(
                        padding: const EdgeInsets.all(16),
                        children: [
                          Text(
                            'Tổng số: ${_registrations.length} đăng ký',
                            style: const TextStyle(
                              fontSize: 15,
                              fontWeight: FontWeight.bold,
                            ),
                          ),
                          const SizedBox(height: 14),
                          ..._registrations.map(_buildRegistrationCard),
                        ],
                      ),
                    ),
    );
  }
}
import 'package:flutter/material.dart';

import '../services/registration_service.dart';
import '../services/review_service.dart';
import 'registration_detail_screen.dart';

class RegistrationScreen extends StatefulWidget {
  const RegistrationScreen({super.key});

  @override
  State<RegistrationScreen> createState() => _RegistrationScreenState();
}

class _RegistrationScreenState extends State<RegistrationScreen> {
  // Màu thương hiệu Lemon Tree.
  static const Color _primary = Color(0xFF16845B);
  static const Color _darkGreen = Color(0xFF105C40);
  static const Color _lightGreen = Color(0xFFEAF7F0);
  static const Color _textColor = Color(0xFF203D30);
  static const Color _borderColor = Color(0xFFE1EBE5);
  static const Color _background = Color(0xFFF5FAF7);
  static const Color _secondaryText = Color(0xFF65776D);
  final RegistrationService _registrationService = RegistrationService();
  final ReviewService _reviewService = ReviewService();
  final ScrollController _scrollController = ScrollController();

  Map<int, Map<String, dynamic>> _reviewsByRegistrationId = {};
  bool _isLoadingReviews = false;
  String? _reviewLoadError;

  List<Map<String, dynamic>> _registrations = [];
  bool _isLoading = true;
  String? _errorMessage;

  String _selectedStatus = 'TAT_CA';

  @override
  void initState() {
    super.initState();
    _loadRegistrations();
  }

  @override
  void dispose() {
    _scrollController.dispose();
    super.dispose();
  }

  Future<void> _loadRegistrations() async {
    setState(() {
      _isLoading = true;
      _errorMessage = null;
      _reviewLoadError = null;
      _isLoadingReviews = true;
    });

    try {
      final registrations = await _registrationService.getRegistrations();

      if (!mounted) return;

      setState(() {
        _registrations = registrations;
        _isLoading = false;
      });

      // Tải đánh giá riêng để lỗi API đánh giá
      // không ảnh hưởng danh sách đăng ký.
      try {
        final reviews = await _reviewService.getMyReviews();

        final reviewMap = <int, Map<String, dynamic>>{};

        for (final review in reviews) {
          final registrationId = int.tryParse(
            review['dang_ky_suat_id'].toString(),
          );

          if (registrationId != null) {
            reviewMap[registrationId] = review;
          }
        }

        if (!mounted) return;

        setState(() {
          _reviewsByRegistrationId = reviewMap;
          _isLoadingReviews = false;
        });
      } catch (error) {
        if (!mounted) return;

        setState(() {
          _reviewLoadError = error.toString().replaceFirst('Exception: ', '');
          _isLoadingReviews = false;
        });
      }
    } catch (error) {
      if (!mounted) return;

      setState(() {
        _errorMessage = error.toString().replaceFirst('Exception: ', '');
        _isLoading = false;
        _isLoadingReviews = false;
      });
    }
  }

  List<Map<String, dynamic>> get _filteredRegistrations {
    if (_selectedStatus == 'TAT_CA') {
      return _registrations;
    }

    return _registrations.where((item) {
      final status = item['trang_thai']?.toString();

      if (_selectedStatus == 'DANG_KY') {
        return status == 'DANG_KY' || status == 'DA_DANG_KY';
      }

      return status == _selectedStatus;
    }).toList();
  }

  void _scrollToTop() {
    if (!_scrollController.hasClients) return;

    _scrollController.animateTo(
      0,
      duration: const Duration(milliseconds: 400),
      curve: Curves.easeInOut,
    );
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

  String _status(dynamic value) {
    switch (value?.toString()) {
      case 'DANG_KY':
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
        return _primary;
      case 'DA_HUY':
        return Colors.red;
      case 'DA_NHAN':
        return Colors.blue;
      default:
        return Colors.grey;
    }
  }

  Widget _buildMeals(Map<String, dynamic> item) {
    final meals = item['cac_mon'] as List<dynamic>? ?? [];

    if (meals.isEmpty) {
      return _buildInfoRow(
        Icons.restaurant_menu,
        'Món ăn',
        'Chưa có thông tin món ăn',
      );
    }

    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 7),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              const Icon(
                Icons.restaurant_menu,
                size: 19,
                color: _secondaryText,
              ),
              const SizedBox(width: 10),
              const Text(
                'Danh sách món',
                style: TextStyle(
                  color: _secondaryText,
                  fontWeight: FontWeight.w500,
                ),
              ),
              const SizedBox(width: 6),
              Text(
                '(${meals.length} món)',
                style: const TextStyle(color: Colors.blueGrey, fontSize: 12),
              ),
            ],
          ),
          const SizedBox(height: 8),
          ...meals.asMap().entries.map((entry) {
            final index = entry.key;
            final meal = Map<String, dynamic>.from(entry.value as Map);

            final mealName = meal['ten_mon']?.toString() ?? 'Chưa có tên món';
            final type = meal['loai_mon']?.toString();

            return Padding(
              padding: const EdgeInsets.only(left: 29, bottom: 8),
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    '${index + 1}. ',
                    style: const TextStyle(fontWeight: FontWeight.w600),
                  ),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          mealName,
                          style: const TextStyle(fontWeight: FontWeight.w600),
                        ),
                        const SizedBox(height: 3),
                        Container(
                          padding: const EdgeInsets.symmetric(
                            horizontal: 8,
                            vertical: 3,
                          ),
                          decoration: BoxDecoration(
                            color: type == 'CHAY'
                                ? _lightGreen
                                : Colors.orange.withValues(alpha: 0.12),
                            borderRadius: BorderRadius.circular(12),
                          ),
                          child: Text(
                            _mealType(type),
                            style: TextStyle(
                              fontSize: 11,
                              color: type == 'CHAY'
                                  ? _primary
                                  : Colors.orange.shade800,
                              fontWeight: FontWeight.w600,
                            ),
                          ),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
            );
          }),
        ],
      ),
    );
  }

  Future<void> _showCreateReviewDialog(int registrationId) async {
    int selectedRating = 0;
    bool isSubmitting = false;
    final contentController = TextEditingController();
    final scaffoldMessenger = ScaffoldMessenger.of(context);

    await showDialog<void>(
      context: context,
      barrierDismissible: false,
      builder: (dialogContext) {
        return StatefulBuilder(
          builder: (context, setDialogState) {
            return AlertDialog(
              title: const Text('Đánh giá suất ăn'),
              content: SingleChildScrollView(
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    const Text(
                      'Bạn cảm thấy chất lượng suất ăn hôm nay thế nào?',
                    ),
                    const SizedBox(height: 14),
                    Row(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: List.generate(5, (index) {
                        final rating = index + 1;

                        return IconButton(
                          onPressed: isSubmitting
                              ? null
                              : () {
                                  setDialogState(() {
                                    selectedRating = rating;
                                  });
                                },
                          icon: Icon(
                            rating <= selectedRating
                                ? Icons.star
                                : Icons.star_border,
                            color: Colors.orange,
                            size: 32,
                          ),
                        );
                      }),
                    ),
                    Center(
                      child: Text(
                        selectedRating == 0
                            ? 'Chưa chọn số sao'
                            : '$selectedRating/5 sao',
                        style: const TextStyle(fontWeight: FontWeight.w600),
                      ),
                    ),
                    const SizedBox(height: 18),
                    const Text(
                      'Nhận xét (không bắt buộc)',
                      style: TextStyle(fontWeight: FontWeight.w600),
                    ),
                    const SizedBox(height: 8),
                    TextField(
                      controller: contentController,
                      maxLines: 4,
                      maxLength: 5000,
                      enabled: !isSubmitting,
                      decoration: const InputDecoration(
                        hintText: 'Nhập nhận xét của bạn về suất ăn...',
                        border: OutlineInputBorder(),
                        alignLabelWithHint: true,
                      ),
                    ),
                  ],
                ),
              ),
              actions: [
                TextButton(
                  onPressed: isSubmitting
                      ? null
                      : () => Navigator.pop(dialogContext),
                  child: const Text('Đóng'),
                ),
                ElevatedButton(
                  onPressed: selectedRating == 0 || isSubmitting
                      ? null
                      : () async {
                          setDialogState(() {
                            isSubmitting = true;
                          });

                          try {
                            final result = await _reviewService.createReview(
                              registrationId: registrationId,
                              rating: selectedRating,
                              content: contentController.text,
                            );

                            final rawReview = result['data'];

                            if (rawReview is Map) {
                              final review = Map<String, dynamic>.from(
                                rawReview,
                              );

                              if (mounted) {
                                setState(() {
                                  _reviewsByRegistrationId[registrationId] =
                                      review;
                                  _reviewLoadError = null;
                                });
                              }
                            } else {
                              // Nếu phản hồi không có dữ liệu đánh giá,
                              // tải lại danh sách để đồng bộ trạng thái.
                              final reviews = await _reviewService
                                  .getMyReviews();

                              final matchedReviews = reviews.where(
                                (review) =>
                                    int.tryParse(
                                      review['dang_ky_suat_id'].toString(),
                                    ) ==
                                    registrationId,
                              );

                              if (mounted && matchedReviews.isNotEmpty) {
                                setState(() {
                                  _reviewsByRegistrationId[registrationId] =
                                      matchedReviews.first;
                                  _reviewLoadError = null;
                                });
                              }
                            }

                            if (!mounted || !dialogContext.mounted) return;

                            Navigator.pop(dialogContext);

                            scaffoldMessenger.showSnackBar(
                              const SnackBar(
                                content: Text('Gửi đánh giá thành công!'),
                                backgroundColor: _primary,
                              ),
                            );
                          } catch (error) {
                            setDialogState(() {
                              isSubmitting = false;
                            });
                            if (!mounted) return;

                            scaffoldMessenger.showSnackBar(
                              SnackBar(
                                content: Text(
                                  error.toString().replaceFirst(
                                    'Exception: ',
                                    '',
                                  ),
                                ),
                                backgroundColor: Colors.red,
                              ),
                            );

                            // Đồng bộ lại nếu máy chủ báo phiếu đã được đánh giá.
                            try {
                              final reviews = await _reviewService
                                  .getMyReviews();

                              final matchedReviews = reviews.where(
                                (review) =>
                                    int.tryParse(
                                      review['dang_ky_suat_id'].toString(),
                                    ) ==
                                    registrationId,
                              );

                              if (mounted && matchedReviews.isNotEmpty) {
                                setState(() {
                                  _reviewsByRegistrationId[registrationId] =
                                      matchedReviews.first;
                                  _reviewLoadError = null;
                                });
                              }
                            } catch (_) {
                              // Giữ nguyên lỗi gửi đánh giá để người dùng xử lý.
                            }
                          }
                        },
                  child: isSubmitting
                      ? const SizedBox(
                          width: 18,
                          height: 18,
                          child: CircularProgressIndicator(strokeWidth: 2),
                        )
                      : const Text('Gửi đánh giá'),
                ),
              ],
            );
          },
        );
      },
    );

    contentController.dispose();
  }

  void _showReviewDetails(Map<String, dynamic> review) {
    final rating = int.tryParse(review['so_sao'].toString()) ?? 0;
    final content = review['noi_dung']?.toString().trim() ?? '';
    final createdAt = review['created_at_vn'] ?? review['created_at'];

    showDialog<void>(
      context: context,
      builder: (dialogContext) {
        return AlertDialog(
          title: const Text('Đánh giá suất ăn'),
          content: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: List.generate(5, (index) {
                  return Icon(
                    index < rating ? Icons.star : Icons.star_border,
                    color: Colors.orange,
                    size: 30,
                  );
                }),
              ),
              Center(
                child: Text(
                  '$rating/5 sao',
                  style: const TextStyle(fontWeight: FontWeight.w600),
                ),
              ),
              const SizedBox(height: 18),
              const Text(
                'Nhận xét',
                style: TextStyle(fontWeight: FontWeight.bold),
              ),
              const SizedBox(height: 6),
              Text(content.isEmpty ? 'Không có nhận xét.' : content),
              const SizedBox(height: 16),
              _buildInfoRow(
                Icons.access_time,
                'Thời gian',
                _formatDateTime(createdAt),
              ),
            ],
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(dialogContext),
              child: const Text('Đóng'),
            ),
          ],
        );
      },
    );
  }

  Widget _buildRegistrationCard(Map<String, dynamic> item) {
    final status = item['trang_thai'];
    final canCancel = status == 'DANG_KY' || status == 'DA_DANG_KY';

    return Card(
      color: Colors.white,
      surfaceTintColor: Colors.white,
      margin: const EdgeInsets.only(bottom: 14),
      elevation: 1,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(14),
        side: const BorderSide(color: _borderColor),
      ),
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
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
            _buildMeals(item),
            const Divider(height: 18),
            _buildInfoRow(
              Icons.factory,
              'Nhà máy',
              item['ten_nha_may']?.toString() ?? 'Chưa có thông tin',
            ),
            _buildInfoRow(
              Icons.confirmation_number,
              'Mã đăng ký',
              item['ma_dang_ky']?.toString() ?? item['id']?.toString() ?? '',
            ),
            _buildInfoRow(
              Icons.access_time,
              'Thời gian đăng ký',
              _formatDateTime(item['thoi_gian_dang_ky'] ?? item['created_at']),
            ),
            if (item['thoi_gian_cap_nhat_mon'] != null)
              _buildInfoRow(
                Icons.edit_calendar,
                'Cập nhật món',
                _formatDateTime(item['thoi_gian_cap_nhat_mon']),
              ),
            if (status == 'DA_HUY' && item['thoi_gian_huy'] != null)
              _buildInfoRow(
                Icons.event_busy,
                'Thời gian hủy',
                _formatDateTime(item['thoi_gian_huy']),
              ),
            if (status == 'DA_NHAN' && item['thoi_gian_nhan'] != null)
              _buildInfoRow(
                Icons.check_circle_outline,
                'Thời gian nhận',
                _formatDateTime(item['thoi_gian_nhan']),
              ),
            const SizedBox(height: 12),
            SizedBox(
              width: double.infinity,
              child: OutlinedButton.icon(
                onPressed: () => _openRegistrationDetail(item),
                icon: const Icon(Icons.qr_code),
                label: const Text('Xem chi tiết và mã QR'),
              ),
            ),
            if (status == 'DA_NHAN') ...[
              const SizedBox(height: 8),
              Builder(
                builder: (context) {
                  final registrationId = int.tryParse(
                    item['id']?.toString() ?? '',
                  );

                  final review = registrationId == null
                      ? null
                      : _reviewsByRegistrationId[registrationId];

                  if (_isLoadingReviews) {
                    return const SizedBox(
                      width: double.infinity,
                      child: OutlinedButton(
                        onPressed: null,
                        child: Text('Đang tải đánh giá...'),
                      ),
                    );
                  }

                  if (_reviewLoadError != null) {
                    return SizedBox(
                      width: double.infinity,
                      child: OutlinedButton.icon(
                        onPressed: _loadRegistrations,
                        icon: const Icon(Icons.refresh),
                        label: const Text('Thử tải đánh giá lại'),
                      ),
                    );
                  }

                  return SizedBox(
                    width: double.infinity,
                    child: OutlinedButton.icon(
                      onPressed: registrationId == null
                          ? null
                          : () {
                              if (review != null) {
                                _showReviewDetails(review);
                              } else {
                                _showCreateReviewDialog(registrationId);
                              }
                            },
                      icon: Icon(
                        review != null ? Icons.rate_review : Icons.star_outline,
                      ),
                      label: Text(
                        review != null ? 'Xem đánh giá' : 'Đánh giá suất ăn',
                      ),
                      style: OutlinedButton.styleFrom(
                        foregroundColor: Colors.orange.shade800,
                      ),
                    ),
                  );
                },
              ),
            ],
            if (canCancel) ...[
              const SizedBox(height: 8),
              SizedBox(
                width: double.infinity,
                child: OutlinedButton.icon(
                  onPressed: () => _confirmCancel(item),
                  icon: const Icon(Icons.cancel_outlined),
                  label: const Text('Hủy đăng ký'),
                  style: OutlinedButton.styleFrom(foregroundColor: Colors.red),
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
            child: Text(label, style: const TextStyle(color: Colors.black54)),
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

  Widget _buildStatusFilter() {
    final filters = [
      {'value': 'TAT_CA', 'label': 'Tất cả'},
      {'value': 'DANG_KY', 'label': 'Đang đăng ký'},
      {'value': 'DA_NHAN', 'label': 'Đã nhận'},
      {'value': 'DA_HUY', 'label': 'Đã hủy'},
    ];

    return SingleChildScrollView(
      scrollDirection: Axis.horizontal,
      child: Row(
        children: filters.map((filter) {
          final value = filter['value']!;
          final selected = _selectedStatus == value;

          return Padding(
            padding: const EdgeInsets.only(right: 8),
            child: ChoiceChip(
              label: Text(filter['label']!),
              selected: selected,
              onSelected: (_) {
                setState(() {
                  _selectedStatus = value;
                });
                _scrollToTop();
              },
              selectedColor: _lightGreen,
              labelStyle: TextStyle(
                color: selected ? _darkGreen : _textColor,
                fontWeight: selected ? FontWeight.bold : FontWeight.normal,
              ),
              side: BorderSide(color: selected ? _primary : _borderColor),
            ),
          );
        }).toList(),
      ),
    );
  }

  Future<void> _openRegistrationDetail(Map<String, dynamic> item) async {
    final id = int.tryParse((item['id'] ?? item['ma_dang_ky']).toString());

    if (id == null) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Không xác định được mã phiếu đăng ký.'),
          backgroundColor: Colors.red,
        ),
      );
      return;
    }

    await Navigator.push(
      context,
      MaterialPageRoute(
        builder: (context) => RegistrationDetailScreen(registrationId: id),
      ),
    );

    if (!mounted) return;
    await _loadRegistrations();
  }

  Future<void> _confirmCancel(Map<String, dynamic> item) async {
    final id = int.tryParse((item['id'] ?? item['ma_dang_ky']).toString());

    if (id == null) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Không xác định được mã phiếu đăng ký.'),
          backgroundColor: Colors.red,
        ),
      );
      return;
    }

    final confirmed = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Xác nhận hủy'),
        content: const Text(
          'Bạn có chắc chắn muốn hủy đăng ký suất ăn này không?',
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
          backgroundColor: _primary,
        ),
      );

      await _loadRegistrations();
    } catch (error) {
      if (!mounted) return;

      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(error.toString().replaceFirst('Exception: ', '')),
          backgroundColor: Colors.red,
        ),
      );
    }
  }

  Widget _buildEmptyMessage(String message) {
    return ListView(
      physics: const AlwaysScrollableScrollPhysics(),
      children: [
        const SizedBox(height: 90),
        const Icon(Icons.receipt_long_outlined, size: 64, color: Colors.grey),
        const SizedBox(height: 12),
        Center(
          child: Text(
            message,
            textAlign: TextAlign.center,
            style: const TextStyle(fontSize: 15, color: Colors.grey),
          ),
        ),
      ],
    );
  }

  @override
  Widget build(BuildContext context) {
    final filteredRegistrations = _filteredRegistrations;

    return Scaffold(
      backgroundColor: _background,
      appBar: AppBar(
        title: const Text('Đăng ký của tôi'),
        backgroundColor: _primary,
        foregroundColor: Colors.white,
        elevation: 0,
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
                    Text(_errorMessage!, textAlign: TextAlign.center),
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
          ? _buildEmptyMessage('Bạn chưa có đăng ký suất ăn nào')
          : Column(
              children: [
                Padding(
                  padding: const EdgeInsets.fromLTRB(16, 12, 16, 4),
                  child: _buildStatusFilter(),
                ),
                Padding(
                  padding: const EdgeInsets.fromLTRB(16, 4, 16, 8),
                  child: Row(
                    children: [
                      Expanded(
                        child: Text(
                          'Tổng số: ${filteredRegistrations.length} '
                          'đăng ký',
                          style: const TextStyle(
                            fontSize: 15,
                            fontWeight: FontWeight.bold,
                          ),
                        ),
                      ),
                      TextButton.icon(
                        onPressed: _scrollToTop,
                        icon: const Icon(Icons.vertical_align_top),
                        label: const Text('Về đầu danh sách'),
                      ),
                    ],
                  ),
                ),
                Expanded(
                  child: RefreshIndicator(
                    onRefresh: _loadRegistrations,
                    child: filteredRegistrations.isEmpty
                        ? _buildEmptyMessage(
                            'Không có phiếu đăng ký thuộc trạng thái này',
                          )
                        : ListView.builder(
                            controller: _scrollController,
                            physics: const AlwaysScrollableScrollPhysics(),
                            padding: const EdgeInsets.fromLTRB(16, 4, 16, 16),
                            itemCount: filteredRegistrations.length,
                            itemBuilder: (context, index) {
                              return _buildRegistrationCard(
                                filteredRegistrations[index],
                              );
                            },
                          ),
                  ),
                ),
              ],
            ),
    );
  }
}

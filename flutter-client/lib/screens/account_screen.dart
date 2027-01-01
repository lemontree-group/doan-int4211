import 'package:flutter/material.dart';

import '../services/auth_service.dart';
import 'feedback_screen.dart';
import 'login_screen.dart';

class AccountScreen extends StatelessWidget {
  final Map<String, dynamic> user;

  const AccountScreen({super.key, required this.user});

  static const Color _primary = Color(0xFF16845B);
  static const Color _darkGreen = Color(0xFF105C40);
  static const Color _background = Color(0xFFF5FAF7);

  String get _factoryCode => user['ma_nha_may']?.toString() ?? '';

  String get _workerCode {
    final fullCode = user['ma_cong_nhan']?.toString() ?? '';

    if (_factoryCode.isNotEmpty && fullCode.startsWith('$_factoryCode-')) {
      return fullCode.substring(_factoryCode.length + 1);
    }

    return fullCode.isNotEmpty ? fullCode : 'Chưa có thông tin';
  }

  String get _shiftLabel {
    final shift = user['ca_lam']?.toString();

    if (shift == null || shift.isEmpty) {
      return 'Chưa có thông tin';
    }

    return 'Ca $shift';
  }

  String get _roleLabel {
    switch (user['vai_tro']?.toString()) {
      case 'CONG_NHAN':
        return 'Công nhân';
      default:
        return user['vai_tro']?.toString() ?? 'Chưa có thông tin';
    }
  }

  Future<void> _handleLogout(BuildContext context) async {
    final shouldLogout = await showDialog<bool>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        title: const Text('Xác nhận đăng xuất'),
        content: const Text(
          'Bạn có chắc chắn muốn đăng xuất khỏi tài khoản này không?',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(dialogContext, false),
            child: const Text('Hủy'),
          ),
          ElevatedButton(
            onPressed: () => Navigator.pop(dialogContext, true),
            style: ElevatedButton.styleFrom(
              backgroundColor: _primary,
              foregroundColor: Colors.white,
            ),
            child: const Text('Đăng xuất'),
          ),
        ],
      ),
    );

    if (shouldLogout != true || !context.mounted) return;

    try {
      await AuthService().logout();

      if (!context.mounted) return;

      Navigator.pushAndRemoveUntil(
        context,
        MaterialPageRoute(builder: (_) => const LoginScreen()),
        (route) => false,
      );
    } catch (e) {
      if (!context.mounted) return;

      ScaffoldMessenger.of(context)
          .showSnackBar(SnackBar(content: Text('Đăng xuất thất bại: $e')));
    }
  }

  void _openFeedback(BuildContext context) {
    Navigator.push(
      context,
      MaterialPageRoute(builder: (_) => const FeedbackScreen()),
    );
  }

  void _showGuide(BuildContext context) {
    showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.white,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(24)),
      ),
      builder: (context) => SafeArea(
        child: Column(
          children: [
            // PHẦN ĐẦU CỐ ĐỊNH
            Padding(
              padding: const EdgeInsets.fromLTRB(22, 12, 12, 12),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Center(
                    child: Container(
                      width: 42,
                      height: 5,
                      decoration: BoxDecoration(
                        color: Colors.grey.shade300,
                        borderRadius: BorderRadius.circular(10),
                      ),
                    ),
                  ),
                  const SizedBox(height: 14),
                  Row(
                    children: [
                      const Expanded(
                        child: Text(
                          'Hướng dẫn sử dụng',
                          style: TextStyle(
                            fontSize: 21,
                            fontWeight: FontWeight.w800,
                            color: _darkGreen,
                          ),
                        ),
                      ),
                      IconButton(
                        tooltip: 'Quay lại Tài khoản',
                        onPressed: () => Navigator.pop(context),
                        icon: const Icon(Icons.close, color: _darkGreen),
                      ),
                    ],
                  ),
                  const Text(
                    'Hướng dẫn các chức năng dành cho công nhân '
                    'khi sử dụng ứng dụng đặt suất ăn.',
                    style: TextStyle(color: Colors.grey, height: 1.4),
                  ),
                ],
              ),
            ),

            // PHẦN NỘI DUNG CÓ THỂ CUỘN
            Expanded(
              child: SingleChildScrollView(
                padding: const EdgeInsets.fromLTRB(22, 8, 22, 28),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    _buildGuideItem(
                      Icons.login,
                      '1. Đăng nhập',
                      'Nhập mã công nhân, mã nhà máy và mật khẩu '
                          'để đăng nhập. Ứng dụng sẽ lưu phiên đăng nhập '
                          'để Bạn không phải đăng nhập lại mỗi lần mở ứng dụng.',
                    ),

                    _buildGuideItem(
                      Icons.restaurant_menu,
                      '2. Xem thực đơn',
                      'Mở mục Thực đơn để xem các món ăn theo ngày. '
                          'Bạn có thể chuyển ngày, xem hình ảnh món ăn, '
                          'phân biệt suất thường và suất chay, đồng thời '
                          'chú ý các thông tin cảnh báo dị ứng nếu có.',
                    ),

                    _buildGuideItem(
                      Icons.check_circle_outline,
                      '3. Đăng ký suất ăn',
                      'Chọn ngày ăn và lựa chọn một hoặc nhiều món '
                          'trong thực đơn. Kiểm tra lại danh sách món đã chọn '
                          'trước khi xác nhận đăng ký. Mỗi ngày ăn có một phiếu đăng ký.',
                    ),

                    _buildGuideItem(
                      Icons.edit_note,
                      '4. Cập nhật món ăn',
                      'Trong mục Đăng ký, chọn phiếu cần cập nhật '
                          'để thay đổi danh sách món ăn khi còn thời hạn '
                          'và đáp ứng điều kiện nghiệp vụ. '
                          'Thời điểm cập nhật món gần nhất sẽ được ghi nhận '
                          'riêng, không làm thay đổi thời điểm đăng ký ban đầu.',
                    ),

                    _buildGuideItem(
                      Icons.cancel_outlined,
                      '5. Hủy và hoàn tác đăng ký',
                      'Bạn có thể hủy phiếu khi hệ thống còn cho phép. '
                          'Nếu thao tác hủy vẫn còn thời gian hoàn tác, '
                          'chọn Hoàn tác để khôi phục chính phiếu vừa hủy. '
                          'Phiếu được khôi phục giữ nguyên mã phiếu và lịch sử đăng ký.',
                    ),

                    _buildGuideItem(
                      Icons.receipt_long_outlined,
                      '6. Theo dõi phiếu đăng ký',
                      'Mở mục Đăng ký để xem danh sách phiếu và lọc theo trạng thái. '
                          'Chọn một phiếu để xem mã đăng ký, ngày ăn, nhà máy, '
                          'danh sách món, trạng thái, thời gian đăng ký, '
                          'thời gian cập nhật, thời gian hủy hoặc nhận suất ăn '
                          'và lịch sử thay đổi.',
                    ),

                    _buildGuideItem(
                      Icons.qr_code_2,
                      '7. Nhận suất ăn bằng mã QR',
                      'Mở chi tiết phiếu đăng ký để hiển thị mã QR. '
                          'Đưa mã QR cho nhân viên căn tin khi nhận suất ăn '
                          'để nhân viên xác nhận. Bạn nên kiểm tra trạng thái '
                          'phiếu trước khi đến nhận suất ăn.',
                    ),

                    _buildGuideItem(
                      Icons.star_outline,
                      '8. Đánh giá suất ăn',
                      'Sau khi phiếu được xác nhận đã nhận suất ăn, '
                          'Bạn có thể gửi đánh giá từ 1 đến 5 sao '
                          'và nhập nhận xét về chất lượng bữa ăn.',
                    ),

                    _buildGuideItem(
                      Icons.feedback_outlined,
                      '9. Gửi phản ánh',
                      'Chọn Gửi phản ánh trong mục Tài khoản để '
                          'gửi ý kiến hoặc báo cáo vấn đề liên quan đến suất ăn. '
                          'Bạn cần nhập nội dung và chọn mức độ phản ánh '
                          'phù hợp trước khi gửi.',
                    ),

                    _buildGuideItem(
                      Icons.person_outline,
                      '10. Quản lý tài khoản',
                      'Trong mục Tài khoản, Bạn có thể xem thông tin '
                          'công nhân, nhà máy, mã nhà máy, ca làm việc, '
                          'xem hướng dẫn sử dụng, thông tin ứng dụng '
                          'và đăng xuất khi không còn sử dụng.',
                    ),

                    const SizedBox(height: 8),

                    // LƯU Ý VỀ THỜI HẠN ĐĂNG KÝ
                    Container(
                      padding: const EdgeInsets.all(14),
                      decoration: BoxDecoration(
                        color: const Color(0xFFEAF7F0),
                        borderRadius: BorderRadius.circular(12),
                      ),
                      child: const Row(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Icon(Icons.info_outline, color: _primary, size: 20),
                          SizedBox(width: 10),
                          Expanded(
                            child: Text(
                              'Lưu ý: Thời hạn đăng ký được khóa lúc 16:00 '
                              'theo giờ Việt Nam, trước ngày ăn 2 ngày. '
                              'Bạn nên hoàn tất đăng ký hoặc cập nhật món '
                              'trước thời hạn này. Các thao tác còn phụ thuộc '
                              'vào trạng thái phiếu và điều kiện của hệ thống.',
                              style: TextStyle(
                                color: _darkGreen,
                                fontSize: 13,
                                height: 1.5,
                                fontWeight: FontWeight.w500,
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildGuideItem(IconData icon, String title, String description) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 20),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Container(
            width: 42,
            height: 42,
            decoration: BoxDecoration(
              color: const Color(0xFFEAF7F0),
              borderRadius: BorderRadius.circular(12),
            ),
            child: Icon(icon, color: _primary),
          ),
          const SizedBox(width: 13),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  title,
                  style: const TextStyle(
                    fontWeight: FontWeight.w700,
                    color: _darkGreen,
                    fontSize: 15,
                  ),
                ),
                const SizedBox(height: 5),
                Text(
                  description,
                  style: const TextStyle(
                    color: Colors.black87,
                    height: 1.45,
                    fontSize: 13,
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  void _showAppInfo(BuildContext context) {
    showDialog<void>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
        content: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            const CircleAvatar(
              radius: 34,
              backgroundColor: Color(0xFFEAF7F0),
              child: Icon(Icons.restaurant, size: 36, color: _primary),
            ),
            const SizedBox(height: 16),
            const Text(
              'Hệ thống đặt suất ăn công nghiệp',
              textAlign: TextAlign.center,
              style: TextStyle(
                color: _darkGreen,
                fontSize: 18,
                fontWeight: FontWeight.w800,
              ),
            ),
            const SizedBox(height: 8),
            const Text(
              'Ứng dụng hỗ trợ công nhân xem thực đơn, '
              'đăng ký và quản lý suất ăn hằng ngày.',
              textAlign: TextAlign.center,
              style: TextStyle(height: 1.45),
            ),
            const Divider(height: 28),
            _buildAppInfoRow('Dự án', 'INT4211'),
            _buildAppInfoRow('Nhóm thực hiện', 'Lemon Tree'),
            _buildAppInfoRow('Nền tảng', 'Flutter / Android'),
          ],
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(dialogContext),
            child: const Text('Đóng', style: TextStyle(color: _primary)),
          ),
        ],
      ),
    );
  }

  Widget _buildAppInfoRow(String label, String value) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 6),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Text(label, style: const TextStyle(color: Colors.grey, fontSize: 13)),
          const SizedBox(width: 12),
          Flexible(
            child: Text(
              value,
              textAlign: TextAlign.end,
              style: const TextStyle(
                color: _darkGreen,
                fontWeight: FontWeight.w600,
                fontSize: 13,
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildInfo(String label, String value, IconData icon) {
    return ListTile(
      leading: Icon(icon, color: _primary),
      title: Text(
        label,
        style: const TextStyle(color: Colors.grey, fontSize: 13),
      ),
      subtitle: Text(
        value,
        style: const TextStyle(
          color: _darkGreen,
          fontWeight: FontWeight.w700,
          fontSize: 15,
        ),
      ),
    );
  }

  Widget _buildActionTile({
    required IconData icon,
    required String title,
    required VoidCallback onTap,
  }) {
    return ListTile(
      contentPadding: const EdgeInsets.symmetric(horizontal: 16),
      leading: Icon(icon, color: _primary),
      title: Text(
        title,
        style: const TextStyle(
          color: _darkGreen,
          fontWeight: FontWeight.w600,
          fontSize: 14,
        ),
      ),
      trailing: const Icon(Icons.chevron_right, color: Colors.grey),
      onTap: onTap,
    );
  }

  @override
  Widget build(BuildContext context) {
    final name = user['ho_ten']?.toString() ?? 'Công nhân';

    return Scaffold(
      backgroundColor: _background,
      appBar: AppBar(
        backgroundColor: _primary,
        foregroundColor: Colors.white,
        title: const Text(
          'Tài khoản',
          style: TextStyle(fontWeight: FontWeight.w800),
        ),
      ),
      body: SafeArea(
        child: ListView(
          padding: const EdgeInsets.all(20),
          children: [
            Card(
              color: Colors.white,
              elevation: 0,
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(20),
                side: const BorderSide(color: Color(0xFFE5EFE8)),
              ),
              child: Padding(
                padding: const EdgeInsets.all(20),
                child: Column(
                  children: [
                    const CircleAvatar(
                      radius: 38,
                      backgroundColor: Color(0xFFEAF7F0),
                      child: Icon(
                        Icons.person_rounded,
                        size: 42,
                        color: _primary,
                      ),
                    ),
                    const SizedBox(height: 14),
                    Text(
                      name,
                      textAlign: TextAlign.center,
                      style: const TextStyle(
                        fontSize: 20,
                        fontWeight: FontWeight.w800,
                        color: _darkGreen,
                      ),
                    ),
                    const SizedBox(height: 5),
                    const Text(
                      'Thông tin tài khoản công nhân',
                      style: TextStyle(color: Colors.grey),
                    ),
                    const Divider(height: 30),
                    _buildInfo(
                      'Mã công nhân',
                      _workerCode,
                      Icons.badge_outlined,
                    ),
                    _buildInfo(
                      'Nhà máy',
                      user['ten_nha_may']?.toString() ?? 'Chưa có thông tin',
                      Icons.factory_outlined,
                    ),
                    _buildInfo(
                      'Ca làm việc',
                      _shiftLabel,
                      Icons.schedule_outlined,
                    ),
                    _buildInfo('Vai trò', _roleLabel, Icons.work_outline),
                    _buildInfo(
                      'Mã nhà máy',
                      _factoryCode.isNotEmpty
                          ? _factoryCode
                          : 'Chưa có thông tin',
                      Icons.business_outlined,
                    ),
                  ],
                ),
              ),
            ),
            const SizedBox(height: 20),
            Card(
              color: Colors.white,
              elevation: 0,
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(18),
                side: const BorderSide(color: Color(0xFFE5EFE8)),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Padding(
                    padding: EdgeInsets.fromLTRB(16, 16, 16, 4),
                    child: Text(
                      'Cài đặt và hỗ trợ',
                      style: TextStyle(
                        color: _darkGreen,
                        fontSize: 15,
                        fontWeight: FontWeight.w800,
                      ),
                    ),
                  ),
                  _buildActionTile(
                    icon: Icons.menu_book_outlined,
                    title: 'Hướng dẫn sử dụng',
                    onTap: () => _showGuide(context),
                  ),
                  const Divider(height: 1, indent: 16, endIndent: 16),
                  _buildActionTile(
                    icon: Icons.feedback_outlined,
                    title: 'Gửi phản ánh',
                    onTap: () => _openFeedback(context),
                  ),
                  const Divider(height: 1, indent: 16, endIndent: 16),
                  _buildActionTile(
                    icon: Icons.info_outline,
                    title: 'Thông tin ứng dụng',
                    onTap: () => _showAppInfo(context),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 25),
            ElevatedButton.icon(
              onPressed: () => _handleLogout(context),
              icon: const Icon(Icons.logout_rounded),
              label: const Text('Đăng xuất'),
              style: ElevatedButton.styleFrom(
                backgroundColor: Colors.white,
                foregroundColor: Colors.red,
                elevation: 0,
                minimumSize: const Size.fromHeight(52),
                side: BorderSide(color: Colors.red.shade100),
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(14),
                ),
              ),
            ),
            const SizedBox(height: 12),
          ],
        ),
      ),
    );
  }
}

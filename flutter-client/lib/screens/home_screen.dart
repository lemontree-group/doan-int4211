import 'package:flutter/material.dart';

import '../services/menu_service.dart';

class HomeScreen extends StatelessWidget {
  final Map<String, dynamic> user;
  final VoidCallback onOpenMenu;
  final VoidCallback onOpenRegistrations;

  const HomeScreen({
    super.key,
    required this.user,
    required this.onOpenMenu,
    required this.onOpenRegistrations,
  });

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

  @override
  Widget build(BuildContext context) {
    final name = user['ho_ten']?.toString() ?? 'Công nhân';

    return Scaffold(
      backgroundColor: _background,
      appBar: AppBar(
        elevation: 0,
        backgroundColor: _primary,
        foregroundColor: Colors.white,
        title: const Text(
          'LEMON TREE',
          style: TextStyle(
            fontSize: 18,
            fontWeight: FontWeight.w800,
            letterSpacing: 1.5,
          ),
        ),
      ),
      body: SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.fromLTRB(22, 25, 22, 28),
          child: Center(
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 500),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  const Text(
                    'Xin chào,',
                    style: TextStyle(fontSize: 16, color: Color(0xFF829188)),
                  ),
                  const SizedBox(height: 5),
                  Text(
                    name,
                    style: const TextStyle(
                      fontSize: 25,
                      fontWeight: FontWeight.w800,
                      color: Color(0xFF203D30),
                    ),
                  ),
                  const SizedBox(height: 7),
                  const Text(
                    'Chúc bạn một ngày làm việc tràn đầy năng lượng!',
                    style: TextStyle(
                      fontSize: 13,
                      color: Color(0xFF829188),
                      height: 1.5,
                    ),
                  ),
                  const SizedBox(height: 25),

                  _buildProfileCard(),

                  const SizedBox(height: 25),

                  _TodayMenuCard(onOpenMenu: onOpenMenu),

                  const SizedBox(height: 30),

                  const Text(
                    'DỊCH VỤ CỦA BẠN',
                    style: TextStyle(
                      fontSize: 13,
                      fontWeight: FontWeight.w800,
                      color: Color(0xFF65776D),
                      letterSpacing: 1.2,
                    ),
                  ),
                  const SizedBox(height: 15),

                  _buildMenuButton(
                    icon: Icons.restaurant_menu_rounded,
                    title: 'Xem thực đơn',
                    subtitle: 'Khám phá các món ăn trong tuần',
                    onPressed: onOpenMenu,
                  ),
                  const SizedBox(height: 14),
                  _buildMenuButton(
                    icon: Icons.receipt_long_rounded,
                    title: 'Đăng ký của tôi',
                    subtitle: 'Theo dõi và quản lý suất ăn đã đăng ký',
                    onPressed: onOpenRegistrations,
                  ),

                  const SizedBox(height: 35),
                  Center(
                    child: Text(
                      'LEMON TREE • MEAL MANAGEMENT SYSTEM',
                      textAlign: TextAlign.center,
                      style: TextStyle(
                        fontSize: 9,
                        fontWeight: FontWeight.w600,
                        letterSpacing: 1,
                        color: Colors.grey.shade500,
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }

  Widget _buildProfileCard() {
    return Container(
      padding: const EdgeInsets.all(21),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(23),
        border: Border.all(color: const Color(0xFFE5EFE8)),
        boxShadow: [
          BoxShadow(
            color: _darkGreen.withValues(alpha: 0.06),
            blurRadius: 20,
            offset: const Offset(0, 7),
          ),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(
                width: 58,
                height: 58,
                decoration: BoxDecoration(
                  color: const Color(0xFFEAF7F0),
                  borderRadius: BorderRadius.circular(19),
                ),
                child: const Icon(
                  Icons.person_rounded,
                  color: _primary,
                  size: 34,
                ),
              ),
              const SizedBox(width: 14),
              const Expanded(
                child: Text(
                  'THÔNG TIN CÁ NHÂN',
                  style: TextStyle(
                    fontSize: 12,
                    color: Color(0xFF65776D),
                    fontWeight: FontWeight.w800,
                    letterSpacing: 0.8,
                  ),
                ),
              ),
              const Icon(
                Icons.verified_user_rounded,
                color: _primary,
                size: 23,
              ),
            ],
          ),
          const SizedBox(height: 22),
          const Divider(color: Color(0xFFEDF2EE)),
          const SizedBox(height: 15),

          _buildInfoItem(
            icon: Icons.badge_outlined,
            label: 'Mã công nhân',
            value: _workerCode,
          ),
          const SizedBox(height: 19),
          _buildInfoItem(
            icon: Icons.factory_outlined,
            label: 'Nhà máy',
            value: user['ten_nha_may']?.toString() ?? 'Chưa có thông tin',
          ),
          const SizedBox(height: 15),
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 9),
            decoration: BoxDecoration(
              color: const Color(0xFFEAF7F0),
              borderRadius: BorderRadius.circular(11),
            ),
            child: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                const Icon(Icons.business_rounded, size: 16, color: _primary),
                const SizedBox(width: 7),
                Text(
                  'Mã nhà máy: ${_factoryCode.isNotEmpty ? _factoryCode : 'Chưa có'}',
                  style: const TextStyle(
                    fontSize: 12,
                    color: _darkGreen,
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildInfoItem({
    required IconData icon,
    required String label,
    required String value,
  }) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Row(
          children: [
            Icon(icon, size: 17, color: _primary),
            const SizedBox(width: 8),
            Text(
              label,
              style: const TextStyle(
                fontSize: 12,
                color: Color(0xFF829188),
                fontWeight: FontWeight.w600,
              ),
            ),
          ],
        ),
        const SizedBox(height: 7),
        Padding(
          padding: const EdgeInsets.only(left: 25),
          child: Text(
            value,
            style: const TextStyle(
              fontSize: 15,
              color: Color(0xFF203D30),
              fontWeight: FontWeight.w700,
              height: 1.5,
            ),
          ),
        ),
      ],
    );
  }

  Widget _buildMenuButton({
    required IconData icon,
    required String title,
    required String subtitle,
    required VoidCallback onPressed,
  }) {
    return SizedBox(
      height: 88,
      child: ElevatedButton(
        onPressed: onPressed,
        style: ElevatedButton.styleFrom(
          backgroundColor: Colors.white,
          foregroundColor: _darkGreen,
          elevation: 0,
          padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 13),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(19),
            side: const BorderSide(color: Color(0xFFE1EBE5)),
          ),
        ),
        child: Row(
          children: [
            Container(
              width: 49,
              height: 49,
              decoration: BoxDecoration(
                color: const Color(0xFFEAF7F0),
                borderRadius: BorderRadius.circular(15),
              ),
              child: Icon(icon, size: 25, color: _primary),
            ),
            const SizedBox(width: 14),
            Expanded(
              child: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    title,
                    style: const TextStyle(
                      fontSize: 15,
                      fontWeight: FontWeight.w800,
                    ),
                  ),
                  const SizedBox(height: 4),
                  Text(
                    subtitle,
                    maxLines: 2,
                    overflow: TextOverflow.ellipsis,
                    style: const TextStyle(
                      fontSize: 11,
                      color: Color(0xFF829188),
                      fontWeight: FontWeight.normal,
                    ),
                  ),
                ],
              ),
            ),
            const Icon(
              Icons.arrow_forward_ios_rounded,
              size: 16,
              color: _primary,
            ),
          ],
        ),
      ),
    );
  }
}

class _TodayMenuCard extends StatefulWidget {
  final VoidCallback onOpenMenu;

  const _TodayMenuCard({required this.onOpenMenu});

  @override
  State<_TodayMenuCard> createState() => _TodayMenuCardState();
}

class _TodayMenuCardState extends State<_TodayMenuCard> {
  static const Color _primary = Color(0xFF16845B);
  static const Color _darkGreen = Color(0xFF105C40);

  late Future<Map<String, dynamic>?> _menuFuture;

  @override
  void initState() {
    super.initState();
    _menuFuture = _loadTodayMenu();
  }

  String get _todayKey {
    final now = DateTime.now();
    final year = now.year.toString().padLeft(4, '0');
    final month = now.month.toString().padLeft(2, '0');
    final day = now.day.toString().padLeft(2, '0');

    return '$year-$month-$day';
  }

  String get _todayDisplay {
    final now = DateTime.now();
    final day = now.day.toString().padLeft(2, '0');
    final month = now.month.toString().padLeft(2, '0');

    return '$day/$month/${now.year}';
  }

  Future<Map<String, dynamic>?> _loadTodayMenu() async {
    final menus = await MenuService().getMenus(
      tuNgay: _todayKey,
      denNgay: _todayKey,
    );

    for (final menu in menus) {
      final menuDate = menu['ngay_ap_dung']?.toString();

      if (menuDate != null && menuDate.startsWith(_todayKey)) {
        return menu;
      }
    }

    return null;
  }

  void _retryLoad() {
    setState(() {
      _menuFuture = _loadTodayMenu();
    });
  }

  List<String> _getMealNames(dynamic rawMeals) {
    if (rawMeals is! List) {
      return [];
    }

    return rawMeals
        .whereType<Map>()
        .map((meal) => meal['ten_mon']?.toString().trim() ?? '')
        .where((name) => name.isNotEmpty)
        .toList();
  }

  String _formatCutoffTime(dynamic value) {
    if (value == null || value.toString().trim().isEmpty) {
      return 'Chưa cập nhật';
    }

    final time = value.toString().trim();

    // API trả về HH:mm:ss, giao diện chỉ cần HH:mm.
    if (RegExp(r'^\d{2}:\d{2}:\d{2}$').hasMatch(time)) {
      return time.substring(0, 5);
    }

    return time;
  }

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(19),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(23),
        border: Border.all(color: const Color(0xFFE1EBE5)),
        boxShadow: [
          BoxShadow(
            color: _darkGreen.withValues(alpha: 0.05),
            blurRadius: 18,
            offset: const Offset(0, 6),
          ),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(
                width: 43,
                height: 43,
                decoration: BoxDecoration(
                  color: const Color(0xFFEAF7F0),
                  borderRadius: BorderRadius.circular(14),
                ),
                child: const Icon(
                  Icons.restaurant_rounded,
                  color: _primary,
                  size: 24,
                ),
              ),
              const SizedBox(width: 12),
              const Expanded(
                child: Text(
                  'THỰC ĐƠN HÔM NAY',
                  style: TextStyle(
                    fontSize: 13,
                    fontWeight: FontWeight.w800,
                    color: Color(0xFF203D30),
                    letterSpacing: 0.5,
                  ),
                ),
              ),
              IconButton(
                onPressed: _retryLoad,
                tooltip: 'Tải lại thực đơn',
                icon: const Icon(Icons.refresh_rounded, color: _primary),
              ),
            ],
          ),
          const SizedBox(height: 12),
          Row(
            children: [
              const Icon(
                Icons.calendar_today_outlined,
                size: 15,
                color: Color(0xFF829188),
              ),
              const SizedBox(width: 7),
              Text(
                _todayDisplay,
                style: const TextStyle(
                  fontSize: 12,
                  color: Color(0xFF65776D),
                  fontWeight: FontWeight.w600,
                ),
              ),
            ],
          ),
          const SizedBox(height: 14),
          const Divider(color: Color(0xFFEDF2EE)),
          const SizedBox(height: 10),
          FutureBuilder<Map<String, dynamic>?>(
            future: _menuFuture,
            builder: (context, snapshot) {
              if (snapshot.connectionState == ConnectionState.waiting) {
                return const Padding(
                  padding: EdgeInsets.symmetric(vertical: 25),
                  child: Center(
                    child: Column(
                      children: [
                        SizedBox(
                          width: 25,
                          height: 25,
                          child: CircularProgressIndicator(
                            strokeWidth: 2.5,
                            color: _primary,
                          ),
                        ),
                        SizedBox(height: 12),
                        Text(
                          'Đang tải thực đơn hôm nay...',
                          style: TextStyle(
                            fontSize: 12,
                            color: Color(0xFF829188),
                          ),
                        ),
                      ],
                    ),
                  ),
                );
              }

              if (snapshot.hasError) {
                return _buildMessage(
                  icon: Icons.cloud_off_outlined,
                  message: 'Không thể tải thực đơn lúc này.',
                  detail: 'Bạn hãy kiểm tra kết nối và thử lại.',
                  showRetry: true,
                );
              }

              final menu = snapshot.data;

              if (menu == null) {
                return _buildMessage(
                  icon: Icons.event_busy_outlined,
                  message: 'Hôm nay chưa có thực đơn.',
                  detail: 'Bạn có thể xem các ngày khác trong tuần.',
                );
              }

              final rawTypes = menu['cac_loai_suat'];
              final mealTypes = rawTypes is Map ? rawTypes : {};

              final normalMeals = _getMealNames(mealTypes['THUONG']);
              final vegetarianMeals = _getMealNames(mealTypes['CHAY']);

              return Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _buildMealGroup(
                    title: 'SUẤT ĂN THƯỜNG',
                    meals: normalMeals,
                    icon: Icons.restaurant_menu_rounded,
                    iconColor: _primary,
                  ),
                  const SizedBox(height: 15),
                  _buildMealGroup(
                    title: 'SUẤT ĂN CHAY',
                    meals: vegetarianMeals,
                    icon: Icons.eco_outlined,
                    iconColor: const Color(0xFF6C9B54),
                  ),
                  const SizedBox(height: 16),
                  Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 12,
                      vertical: 10,
                    ),
                    decoration: BoxDecoration(
                      color: const Color(0xFFF2F8F4),
                      borderRadius: BorderRadius.circular(12),
                    ),
                    child: Row(
                      children: [
                        const Icon(
                          Icons.schedule_rounded,
                          size: 17,
                          color: _primary,
                        ),
                        const SizedBox(width: 8),
                        const Expanded(
                          child: Text(
                            'Giờ chốt đăng ký',
                            style: TextStyle(
                              fontSize: 12,
                              color: Color(0xFF65776D),
                              fontWeight: FontWeight.w600,
                            ),
                          ),
                        ),
                        Text(
                          _formatCutoffTime(menu['thoi_diem_chot']),
                          style: const TextStyle(
                            fontSize: 13,
                            color: _darkGreen,
                            fontWeight: FontWeight.w800,
                          ),
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(height: 15),
                  SizedBox(
                    width: double.infinity,
                    child: OutlinedButton(
                      onPressed: widget.onOpenMenu,
                      style: OutlinedButton.styleFrom(
                        foregroundColor: _primary,
                        side: const BorderSide(color: _primary),
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(12),
                        ),
                        padding: const EdgeInsets.symmetric(vertical: 12),
                      ),
                      child: const Row(
                        mainAxisAlignment: MainAxisAlignment.center,
                        children: [
                          Text(
                            'Xem toàn bộ thực đơn',
                            style: TextStyle(
                              fontSize: 13,
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                          SizedBox(width: 8),
                          Icon(Icons.arrow_forward_rounded, size: 17),
                        ],
                      ),
                    ),
                  ),
                ],
              );
            },
          ),
        ],
      ),
    );
  }

  Widget _buildMealGroup({
    required String title,
    required List<String> meals,
    required IconData icon,
    required Color iconColor,
  }) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Row(
          children: [
            Icon(icon, size: 17, color: iconColor),
            const SizedBox(width: 7),
            Expanded(
              child: Text(
                title,
                style: TextStyle(
                  fontSize: 11,
                  fontWeight: FontWeight.w800,
                  color: iconColor,
                  letterSpacing: 0.4,
                ),
              ),
            ),
            Text(
              '${meals.length} món',
              style: const TextStyle(
                fontSize: 11,
                color: Color(0xFF829188),
                fontWeight: FontWeight.w600,
              ),
            ),
          ],
        ),
        const SizedBox(height: 8),
        if (meals.isEmpty)
          const Padding(
            padding: EdgeInsets.only(left: 24),
            child: Text(
              'Chưa có món ăn',
              style: TextStyle(
                fontSize: 12,
                color: Color(0xFF829188),
                fontStyle: FontStyle.italic,
              ),
            ),
          )
        else
          ...meals.map(
            (meal) => Padding(
              padding: const EdgeInsets.only(left: 24, bottom: 7),
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Padding(
                    padding: EdgeInsets.only(top: 6),
                    child: Icon(
                      Icons.circle,
                      size: 5,
                      color: Color(0xFF829188),
                    ),
                  ),
                  const SizedBox(width: 9),
                  Expanded(
                    child: Text(
                      meal,
                      style: const TextStyle(
                        fontSize: 13,
                        color: Color(0xFF203D30),
                        height: 1.4,
                        fontWeight: FontWeight.w500,
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ),
      ],
    );
  }

  Widget _buildMessage({
    required IconData icon,
    required String message,
    required String detail,
    bool showRetry = false,
  }) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 17),
      child: Column(
        children: [
          Icon(icon, size: 32, color: const Color(0xFF8BA397)),
          const SizedBox(height: 10),
          Text(
            message,
            textAlign: TextAlign.center,
            style: const TextStyle(
              fontSize: 13,
              color: Color(0xFF203D30),
              fontWeight: FontWeight.w700,
            ),
          ),
          const SizedBox(height: 5),
          Text(
            detail,
            textAlign: TextAlign.center,
            style: const TextStyle(fontSize: 11, color: Color(0xFF829188)),
          ),
          if (showRetry) ...[
            const SizedBox(height: 12),
            TextButton.icon(
              onPressed: _retryLoad,
              icon: const Icon(Icons.refresh_rounded, size: 17),
              label: const Text('Thử tải lại'),
              style: TextButton.styleFrom(foregroundColor: _primary),
            ),
          ],
        ],
      ),
    );
  }
}

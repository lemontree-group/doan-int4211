import 'package:flutter/material.dart';

import '../services/menu_service.dart';
import '../services/registration_service.dart';

class MenuScreen extends StatefulWidget {
  final DateTime? initialDate;
  final int initialDateRequestId;

  const MenuScreen({
    super.key,
    this.initialDate,
    this.initialDateRequestId = 0,
  });

  @override
  State<MenuScreen> createState() => _MenuScreenState();
}

class _MenuScreenState extends State<MenuScreen> {
  final MenuService _menuService = MenuService();
  final RegistrationService _registrationService = RegistrationService();

  // Ảnh món ăn tạm thời trong khi chờ cập nhật anh_url trên Database.
  static const String _dishImageBaseUrl =
      'https://rhebkcmkpekmphktihvr.supabase.co/storage/v1/object/public/dish-images/Untitled%20folder/';

  static const Map<String, String> _mealImageUrls = {
    'Bánh canh giò heo': '${_dishImageBaseUrl}Banh%20canh%20gio%20heo.png',
    'Bún chả chay': '${_dishImageBaseUrl}Bun%20cha%20chay.png',
    'Bún riêu cua đồng': '${_dishImageBaseUrl}Bun%20rieu%20cua%20dong.png',
    'Bún thịt nướng chả giò':
        '${_dishImageBaseUrl}Bun%20thit%20nuong%20cha%20gio.png',
    'Cháo nấm hạt sen': '${_dishImageBaseUrl}Chao%20nam%20hat%20sen.png',
    'Cơm ba rọi quay giòn bì':
        '${_dishImageBaseUrl}Com%20ba%20roi%20quay%20gion%20bi.png',
    'Cơm bì chả ram': '${_dishImageBaseUrl}Com%20bi%20cha%20ram.png',
    'Cơm bò lúc lắc': '${_dishImageBaseUrl}Com%20bo%20luc%20lac.png',
    'Cơm cá chiên giòn': '${_dishImageBaseUrl}Com%20ca%20chien%20gion.png',
    'Cơm cá thu sốt cà': '${_dishImageBaseUrl}Com%20ca%20thu%20sot%20ca.png',
    'Cơm cà tím om đậu hủ':
        '${_dishImageBaseUrl}Com%20ca%20tim%20om%20dau%20hu.png',
    'Cơm cánh gà chiên nước mắm':
        '${_dishImageBaseUrl}Com%20canh%20ga%20chien%20nuoc%20mam.png',
    'Cơm chả lụa kho nấm đông cô':
        '${_dishImageBaseUrl}Com%20cha%20lua%20kho%20nam%20dong%20co.png',
    'Cơm đậu hủ kho': '${_dishImageBaseUrl}Com%20dau%20hu%20kho.png',
    'Cơm gà xối mỡ': '${_dishImageBaseUrl}Com%20ga%20xoi%20mo.png',
    'Cơm nấm đùi gà kho tiêu':
        '${_dishImageBaseUrl}Com%20nam%20dui%20ga%20kho%20tieu.png',
    'Cơm sườn non rim mặn ngọt':
        '${_dishImageBaseUrl}Com%20suon%20non%20rim%20man%20ngot.png',
    'Cơm thịt kho trứng cút':
        '${_dishImageBaseUrl}Com%20thit%20kho%20trung%20cut.png',
    'Hủ tiếu bò kho': '${_dishImageBaseUrl}Hu%20tieu%20bo%20kho.png',
    'Hủ tiếu chay thập cẩm':
        '${_dishImageBaseUrl}Hu%20tieu%20chay%20thap%20cam.png',
    'Mì Quảng gà ta': '${_dishImageBaseUrl}Mi%20Quang%20ga%20ta.png',
    'Mì xào giòn hải sản':
        '${_dishImageBaseUrl}Mi%20xao%20gion%20hai%20san.png',
    'Miến gà xé': '${_dishImageBaseUrl}Mien%20ga%20xe.png',
    'Nui xào bò bằm': '${_dishImageBaseUrl}Nui%20xao%20bo%20bam.png',
    'Phở bò tái': '${_dishImageBaseUrl}Pho%20bo%20tai.png',
  };

  // Lưu các món được chọn riêng theo từng ngày.
  final Map<String, Set<int>> _selectedMealIdsByDate = {};

  List<Map<String, dynamic>> _menus = [];
  bool _isLoading = true;
  String? _error;
  DateTime? _selectedDate;

  @override
  void initState() {
    super.initState();
    _selectedDate = widget.initialDate ?? DateTime.now();
    _loadMenus();
  }

  @override
  void didUpdateWidget(covariant MenuScreen oldWidget) {
    super.didUpdateWidget(oldWidget);

    if (oldWidget.initialDate != widget.initialDate ||
        oldWidget.initialDateRequestId != widget.initialDateRequestId) {
      _selectedDate = widget.initialDate;
      _loadMenus();
    }
  }

  // ============================================================
  // TẢI THỰC ĐƠN
  // ============================================================

  Future<void> _loadMenus() async {
    setState(() {
      _isLoading = true;
      _error = null;
    });

    try {
      final date = _selectedDate;

      final dateString = date == null
          ? null
          : '${date.year}-'
                '${date.month.toString().padLeft(2, '0')}-'
                '${date.day.toString().padLeft(2, '0')}';

      final menus = await _menuService.getMenus(
        tuNgay: dateString,
        denNgay: dateString,
      );

      var totalMeals = 0;

      for (final menu in menus) {
        final mealTypes = menu['cac_loai_suat'] as Map<String, dynamic>? ?? {};

        for (final type in ['THUONG', 'CHAY']) {
          final meals = mealTypes[type] as List<dynamic>? ?? [];
          totalMeals += meals.length;
        }
      }

      debugPrint('[MENU UI] Tong so thuc don: ${menus.length}');
      debugPrint('[MENU UI] Tong so mon an: $totalMeals');

      if (!mounted) return;

      setState(() {
        _menus = menus;
        _isLoading = false;
      });
    } catch (e) {
      if (!mounted) return;

      setState(() {
        _error = e.toString();
        _isLoading = false;
      });
    }
  }

  // ============================================================
  // LỌC NGÀY
  // ============================================================

  Future<void> _selectDate() async {
    final pickedDate = await showDatePicker(
      context: context,
      initialDate: _selectedDate ?? DateTime.now(),
      firstDate: DateTime(2020),
      lastDate: DateTime(2100),
      helpText: 'Chọn ngày xem thực đơn',
    );

    if (pickedDate == null || !mounted) return;

    setState(() {
      _selectedDate = pickedDate;
    });

    await _loadMenus();
  }

  Future<void> _clearDate() async {
    setState(() {
      _selectedDate = null;
    });

    await _loadMenus();
  }

  // ============================================================
  // XỬ LÝ NGÀY VÀ GIÁ
  // ============================================================

  String _getMenuDateKey(Map<String, dynamic> menu) {
    final value = menu['ngay_ap_dung'] ?? menu['ngay'];

    if (value == null) return 'unknown';

    final date = DateTime.tryParse(value.toString());

    if (date == null) return value.toString();

    return '${date.year}-'
        '${date.month.toString().padLeft(2, '0')}-'
        '${date.day.toString().padLeft(2, '0')}';
  }

  String _formatDate(dynamic value) {
    if (value == null) return 'Chưa cập nhật';

    final date = DateTime.tryParse(value.toString());

    if (date == null) return value.toString();

    return '${date.day.toString().padLeft(2, '0')}/'
        '${date.month.toString().padLeft(2, '0')}/'
        '${date.year}';
  }

  // ============================================================
  // ĐĂNG KÝ NHIỀU MÓN
  // ============================================================

  Future<void> _registerMeals(String dayKey, List<int> mealIds) async {
    if (mealIds.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Vui lòng chọn ít nhất một món ăn.')),
      );
      return;
    }

    try {
      // Lấy danh sách phiếu đăng ký hiện tại.
      final registrations = await _registrationService.getRegistrations();

      if (!mounted) return;

      // Tìm phiếu đăng ký của đúng ngày đang chọn.
      Map<String, dynamic>? existingRegistration;

      for (final registration in registrations) {
        final registrationDate = registration['ngay_ap_dung']?.toString();

        if (registrationDate == dayKey) {
          existingRegistration = registration;
          break;
        }
      }

      final status = existingRegistration?['trang_thai']?.toString();

      // Không cho chỉnh sửa phiếu đã xác nhận nhận suất ăn.
      if (status == 'DA_NHAN') {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content: Text(
              'Suất ăn ngày này đã được xác nhận nhận. '
              'Không thể thay đổi đăng ký.',
            ),
            backgroundColor: Colors.red,
          ),
        );
        return;
      }

      // Chỉ cho phép cập nhật phiếu đang đăng ký.
      if (existingRegistration != null &&
          status != 'DANG_KY' &&
          status != 'DA_HUY') {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text('Không thể chỉnh sửa phiếu có trạng thái: $status'),
            backgroundColor: Colors.red,
          ),
        );
        return;
      }

      final isUpdating = status == 'DANG_KY';

      final confirmed = await showDialog<bool>(
        context: context,
        builder: (context) => AlertDialog(
          title: Text(isUpdating ? 'Xác nhận cập nhật' : 'Xác nhận đăng ký'),
          content: Text(
            isUpdating
                ? 'Bạn đã chọn ${mealIds.length} món ăn cho ngày '
                      '$dayKey. Danh sách món cũ sẽ được thay thế '
                      'bằng danh sách mới. Bạn có chắc chắn không?'
                : 'Bạn đã chọn ${mealIds.length} món ăn cho ngày '
                      '$dayKey. Bạn có chắc chắn muốn đăng ký không?',
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(context, false),
              child: const Text('Quay lại'),
            ),
            ElevatedButton(
              onPressed: () => Navigator.pop(context, true),
              child: const Text('Xác nhận'),
            ),
          ],
        ),
      );

      if (confirmed != true || !mounted) return;

      late final Map<String, dynamic> result;

      if (isUpdating) {
        // Cập nhật danh sách món của phiếu đã tồn tại.
        final registrationId = int.tryParse(
          existingRegistration!['id'].toString(),
        );

        if (registrationId == null) {
          throw Exception('ID phiếu đăng ký không hợp lệ.');
        }

        result = await _registrationService.updateRegistrationItems(
          registrationId: registrationId,
          thucDonNgayIds: mealIds,
        );
      } else {
        // Chưa có phiếu hoặc phiếu cũ đã bị hủy: tạo phiếu mới.
        result = await _registrationService.createRegistration(
          thucDonNgayIds: mealIds,
        );
      }

      if (!mounted) return;

      setState(() {
        _selectedMealIdsByDate.remove(dayKey);
      });

      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            result['message']?.toString() ??
                (isUpdating
                    ? 'Cập nhật đăng ký thành công!'
                    : 'Đăng ký suất ăn thành công!'),
          ),
          backgroundColor: Colors.green,
        ),
      );
    } catch (e) {
      if (!mounted) return;

      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(e.toString().replaceFirst('Exception: ', '')),
          backgroundColor: Colors.red,
        ),
      );
    }
  }

  // ============================================================
  // THÔNG TIN CHI TIẾT MÓN ĂN
  // ============================================================

  Widget _buildImagePlaceholder() {
    return Container(
      color: const Color(0xFFE8F3ED),
      alignment: Alignment.center,
      child: const Icon(Icons.restaurant, size: 42, color: Color(0xFF16845B)),
    );
  }

  Widget _buildDetail(
    IconData icon,
    String title,
    String content, {
    Color? color,
  }) {
    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Icon(icon, size: 18, color: color ?? Colors.blueGrey),
        const SizedBox(width: 8),
        Expanded(
          child: Text.rich(
            TextSpan(
              children: [
                TextSpan(
                  text: '$title: ',
                  style: const TextStyle(fontWeight: FontWeight.bold),
                ),
                TextSpan(text: content),
              ],
            ),
            style: TextStyle(fontSize: 13, color: color ?? Colors.black87),
          ),
        ),
      ],
    );
  }

  // ============================================================
  // THẺ MÓN ĂN
  // ============================================================

  Widget _buildMealCard(Map<String, dynamic> meal, {required String dayKey}) {
    final mealName = meal['ten_mon']?.toString().trim() ?? '';
    final apiImageUrl = meal['anh_url']?.toString().trim() ?? '';

    final imageUrl = apiImageUrl.isNotEmpty
        ? apiImageUrl
        : (_mealImageUrls[mealName] ?? '');

    final mealId = int.tryParse(meal['thuc_don_ngay_id']?.toString() ?? '');

    final isLocked = meal['da_khoa'] == true;
    final selectedIds = _selectedMealIdsByDate.putIfAbsent(
      dayKey,
      () => <int>{},
    );

    final isSelected = mealId != null && selectedIds.contains(mealId);

    return Card(
      margin: const EdgeInsets.symmetric(horizontal: 16, vertical: 6),
      elevation: 1,
      color: Colors.white,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
      clipBehavior: Clip.antiAlias,
      child: Padding(
        padding: const EdgeInsets.all(10),
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            ClipRRect(
              borderRadius: BorderRadius.circular(12),
              child: SizedBox(
                width: 112,
                height: 116,
                child: imageUrl.isNotEmpty
                    ? Image.network(
                        imageUrl,
                        fit: BoxFit.cover,
                        errorBuilder: (_, _, _) => _buildImagePlaceholder(),
                      )
                    : _buildImagePlaceholder(),
              ),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    meal['ten_mon']?.toString() ?? 'Món ăn',
                    style: const TextStyle(
                      fontSize: 16,
                      fontWeight: FontWeight.bold,
                      color: Color(0xFF202020),
                    ),
                  ),
                  const SizedBox(height: 4),
                  Text(
                    meal['mo_ta']?.toString() ?? 'Chưa có mô tả',
                    maxLines: 2,
                    overflow: TextOverflow.ellipsis,
                    style: TextStyle(fontSize: 13, color: Colors.grey[700]),
                  ),

                  if (meal['nguyen_lieu'] != null) ...[
                    const SizedBox(height: 6),
                    _buildDetail(
                      Icons.restaurant,
                      'Nguyên liệu',
                      meal['nguyen_lieu'].toString(),
                    ),
                  ],

                  if (meal['canh_bao_di_ung'] != null &&
                      meal['canh_bao_di_ung'].toString().isNotEmpty) ...[
                    const SizedBox(height: 6),
                    _buildDetail(
                      Icons.warning_amber,
                      'Dị ứng',
                      meal['canh_bao_di_ung'].toString(),
                      color: Colors.red,
                    ),
                  ],

                  const SizedBox(height: 8),
                  Align(
                    alignment: Alignment.centerRight,
                    child: OutlinedButton.icon(
                      onPressed: mealId == null || isLocked
                          ? null
                          : () {
                              setState(() {
                                final ids = _selectedMealIdsByDate.putIfAbsent(
                                  dayKey,
                                  () => <int>{},
                                );

                                if (isSelected) {
                                  ids.remove(mealId);
                                } else {
                                  ids.add(mealId);
                                }
                              });
                            },
                      icon: Icon(
                        isSelected ? Icons.check_circle : Icons.add,
                        size: 18,
                      ),
                      label: Text(
                        isLocked
                            ? 'Đã khóa'
                            : isSelected
                            ? 'Đã chọn'
                            : 'Chọn món',
                      ),
                      style: OutlinedButton.styleFrom(
                        foregroundColor: isSelected
                            ? Colors.green[800]
                            : Colors.black87,
                        backgroundColor: isSelected
                            ? const Color(0xFFE0F3E9)
                            : Colors.grey[100],
                        padding: const EdgeInsets.symmetric(
                          horizontal: 10,
                          vertical: 4,
                        ),
                        visualDensity: VisualDensity.compact,
                        side: BorderSide(
                          color: isSelected
                              ? Colors.green
                              : Colors.grey.shade300,
                        ),
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }

  // ============================================================
  // NHÓM MÓN THƯỜNG / CHAY
  // ============================================================

  Widget _buildMealGroup(String dayKey, String type, List<dynamic> meals) {
    debugPrint('[MENU GROUP] Bat dau $type - so mon: ${meals.length}');

    if (meals.isEmpty) {
      return const SizedBox.shrink();
    }

    final isVegetarian = type == 'CHAY';

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(16, 20, 16, 4),
          child: Row(
            children: [
              Icon(
                isVegetarian ? Icons.eco : Icons.restaurant_menu,
                color: isVegetarian ? Colors.green : Colors.orange,
              ),
              const SizedBox(width: 8),
              Text(
                isVegetarian ? 'SUẤT ĂN CHAY' : 'SUẤT ĂN THƯỜNG',
                style: TextStyle(
                  fontSize: 17,
                  fontWeight: FontWeight.bold,
                  color: isVegetarian ? Colors.green[700] : Colors.orange[800],
                ),
              ),
            ],
          ),
        ),

        ...meals.map((meal) {
          final mealMap = Map<String, dynamic>.from(meal as Map);

          debugPrint('[MENU CARD] Dung mon: ${mealMap['ten_mon']}');

          return _buildMealCard(mealMap, dayKey: dayKey);
        }),
      ],
    );
  }

  Widget _buildDateStrip() {
    final today = DateTime.now();
    final baseDate = _selectedDate ?? today;

    final normalizedBase = DateTime(
      baseDate.year,
      baseDate.month,
      baseDate.day,
    );

    // Tính ngày thứ Hai đầu tuần.
    final monday = normalizedBase.subtract(
      Duration(days: normalizedBase.weekday - 1),
    );

    const weekdays = ['Hai', 'Ba', 'Tư', 'Năm', 'Sáu', 'Bảy', 'CN'];

    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 8),
      child: Row(
        children: List.generate(7, (index) {
          final date = monday.add(Duration(days: index));

          final isSelected =
              _selectedDate != null &&
              date.year == _selectedDate!.year &&
              date.month == _selectedDate!.month &&
              date.day == _selectedDate!.day;

          return Expanded(
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 2),
              child: InkWell(
                borderRadius: BorderRadius.circular(12),
                onTap: () async {
                  setState(() {
                    _selectedDate = date;
                  });

                  await _loadMenus();
                },
                child: AnimatedContainer(
                  duration: const Duration(milliseconds: 180),
                  height: 66,
                  decoration: BoxDecoration(
                    color: isSelected ? const Color(0xFF087B50) : Colors.white,
                    borderRadius: BorderRadius.circular(12),
                    border: Border.all(
                      color: isSelected
                          ? const Color(0xFF087B50)
                          : Colors.grey.shade200,
                    ),
                    boxShadow: [
                      BoxShadow(
                        color: Colors.black.withValues(alpha: 0.05),
                        blurRadius: 4,
                        offset: const Offset(0, 2),
                      ),
                    ],
                  ),
                  child: Column(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      Text(
                        weekdays[index],
                        style: TextStyle(
                          fontSize: 11,
                          fontWeight: FontWeight.w600,
                          color: isSelected ? Colors.white : Colors.black87,
                        ),
                      ),
                      const SizedBox(height: 5),
                      Text(
                        '${date.day.toString().padLeft(2, '0')}/'
                        '${date.month.toString().padLeft(2, '0')}',
                        style: TextStyle(
                          fontSize: 11,
                          fontWeight: FontWeight.bold,
                          color: isSelected ? Colors.white : Colors.black87,
                        ),
                      ),
                    ],
                  ),
                ),
              ),
            ),
          );
        }),
      ),
    );
  }

  // ============================================================
  // THẺ THỰC ĐƠN THEO NGÀY
  // ============================================================

  Widget _buildMenuCard(Map<String, dynamic> menu) {
    final dayKey = _getMenuDateKey(menu);

    final mealTypes = menu['cac_loai_suat'] as Map<String, dynamic>? ?? {};

    final ngayApDung = _formatDate(menu['ngay_ap_dung']);

    final tenNhaMay = menu['ten_nha_may']?.toString() ?? 'Chưa cập nhật';

    final thuong = mealTypes['THUONG'] as List<dynamic>? ?? [];

    final chay = mealTypes['CHAY'] as List<dynamic>? ?? [];

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Card(
          margin: const EdgeInsets.fromLTRB(16, 12, 16, 8),
          color: const Color(0xFFE2F5EC),
          elevation: 0,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(14),
          ),
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    const Icon(
                      Icons.calendar_month,
                      color: Color(0xFF087B50),
                      size: 25,
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          const Text(
                            'Thực đơn ngày',
                            style: TextStyle(
                              fontSize: 14,
                              color: Color(0xFF087B50),
                            ),
                          ),
                          const SizedBox(height: 3),
                          Text(
                            ngayApDung,
                            style: const TextStyle(
                              fontSize: 18,
                              fontWeight: FontWeight.bold,
                              color: Color(0xFF075C40),
                            ),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 12),
                Row(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    const Icon(
                      Icons.factory_outlined,
                      size: 19,
                      color: Color(0xFF087B50),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: Text(
                        'Nhà máy: $tenNhaMay',
                        style: const TextStyle(fontSize: 14),
                      ),
                    ),
                  ],
                ),
                if (menu['thoi_diem_chot'] != null) ...[
                  const SizedBox(height: 8),
                  Row(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      const Icon(
                        Icons.lock_clock,
                        size: 19,
                        color: Color(0xFF087B50),
                      ),
                      const SizedBox(width: 8),
                      Expanded(
                        child: Text(
                          'Thời điểm chốt: ${menu['thoi_diem_chot']}',
                          style: const TextStyle(fontSize: 13),
                        ),
                      ),
                    ],
                  ),
                ],
                if (menu['ghi_chu'] != null &&
                    menu['ghi_chu'].toString().isNotEmpty) ...[
                  const SizedBox(height: 8),
                  Text(
                    'Ghi chú: ${menu['ghi_chu']}',
                    style: const TextStyle(fontSize: 13),
                  ),
                ],
              ],
            ),
          ),
        ),

        _buildMealGroup(dayKey, 'THUONG', thuong),

        _buildMealGroup(dayKey, 'CHAY', chay),

        // Nút đăng ký chung cho cả hai nhóm món.
        if (_selectedDate == null)
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 12, 16, 24),
            child: Builder(
              builder: (context) {
                final selectedIds = _selectedMealIdsByDate[dayKey] ?? <int>{};

                return SizedBox(
                  width: double.infinity,
                  child: ElevatedButton.icon(
                    onPressed: selectedIds.isEmpty
                        ? null
                        : () => _registerMeals(dayKey, selectedIds.toList()),
                    icon: const Icon(Icons.check_circle_outline),
                    label: Text(
                      selectedIds.isEmpty
                          ? 'Chọn món ăn để đăng ký'
                          : 'Đăng ký ${selectedIds.length} món đã chọn',
                    ),
                    style: ElevatedButton.styleFrom(
                      padding: const EdgeInsets.symmetric(vertical: 14),
                    ),
                  ),
                );
              },
            ),
          ),
      ],
    );
  }

  Widget _buildRegistrationBar() {
    if (_selectedDate == null || _menus.isEmpty) {
      return const SizedBox.shrink();
    }

    final date = _selectedDate!;
    final dayKey =
        '${date.year}-${date.month.toString().padLeft(2, '0')}-'
        '${date.day.toString().padLeft(2, '0')}';

    final selectedIds = _selectedMealIdsByDate[dayKey] ?? <int>{};

    return Container(
      padding: const EdgeInsets.fromLTRB(16, 10, 16, 10),
      decoration: const BoxDecoration(
        color: Color(0xFFE2F5EC),
        border: Border(top: BorderSide(color: Color(0xFFD0E9DC))),
      ),
      child: Row(
        children: [
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              mainAxisSize: MainAxisSize.min,
              children: [
                Text(
                  'Đã chọn: ${selectedIds.length} món',
                  style: const TextStyle(
                    fontSize: 15,
                    fontWeight: FontWeight.bold,
                    color: Color(0xFF075C40),
                  ),
                ),
                const Text(
                  'Vui lòng chọn món ăn',
                  style: TextStyle(fontSize: 12),
                ),
              ],
            ),
          ),
          ElevatedButton.icon(
            onPressed: selectedIds.isEmpty
                ? null
                : () => _registerMeals(dayKey, selectedIds.toList()),
            icon: const Icon(Icons.check_circle_outline),
            label: const Text('Đăng ký'),
            style: ElevatedButton.styleFrom(
              backgroundColor: const Color(0xFF087B50),
              foregroundColor: Colors.white,
              disabledBackgroundColor: Colors.grey.shade300,
            ),
          ),
        ],
      ),
    );
  }

  // ============================================================
  // GIAO DIỆN CHÍNH
  // ============================================================

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Thực đơn'),
        backgroundColor: const Color(0xFF087B50),
        foregroundColor: Colors.white,
        actions: [
          IconButton(
            onPressed: _selectDate,
            icon: const Icon(Icons.calendar_month),
            tooltip: 'Chọn ngày',
          ),

          if (_selectedDate != null)
            IconButton(
              onPressed: _isLoading ? null : _clearDate,
              icon: const Icon(Icons.filter_alt_off),
              tooltip: 'Bỏ lọc ngày',
            ),

          IconButton(
            onPressed: _isLoading ? null : _loadMenus,
            icon: const Icon(Icons.refresh),
            tooltip: 'Tải lại thực đơn',
          ),
        ],
      ),

      body: _isLoading
          ? const Center(child: CircularProgressIndicator())
          : _error != null
          ? Center(
              child: Padding(
                padding: const EdgeInsets.all(24),
                child: Column(
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    const Icon(
                      Icons.error_outline,
                      size: 60,
                      color: Colors.red,
                    ),

                    const SizedBox(height: 16),

                    Text(_error!, textAlign: TextAlign.center),

                    const SizedBox(height: 16),

                    ElevatedButton.icon(
                      onPressed: _loadMenus,
                      icon: const Icon(Icons.refresh),
                      label: const Text('Thử lại'),
                    ),
                  ],
                ),
              ),
            )
          : _menus.isEmpty
          ? Center(
              child: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  const Icon(Icons.restaurant, size: 70, color: Colors.grey),

                  const SizedBox(height: 16),

                  const Text(
                    'Hiện chưa có thực đơn.',
                    style: TextStyle(fontSize: 16),
                  ),

                  const SizedBox(height: 16),

                  ElevatedButton.icon(
                    onPressed: _loadMenus,
                    icon: const Icon(Icons.refresh),
                    label: const Text('Tải lại'),
                  ),
                ],
              ),
            )
          : RefreshIndicator(
              onRefresh: _loadMenus,
              child: ListView(
                physics: const AlwaysScrollableScrollPhysics(),
                children: [
                  _buildDateStrip(),
                  ..._menus.map((menu) => _buildMenuCard(menu)),
                ],
              ),
            ),
      bottomNavigationBar: !_isLoading && _error == null && _menus.isNotEmpty
          ? _buildRegistrationBar()
          : null,
    );
  }
}

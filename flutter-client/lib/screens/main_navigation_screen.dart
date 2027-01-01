import 'package:flutter/material.dart';

import 'home_screen.dart';
import 'menu_screen.dart';
import 'registration_screen.dart';
import 'account_screen.dart';

class MainNavigationScreen extends StatefulWidget {
  final Map<String, dynamic> user;

  const MainNavigationScreen({super.key, required this.user});

  @override
  State<MainNavigationScreen> createState() => _MainNavigationScreenState();
}

class _MainNavigationScreenState extends State<MainNavigationScreen> {
  int _selectedIndex = 0;

  DateTime? _menuInitialDate;
  int _menuDateRequestId = 0;

  void _selectTab(int index) {
    setState(() {
      _selectedIndex = index;
    });
  }

  void _openTodayMenu() {
    final now = DateTime.now();

    setState(() {
      _menuInitialDate = DateTime(now.year, now.month, now.day);
      _menuDateRequestId++;
      _selectedIndex = 1;
    });
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: IndexedStack(
        index: _selectedIndex,
        children: [
          HomeScreen(
            user: widget.user,
            onOpenMenu: _openTodayMenu,
            onOpenRegistrations: () => _selectTab(2),
          ),
          MenuScreen(
            initialDate: _menuInitialDate,
            initialDateRequestId: _menuDateRequestId,
          ),
          const RegistrationScreen(),
          AccountScreen(user: widget.user),
        ],
      ),
      bottomNavigationBar: NavigationBar(
        backgroundColor: Colors.white,
        indicatorColor: const Color(0xFFE2F3E9),
        height: 70,
        selectedIndex: _selectedIndex,
        onDestinationSelected: _selectTab,
        destinations: const [
          NavigationDestination(
            icon: Icon(Icons.home_outlined),
            selectedIcon: Icon(Icons.home_rounded),
            label: 'Trang chủ',
          ),
          NavigationDestination(
            icon: Icon(Icons.restaurant_menu_outlined),
            selectedIcon: Icon(Icons.restaurant_menu_rounded),
            label: 'Thực đơn',
          ),
          NavigationDestination(
            icon: Icon(Icons.receipt_long_outlined),
            selectedIcon: Icon(Icons.receipt_long_rounded),
            label: 'Đăng ký',
          ),
          NavigationDestination(
            icon: Icon(Icons.person_outline_rounded),
            selectedIcon: Icon(Icons.person_rounded),
            label: 'Tài khoản',
          ),
        ],
      ),
    );
  }
}

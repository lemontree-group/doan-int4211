const express = require('express');
const router = express.Router();

const adminMenuController = require('../controllers/adminMenu.controller');

const {
    authenticateToken,
    requireStaff
} = require('../middleware/auth.middleware');

// Tất cả API bên dưới yêu cầu đăng nhập.
router.use(authenticateToken);

// Chỉ quản trị hệ thống và quản lý nhà máy được truy cập.
router.use(requireStaff);

// 1. Lấy danh sách thực đơn.
router.get('/', adminMenuController.getMenus);

// 2. Xem chi tiết thực đơn.
router.get('/:id', adminMenuController.getMenuById);

// 3. Tạo thực đơn.
router.post('/', adminMenuController.createMenu);

// 4. Cập nhật thực đơn.
router.put('/:id', adminMenuController.updateMenu);

// 5. Xóa thực đơn.
router.delete('/:id', adminMenuController.deleteMenu);

module.exports = router;
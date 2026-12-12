const express = require('express');
const router = express.Router();

const adminMenuController = require('../controllers/adminMenu.controller');

const {
    authenticateToken,
    authorizeRoles
} = require('../middleware/auth.middleware');

// Tất cả API bên dưới yêu cầu đăng nhập
router.use(authenticateToken);

// Chỉ Admin hệ thống và Quản lý nhà máy được truy cập
router.use(
    authorizeRoles(
        'QUAN_TRI_HE_THONG',
        'QUAN_LY_NHA_MAY'
    )
);

// 1. Lấy danh sách thực đơn
router.get('/', adminMenuController.getMenus);

// 2. Xem chi tiết thực đơn
router.get('/:id', adminMenuController.getMenuById);

// 3. Tạo thực đơn
router.post('/', adminMenuController.createMenu);

// 4. Cập nhật thực đơn
router.put('/:id', adminMenuController.updateMenu);

// 5. Xóa thực đơn
router.delete('/:id', adminMenuController.deleteMenu);

module.exports = router;
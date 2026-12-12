const express = require('express');
const router = express.Router();

const adminFactoryController = require('../controllers/adminFactory.controller');

const {
    authenticateToken,
    authorizeRoles
} = require('../middleware/auth.middleware');

// Tất cả API bên dưới yêu cầu đăng nhập
router.use(authenticateToken);

// Chỉ quản trị hệ thống được quản lý nhà máy
router.use(authorizeRoles('QUAN_TRI_HE_THONG'));

// Lấy danh sách nhà máy
router.get('/', adminFactoryController.getFactories);

// Xem chi tiết nhà máy
router.get('/:id', adminFactoryController.getFactoryById);

// Tạo nhà máy
router.post('/', adminFactoryController.createFactory);

// Cập nhật nhà máy
router.put('/:id', adminFactoryController.updateFactory);

// Xóa nhà máy
router.delete('/:id', adminFactoryController.deleteFactory);

module.exports = router;
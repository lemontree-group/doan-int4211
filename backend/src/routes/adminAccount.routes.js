const express = require('express');
const router = express.Router();

const accountController = require('../controllers/adminAccount.controller');
const {
    authenticateToken,
    authorizeRoles
} = require('../middleware/auth.middleware');

router.use(authenticateToken);

router.use(
    authorizeRoles('QUAN_TRI_HE_THONG', 'QUAN_LY_NHA_MAY')
);

// Danh sách tài khoản căn tin.
// Admin có thể lọc theo nha_may_id; quản lý chỉ thấy nhà máy của mình.
router.get('/', accountController.getAccounts);

// Tạo tài khoản nhân viên căn tin.
router.post('/', accountController.createAccount);

// Đặt lại mật khẩu.
router.patch('/:id/password', accountController.resetPassword);

// Xem chi tiết tài khoản.
router.get('/:id', accountController.getAccountById);

// Cập nhật họ tên hoặc khóa/mở tài khoản.
router.put('/:id', accountController.updateAccount);

// Xóa tài khoản căn tin.
router.delete('/:id', accountController.deleteAccount);

module.exports = router;

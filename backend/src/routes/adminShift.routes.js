const express = require('express');
const router = express.Router();

const adminShiftController = require('../controllers/adminShift.controller');

const {
    authenticateToken,
    authorizeRoles
} = require('../middleware/auth.middleware');

router.use(authenticateToken);

// Quản trị hệ thống và quản lý nhà máy.
router.use(
    authorizeRoles(
        'QUAN_TRI_HE_THONG',
        'QUAN_LY_NHA_MAY'
    )
);

// Danh sách ca ăn.
router.get('/', adminShiftController.getShifts);

// Chi tiết ca ăn.
router.get('/:id', adminShiftController.getShiftById);

// Tạo ca ăn.
router.post('/', adminShiftController.createShift);

// Cập nhật ca ăn.
router.put('/:id', adminShiftController.updateShift);

// Xóa ca ăn.
router.delete('/:id', adminShiftController.deleteShift);

module.exports = router;

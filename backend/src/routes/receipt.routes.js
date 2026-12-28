const express = require('express');
const router = express.Router();

const receiptController = require('../controllers/receipt.controller');

const {
    authenticateToken,
    requireCanteenStaff,
    requireFactoryManager
} = require('../middleware/auth.middleware');

router.use(authenticateToken);

// Nhân viên căn tin và quản lý nhà máy tra cứu phiếu.
router.get(
    '/lookup',
    (req, res, next) => {
        if (req.user?.vai_tro === 'NHAN_VIEN_CAN_TIN') {
            return requireCanteenStaff(req, res, next);
        }

        return requireFactoryManager(req, res, next);
    },
    receiptController.lookupReceipt
);

// Chỉ nhân viên căn tin xác nhận nhận suất.
router.post(
    '/:id/confirm',
    requireCanteenStaff,
    receiptController.confirmReceipt
);

// Chỉ quản lý nhà máy điều chỉnh xác nhận nhầm.
router.post(
    '/:id/adjustment',
    requireFactoryManager,
    receiptController.adjustReceiptConfirmation
);

module.exports = router;
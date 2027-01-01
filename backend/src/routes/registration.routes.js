
const express = require('express');
const router = express.Router();

const registrationController = require('../controllers/registration.controller');

const {
    authenticateToken,
    requireWorker
} = require('../middleware/auth.middleware');

// Tất cả API chỉ dành cho công nhân đã đăng nhập
router.use(authenticateToken);
router.use(requireWorker);

// Đăng ký suất ăn
router.post('/', registrationController.createRegistration);

// Xem danh sách đăng ký
router.get('/', registrationController.getRegistrations);

// Xem chi tiết đăng ký
router.get('/:id', registrationController.getRegistrationById);

// Thay đổi danh sách món
router.put('/:id/items', registrationController.updateRegistrationItems);

// Hủy đăng ký
router.delete('/:id', registrationController.cancelRegistration);

// Hoàn tác hủy đăng ký
router.post('/:id/restore', registrationController.restoreRegistration);

module.exports = router;

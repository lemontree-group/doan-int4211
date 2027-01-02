const express = require('express');
const router = express.Router();

const feedbackController = require('../controllers/feedback.controller');

const {
    authenticateToken,
    requireWorker,
    requireStaff
} = require('../middleware/auth.middleware');

router.use(authenticateToken);

// Công nhân gửi phản ánh.
router.post(
    '/',
    requireWorker,
    feedbackController.createFeedback
);

// Quản lý nhà máy và quản trị hệ thống xem, cập nhật phản ánh.
router.get(
    '/',
    requireStaff,
    feedbackController.getFeedbacks
);

router.patch(
    '/:id/status',
    requireStaff,
    feedbackController.updateFeedbackStatus
);

router.patch(
    '/:id',
    requireStaff,
    feedbackController.updateFeedbackStatus
);

router.put(
    '/:id/status',
    requireStaff,
    feedbackController.updateFeedbackStatus
);

module.exports = router;

const express = require('express');
const router = express.Router();

const reviewController = require('../controllers/review.controller');

const {
    authenticateToken,
    requireWorker,
    requireStaff
} = require('../middleware/auth.middleware');

router.use(authenticateToken);

// Công nhân gửi và xem đánh giá của chính mình.
router.post(
    '/',
    requireWorker,
    reviewController.createReview
);

router.get(
    '/my',
    requireWorker,
    reviewController.getMyReviews
);

// Quản lý và quản trị xem đánh giá.
router.get(
    '/',
    requireStaff,
    reviewController.getReviews
);

router.get(
    '/summary',
    requireStaff,
    reviewController.getReviewSummary
);

module.exports = router;

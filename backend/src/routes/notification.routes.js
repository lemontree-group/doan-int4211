const express = require('express');
const router = express.Router();

const notificationController = require('../controllers/notification.controller');
const {
    authenticateToken,
    requireWorker,
    requireStaff,
    authorizeRoles
} = require('../middleware/auth.middleware');

router.use(authenticateToken);

router.get(
    '/',
    notificationController.getNotifications
);

router.post(
    '/',
    requireStaff,
    authorizeRoles('QUAN_TRI_HE_THONG', 'QUAN_LY_NHA_MAY'),
    notificationController.createNotification
);

router.patch(
    '/read-all',
    notificationController.markAllRead
);

router.patch(
    '/:id/read',
    notificationController.markNotificationRead
);

router.put(
    '/:id/read',
    notificationController.markNotificationRead
);

module.exports = router;

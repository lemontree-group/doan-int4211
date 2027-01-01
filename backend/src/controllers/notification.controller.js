const notificationService = require('../services/notification.service');

const isPositiveId = (value) =>
    /^\d+$/.test(String(value)) &&
    Number.isSafeInteger(Number(value)) &&
    Number(value) > 0;

const handleError = (res, error) => {
    console.error('Notification API error:', error);
    return res.status(error.statusCode || 500).json({
        success: false,
        message: error.statusCode
            ? error.message
            : 'Đã xảy ra lỗi khi xử lý thông báo'
    });
};

const getNotifications = async (req, res) => {
    try {
        const unreadOnly =
            req.query?.unread === 'true' ||
            req.query?.da_doc === 'false';

        const data = await notificationService.getNotifications(req.user, {
            limit: req.query?.limit,
            unreadOnly
        });

        return res.status(200).json({
            success: true,
            message: 'Lấy danh sách thông báo thành công',
            data,
            unread_count: data.filter((item) => !item.da_doc).length
        });
    } catch (error) {
        return handleError(res, error);
    }
};

const createNotification = async (req, res) => {
    try {
        const data = await notificationService.createNotification(
            req.body,
            req.user
        );

        return res.status(201).json({
            success: true,
            message: 'Tạo thông báo thành công',
            data
        });
    } catch (error) {
        return handleError(res, error);
    }
};

const markNotificationRead = async (req, res) => {
    try {
        if (!isPositiveId(req.params.id)) {
            return res.status(400).json({
                success: false,
                message: 'Mã thông báo không hợp lệ'
            });
        }

        const data = await notificationService.markNotificationRead(
            Number(req.params.id),
            req.user
        );

        if (!data) {
            return res.status(404).json({
                success: false,
                message: 'Không tìm thấy thông báo trong phạm vi của tài khoản'
            });
        }

        return res.status(200).json({
            success: true,
            message: 'Đã đánh dấu thông báo là đã đọc',
            data
        });
    } catch (error) {
        return handleError(res, error);
    }
};

const markAllRead = async (req, res) => {
    try {
        const data = await notificationService.markAllRead(req.user);
        return res.status(200).json({
            success: true,
            message: 'Đã đánh dấu tất cả thông báo là đã đọc',
            data
        });
    } catch (error) {
        return handleError(res, error);
    }
};

module.exports = {
    getNotifications,
    createNotification,
    markNotificationRead,
    markAllRead
};

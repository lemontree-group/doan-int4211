
const registrationService = require('../services/registration.service');

const isValidId = (id) =>
    /^\d+$/.test(String(id)) &&
    Number.isSafeInteger(Number(id)) &&
    Number(id) > 0;

const getWorkerContext = (req, res) => {
    const congNhanId = Number(req.user?.cong_nhan_id);
    const nhaMayId = Number(req.user?.nha_may_id);

    if (
        !Number.isSafeInteger(congNhanId) ||
        congNhanId <= 0 ||
        !Number.isSafeInteger(nhaMayId) ||
        nhaMayId <= 0
    ) {
        res.status(403).json({
            success: false,
            message: 'Tài khoản không có quyền đăng ký suất ăn'
        });
        return null;
    }

    return { congNhanId, nhaMayId };
};

const validateMenuIds = (ids) => {
    if (!Array.isArray(ids) || ids.length === 0) {
        return false;
    }

    if (!ids.every(isValidId)) {
        return false;
    }

    return new Set(ids.map(Number)).size === ids.length;
};

// POST /api/registrations
const createRegistration = async (req, res, next) => {
    try {
        const context = getWorkerContext(req, res);
        if (!context) return;

        const ids = req.body?.thuc_don_ngay_ids;

        if (!validateMenuIds(ids)) {
            return res.status(400).json({
                success: false,
                message: 'Danh sách món phải có ít nhất một ID hợp lệ và không trùng nhau'
            });
        }

        const registration = await registrationService.createRegistration(
            context.congNhanId,
            context.nhaMayId,
            ids.map(Number)
        );

        return res.status(201).json({
            success: true,
            message: 'Đăng ký suất ăn thành công',
            data: registration
        });
    } catch (error) {
        next(error);
    }
};

// PUT /api/registrations/:id/items
const updateRegistrationItems = async (req, res, next) => {
    try {
        const context = getWorkerContext(req, res);
        if (!context) return;

        const { id } = req.params;
        const ids = req.body?.thuc_don_ngay_ids;

        if (!isValidId(id)) {
            return res.status(400).json({
                success: false,
                message: 'Mã đăng ký không hợp lệ'
            });
        }

        if (!validateMenuIds(ids)) {
            return res.status(400).json({
                success: false,
                message: 'Danh sách món phải có ít nhất một ID hợp lệ và không trùng nhau'
            });
        }

        const registration =
            await registrationService.updateRegistrationItems(
                Number(id),
                context.congNhanId,
                context.nhaMayId,
                ids.map(Number)
            );

        return res.status(200).json({
            success: true,
            message: 'Thay đổi danh sách món thành công',
            data: registration
        });
    } catch (error) {
        next(error);
    }
};

// GET /api/registrations
const getRegistrations = async (req, res, next) => {
    try {
        const context = getWorkerContext(req, res);
        if (!context) return;

        const registrations = await registrationService.getRegistrations(
            context.congNhanId
        );

        return res.status(200).json({
            success: true,
            message: 'Lấy danh sách đăng ký thành công',
            data: registrations
        });
    } catch (error) {
        next(error);
    }
};

// GET /api/registrations/:id
const getRegistrationById = async (req, res, next) => {
    try {
        const context = getWorkerContext(req, res);
        if (!context) return;

        const { id } = req.params;

        if (!isValidId(id)) {
            return res.status(400).json({
                success: false,
                message: 'Mã đăng ký không hợp lệ'
            });
        }

        const registration =
            await registrationService.getRegistrationById(
                Number(id),
                context.congNhanId
            );

        return res.status(200).json({
            success: true,
            message: 'Lấy chi tiết đăng ký thành công',
            data: registration
        });
    } catch (error) {
        next(error);
    }
};

// DELETE /api/registrations/:id
const cancelRegistration = async (req, res, next) => {
    try {
        const context = getWorkerContext(req, res);
        if (!context) return;

        const { id } = req.params;

        if (!isValidId(id)) {
            return res.status(400).json({
                success: false,
                message: 'Mã đăng ký không hợp lệ'
            });
        }

        const registration =
            await registrationService.cancelRegistration(
                Number(id),
                context.congNhanId,
                context.nhaMayId
            );

        return res.status(200).json({
            success: true,
            message: 'Hủy đăng ký suất ăn thành công',
            data: registration
        });
    } catch (error) {
        next(error);
    }
};

// POST /api/registrations/:id/restore
const restoreRegistration = async (req, res, next) => {
    try {
        const context = getWorkerContext(req, res);
        if (!context) return;

        const { id } = req.params;

        if (!isValidId(id)) {
            return res.status(400).json({
                success: false,
                message: 'Mã đăng ký không hợp lệ'
            });
        }

        const registration =
            await registrationService.restoreRegistration(
                Number(id),
                context.congNhanId,
                context.nhaMayId
            );

        return res.status(200).json({
            success: true,
            message: 'Hoàn tác hủy đăng ký suất ăn thành công',
            data: registration
        });
    } catch (error) {
        next(error);
    }
};

module.exports = {
    createRegistration,
    updateRegistrationItems,
    getRegistrations,
    getRegistrationById,
    cancelRegistration,
    restoreRegistration
};

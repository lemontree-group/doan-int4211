const adminShiftService = require('../services/adminShift.service');

const handleError = (res, error) => {
    console.error('Admin Shift API Error:', error);

    return res.status(error.statusCode || 500).json({
        success: false,
        message: error.statusCode
            ? error.message
            : 'Lỗi máy chủ khi xử lý ca ăn'
    });
};

// GET /api/admin/shifts
const getShifts = async (req, res) => {
    try {
        const data = await adminShiftService.getShifts(
            req.user,
            req.query.nha_may_id
        );

        return res.status(200).json({
            success: true,
            data
        });
    } catch (error) {
        return handleError(res, error);
    }
};

// GET /api/admin/shifts/:id
const getShiftById = async (req, res) => {
    try {
        const data = await adminShiftService.getShiftById(
            req.params.id,
            req.user
        );

        return res.status(200).json({
            success: true,
            data
        });
    } catch (error) {
        return handleError(res, error);
    }
};

// POST /api/admin/shifts
const createShift = async (req, res) => {
    try {
        const data = await adminShiftService.createShift(
            req.body,
            req.user
        );

        return res.status(201).json({
            success: true,
            message: 'Tạo ca ăn thành công',
            data
        });
    } catch (error) {
        return handleError(res, error);
    }
};

// PUT /api/admin/shifts/:id
const updateShift = async (req, res) => {
    try {
        const data = await adminShiftService.updateShift(
            req.params.id,
            req.body,
            req.user
        );

        return res.status(200).json({
            success: true,
            message: 'Cập nhật ca ăn thành công',
            data
        });
    } catch (error) {
        return handleError(res, error);
    }
};

// DELETE /api/admin/shifts/:id
const deleteShift = async (req, res) => {
    try {
        const data = await adminShiftService.deleteShift(
            req.params.id,
            req.user
        );

        return res.status(200).json({
            success: true,
            message: 'Xóa ca ăn thành công',
            data
        });
    } catch (error) {
        return handleError(res, error);
    }
};

module.exports = {
    getShifts,
    getShiftById,
    createShift,
    updateShift,
    deleteShift
};
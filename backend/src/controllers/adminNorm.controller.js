const adminNormService = require('../services/adminNorm.service');

const handleError = (res, error) => {
    console.error('Admin norm error:', error);

    return res.status(error.statusCode || 500).json({
        success: false,
        message: error.statusCode
            ? error.message
            : 'Lỗi máy chủ khi xử lý định mức'
    });
};

const getNorms = async (req, res) => {
    try {
        const data = await adminNormService.getNorms({
            monAnId: req.query.monAnId,
            loai: req.query.loai,
            tuKhoa: req.query.tuKhoa
        });

        return res.status(200).json({
            success: true,
            data
        });
    } catch (error) {
        return handleError(res, error);
    }
};

const getNormsByDishId = async (req, res) => {
    try {
        const data = await adminNormService.getNormsByDishId(
            req.params.monAnId
        );

        return res.status(200).json({
            success: true,
            data
        });
    } catch (error) {
        return handleError(res, error);
    }
};

const createNorm = async (req, res) => {
    try {
        const data = await adminNormService.createNorm(req.body);

        return res.status(201).json({
            success: true,
            message: 'Thêm định mức thành công',
            data
        });
    } catch (error) {
        return handleError(res, error);
    }
};

const updateNorm = async (req, res) => {
    try {
        const data = await adminNormService.updateNorm(
            req.params.monAnId,
            req.params.nguyenLieu,
            req.body
        );

        return res.status(200).json({
            success: true,
            message: 'Cập nhật định mức thành công',
            data
        });
    } catch (error) {
        return handleError(res, error);
    }
};

const deleteNorm = async (req, res) => {
    try {
        const data = await adminNormService.deleteNorm(
            req.params.monAnId,
            req.params.nguyenLieu
        );

        return res.status(200).json({
            success: true,
            message: 'Xóa định mức thành công',
            data
        });
    } catch (error) {
        return handleError(res, error);
    }
};

module.exports = {
    getNorms,
    getNormsByDishId,
    createNorm,
    updateNorm,
    deleteNorm
};
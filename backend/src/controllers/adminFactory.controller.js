const adminFactoryService = require('../services/adminFactory.service');

// Lấy danh sách nhà máy
const getFactories = async (req, res, next) => {
    try {
        const data = await adminFactoryService.getFactories();

        return res.status(200).json({
            success: true,
            message: 'Lấy danh sách nhà máy thành công',
            data
        });
    } catch (error) {
        next(error);
    }
};

// Xem chi tiết nhà máy
const getFactoryById = async (req, res, next) => {
    try {
        const data = await adminFactoryService.getFactoryById(
            req.params.id
        );

        return res.status(200).json({
            success: true,
            message: 'Lấy chi tiết nhà máy thành công',
            data
        });
    } catch (error) {
        next(error);
    }
};

// Tạo nhà máy
const createFactory = async (req, res, next) => {
    try {
        const data = await adminFactoryService.createFactory(req.body);

        return res.status(201).json({
            success: true,
            message: 'Tạo nhà máy thành công',
            data
        });
    } catch (error) {
        next(error);
    }
};

// Cập nhật nhà máy
const updateFactory = async (req, res, next) => {
    try {
        const data = await adminFactoryService.updateFactory(
            req.params.id,
            req.body
        );

        return res.status(200).json({
            success: true,
            message: 'Cập nhật nhà máy thành công',
            data
        });
    } catch (error) {
        next(error);
    }
};

// Xóa nhà máy
const deleteFactory = async (req, res, next) => {
    try {
        const data = await adminFactoryService.deleteFactory(
            req.params.id
        );

        return res.status(200).json({
            success: true,
            message: 'Xóa nhà máy thành công',
            data
        });
    } catch (error) {
        next(error);
    }
};

module.exports = {
    getFactories,
    getFactoryById,
    createFactory,
    updateFactory,
    deleteFactory
};
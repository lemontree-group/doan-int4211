const adminMenuService = require('../services/adminMenu.service');

// Lấy danh sách thực đơn
const getMenus = async (req, res, next) => {
    try {
        const data = await adminMenuService.getMenus(
            req.user,
            {
                ma_nha_may: req.query.ma_nha_may,
                tuNgay: req.query.tuNgay,
                denNgay: req.query.denNgay
            }
        );

        return res.status(200).json({
            success: true,
            message: 'Lấy danh sách thực đơn thành công',
            data
        });
    } catch (error) {
        next(error);
    }
};

// Xem chi tiết thực đơn
const getMenuById = async (req, res, next) => {
    try {
        const data = await adminMenuService.getMenuById(
            req.params.id,
            req.user
        );

        return res.status(200).json({
            success: true,
            message: 'Lấy chi tiết thực đơn thành công',
            data
        });
    } catch (error) {
        next(error);
    }
};

// Tạo thực đơn
const createMenu = async (req, res, next) => {
    try {
        const data = await adminMenuService.createMenu(
            req.body,
            req.user
        );

        return res.status(201).json({
            success: true,
            message: 'Tạo thực đơn thành công',
            data
        });
    } catch (error) {
        next(error);
    }
};

// Cập nhật thực đơn
const updateMenu = async (req, res, next) => {
    try {
        const data = await adminMenuService.updateMenu(
            req.params.id,
            req.body,
            req.user
        );

        return res.status(200).json({
            success: true,
            message: 'Cập nhật thực đơn thành công',
            data
        });
    } catch (error) {
        next(error);
    }
};

// Xóa thực đơn
const deleteMenu = async (req, res, next) => {
    try {
        const data = await adminMenuService.deleteMenu(
            req.params.id,
            req.user
        );

        return res.status(200).json({
            success: true,
            message: 'Xóa thực đơn thành công',
            data
        });
    } catch (error) {
        next(error);
    }
};

module.exports = {
    getMenus,
    getMenuById,
    createMenu,
    updateMenu,
    deleteMenu
};
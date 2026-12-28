const adminDishService = require('../services/adminDish.service');

const handleError = (res, error) => {
    console.error(error);

    res.status(error.statusCode || 500).json({
        success: false,
        message: error.statusCode
            ? error.message
            : 'Lỗi máy chủ khi xử lý món ăn'
    });
};

// GET /api/admin/dishes
const getDishes = async (req, res) => {
    try {
        const data = await adminDishService.getDishes({
            loai: req.query.loai,
            tuKhoa: req.query.tuKhoa
        });

        res.status(200).json({
            success: true,
            data
        });
    } catch (error) {
        handleError(res, error);
    }
};

// GET /api/admin/dishes/:id
const getDishById = async (req, res) => {
    try {
        const data = await adminDishService.getDishById(req.params.id);

        res.status(200).json({
            success: true,
            data
        });
    } catch (error) {
        handleError(res, error);
    }
};

// POST /api/admin/dishes
const createDish = async (req, res) => {
    try {
        const data = await adminDishService.createDish(req.body);

        res.status(201).json({
            success: true,
            message: 'Tạo món ăn thành công',
            data
        });
    } catch (error) {
        handleError(res, error);
    }
};

// PUT /api/admin/dishes/:id
const updateDish = async (req, res) => {
    try {
        const data = await adminDishService.updateDish(
            req.params.id,
            req.body
        );

        res.status(200).json({
            success: true,
            message: 'Cập nhật món ăn thành công',
            data
        });
    } catch (error) {
        handleError(res, error);
    }
};

// DELETE /api/admin/dishes/:id
const deleteDish = async (req, res) => {
    try {
        const data = await adminDishService.deleteDish(req.params.id);

        res.status(200).json({
            success: true,
            message: 'Xóa món ăn thành công',
            data
        });
    } catch (error) {
        handleError(res, error);
    }
};

module.exports = {
    getDishes,
    getDishById,
    createDish,
    updateDish,
    deleteDish
};
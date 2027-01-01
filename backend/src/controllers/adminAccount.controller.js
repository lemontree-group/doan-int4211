const accountService = require('../services/adminAccount.service');

const getAccounts = async (req, res, next) => {
    try {
        const data = await accountService.getAccounts(
            req.user,
            req.query
        );

        return res.status(200).json({
            success: true,
            message: 'Lấy danh sách tài khoản căn tin thành công',
            data
        });
    } catch (error) {
        next(error);
    }
};

const getAccountById = async (req, res, next) => {
    try {
        const data = await accountService.getAccountById(
            req.params.id,
            req.user
        );

        return res.status(200).json({
            success: true,
            message: 'Lấy chi tiết tài khoản thành công',
            data
        });
    } catch (error) {
        next(error);
    }
};

const createAccount = async (req, res, next) => {
    try {
        const data = await accountService.createAccount(
            req.body,
            req.user
        );

        return res.status(201).json({
            success: true,
            message: 'Tạo tài khoản nhân viên căn tin thành công',
            data
        });
    } catch (error) {
        next(error);
    }
};

const updateAccount = async (req, res, next) => {
    try {
        const data = await accountService.updateAccount(
            req.params.id,
            req.body,
            req.user
        );

        return res.status(200).json({
            success: true,
            message: 'Cập nhật tài khoản thành công',
            data
        });
    } catch (error) {
        next(error);
    }
};

const resetPassword = async (req, res, next) => {
    try {
        const data = await accountService.resetPassword(
            req.params.id,
            req.body?.mat_khau_moi,
            req.user
        );

        return res.status(200).json({
            success: true,
            message: 'Đặt lại mật khẩu thành công',
            data
        });
    } catch (error) {
        next(error);
    }
};

const deleteAccount = async (req, res, next) => {
    try {
        const data = await accountService.deleteAccount(
            req.params.id,
            req.user
        );

        return res.status(200).json({
            success: true,
            message: 'Xóa tài khoản căn tin thành công',
            data
        });
    } catch (error) {
        next(error);
    }
};

module.exports = {
    getAccounts,
    getAccountById,
    createAccount,
    updateAccount,
    resetPassword,
    deleteAccount
};

const reportService = require('../services/report.service');

const isValidDate = (value) => {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(String(value))) {
        return false;
    }

    const date = new Date(`${value}T00:00:00.000Z`);

    return !Number.isNaN(date.getTime()) &&
        date.toISOString().slice(0, 10) === value;
};

const getFilters = (req, res) => {
    const role = req.user.vai_tro;
    let nhaMayId = null;

    if (role === 'QUAN_LY_NHA_MAY') {
        nhaMayId = Number(req.user.nha_may_id);

        if (!Number.isSafeInteger(nhaMayId) || nhaMayId <= 0) {
            res.status(403).json({
                success: false,
                message: 'Tài khoản chưa được phân công nhà máy hợp lệ'
            });
            return null;
        }
    } else if (req.query.nha_may_id !== undefined) {
        nhaMayId = Number(req.query.nha_may_id);

        if (!Number.isSafeInteger(nhaMayId) || nhaMayId <= 0) {
            res.status(400).json({
                success: false,
                message: 'Mã nhà máy không hợp lệ'
            });
            return null;
        }
    }

    const { tu_ngay, den_ngay } = req.query;

    if (tu_ngay && !isValidDate(tu_ngay)) {
        res.status(400).json({
            success: false,
            message: 'Ngày bắt đầu không hợp lệ, định dạng YYYY-MM-DD'
        });
        return null;
    }

    if (den_ngay && !isValidDate(den_ngay)) {
        res.status(400).json({
            success: false,
            message: 'Ngày kết thúc không hợp lệ, định dạng YYYY-MM-DD'
        });
        return null;
    }

    if (tu_ngay && den_ngay && tu_ngay > den_ngay) {
        res.status(400).json({
            success: false,
            message: 'Ngày bắt đầu không được lớn hơn ngày kết thúc'
        });
        return null;
    }

    return {
        nhaMayId,
        tuNgay: tu_ngay || null,
        denNgay: den_ngay || null
    };
};

const getSummary = async (req, res, next) => {
    try {
        const filters = getFilters(req, res);
        if (!filters) return;

        const data = await reportService.getSummary(filters);

        return res.status(200).json({
            success: true,
            message: 'Lấy báo cáo thống kê thành công',
            data
        });
    } catch (error) {
        next(error);
    }
};

const getIngredientSummary = async (req, res, next) => {
    try {
        const filters = getFilters(req, res);
        if (!filters) return;

        const data = await reportService.getIngredientSummary(filters);

        return res.status(200).json({
            success: true,
            message: 'Lấy tổng hợp nguyên liệu thành công',
            data
        });
    } catch (error) {
        next(error);
    }
};

module.exports = {
    getSummary,
    getIngredientSummary
};

const reviewService = require('../services/review.service');

const isValidId = (value) =>
    /^\d+$/.test(String(value)) &&
    Number.isSafeInteger(Number(value)) &&
    Number(value) > 0;

const isValidDate = (value) => {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(String(value))) return false;

    const date = new Date(`${value}T00:00:00.000Z`);

    return !Number.isNaN(date.getTime()) &&
        date.toISOString().slice(0, 10) === value;
};

const handleError = (res, error) => {
    console.error('Review API error:', error);

    return res.status(error.statusCode || 500).json({
        success: false,
        message: error.statusCode
            ? error.message
            : 'Đã xảy ra lỗi khi xử lý đánh giá món ăn'
    });
};

const createReview = async (req, res) => {
    try {
        const workerId = Number(req.user?.cong_nhan_id);
        const registrationId = Number(req.body?.dang_ky_suat_id);
        const rating = Number(req.body?.so_sao);

        if (!Number.isSafeInteger(workerId) || workerId <= 0) {
            return res.status(403).json({
                success: false,
                message: 'Thông tin công nhân không hợp lệ'
            });
        }

        if (!isValidId(req.body?.dang_ky_suat_id)) {
            return res.status(400).json({
                success: false,
                message: 'Mã phiếu đăng ký không hợp lệ'
            });
        }

        if (!Number.isInteger(rating) || rating < 1 || rating > 5) {
            return res.status(400).json({
                success: false,
                message: 'Số sao phải là số nguyên từ 1 đến 5'
            });
        }

        const content = req.body?.noi_dung ?? null;
        const imageUrl = req.body?.anh_url ?? null;

        if (content !== null &&
            (typeof content !== 'string' || content.length > 5000)) {
            return res.status(400).json({
                success: false,
                message: 'Nội dung đánh giá không hợp lệ hoặc vượt quá 5000 ký tự'
            });
        }

        if (imageUrl !== null &&
            (typeof imageUrl !== 'string' || imageUrl.length > 2048)) {
            return res.status(400).json({
                success: false,
                message: 'Đường dẫn ảnh không hợp lệ'
            });
        }

        const data = await reviewService.createReview({
            registrationId,
            workerId,
            rating,
            content: content?.trim() || null,
            imageUrl: imageUrl?.trim() || null
        });

        return res.status(201).json({
            success: true,
            message: 'Gửi đánh giá thành công',
            data
        });
    } catch (error) {
        return handleError(res, error);
    }
};

const getMyReviews = async (req, res) => {
    try {
        const workerId = Number(req.user?.cong_nhan_id);

        if (!Number.isSafeInteger(workerId) || workerId <= 0) {
            return res.status(403).json({
                success: false,
                message: 'Thông tin công nhân không hợp lệ'
            });
        }

        const data = await reviewService.getMyReviews(workerId);

        return res.status(200).json({
            success: true,
            message: 'Lấy danh sách đánh giá thành công',
            data
        });
    } catch (error) {
        return handleError(res, error);
    }
};

const getStaffFilters = (req, res) => {
    const role = req.user?.vai_tro;
    let nhaMayId = null;

    if (role === 'QUAN_LY_NHA_MAY') {
        nhaMayId = Number(req.user?.nha_may_id);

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

    let monAnId = null;
    let soSao = null;

    if (req.query.mon_an_id !== undefined) {
        monAnId = Number(req.query.mon_an_id);

        if (!Number.isSafeInteger(monAnId) || monAnId <= 0) {
            res.status(400).json({
                success: false,
                message: 'Mã món ăn không hợp lệ'
            });
            return null;
        }
    }

    if (req.query.so_sao !== undefined) {
        soSao = Number(req.query.so_sao);

        if (!Number.isInteger(soSao) || soSao < 1 || soSao > 5) {
            res.status(400).json({
                success: false,
                message: 'Số sao phải từ 1 đến 5'
            });
            return null;
        }
    }

    return {
        nhaMayId,
        tuNgay: tu_ngay || null,
        denNgay: den_ngay || null,
        monAnId,
        soSao
    };
};

const getReviews = async (req, res) => {
    try {
        const filters = getStaffFilters(req, res);
        if (!filters) return;

        const data = await reviewService.getReviews(filters);

        return res.status(200).json({
            success: true,
            message: 'Lấy danh sách đánh giá thành công',
            data
        });
    } catch (error) {
        return handleError(res, error);
    }
};

const getReviewSummary = async (req, res) => {
    try {
        const filters = getStaffFilters(req, res);
        if (!filters) return;

        const data = await reviewService.getReviewSummary(filters);

        return res.status(200).json({
            success: true,
            message: 'Lấy thống kê đánh giá thành công',
            data
        });
    } catch (error) {
        return handleError(res, error);
    }
};

module.exports = {
    createReview,
    getMyReviews,
    getReviews,
    getReviewSummary
};

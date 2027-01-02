const feedbackService = require('../services/feedback.service');

const VALID_SEVERITIES = [
    'THAP',
    'TRUNG_BINH',
    'CAO',
    'KHAN_CAP'
];

const VALID_STATUSES = [
    'CHUA_XU_LY',
    'DANG_XU_LY',
    'DA_XU_LY',
    'TU_CHOI'
];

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

const normalizeStatus = (value) => {
    const status = String(value ?? '').trim().toUpperCase();

    if ([
        'CHUA_XU_LY',
        'DA_TIEP_NHAN',
        'MOI',
        'NEW',
        'PENDING'
    ].includes(status)) {
        return 'CHUA_XU_LY';
    }

    if ([
        'DANG_XU_LY',
        'PROCESSING',
        'IN_PROGRESS'
    ].includes(status)) {
        return 'DANG_XU_LY';
    }

    if ([
        'DA_XU_LY',
        'DA_GIAI_QUYET',
        'DONE',
        'RESOLVED'
    ].includes(status)) {
        return 'DA_XU_LY';
    }

    if ([
        'TU_CHOI',
        'REJECTED',
        'REJECT',
        'CANCELLED',
        'CANCELED'
    ].includes(status)) {
        return 'TU_CHOI';
    }

    return null;
};

const handleError = (res, error) => {
    console.error('Feedback API error:', error);

    return res.status(error.statusCode || 500).json({
        success: false,
        message: error.statusCode
            ? error.message
            : 'Đã xảy ra lỗi khi xử lý phản ánh'
    });
};

const createFeedback = async (req, res) => {
    try {
        const nhaMayId = Number(req.user?.nha_may_id);
        const noiDung = req.body?.noi_dung;
        const mucDo = req.body?.muc_do;

        if (!Number.isSafeInteger(nhaMayId) || nhaMayId <= 0) {
            return res.status(403).json({
                success: false,
                message: 'Tài khoản công nhân chưa được gắn với nhà máy hợp lệ'
            });
        }

        if (typeof noiDung !== 'string' ||
            !noiDung.trim() ||
            noiDung.trim().length > 5000) {
            return res.status(400).json({
                success: false,
                message: 'Nội dung phản ánh phải từ 1 đến 5000 ký tự'
            });
        }

        if (!VALID_SEVERITIES.includes(mucDo)) {
            return res.status(400).json({
                success: false,
                message: 'Mức độ phải là THAP, TRUNG_BINH, CAO hoặc KHAN_CAP'
            });
        }

        const data = await feedbackService.createFeedback({
            nhaMayId,
            noiDung: noiDung.trim(),
            mucDo
        });

        return res.status(201).json({
            success: true,
            message: 'Gửi phản ánh thành công',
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

    const { tu_ngay, den_ngay, muc_do, trang_thai_xu_ly } = req.query;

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

    if (muc_do && !VALID_SEVERITIES.includes(muc_do)) {
        res.status(400).json({
            success: false,
            message: 'Mức độ phản ánh không hợp lệ'
        });
        return null;
    }

    if (trang_thai_xu_ly &&
        !VALID_STATUSES.includes(trang_thai_xu_ly)) {
        res.status(400).json({
            success: false,
            message: 'Trạng thái xử lý không hợp lệ'
        });
        return null;
    }

    return {
        nhaMayId,
        tuNgay: tu_ngay || null,
        denNgay: den_ngay || null,
        mucDo: muc_do || null,
        trangThai: trang_thai_xu_ly || null
    };
};

const getFeedbacks = async (req, res) => {
    try {
        const filters = getStaffFilters(req, res);
        if (!filters) return;

        const data = await feedbackService.getFeedbacks(filters);

        return res.status(200).json({
            success: true,
            message: 'Lấy danh sách phản ánh thành công',
            data
        });
    } catch (error) {
        return handleError(res, error);
    }
};

const updateFeedbackStatus = async (req, res) => {
    try {
        if (!isValidId(req.params.id)) {
            return res.status(400).json({
                success: false,
                message: 'Mã phản ánh không hợp lệ'
            });
        }

        const rawTrangThai =
            req.body?.trang_thai_xu_ly ??
            req.body?.trang_thai ??
            req.body?.status;
        const trangThai = normalizeStatus(rawTrangThai);

        if (!trangThai || !VALID_STATUSES.includes(trangThai)) {
            return res.status(400).json({
                success: false,
                message: 'Trạng thái phải là CHUA_XU_LY, DANG_XU_LY, DA_XU_LY hoặc TU_CHOI'
            });
        }

        let nhaMayId = null;

        if (req.user?.vai_tro === 'QUAN_LY_NHA_MAY') {
            nhaMayId = Number(req.user?.nha_may_id);

            if (!Number.isSafeInteger(nhaMayId) || nhaMayId <= 0) {
                return res.status(403).json({
                    success: false,
                    message: 'Tài khoản chưa được phân công nhà máy hợp lệ'
                });
            }
        }

        const data = await feedbackService.updateFeedbackStatus({
            feedbackId: Number(req.params.id),
            nhaMayId,
            trangThai
        });

        if (!data) {
            return res.status(404).json({
                success: false,
                message: 'Không tìm thấy phản ánh trong phạm vi được phép'
            });
        }

        return res.status(200).json({
            success: true,
            message: 'Cập nhật trạng thái phản ánh thành công',
            data
        });
    } catch (error) {
        return handleError(res, error);
    }
};

module.exports = {
    createFeedback,
    getFeedbacks,
    updateFeedbackStatus
};

const jwt = require('jsonwebtoken');

// Middleware xác thực JWT Token
const authenticateToken = (req, res, next) => {
    const authHeader = req.headers.authorization;

    if (!authHeader || !authHeader.startsWith('Bearer ')) {
        return res.status(401).json({
            success: false,
            message: 'Vui lòng đăng nhập để tiếp tục'
        });
    }

    if (!process.env.JWT_SECRET) {
        console.error('Thiếu cấu hình JWT_SECRET');

        return res.status(500).json({
            success: false,
            message: 'Backend chưa được cấu hình xác thực'
        });
    }

    const token = authHeader.slice(7).trim();

    if (!token) {
        return res.status(401).json({
            success: false,
            message: 'Token không hợp lệ hoặc đã hết hạn'
        });
    }

    try {
        const decoded = jwt.verify(token, process.env.JWT_SECRET);

        // Kiểm tra payload JWT
        if (
            !decoded ||
            typeof decoded !== 'object' ||
            typeof decoded.vai_tro !== 'string' ||
            !decoded.vai_tro.trim()
        ) {
            return res.status(401).json({
                success: false,
                message: 'Thông tin xác thực không hợp lệ'
            });
        }

        req.user = decoded;
        next();
    } catch (error) {
        return res.status(401).json({
            success: false,
            message: 'Token không hợp lệ hoặc đã hết hạn'
        });
    }
};

// Middleware phân quyền theo vai trò
const authorizeRoles = (...allowedRoles) => {
    return (req, res, next) => {
        if (!req.user) {
            return res.status(401).json({
                success: false,
                message: 'Vui lòng đăng nhập để tiếp tục'
            });
        }

        if (!allowedRoles.includes(req.user.vai_tro)) {
            return res.status(403).json({
                success: false,
                message: 'Bạn không có quyền truy cập chức năng này'
            });
        }

        next();
    };
};


const isValidPositiveId = (value) =>
    (
        typeof value === 'number' ||
        (typeof value === 'string' && /^\d+$/.test(value))
    ) &&
    Number.isSafeInteger(Number(value)) &&
    Number(value) > 0;

// Chỉ chấp nhận tài khoản công nhân
const requireWorker = (req, res, next) => {
    if (
        req.user?.vai_tro !== 'CONG_NHAN' ||
        !isValidPositiveId(req.user?.cong_nhan_id) ||
        !isValidPositiveId(req.user?.nha_may_id)
    ) {
        return res.status(403).json({
            success: false,
            message: 'Chức năng này chỉ dành cho công nhân có thông tin nhà máy hợp lệ'
        });
    }

    next();
};

// Chỉ chấp nhận tài khoản quản lý hoặc quản trị
const requireStaff = (req, res, next) => {
    const role = req.user?.vai_tro;

    if (
        !['QUAN_LY_NHA_MAY', 'QUAN_TRI_HE_THONG'].includes(role) ||
        !isValidPositiveId(req.user?.tai_khoan_id)
    ) {
        return res.status(403).json({
            success: false,
            message: 'Chức năng này chỉ dành cho nhân viên quản lý'
        });
    }

    if (
        role === 'QUAN_LY_NHA_MAY' &&
        !isValidPositiveId(req.user?.nha_may_id)
    ) {
        return res.status(403).json({
            success: false,
            message: 'Tài khoản chưa được phân công nhà máy hợp lệ'
        });
    }

    next();
};

// Chỉ chấp nhận nhân viên căn tin được phân công nhà máy
const requireCanteenStaff = (req, res, next) => {
    if (
        req.user?.vai_tro !== 'NHAN_VIEN_CAN_TIN' ||
        !isValidPositiveId(req.user?.tai_khoan_id) ||
        !isValidPositiveId(req.user?.nha_may_id)
    ) {
        return res.status(403).json({
            success: false,
            message: 'Chức năng này chỉ dành cho nhân viên căn tin có phân công nhà máy hợp lệ'
        });
    }

    next();
};

const requireFactoryManager = (req, res, next) => {
    if (
        req.user?.vai_tro !== 'QUAN_LY_NHA_MAY' ||
        !isValidPositiveId(req.user?.tai_khoan_id) ||
        !isValidPositiveId(req.user?.nha_may_id)
    ) {
        return res.status(403).json({
            success: false,
            message: 'Chức năng này chỉ dành cho quản lý nhà máy được phân công hợp lệ'
        });
    }

    next();
};


module.exports = {
    authenticateToken,
    authorizeRoles,
    requireWorker,
    requireStaff,
    requireCanteenStaff,
    requireFactoryManager
};
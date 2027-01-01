const bcrypt = require('bcrypt');
const jwt = require('jsonwebtoken');
const db = require('../config/db');

const createError = (message, statusCode = 400) => {
    const error = new Error(message);
    error.statusCode = statusCode;
    return error;
};

const isValidPositiveId = (value) =>
    /^\d+$/.test(String(value)) &&
    Number.isSafeInteger(Number(value)) &&
    Number(value) > 0;

// Đăng nhập công nhân
const loginWorker = async ({ maCongNhan, maNhaMay, matKhau }) => {
    if (
        typeof maCongNhan !== 'string' ||
        !maCongNhan.trim() ||
        typeof maNhaMay !== 'string' ||
        !maNhaMay.trim() ||
        typeof matKhau !== 'string' ||
        !matKhau
    ) {
        const error = new Error(
            'Vui lòng nhập đầy đủ thông tin đăng nhập'
        );
        error.statusCode = 400;
        throw error;
    }

    if (!process.env.JWT_SECRET) {
        const error = new Error('Backend chưa cấu hình JWT_SECRET');
        error.statusCode = 500;
        throw error;
    }

    // Tìm công nhân theo mã nhân viên và mã nhà máy
    const sql = `
        SELECT
            cn.id AS cong_nhan_id,
            cn.nha_may_id,
            cn.ma_nhan_vien,
            cn.ho_ten,
            cn.mat_khau_hash,
            cn.ca_lam,
            nm.ma_nha_may,
            nm.ten AS ten_nha_may
        FROM public.cong_nhan cn
        JOIN public.nha_may nm
            ON nm.id = cn.nha_may_id
        WHERE cn.ma_nhan_vien = $1
          AND nm.ma_nha_may = $2
        LIMIT 1;
    `;

    const { rows } = await db.query(sql, [
        maCongNhan.trim(),
        maNhaMay.trim().toUpperCase()
    ]);

    const account = rows[0];

    if (!account || !account.mat_khau_hash) {
        const error = new Error('Thông tin đăng nhập không hợp lệ');
        error.statusCode = 401;
        throw error;
    }

    // Kiểm tra mật khẩu
    const isPasswordValid = await bcrypt.compare(
        matKhau,
        account.mat_khau_hash
    );

    if (!isPasswordValid) {
        const error = new Error('Thông tin đăng nhập không hợp lệ');
        error.statusCode = 401;
        throw error;
    }

    // Tạo JWT
    const token = jwt.sign(
        {
            cong_nhan_id: account.cong_nhan_id,
            nha_may_id: account.nha_may_id,
            vai_tro: 'CONG_NHAN'
        },
        process.env.JWT_SECRET,
        {
            expiresIn: process.env.JWT_EXPIRES_IN || '1d'
        }
    );

    // Giữ các trường tương thích với Flutter Client
    return {
        token,
        user: {
            id: account.cong_nhan_id,
            cong_nhan_id: account.cong_nhan_id,
            nha_may_id: account.nha_may_id,
            ma_cong_nhan: account.ma_nhan_vien,
            ma_nhan_vien: account.ma_nhan_vien,
            ho_ten: account.ho_ten,
            ma_nha_may: account.ma_nha_may,
            ten_nha_may: account.ten_nha_may,
            ca_lam: account.ca_lam,
            vai_tro: 'CONG_NHAN'
        }
    };
};


// Đăng nhập Admin và Quản lý nhà máy
const loginStaff = async ({ tenDangNhap, matKhau }) => {
    if (
        typeof tenDangNhap !== 'string' ||
        !tenDangNhap.trim() ||
        typeof matKhau !== 'string' ||
        !matKhau
    ) {
        const error = new Error(
            'Vui lòng nhập tên đăng nhập và mật khẩu'
        );
        error.statusCode = 400;
        throw error;
    }

    if (!process.env.JWT_SECRET) {
        const error = new Error('Backend chưa cấu hình JWT_SECRET');
        error.statusCode = 500;
        throw error;
    }

    const sql = `
        SELECT
            tk.id AS tai_khoan_id,
            tk.ten_dang_nhap,
            tk.ho_ten,
            tk.mat_khau_hash,
            tk.vai_tro,
            tk.nha_may_id,
            tk.trang_thai,
            nm.ma_nha_may,
            nm.ten AS ten_nha_may
        FROM public.tai_khoan tk
        LEFT JOIN public.nha_may nm
            ON nm.id = tk.nha_may_id
        WHERE tk.ten_dang_nhap = $1
        LIMIT 1;
    `;

    const { rows } = await db.query(sql, [
        tenDangNhap.trim()
    ]);

    const account = rows[0];

    if (
        !account ||
        !account.trang_thai ||
        !account.mat_khau_hash
    ) {
        const error = new Error(
            'Thông tin đăng nhập không hợp lệ'
        );
        error.statusCode = 401;
        throw error;
    }

    const allowedRoles = [
        'QUAN_TRI_HE_THONG',
        'QUAN_LY_NHA_MAY',
        'NHAN_VIEN_CAN_TIN'
    ];

    if (!allowedRoles.includes(account.vai_tro)) {
        const error = new Error('Vai trò tài khoản không hợp lệ');
        error.statusCode = 403;
        throw error;
    }

    if (
        account.vai_tro !== 'QUAN_TRI_HE_THONG' &&
        (
            !Number.isSafeInteger(Number(account.nha_may_id)) ||
            Number(account.nha_may_id) <= 0
        )
    ) {
        const error = new Error('Tài khoản phải được phân công nhà máy hợp lệ');
        error.statusCode = 403;
        throw error;
    }

    const isPasswordValid = await bcrypt.compare(
        matKhau,
        account.mat_khau_hash
    );

    if (!isPasswordValid) {
        const error = new Error(
            'Thông tin đăng nhập không hợp lệ'
        );
        error.statusCode = 401;
        throw error;
    }

    const token = jwt.sign(
        {
            tai_khoan_id: account.tai_khoan_id,
            vai_tro: account.vai_tro,
            nha_may_id: account.nha_may_id
        },
        process.env.JWT_SECRET,
        {
            expiresIn: process.env.JWT_EXPIRES_IN || '1d'
        }
    );

    return {
        token,
        user: {
            id: account.tai_khoan_id,
            tai_khoan_id: account.tai_khoan_id,
            ten_dang_nhap: account.ten_dang_nhap,
            ho_ten: account.ho_ten,
            vai_tro: account.vai_tro,
            nha_may_id: account.nha_may_id,
            ma_nha_may: account.ma_nha_may,
            ten_nha_may: account.ten_nha_may
        }
    };
};

// Công nhân tự đổi mật khẩu bằng tài khoản đã đăng nhập.
const changeWorkerPassword = async (input) => {
    const {
        congNhanId,
        nhaMayId,
        matKhauCu,
        matKhauMoi
    } = input;

    if (!isValidPositiveId(congNhanId) || !isValidPositiveId(nhaMayId)) {
        throw createError('Thông tin công nhân không hợp lệ', 403);
    }

    if (
        typeof matKhauCu !== 'string' ||
        !matKhauCu
    ) {
        throw createError('Vui lòng nhập mật khẩu hiện tại', 400);
    }

    if (
        typeof matKhauMoi !== 'string' ||
        matKhauMoi.length < 8 ||
        Buffer.byteLength(matKhauMoi, 'utf8') > 72
    ) {
        throw createError(
            'Mật khẩu mới phải có ít nhất 8 ký tự và không vượt quá 72 byte',
            400
        );
    }

    if (matKhauCu === matKhauMoi) {
        throw createError('Mật khẩu mới phải khác mật khẩu hiện tại', 400);
    }

    const { rows } = await db.query(
        `SELECT id, nha_may_id, mat_khau_hash
         FROM public.cong_nhan
         WHERE id = $1
           AND nha_may_id = $2
         LIMIT 1`,
        [Number(congNhanId), Number(nhaMayId)]
    );

    const account = rows[0];
    if (!account || !account.mat_khau_hash) {
        throw createError('Không tìm thấy tài khoản công nhân', 404);
    }

    const isPasswordValid = await bcrypt.compare(
        matKhauCu,
        account.mat_khau_hash
    );

    if (!isPasswordValid) {
        throw createError('Mật khẩu hiện tại không chính xác', 401);
    }

    const passwordHash = await bcrypt.hash(matKhauMoi, 12);
    const result = await db.query(
        `UPDATE public.cong_nhan
         SET mat_khau_hash = $1
         WHERE id = $2
           AND nha_may_id = $3
         RETURNING id, nha_may_id`,
        [passwordHash, Number(congNhanId), Number(nhaMayId)]
    );

    if (!result.rows.length) {
        throw createError('Không thể đổi mật khẩu công nhân', 409);
    }

    return {
        id: result.rows[0].id,
        nha_may_id: result.rows[0].nha_may_id
    };
};

module.exports = {
    loginWorker,
    loginStaff,
    changeWorkerPassword
};
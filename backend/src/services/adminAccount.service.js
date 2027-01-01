const db = require('../config/db');
const bcrypt = require('bcrypt');

const createError = (message, statusCode) => {
    const error = new Error(message);
    error.statusCode = statusCode;
    return error;
};

const isValidId = (id) =>
    /^\d+$/.test(String(id)) &&
    Number.isSafeInteger(Number(id)) &&
    Number(id) > 0;

const getScope = (actor) => {
    if (actor?.vai_tro === 'QUAN_TRI_HE_THONG') {
        return { isAdmin: true, factoryId: null };
    }

    if (
        actor?.vai_tro === 'QUAN_LY_NHA_MAY' &&
        isValidId(actor.nha_may_id)
    ) {
        return {
            isAdmin: false,
            factoryId: Number(actor.nha_may_id)
        };
    }

    throw createError('Bạn không có quyền quản lý tài khoản căn tin', 403);
};

const ACCOUNT_FIELDS = `
    tk.id,
    tk.ten_dang_nhap,
    tk.ho_ten,
    tk.vai_tro,
    tk.nha_may_id,
    nm.ma_nha_may,
    nm.ten AS ten_nha_may,
    tk.trang_thai,
    tk.created_at
`;

const getAccountById = async (id, actor) => {
    if (!isValidId(id)) {
        throw createError('ID tài khoản không hợp lệ', 400);
    }

    const scope = getScope(actor);
    const params = [Number(id)];

    let scopeSql = '';

    if (!scope.isAdmin) {
        params.push(scope.factoryId);
        scopeSql = `AND tk.nha_may_id = $${params.length}`;
    }

    const result = await db.query(
        `SELECT ${ACCOUNT_FIELDS}
         FROM public.tai_khoan tk
         JOIN public.nha_may nm ON nm.id = tk.nha_may_id
         WHERE tk.id = $1
           AND tk.vai_tro = 'NHAN_VIEN_CAN_TIN'
           ${scopeSql}`,
        params
    );

    if (!result.rows.length) {
        throw createError('Không tìm thấy tài khoản căn tin trong phạm vi quản lý', 404);
    }

    return result.rows[0];
};

// Danh sách tài khoản căn tin trong phạm vi được phân quyền.
const getAccounts = async (actor, filters = {}) => {
    const scope = getScope(actor);
    const conditions = [`tk.vai_tro = 'NHAN_VIEN_CAN_TIN'`];
    const params = [];

    if (!scope.isAdmin) {
        params.push(scope.factoryId);
        conditions.push(`tk.nha_may_id = $${params.length}`);
    } else if (filters.nha_may_id !== undefined) {
        if (!isValidId(filters.nha_may_id)) {
            throw createError('ID nhà máy không hợp lệ', 400);
        }

        params.push(Number(filters.nha_may_id));
        conditions.push(`tk.nha_may_id = $${params.length}`);
    }

    if (filters.trang_thai !== undefined) {
        if (!['true', 'false'].includes(String(filters.trang_thai))) {
            throw createError('Trạng thái lọc không hợp lệ', 400);
        }

        params.push(String(filters.trang_thai) === 'true');
        conditions.push(`tk.trang_thai = $${params.length}`);
    }

    const result = await db.query(
        `SELECT ${ACCOUNT_FIELDS}
         FROM public.tai_khoan tk
         JOIN public.nha_may nm ON nm.id = tk.nha_may_id
         WHERE ${conditions.join(' AND ')}
         ORDER BY tk.nha_may_id, tk.id`,
        params
    );

    return result.rows;
};

// Tạo tài khoản căn tin.
const createAccount = async (data, actor) => {
    const scope = getScope(actor);

    if (!data || typeof data !== 'object' || Array.isArray(data)) {
        throw createError('Dữ liệu tài khoản không hợp lệ', 400);
    }

    const { ten_dang_nhap, ho_ten, mat_khau } = data;

    if (
        typeof ten_dang_nhap !== 'string' ||
        !/^[a-zA-Z0-9_.-]{3,50}$/.test(ten_dang_nhap.trim())
    ) {
        throw createError(
            'Tên đăng nhập phải từ 3-50 ký tự, chỉ gồm chữ, số, dấu chấm, gạch ngang hoặc gạch dưới',
            400
        );
    }

    if (
        typeof ho_ten !== 'string' ||
        !ho_ten.trim() ||
        ho_ten.trim().length > 100
    ) {
        throw createError('Họ tên không hợp lệ', 400);
    }

    if (
        typeof mat_khau !== 'string' ||
        mat_khau.length < 8 ||
        Buffer.byteLength(mat_khau, 'utf8') > 72
    ) {
        throw createError('Mật khẩu phải có ít nhất 8 ký tự và không vượt quá 72 byte', 400);
    }

    let factoryId;

    if (scope.isAdmin) {
        if (!isValidId(data.nha_may_id)) {
            throw createError('Vui lòng chọn nhà máy hợp lệ', 400);
        }

        factoryId = Number(data.nha_may_id);
    } else {
        // Quản lý luôn bị giới hạn ở nhà máy được phân công.
        factoryId = scope.factoryId;
    }

    const factoryResult = await db.query(
        `SELECT id
         FROM public.nha_may
         WHERE id = $1`,
        [factoryId]
    );

    if (!factoryResult.rows.length) {
        throw createError('Nhà máy không tồn tại', 404);
    }

    const passwordHash = await bcrypt.hash(mat_khau, 12);

    try {
        const result = await db.query(
            `INSERT INTO public.tai_khoan (
                ten_dang_nhap,
                ho_ten,
                mat_khau_hash,
                vai_tro,
                nha_may_id,
                trang_thai
            )
            VALUES ($1, $2, $3, 'NHAN_VIEN_CAN_TIN', $4, TRUE)
            RETURNING
                id,
                ten_dang_nhap,
                ho_ten,
                vai_tro,
                nha_may_id,
                trang_thai,
                created_at`,
            [
                ten_dang_nhap.trim(),
                ho_ten.trim(),
                passwordHash,
                factoryId
            ]
        );

        return result.rows[0];
    } catch (error) {
        if (error.code === '23505') {
            throw createError('Tên đăng nhập đã tồn tại', 409);
        }

        throw error;
    }
};

// Cập nhật họ tên và trạng thái, không cho thay đổi vai trò/nhà máy.
const updateAccount = async (id, data, actor) => {
    if (!isValidId(id)) {
        throw createError('ID tài khoản không hợp lệ', 400);
    }

    if (!data || typeof data !== 'object' || Array.isArray(data)) {
        throw createError('Dữ liệu cập nhật không hợp lệ', 400);
    }

    const current = await getAccountById(id, actor);
    const hoTen = data.ho_ten === undefined
        ? current.ho_ten
        : data.ho_ten;

    const trangThai = data.trang_thai === undefined
        ? current.trang_thai
        : data.trang_thai;

    if (
        typeof hoTen !== 'string' ||
        !hoTen.trim() ||
        hoTen.trim().length > 100
    ) {
        throw createError('Họ tên không hợp lệ', 400);
    }

    if (typeof trangThai !== 'boolean') {
        throw createError('Trạng thái phải là true hoặc false', 400);
    }

    const result = await db.query(
        `UPDATE public.tai_khoan
         SET ho_ten = $1,
             trang_thai = $2
         WHERE id = $3
           AND vai_tro = 'NHAN_VIEN_CAN_TIN'
           AND nha_may_id = $4
         RETURNING
            id,
            ten_dang_nhap,
            ho_ten,
            vai_tro,
            nha_may_id,
            trang_thai,
            created_at`,
        [
            hoTen.trim(),
            trangThai,
            Number(id),
            current.nha_may_id
        ]
    );

    if (!result.rows.length) {
        throw createError('Không thể cập nhật tài khoản', 409);
    }

    return result.rows[0];
};

// Đặt lại mật khẩu tài khoản căn tin.
const resetPassword = async (id, password, actor) => {
    if (!isValidId(id)) {
        throw createError('ID tài khoản không hợp lệ', 400);
    }

    if (
        typeof password !== 'string' ||
        password.length < 8 ||
        Buffer.byteLength(password, 'utf8') > 72
    ) {
        throw createError('Mật khẩu phải có ít nhất 8 ký tự và không vượt quá 72 byte', 400);
    }

    const current = await getAccountById(id, actor);
    const passwordHash = await bcrypt.hash(password, 12);

    const result = await db.query(
        `UPDATE public.tai_khoan
         SET mat_khau_hash = $1
         WHERE id = $2
           AND vai_tro = 'NHAN_VIEN_CAN_TIN'
           AND nha_may_id = $3
         RETURNING id, ten_dang_nhap, ho_ten, vai_tro, nha_may_id`,
        [passwordHash, Number(id), current.nha_may_id]
    );

    if (!result.rows.length) {
        throw createError('Không thể đặt lại mật khẩu tài khoản', 409);
    }

    return result.rows[0];
};

// Xóa tài khoản căn tin trong phạm vi nhà máy được phân quyền.
const deleteAccount = async (id, actor) => {
    if (!isValidId(id)) {
        throw createError('ID tài khoản không hợp lệ', 400);
    }

    const current = await getAccountById(id, actor);
    const result = await db.query(
        `DELETE FROM public.tai_khoan
         WHERE id = $1
           AND vai_tro = 'NHAN_VIEN_CAN_TIN'
           AND nha_may_id = $2
         RETURNING id, ten_dang_nhap, ho_ten, vai_tro, nha_may_id`,
        [Number(id), current.nha_may_id]
    );

    if (!result.rows.length) {
        throw createError('Không thể xóa tài khoản căn tin', 409);
    }

    return result.rows[0];
};

module.exports = {
    getAccounts,
    getAccountById,
    createAccount,
    updateAccount,
    resetPassword,
    deleteAccount
};

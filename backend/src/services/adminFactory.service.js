
const db = require('../config/db');

const createError = (message, statusCode) => {
    const error = new Error(message);
    error.statusCode = statusCode;
    return error;
};

// Kiểm tra ID hợp lệ
const isValidId = (id) =>
    /^\d+$/.test(String(id)) &&
    Number.isSafeInteger(Number(id)) &&
    Number(id) > 0;

// Kiểm tra dữ liệu nhà máy
const validateFactoryData = (data) => {
    if (!data || typeof data !== 'object' || Array.isArray(data)) {
        throw createError('Dữ liệu nhà máy không hợp lệ', 400);
    }

    const {
        ma_nha_may_code,
        ten_nha_may,
        dia_chi,
        so_dien_thoai
    } = data;

    if (
        typeof ma_nha_may_code !== 'string' ||
        !ma_nha_may_code.trim() ||
        ma_nha_may_code.trim().length > 20
    ) {
        throw createError(
            'Mã nhà máy không hợp lệ (tối đa 20 ký tự)',
            400
        );
    }

    if (
        typeof ten_nha_may !== 'string' ||
        !ten_nha_may.trim() ||
        ten_nha_may.trim().length > 100
    ) {
        throw createError(
            'Tên nhà máy không hợp lệ (tối đa 100 ký tự)',
            400
        );
    }

    if (
        dia_chi !== undefined &&
        dia_chi !== null &&
        typeof dia_chi !== 'string'
    ) {
        throw createError('Địa chỉ không hợp lệ', 400);
    }

    if (
        so_dien_thoai !== undefined &&
        so_dien_thoai !== null &&
        (
            typeof so_dien_thoai !== 'string' ||
            so_dien_thoai.length > 20
        )
    ) {
        throw createError('Số điện thoại không hợp lệ', 400);
    }
};

// Lấy danh sách nhà máy
const getFactories = async () => {
    const result = await db.query(
        `SELECT
            ma_nha_may,
            ma_nha_may_code,
            ten_nha_may,
            dia_chi,
            so_dien_thoai
         FROM public.nha_may
         ORDER BY ma_nha_may ASC`
    );

    return result.rows;
};

// Xem chi tiết nhà máy
const getFactoryById = async (id) => {
    if (!isValidId(id)) {
        throw createError('Mã nhà máy không hợp lệ', 400);
    }

    const result = await db.query(
        `SELECT
            ma_nha_may,
            ma_nha_may_code,
            ten_nha_may,
            dia_chi,
            so_dien_thoai
         FROM public.nha_may
         WHERE ma_nha_may = $1`,
        [Number(id)]
    );

    if (result.rows.length === 0) {
        throw createError('Không tìm thấy nhà máy', 404);
    }

    return result.rows[0];
};

// Tạo nhà máy
const createFactory = async (data) => {
    validateFactoryData(data);

    try {
        const result = await db.query(
            `INSERT INTO public.nha_may
                (
                    ma_nha_may_code,
                    ten_nha_may,
                    dia_chi,
                    so_dien_thoai
                )
             VALUES ($1, $2, $3, $4)
             RETURNING
                ma_nha_may,
                ma_nha_may_code,
                ten_nha_may,
                dia_chi,
                so_dien_thoai`,
            [
                data.ma_nha_may_code.trim(),
                data.ten_nha_may.trim(),
                data.dia_chi?.trim() || null,
                data.so_dien_thoai?.trim() || null
            ]
        );

        return result.rows[0];
    } catch (error) {
        if (error.code === '23505') {
            throw createError('Mã nhà máy đã tồn tại', 409);
        }

        throw error;
    }
};

// Cập nhật nhà máy
const updateFactory = async (id, data) => {
    if (!isValidId(id)) {
        throw createError('Mã nhà máy không hợp lệ', 400);
    }

    validateFactoryData(data);

    try {
        const result = await db.query(
            `UPDATE public.nha_may
             SET ma_nha_may_code = $1,
                 ten_nha_may = $2,
                 dia_chi = $3,
                 so_dien_thoai = $4
             WHERE ma_nha_may = $5
             RETURNING
                ma_nha_may,
                ma_nha_may_code,
                ten_nha_may,
                dia_chi,
                so_dien_thoai`,
            [
                data.ma_nha_may_code.trim(),
                data.ten_nha_may.trim(),
                data.dia_chi?.trim() || null,
                data.so_dien_thoai?.trim() || null,
                Number(id)
            ]
        );

        if (result.rows.length === 0) {
            throw createError('Không tìm thấy nhà máy', 404);
        }

        return result.rows[0];
    } catch (error) {
        if (error.code === '23505') {
            throw createError('Mã nhà máy đã tồn tại', 409);
        }

        throw error;
    }
};

// Xóa nhà máy
const deleteFactory = async (id) => {
    if (!isValidId(id)) {
        throw createError('Mã nhà máy không hợp lệ', 400);
    }

    const client = await db.pool.connect();

    try {
        await client.query('BEGIN');

        const factoryResult = await client.query(
            `SELECT ma_nha_may
             FROM public.nha_may
             WHERE ma_nha_may = $1
             FOR UPDATE`,
            [Number(id)]
        );

        if (factoryResult.rows.length === 0) {
            throw createError('Không tìm thấy nhà máy', 404);
        }

        const referenceChecks = [
            {
                table: 'cong_nhan',
                message: 'Không thể xóa nhà máy đang có công nhân'
            },
            {
                table: 'tai_khoan',
                message: 'Không thể xóa nhà máy đang có tài khoản quản lý'
            },
            {
                table: 'menu',
                message: 'Không thể xóa nhà máy đang có thực đơn'
            }
        ];

        for (const item of referenceChecks) {
            const result = await client.query(
                `SELECT 1
                 FROM public.${item.table}
                 WHERE ma_nha_may = $1
                 LIMIT 1`,
                [Number(id)]
            );

            if (result.rows.length > 0) {
                throw createError(item.message, 409);
            }
        }

        await client.query(
            `DELETE FROM public.nha_may
             WHERE ma_nha_may = $1`,
            [Number(id)]
        );

        await client.query('COMMIT');

        return { ma_nha_may: Number(id) };
    } catch (error) {
        await client.query('ROLLBACK');

        if (error.code === '23503') {
            throw createError(
                'Không thể xóa nhà máy vì đang có dữ liệu liên quan',
                409
            );
        }

        throw error;
    } finally {
        client.release();
    }
};

module.exports = {
    getFactories,
    getFactoryById,
    createFactory,
    updateFactory,
    deleteFactory
};
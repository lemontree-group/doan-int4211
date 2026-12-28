
const db = require('../config/db');

const createError = (message, statusCode = 400) => {
    const error = new Error(message);
    error.statusCode = statusCode;
    return error;
};

const isValidId = value =>
    /^\d+$/.test(String(value)) &&
    Number.isSafeInteger(Number(value)) &&
    Number(value) > 0;

const validateDish = (data) => {
    if (!data || typeof data !== 'object' || Array.isArray(data)) {
        throw createError('Dữ liệu món ăn không hợp lệ');
    }

    const {
        ten,
        mo_ta,
        anh_url,
        loai,
        calo,
        canh_bao_di_ung
    } = data;

    if (typeof ten !== 'string' || !ten.trim()) {
        throw createError('Tên món ăn không được để trống');
    }

    if (ten.trim().length > 255) {
        throw createError('Tên món ăn không được vượt quá 255 ký tự');
    }

    if (!['THUONG', 'CHAY'].includes(loai)) {
        throw createError('Loại món ăn phải là THUONG hoặc CHAY');
    }

    if (
        calo !== undefined &&
        calo !== null &&
        (
            (typeof calo !== 'number' && typeof calo !== 'string') ||
            String(calo).trim() === '' ||
            !Number.isSafeInteger(Number(calo)) ||
            Number(calo) < 0
        )
    ) {
        throw createError('Calo phải là số nguyên không âm');
    }

    for (const [field, value] of Object.entries({
        mo_ta,
        anh_url,
        canh_bao_di_ung
    })) {
        if (value !== undefined && value !== null && typeof value !== 'string') {
            throw createError(`Trường ${field} phải là chuỗi`);
        }
    }
};

const getDishes = async ({ loai, tuKhoa } = {}) => {
    const conditions = [];
    const values = [];

    if (loai) {
        if (!['THUONG', 'CHAY'].includes(loai)) {
            throw createError('Loại món ăn phải là THUONG hoặc CHAY');
        }

        values.push(loai);
        conditions.push(`loai = $${values.length}`);
    }

    if (tuKhoa) {
        values.push(`%${String(tuKhoa).trim()}%`);
        conditions.push(`ten ILIKE $${values.length}`);
    }

    const whereClause = conditions.length
        ? `WHERE ${conditions.join(' AND ')}`
        : '';

    const result = await db.query(
        `SELECT id, ten, mo_ta, anh_url, loai,
                calo, canh_bao_di_ung, created_at
         FROM public.mon_an
         ${whereClause}
         ORDER BY ten`,
        values
    );

    return result.rows;
};

const getDishById = async id => {
    if (!isValidId(id)) {
        throw createError('Mã món ăn không hợp lệ');
    }

    const result = await db.query(
        `SELECT id, ten, mo_ta, anh_url, loai,
                calo, canh_bao_di_ung, created_at
         FROM public.mon_an
         WHERE id = $1`,
        [Number(id)]
    );

    if (!result.rows.length) {
        throw createError('Không tìm thấy món ăn', 404);
    }

    return result.rows[0];
};

const createDish = async data => {
    validateDish(data);

    const result = await db.query(
        `INSERT INTO public.mon_an
            (ten, mo_ta, anh_url, loai, calo, canh_bao_di_ung)
         VALUES ($1, $2, $3, $4, $5, $6)
         RETURNING id, ten, mo_ta, anh_url, loai,
                   calo, canh_bao_di_ung, created_at`,
        [
            data.ten.trim(),
            data.mo_ta ?? null,
            data.anh_url ?? null,
            data.loai,
            data.calo === undefined || data.calo === null
                ? null
                : Number(data.calo),
            data.canh_bao_di_ung ?? null
        ]
    );

    return result.rows[0];
};

const updateDish = async (id, data) => {
    await getDishById(id);
    validateDish(data);

    const result = await db.query(
        `UPDATE public.mon_an
         SET ten = $1,
             mo_ta = $2,
             anh_url = $3,
             loai = $4,
             calo = $5,
             canh_bao_di_ung = $6
         WHERE id = $7
         RETURNING id, ten, mo_ta, anh_url, loai,
                   calo, canh_bao_di_ung, created_at`,
        [
            data.ten.trim(),
            data.mo_ta ?? null,
            data.anh_url ?? null,
            data.loai,
            data.calo === undefined || data.calo === null
                ? null
                : Number(data.calo),
            data.canh_bao_di_ung ?? null,
            Number(id)
        ]
    );

    return result.rows[0];
};

const deleteDish = async id => {
    const dish = await getDishById(id);

    const usage = await db.query(
        `SELECT
            EXISTS (
                SELECT 1
                FROM public.thuc_don_ngay
                WHERE mon_an_id = $1
            ) AS used_in_menu,
            EXISTS (
                SELECT 1
                FROM public.dinh_muc
                WHERE mon_an_id = $1
            ) AS used_in_norm`,
        [Number(id)]
    );

    if (usage.rows[0].used_in_menu || usage.rows[0].used_in_norm) {
        throw createError(
            'Không thể xóa món ăn đã được sử dụng trong thực đơn hoặc định mức',
            409
        );
    }

    await db.query(
        'DELETE FROM public.mon_an WHERE id = $1',
        [Number(id)]
    );

    return { id: Number(dish.id) };
};

module.exports = {
    getDishes,
    getDishById,
    createDish,
    updateDish,
    deleteDish
};
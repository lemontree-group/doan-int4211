const db = require('../config/db');

const createError = (message, statusCode = 400) => {
    const error = new Error(message);
    error.statusCode = statusCode;
    return error;
};

const isValidId = value =>
    Number.isSafeInteger(Number(value)) && Number(value) > 0;

const validateNorm = ({ mon_an_id, nguyen_lieu, so_gam_moi_suat }) => {
    if (!isValidId(mon_an_id)) {
        throw createError('Mã món ăn không hợp lệ');
    }

    if (
        typeof nguyen_lieu !== 'string' ||
        !nguyen_lieu.trim()
    ) {
        throw createError('Tên nguyên liệu không được để trống');
    }

    if (
        typeof so_gam_moi_suat === 'undefined' ||
        so_gam_moi_suat === null ||
        so_gam_moi_suat === '' ||
        !Number.isFinite(Number(so_gam_moi_suat)) ||
        Number(so_gam_moi_suat) <= 0
    ) {
        throw createError('Số gam mỗi suất phải là số lớn hơn 0');
    }
};

const getNorms = async ({ monAnId, loai, tuKhoa } = {}) => {
    const conditions = [];
    const values = [];

    if (monAnId !== undefined) {
        if (!isValidId(monAnId)) {
            throw createError('Mã món ăn không hợp lệ');
        }

        values.push(Number(monAnId));
        conditions.push(`dm.mon_an_id = $${values.length}`);
    }

    if (loai) {
        if (!['THUONG', 'CHAY'].includes(loai)) {
            throw createError('Loại món ăn phải là THUONG hoặc CHAY');
        }

        values.push(loai);
        conditions.push(`ma.loai = $${values.length}`);
    }

    if (tuKhoa) {
        values.push(`%${String(tuKhoa).trim()}%`);
        conditions.push(
            `(ma.ten ILIKE $${values.length}
              OR dm.nguyen_lieu ILIKE $${values.length})`
        );
    }

    const whereClause = conditions.length
        ? `WHERE ${conditions.join(' AND ')}`
        : '';

    const result = await db.query(
        `SELECT
            dm.mon_an_id,
            ma.ten AS ten_mon_an,
            ma.loai,
            dm.nguyen_lieu,
            dm.so_gam_moi_suat
         FROM public.dinh_muc dm
         JOIN public.mon_an ma
            ON ma.id = dm.mon_an_id
         ${whereClause}
         ORDER BY dm.mon_an_id, dm.nguyen_lieu`,
        values
    );

    return result.rows;
};

const getNormsByDishId = async monAnId => {
    if (!isValidId(monAnId)) {
        throw createError('Mã món ăn không hợp lệ');
    }

    const result = await db.query(
        `SELECT
            dm.mon_an_id,
            ma.ten AS ten_mon_an,
            ma.loai,
            dm.nguyen_lieu,
            dm.so_gam_moi_suat
         FROM public.dinh_muc dm
         JOIN public.mon_an ma
            ON ma.id = dm.mon_an_id
         WHERE dm.mon_an_id = $1
         ORDER BY dm.nguyen_lieu`,
        [Number(monAnId)]
    );

    if (!result.rows.length) {
        const dish = await db.query(
            'SELECT id FROM public.mon_an WHERE id = $1',
            [Number(monAnId)]
        );

        if (!dish.rows.length) {
            throw createError('Không tìm thấy món ăn', 404);
        }
    }

    return result.rows;
};

const createNorm = async data => {
    validateNorm(data);

    const dish = await db.query(
        'SELECT id FROM public.mon_an WHERE id = $1',
        [Number(data.mon_an_id)]
    );

    if (!dish.rows.length) {
        throw createError('Không tìm thấy món ăn', 404);
    }

    let result;

    try {
        result = await db.query(
            `INSERT INTO public.dinh_muc
                (mon_an_id, nguyen_lieu, so_gam_moi_suat)
             VALUES ($1, $2, $3)
             RETURNING mon_an_id, nguyen_lieu, so_gam_moi_suat`,
            [
                Number(data.mon_an_id),
                data.nguyen_lieu.trim(),
                Number(data.so_gam_moi_suat)
            ]
        );
    } catch (error) {
        if (error.code === '23505') {
            throw createError(
                'Nguyên liệu này đã tồn tại trong định mức của món ăn',
                409
            );
        }

        throw error;
    }

    return result.rows[0];
};

const updateNorm = async (monAnId, nguyenLieu, data) => {
    if (!isValidId(monAnId)) {
        throw createError('Mã món ăn không hợp lệ');
    }

    if (
        typeof nguyenLieu !== 'string' ||
        !nguyenLieu.trim()
    ) {
        throw createError('Tên nguyên liệu không hợp lệ');
    }

    const soGam = data?.so_gam_moi_suat;

    if (
        soGam === undefined ||
        soGam === null ||
        soGam === '' ||
        !Number.isFinite(Number(soGam)) ||
        Number(soGam) <= 0
    ) {
        throw createError('Số gam mỗi suất phải là số lớn hơn 0');
    }

    const result = await db.query(
        `UPDATE public.dinh_muc
         SET so_gam_moi_suat = $1
         WHERE mon_an_id = $2
           AND nguyen_lieu = $3
         RETURNING mon_an_id, nguyen_lieu, so_gam_moi_suat`,
        [
            Number(soGam),
            Number(monAnId),
            nguyenLieu.trim()
        ]
    );

    if (!result.rows.length) {
        throw createError('Không tìm thấy định mức', 404);
    }

    return result.rows[0];
};

const deleteNorm = async (monAnId, nguyenLieu) => {
    if (!isValidId(monAnId)) {
        throw createError('Mã món ăn không hợp lệ');
    }

    if (
        typeof nguyenLieu !== 'string' ||
        !nguyenLieu.trim()
    ) {
        throw createError('Tên nguyên liệu không hợp lệ');
    }

    const result = await db.query(
        `DELETE FROM public.dinh_muc
         WHERE mon_an_id = $1
           AND nguyen_lieu = $2
         RETURNING mon_an_id, nguyen_lieu, so_gam_moi_suat`,
        [Number(monAnId), nguyenLieu.trim()]
    );

    if (!result.rows.length) {
        throw createError('Không tìm thấy định mức', 404);
    }

    return result.rows[0];
};

module.exports = {
    getNorms,
    getNormsByDishId,
    createNorm,
    updateNorm,
    deleteNorm
};
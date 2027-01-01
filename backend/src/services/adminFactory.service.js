const db = require('../config/db');

const createError = (message, statusCode) => {
    const error = new Error(message);
    error.statusCode = statusCode;
    return error;
};

const isValidId = (id) =>
    /^\d+$/.test(String(id)) &&
    Number.isSafeInteger(Number(id)) &&
    Number(id) > 0;

const validateFactoryData = (data, defaults = {}) => {
    if (!data || typeof data !== 'object' || Array.isArray(data)) {
        throw createError('Dữ liệu nhà máy không hợp lệ', 400);
    }

    const ma_nha_may =
        data.ma_nha_may_code ??
        data.ma_nha_may ??
        defaults.ma_nha_may;
    const ten = data.ten ?? data.ten_nha_may ?? defaults.ten;
    const dia_chi = data.dia_chi ?? defaults.dia_chi;
    const so_ca = data.so_ca ?? data.soCa ?? defaults.so_ca ?? 3;
    const don_gia_suat =
        data.don_gia_suat ??
        defaults.don_gia_suat ??
        28000;

    if (
        typeof ma_nha_may !== 'string' ||
        !ma_nha_may.trim() ||
        ma_nha_may.trim().length > 20
    ) {
        throw createError('Mã nhà máy không hợp lệ (tối đa 20 ký tự)', 400);
    }

    if (
        typeof ten !== 'string' ||
        !ten.trim() ||
        ten.trim().length > 100
    ) {
        throw createError('Tên nhà máy không hợp lệ (tối đa 100 ký tự)', 400);
    }

    if (
        dia_chi !== undefined &&
        dia_chi !== null &&
        typeof dia_chi !== 'string'
    ) {
        throw createError('Địa chỉ không hợp lệ', 400);
    }

    const soCa = Number(so_ca);

    if (
        (typeof so_ca !== 'number' && typeof so_ca !== 'string') ||
        String(so_ca).trim() === '' ||
        !/^\d+$/.test(String(so_ca)) ||
        !Number.isSafeInteger(soCa) ||
        soCa < 1
    ) {
        throw createError('Số ca phải là số nguyên lớn hơn 0', 400);
    }

    const donGia = Number(don_gia_suat);

    if (
        don_gia_suat === undefined ||
        don_gia_suat === null ||
        !Number.isFinite(donGia) ||
        donGia <= 0
    ) {
        throw createError('Đơn giá suất ăn phải lớn hơn 0', 400);
    }

    return {
        ma_nha_may: ma_nha_may.trim(),
        ten: ten.trim(),
        dia_chi: dia_chi?.trim() || null,
        so_ca: soCa,
        don_gia_suat: donGia
    };
};

const FACTORY_FIELDS = `
    id,
    ma_nha_may,
    ten,
    dia_chi,
    so_ca,
    gio_khoa_so,
    don_gia_suat
`;

// Lấy danh sách nhà máy
const getFactories = async () => {
    const result = await db.query(
        `SELECT ${FACTORY_FIELDS}
         FROM public.nha_may
         ORDER BY id ASC`
    );

    return result.rows;
};

// Xem chi tiết nhà máy
const getFactoryById = async (id) => {
    if (!isValidId(id)) {
        throw createError('ID nhà máy không hợp lệ', 400);
    }

    const result = await db.query(
        `SELECT ${FACTORY_FIELDS}
         FROM public.nha_may
         WHERE id = $1`,
        [Number(id)]
    );

    if (result.rows.length === 0) {
        throw createError('Không tìm thấy nhà máy', 404);
    }

    return result.rows[0];
};

// Tạo nhà máy
const createFactory = async (data) => {
    const factory = validateFactoryData(data);

    try {
        const result = await db.query(
            `INSERT INTO public.nha_may (
                ma_nha_may,
                ten,
                dia_chi,
                so_ca,
                gio_khoa_so,
                don_gia_suat
            )
            VALUES ($1, $2, $3, $4, TIME '16:00:00', $5)
            RETURNING ${FACTORY_FIELDS}`,
            [
                factory.ma_nha_may,
                factory.ten,
                factory.dia_chi,
                factory.so_ca,
                factory.don_gia_suat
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
        throw createError('ID nhà máy không hợp lệ', 400);
    }

    const current = await getFactoryById(id);
    const factory = validateFactoryData(data, current);

    try {
        const result = await db.query(
            `UPDATE public.nha_may
             SET ma_nha_may = $1,
                 ten = $2,
                 dia_chi = $3,
                 so_ca = $4,
                 gio_khoa_so = TIME '16:00:00',
                 don_gia_suat = $5
             WHERE id = $6
             RETURNING ${FACTORY_FIELDS}`,
            [
                factory.ma_nha_may,
                factory.ten,
                factory.dia_chi,
                factory.so_ca,
                factory.don_gia_suat,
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
        throw createError('ID nhà máy không hợp lệ', 400);
    }

    const client = await db.pool.connect();
    let transactionStarted = false;

    try {
        await client.query('BEGIN');
        transactionStarted = true;

        const factoryResult = await client.query(
            `SELECT id
             FROM public.nha_may
             WHERE id = $1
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
                table: 'thuc_don_ngay',
                message: 'Không thể xóa nhà máy đang có thực đơn'
            },
            {
                table: 'ca_an_nha_may',
                message: 'Không thể xóa nhà máy đang có ca ăn'
            },
            {
                table: 'phan_anh',
                message: 'Không thể xóa nhà máy đang có phản ánh'
            }
        ];

        for (const item of referenceChecks) {
            const result = await client.query(
                `SELECT 1
                 FROM public.${item.table}
                 WHERE nha_may_id = $1
                 LIMIT 1`,
                [Number(id)]
            );

            if (result.rows.length > 0) {
                throw createError(item.message, 409);
            }
        }

        await client.query(
            `DELETE FROM public.nha_may
             WHERE id = $1`,
            [Number(id)]
        );

        await client.query('COMMIT');
        transactionStarted = false;

        return { id: Number(id) };
    } catch (error) {
        if (transactionStarted) {
            await client.query('ROLLBACK');
        }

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
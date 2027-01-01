
const db = require('../config/db');

const createError = (message, statusCode = 400) => {
    const error = new Error(message);
    error.statusCode = statusCode;
    return error;
};
const handleDatabaseError = (error) => {
    if (error.code === '23505') {
        throw createError('Số ca này đã tồn tại trong nhà máy', 409);
    }

    throw error;
};

const isValidId = value =>
    /^\d+$/.test(String(value)) &&
    Number.isSafeInteger(Number(value)) &&
    Number(value) > 0;

const validateShift = (data) => {
    if (
        !data ||
        typeof data !== 'object' ||
        Array.isArray(data)
    ) {
        throw createError('Dữ liệu ca ăn không hợp lệ');
    }

    const { so_ca, gio_bat_dau, gio_ket_thuc } = data;

    if (
        (
            typeof so_ca !== 'number' &&
            typeof so_ca !== 'string'
        ) ||
        String(so_ca).trim() === '' ||
        !/^\d+$/.test(String(so_ca)) ||
        !Number.isSafeInteger(Number(so_ca)) ||
        Number(so_ca) < 1
    ) {
        throw createError('Số ca phải là số nguyên lớn hơn hoặc bằng 1');
    }

    const timeRegex = /^([01]\d|2[0-3]):[0-5]\d(:[0-5]\d)?$/;

    if (
        typeof gio_bat_dau !== 'string' ||
        typeof gio_ket_thuc !== 'string' ||
        !timeRegex.test(gio_bat_dau) ||
        !timeRegex.test(gio_ket_thuc)
    ) {
        throw createError('Giờ bắt đầu hoặc kết thúc không hợp lệ');
    }

    const normalizeTime = time =>
        time.length === 5 ? `${time}:00` : time;

    if (
        normalizeTime(gio_bat_dau) >= normalizeTime(gio_ket_thuc)
    ) {
        throw createError('Giờ kết thúc phải lớn hơn giờ bắt đầu');
    }
};


const getFactoryScope = (user, requestedFactoryId) => {
    if (user.vai_tro === 'QUAN_TRI_HE_THONG') {
        if (!isValidId(requestedFactoryId)) {
            throw createError('Vui lòng cung cấp mã nhà máy hợp lệ');
        }

        return Number(requestedFactoryId);
    }

    if (user.vai_tro === 'QUAN_LY_NHA_MAY') {
        if (!isValidId(user.nha_may_id)) {
            throw createError('Tài khoản chưa được phân công nhà máy', 403);
        }

        if (
            requestedFactoryId &&
            Number(requestedFactoryId) !== Number(user.nha_may_id)
        ) {
            throw createError('Bạn không có quyền quản lý nhà máy này', 403);
        }

        return Number(user.nha_may_id);
    }

    throw createError('Không có quyền thực hiện chức năng này', 403);
};

// Danh sách ca ăn.
const getShifts = async (user, requestedFactoryId) => {
    const factoryId = getFactoryScope(user, requestedFactoryId);

    const result = await db.query(
        `SELECT id, nha_may_id, so_ca, gio_bat_dau, gio_ket_thuc
         FROM public.ca_an_nha_may
         WHERE nha_may_id = $1
         ORDER BY so_ca`,
        [factoryId]
    );

    return result.rows;
};

// Chi tiết ca ăn.
const getShiftById = async (id, user) => {
    if (!isValidId(id)) {
        throw createError('Mã ca ăn không hợp lệ');
    }

    const result = await db.query(
        `SELECT id, nha_may_id, so_ca, gio_bat_dau, gio_ket_thuc
         FROM public.ca_an_nha_may
         WHERE id = $1`,
        [Number(id)]
    );

    if (!result.rows.length) {
        throw createError('Không tìm thấy ca ăn', 404);
    }

    const shift = result.rows[0];
    const factoryId = getFactoryScope(user, shift.nha_may_id);

    if (factoryId !== Number(shift.nha_may_id)) {
        throw createError('Bạn không có quyền truy cập ca ăn này', 403);
    }

    return shift;
};

// Tạo ca ăn.
const createShift = async (data, user) => {
    validateShift(data);
    const factoryId = getFactoryScope(user, data.nha_may_id);

    try {
        const result = await db.query(
            `INSERT INTO public.ca_an_nha_may
            (nha_may_id, so_ca, gio_bat_dau, gio_ket_thuc)
         VALUES ($1, $2, $3, $4)
         RETURNING id, nha_may_id, so_ca, gio_bat_dau, gio_ket_thuc`,
            [
                factoryId,
                Number(data.so_ca),
                data.gio_bat_dau,
                data.gio_ket_thuc
            ]
        );

        return result.rows[0];
    } catch (error) {
        handleDatabaseError(error);
    }
};

// Cập nhật ca ăn.
const updateShift = async (id, data, user) => {
    const current = await getShiftById(id, user);

    validateShift(data);

    try {
        const result = await db.query(
            `UPDATE public.ca_an_nha_may
         SET so_ca = $1,
             gio_bat_dau = $2,
             gio_ket_thuc = $3
         WHERE id = $4
           AND nha_may_id = $5
         RETURNING id, nha_may_id, so_ca, gio_bat_dau, gio_ket_thuc`,
            [
                Number(data.so_ca),
                data.gio_bat_dau,
                data.gio_ket_thuc,
                Number(id),
                Number(current.nha_may_id)
            ]
        );

        return result.rows[0];
    } catch (error) {
        handleDatabaseError(error);
    }
};

// Xóa ca ăn.
const deleteShift = async (id, user) => {
    const current = await getShiftById(id, user);

    await db.query(
        `DELETE FROM public.ca_an_nha_may
         WHERE id = $1 AND nha_may_id = $2`,
        [Number(id), Number(current.nha_may_id)]
    );

    return { id: Number(id) };
};

module.exports = {
    getShifts,
    getShiftById,
    createShift,
    updateShift,
    deleteShift
};
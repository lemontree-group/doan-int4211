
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

const isValidDate = (value) => {
    if (typeof value !== 'string' ||
        !/^\d{4}-\d{2}-\d{2}$/.test(value)) {
        return false;
    }

    const date = new Date(`${value}T00:00:00Z`);

    return !Number.isNaN(date.getTime()) &&
        date.toISOString().slice(0, 10) === value;
};

const validateDateRange = (tuNgay, denNgay) => {
    if (
        (tuNgay && !isValidDate(tuNgay)) ||
        (denNgay && !isValidDate(denNgay))
    ) {
        throw createError('Khoảng ngày không hợp lệ', 400);
    }

    if (tuNgay && denNgay && tuNgay > denNgay) {
        throw createError(
            'Ngày bắt đầu không được lớn hơn ngày kết thúc',
            400
        );
    }
};

// Xác định phạm vi nhà máy từ JWT.
const getFactoryScope = (user) => {
    if (user.vai_tro === 'QUAN_LY_NHA_MAY') {
        if (!isValidId(user.nha_may_id)) {
            throw createError(
                'Tài khoản chưa được gán nhà máy hợp lệ',
                403
            );
        }

        return Number(user.nha_may_id);
    }

    if (user.vai_tro === 'QUAN_TRI_HE_THONG') {
        return null;
    }

    throw createError('Không có quyền quản lý thực đơn', 403);
};

// Kiểm tra dữ liệu món trong yêu cầu tạo thực đơn.
const validateMenuData = (data) => {
    const ngay = data?.ngay ?? data?.ngay_ap_dung;

    if (
        !data ||
        typeof data !== 'object' ||
        Array.isArray(data) ||
        !isValidDate(ngay)
    ) {
        throw createError('Ngày thực đơn không hợp lệ', 400);
    }

    if (!Array.isArray(data.cac_mon) || data.cac_mon.length === 0) {
        throw createError(
            'Thực đơn phải có ít nhất một món ăn',
            400
        );
    }

    if (
        data.da_khoa !== undefined &&
        typeof data.da_khoa !== 'boolean'
    ) {
        throw createError('Trạng thái khóa không hợp lệ', 400);
    }

    const seen = new Set();

    for (const item of data.cac_mon) {
        if (!item || !isValidId(item.mon_an_id)) {
            throw createError('Mã món ăn không hợp lệ', 400);
        }

        const id = Number(item.mon_an_id);

        if (seen.has(id)) {
            throw createError(
                'Món ăn bị trùng trong thực đơn',
                400
            );
        }

        seen.add(id);

        if (
            item.gioi_han_suat !== undefined &&
            item.gioi_han_suat !== null &&
            (
                !Number.isSafeInteger(Number(item.gioi_han_suat)) ||
                Number(item.gioi_han_suat) <= 0
            )
        ) {
            throw createError(
                'Giới hạn suất phải là số nguyên dương hoặc null',
                400
            );
        }
    }
};

// Kiểm tra nhà máy tồn tại.
const validateFactory = async (client, nhaMayId) => {
    const result = await client.query(
        `SELECT id
         FROM public.nha_may
         WHERE id = $1`,
        [nhaMayId]
    );

    if (result.rows.length === 0) {
        throw createError('Nhà máy không tồn tại', 404);
    }
};

// Kiểm tra các món ăn tồn tại.
const validateDishes = async (client, cacMon) => {
    const ids = cacMon.map(item => Number(item.mon_an_id));

    const result = await client.query(
        `SELECT id
         FROM public.mon_an
         WHERE id = ANY($1::bigint[])`,
        [ids]
    );

    if (result.rows.length !== ids.length) {
        throw createError('Có món ăn không tồn tại', 400);
    }
};

// Truy vấn dữ liệu thực đơn dùng chung.
const menuSelectSql = `
    SELECT
        td.id AS thuc_don_ngay_id,
        TO_CHAR(td.ngay, 'YYYY-MM-DD') AS ngay,
        td.nha_may_id,
        nm.ma_nha_may,
        nm.ten AS ten_nha_may,
        nm.gio_khoa_so,
        nm.don_gia_suat,
        td.mon_an_id,
        td.da_khoa,
        td.gioi_han_suat,

        ma.ten AS ten_mon,
        ma.loai AS loai_mon,
        ma.mo_ta,
        ma.anh_url,
        ma.canh_bao_di_ung,

        COALESCE(
            (
                SELECT STRING_AGG(
                    d.nguyen_lieu || ': ' ||
                    d.so_gam_moi_suat::text || 'g',
                    ', ' ORDER BY d.nguyen_lieu
                )
                FROM public.dinh_muc d
                WHERE d.mon_an_id = ma.id
            ),
            ''
        ) AS nguyen_lieu

    FROM public.thuc_don_ngay td
    JOIN public.nha_may nm
        ON nm.id = td.nha_may_id
    JOIN public.mon_an ma
        ON ma.id = td.mon_an_id
`;

// Lấy danh sách thực đơn quản trị.
const getMenus = async (user, filters = {}) => {
    const factoryScope = getFactoryScope(user);

    let selectedFactory = factoryScope;

    if (
        user.vai_tro === 'QUAN_TRI_HE_THONG' &&
        filters.ma_nha_may
    ) {
        if (!isValidId(filters.ma_nha_may)) {
            throw createError('Mã nhà máy không hợp lệ', 400);
        }

        selectedFactory = Number(filters.ma_nha_may);
    }

    const { tuNgay, denNgay } = filters;

    validateDateRange(tuNgay, denNgay);

    const result = await db.query(
        `${menuSelectSql}
         WHERE ($1::bigint IS NULL OR td.nha_may_id = $1)
           AND ($2::date IS NULL OR td.ngay >= $2)
           AND ($3::date IS NULL OR td.ngay <= $3)
         ORDER BY td.ngay DESC, nm.id, ma.loai, ma.ten`,
        [
            selectedFactory,
            tuNgay || null,
            denNgay || null
        ]
    );

    const menusMap = new Map();

    for (const row of result.rows) {
        const key = `${row.nha_may_id}-${row.ngay}`;

        if (!menusMap.has(key)) {
            menusMap.set(key, {
                nha_may_id: row.nha_may_id,
                ma_nha_may: row.ma_nha_may,
                ten_nha_may: row.ten_nha_may,
                ngay: row.ngay,
                ngay_ap_dung: row.ngay,
                gio_khoa_so: row.gio_khoa_so,
                thoi_diem_chot: row.gio_khoa_so,
                don_gia_suat: row.don_gia_suat,
                cac_loai_suat: {
                    THUONG: [],
                    CHAY: []
                }
            });
        }

        const menu = menusMap.get(key);

        if (!menu.cac_loai_suat[row.loai_mon]) {
            continue;
        }

        menu.cac_loai_suat[row.loai_mon].push({
            thuc_don_ngay_id: row.thuc_don_ngay_id,
            mon_an_id: row.mon_an_id,
            ten_mon: row.ten_mon,
            mo_ta: row.mo_ta,
            anh_url: row.anh_url,
            nguyen_lieu: row.nguyen_lieu,
            canh_bao_di_ung: row.canh_bao_di_ung,
            da_khoa: row.da_khoa,
            gioi_han_suat: row.gioi_han_suat
        });
    }

    return Array.from(menusMap.values());
};

// Xem chi tiết một dòng thực đơn.
const getMenuById = async (id, user) => {
    if (!isValidId(id)) {
        throw createError('Mã thực đơn không hợp lệ', 400);
    }

    const factoryScope = getFactoryScope(user);

    const result = await db.query(
        `${menuSelectSql}
         WHERE td.id = $1
           AND ($2::bigint IS NULL OR td.nha_may_id = $2)`,
        [Number(id), factoryScope]
    );

    if (result.rows.length === 0) {
        throw createError('Không tìm thấy thực đơn', 404);
    }

    return result.rows[0];
};

// Tạo thực đơn cho một ngày, gồm nhiều món.
const createMenu = async (data, user) => {
    validateMenuData(data);

    const factoryScope = getFactoryScope(user);
    const ngay = data.ngay ?? data.ngay_ap_dung;

    const nhaMayId = factoryScope ??
        (isValidId(data.nha_may_id)
            ? Number(data.nha_may_id)
            : null);

    if (!nhaMayId) {
        throw createError('Mã nhà máy không hợp lệ', 400);
    }

    const client = await db.pool.connect();

    try {
        await client.query('BEGIN');

        await validateFactory(client, nhaMayId);
        await validateDishes(client, data.cac_mon);

        const inserted = [];

        for (const item of data.cac_mon) {
            const result = await client.query(
                `INSERT INTO public.thuc_don_ngay (
                    ngay,
                    nha_may_id,
                    mon_an_id,
                    gioi_han_suat,
                    da_khoa
                )
                VALUES ($1, $2, $3, $4, $5)
                RETURNING id AS thuc_don_ngay_id`,
                [
                    ngay,
                    nhaMayId,
                    Number(item.mon_an_id),
                    item.gioi_han_suat ?? null,
                    data.da_khoa ?? false
                ]
            );

            inserted.push(result.rows[0]);
        }

        await client.query('COMMIT');

        return {
            nha_may_id: nhaMayId,
            ngay,
            cac_mon: inserted
        };
    } catch (error) {
        await client.query('ROLLBACK');

        if (error.code === '23505') {
            throw createError(
                'Nhà máy đã có món này trong thực đơn ngày đã chọn',
                409
            );
        }

        if (error.code === '23503') {
            throw createError(
                'Nhà máy hoặc món ăn không tồn tại',
                400
            );
        }

        throw error;
    } finally {
        client.release();
    }
};

// Cập nhật giới hạn suất hoặc trạng thái khóa.
const updateMenu = async (id, data, user) => {
    if (!isValidId(id)) {
        throw createError('Mã thực đơn không hợp lệ', 400);
    }

    if (
        !data ||
        (
            data.gioi_han_suat === undefined &&
            data.da_khoa === undefined
        )
    ) {
        throw createError(
            'Không có thông tin cần cập nhật',
            400
        );
    }

    if (
        data.gioi_han_suat !== undefined &&
        data.gioi_han_suat !== null &&
        (
            !Number.isSafeInteger(Number(data.gioi_han_suat)) ||
            Number(data.gioi_han_suat) <= 0
        )
    ) {
        throw createError(
            'Giới hạn suất phải là số nguyên dương hoặc null',
            400
        );
    }

    if (
        data.da_khoa !== undefined &&
        typeof data.da_khoa !== 'boolean'
    ) {
        throw createError('Trạng thái khóa không hợp lệ', 400);
    }

    const factoryScope = getFactoryScope(user);
    const client = await db.pool.connect();

    try {
        await client.query('BEGIN');

        const identityResult = await client.query(
            `SELECT id, nha_may_id, ngay
             FROM public.thuc_don_ngay
             WHERE id = $1
               AND ($2::bigint IS NULL OR nha_may_id = $2)`,
            [Number(id), factoryScope]
        );

        if (identityResult.rows.length === 0) {
            throw createError('Không tìm thấy thực đơn', 404);
        }

        const identity = identityResult.rows[0];

        // Tuần tự hóa thao tác xóa với đăng ký suất ăn.
        await client.query(
            `SELECT public.fn_lock_meal_capacity($1, $2::date)`,
            [identity.nha_may_id, identity.ngay]
        );

        // Khóa dòng thực đơn sau khi đã lấy advisory lock.
        const menuResult = await client.query(
            `SELECT id, gioi_han_suat, da_khoa
            FROM public.thuc_don_ngay
            WHERE id = $1
                AND ($2::bigint IS NULL OR nha_may_id = $2)
            FOR UPDATE`,
            [Number(id), factoryScope]
        );

        if (menuResult.rows.length === 0) {
            throw createError('Không tìm thấy thực đơn', 404);
        }

        const current = menuResult.rows[0];

        if (data.gioi_han_suat !== undefined) {
            const countResult = await client.query(
                `SELECT COUNT(DISTINCT dk.id)::int AS so_suat
                 FROM public.chi_tiet_dang_ky_suat ct
                 JOIN public.dang_ky_suat dk
                     ON dk.id = ct.dang_ky_suat_id
                 WHERE ct.thuc_don_ngay_id = $1
                   AND dk.trang_thai IN ('DANG_KY', 'DA_NHAN')`,
                [Number(id)]
            );

            const registeredCount = countResult.rows[0].so_suat;
            const newLimit = data.gioi_han_suat === null
                ? null
                : Number(data.gioi_han_suat);

            if (
                newLimit !== null &&
                newLimit < registeredCount
            ) {
                throw createError(
                    `Giới hạn mới không được thấp hơn ${registeredCount} suất đã đăng ký`,
                    409
                );
            }

            await client.query(
                `UPDATE public.thuc_don_ngay
                 SET gioi_han_suat = $1
                 WHERE id = $2`,
                [newLimit, Number(id)]
            );
        }

        if (data.da_khoa !== undefined) {
            await client.query(
                `UPDATE public.thuc_don_ngay
                 SET da_khoa = $1
                 WHERE id = $2`,
                [data.da_khoa, Number(id)]
            );
        }

        await client.query('COMMIT');

        return {
            thuc_don_ngay_id: Number(id),
            gioi_han_suat:
                data.gioi_han_suat !== undefined
                    ? data.gioi_han_suat
                    : current.gioi_han_suat,
            da_khoa:
                data.da_khoa !== undefined
                    ? data.da_khoa
                    : current.da_khoa
        };
    } catch (error) {
        await client.query('ROLLBACK');
        throw error;
    } finally {
        client.release();
    }
};

// Xóa dòng thực đơn nếu chưa từng có đăng ký tham chiếu.
const deleteMenu = async (id, user) => {
    if (!isValidId(id)) {
        throw createError('Mã thực đơn không hợp lệ', 400);
    }

    const factoryScope = getFactoryScope(user);
    const client = await db.pool.connect();

    try {
        await client.query('BEGIN');

        // Đọc thông tin thực đơn trước, chưa khóa dòng.
        const identityResult = await client.query(
            `SELECT id, nha_may_id, ngay
             FROM public.thuc_don_ngay
             WHERE id = $1
               AND ($2::bigint IS NULL OR nha_may_id = $2)`,
            [Number(id), factoryScope]
        );

        if (identityResult.rows.length === 0) {
            throw createError('Không tìm thấy thực đơn', 404);
        }

        const identity = identityResult.rows[0];

        // Lấy khóa sức chứa trước khi khóa dòng thực đơn.
        await client.query(
            `SELECT public.fn_lock_meal_capacity($1, $2::date)`,
            [identity.nha_may_id, identity.ngay]
        );

        // Khóa dòng thực đơn sau khi đã lấy advisory lock.
        const menuResult = await client.query(
            `SELECT id
             FROM public.thuc_don_ngay
             WHERE id = $1
               AND ($2::bigint IS NULL OR nha_may_id = $2)
             FOR UPDATE`,
            [Number(id), factoryScope]
        );

        if (menuResult.rows.length === 0) {
            throw createError('Không tìm thấy thực đơn', 404);
        }

        const registrationResult = await client.query(
            `SELECT 1
             FROM public.chi_tiet_dang_ky_suat
             WHERE thuc_don_ngay_id = $1
             LIMIT 1`,
            [Number(id)]
        );

        if (registrationResult.rows.length > 0) {
            throw createError(
                'Không thể xóa món đã từng được đăng ký',
                409
            );
        }

        await client.query(
            `DELETE FROM public.thuc_don_ngay
             WHERE id = $1`,
            [Number(id)]
        );

        await client.query('COMMIT');

        return {
            thuc_don_ngay_id: Number(id)
        };
    } catch (error) {
        await client.query('ROLLBACK');

        if (error.code === '23503') {
            throw createError(
                'Không thể xóa món vì dữ liệu đang được tham chiếu',
                409
            );
        }

        throw error;
    } finally {
        client.release();
    }
};

module.exports = {
    getMenus,
    getMenuById,
    createMenu,
    updateMenu,
    deleteMenu
};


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

// Xác định phạm vi nhà máy
const getFactoryScope = (user) => {
    if (user.vai_tro === 'QUAN_LY_NHA_MAY') {
        if (!isValidId(user.ma_nha_may)) {
            throw createError(
                'Tài khoản chưa được gán nhà máy',
                403
            );
        }

        return Number(user.ma_nha_may);
    }

    return null;
};

// Kiểm tra dữ liệu thực đơn
const validateMenuData = (data) => {
    const {
        ngay_ap_dung,
        thoi_diem_chot,
        cac_mon
    } = data;

    if (
        !ngay_ap_dung ||
        !/^\d{4}-\d{2}-\d{2}$/.test(ngay_ap_dung) ||
        Number.isNaN(Date.parse(`${ngay_ap_dung}T00:00:00Z`)) ||
        new Date(`${ngay_ap_dung}T00:00:00Z`).toISOString().slice(0, 10) !== ngay_ap_dung
    ) {
        throw createError('Ngày áp dụng không hợp lệ', 400);
    }

    if (
        !thoi_diem_chot ||
        Number.isNaN(Date.parse(thoi_diem_chot))
    ) {
        throw createError('Thời điểm chốt không hợp lệ', 400);
    }

    if (!Array.isArray(cac_mon) || cac_mon.length === 0) {
        throw createError(
            'Thực đơn phải có ít nhất một món ăn',
            400
        );
    }

    const seen = new Set();

    for (const item of cac_mon) {
        if (
            !isValidId(item.ma_mon) ||
            !['THUONG', 'CHAY'].includes(item.loai_suat)
        ) {
            throw createError('Thông tin món ăn không hợp lệ', 400);
        }

        const key = `${item.ma_mon}-${item.loai_suat}`;

        if (seen.has(key)) {
            throw createError(
                'Món ăn bị trùng trong cùng loại suất',
                400
            );
        }

        seen.add(key);
    }
};

// Kiểm tra món ăn tồn tại
const validateDishes = async (client, cacMon) => {
    const ids = [...new Set(cacMon.map(item => Number(item.ma_mon)))];

    const result = await client.query(
        `SELECT ma_mon FROM public.mon_an WHERE ma_mon = ANY($1::int[])`,
        [ids]
    );

    if (result.rows.length !== ids.length) {
        throw createError('Có món ăn không tồn tại', 400);
    }
};

// Thêm các món ăn vào thực đơn
const insertMenuDishes = async (client, maMenu, cacMon) => {
    for (const item of cacMon) {
        await client.query(
            `INSERT INTO public.menu_mon_an
                (ma_menu, ma_mon, loai_suat)
             VALUES ($1, $2, $3)`,
            [maMenu, item.ma_mon, item.loai_suat]
        );
    }
};

// Lấy danh sách thực đơn quản trị
const getMenus = async (user, filters = {}) => {
    const maNhaMay = getFactoryScope(user);

    let selectedFactory = maNhaMay;

    if (user.vai_tro === 'QUAN_TRI_HE_THONG') {
        if (filters.ma_nha_may) {
            if (!isValidId(filters.ma_nha_may)) {
                throw createError('Mã nhà máy không hợp lệ', 400);
            }

            selectedFactory = Number(filters.ma_nha_may);
        }
    }

    const { tuNgay, denNgay } = filters;

    const validateDate = (date) =>
        !date ||
        (
            /^\d{4}-\d{2}-\d{2}$/.test(date) &&
            !Number.isNaN(Date.parse(`${date}T00:00:00Z`)) &&
            new Date(`${date}T00:00:00Z`)
                .toISOString()
                .slice(0, 10) === date
        );

    if (!validateDate(tuNgay) || !validateDate(denNgay)) {
        throw createError('Khoảng ngày không hợp lệ', 400);
    }

    if (tuNgay && denNgay && tuNgay > denNgay) {
        throw createError(
            'Ngày bắt đầu không được lớn hơn ngày kết thúc',
            400
        );
    }

    const result = await db.query(
        `SELECT
            mn.ma_menu,
            mn.ma_nha_may,
            nm.ma_nha_may_code,
            nm.ten_nha_may,
            TO_CHAR(mn.ngay_ap_dung, 'YYYY-MM-DD') AS ngay_ap_dung,
            mn.thoi_diem_chot,
            mn.ghi_chu,
            mma.loai_suat,
            ma.ma_mon,
            ma.ten_mon,
            ma.mo_ta,
            ma.gia,
            ma.anh_url,
            ma.nguyen_lieu,
            ma.canh_bao_di_ung
         FROM public.menu mn
         JOIN public.nha_may nm
            ON mn.ma_nha_may = nm.ma_nha_may
         LEFT JOIN public.menu_mon_an mma
            ON mn.ma_menu = mma.ma_menu
         LEFT JOIN public.mon_an ma
            ON mma.ma_mon = ma.ma_mon
         WHERE ($1::int IS NULL OR mn.ma_nha_may = $1)
           AND ($2::date IS NULL OR mn.ngay_ap_dung >= $2)
           AND ($3::date IS NULL OR mn.ngay_ap_dung <= $3)
         ORDER BY mn.ngay_ap_dung DESC, mn.ma_menu DESC`,
        [
            selectedFactory,
            tuNgay || null,
            denNgay || null
        ]
    );

    const menusMap = new Map();

    for (const row of result.rows) {
        if (!menusMap.has(row.ma_menu)) {
            menusMap.set(row.ma_menu, {
                ma_menu: row.ma_menu,
                ma_nha_may: row.ma_nha_may,
                ma_nha_may_code: row.ma_nha_may_code,
                ten_nha_may: row.ten_nha_may,
                ngay_ap_dung: row.ngay_ap_dung,
                thoi_diem_chot: row.thoi_diem_chot,
                ghi_chu: row.ghi_chu,
                cac_loai_suat: {}
            });
        }

        if (row.ma_mon !== null) {
            const menu = menusMap.get(row.ma_menu);

            if (!menu.cac_loai_suat[row.loai_suat]) {
                menu.cac_loai_suat[row.loai_suat] = [];
            }

            menu.cac_loai_suat[row.loai_suat].push({
                ma_mon: row.ma_mon,
                ten_mon: row.ten_mon,
                mo_ta: row.mo_ta,
                gia: row.gia,
                anh_url: row.anh_url,
                nguyen_lieu: row.nguyen_lieu,
                canh_bao_di_ung: row.canh_bao_di_ung
            });
        }
    }

    return Array.from(menusMap.values());
};

// Xem chi tiết thực đơn
const getMenuById = async (id, user) => {
    if (!isValidId(id)) {
        throw createError('Mã thực đơn không hợp lệ', 400);
    }

    const maNhaMay = getFactoryScope(user);

    const result = await db.query(
        `SELECT
            mn.ma_menu,
            mn.ma_nha_may,
            nm.ma_nha_may_code,
            nm.ten_nha_may,
            TO_CHAR(mn.ngay_ap_dung, 'YYYY-MM-DD') AS ngay_ap_dung,
            mn.thoi_diem_chot,
            mn.ghi_chu,
            mma.loai_suat,
            ma.ma_mon,
            ma.ten_mon,
            ma.mo_ta,
            ma.gia,
            ma.anh_url,
            ma.nguyen_lieu,
            ma.canh_bao_di_ung
         FROM public.menu mn
         JOIN public.nha_may nm
            ON mn.ma_nha_may = nm.ma_nha_may
         LEFT JOIN public.menu_mon_an mma
            ON mn.ma_menu = mma.ma_menu
         LEFT JOIN public.mon_an ma
            ON mma.ma_mon = ma.ma_mon
         WHERE mn.ma_menu = $1
           AND ($2::int IS NULL OR mn.ma_nha_may = $2)
         ORDER BY mma.loai_suat, ma.ten_mon`,
        [Number(id), maNhaMay]
    );

    if (result.rows.length === 0) {
        throw createError('Không tìm thấy thực đơn', 404);
    }

    const row = result.rows[0];

    const menu = {
        ma_menu: row.ma_menu,
        ma_nha_may: row.ma_nha_may,
        ma_nha_may_code: row.ma_nha_may_code,
        ten_nha_may: row.ten_nha_may,
        ngay_ap_dung: row.ngay_ap_dung,
        thoi_diem_chot: row.thoi_diem_chot,
        ghi_chu: row.ghi_chu,
        cac_loai_suat: {}
    };

    for (const item of result.rows) {
        if (item.ma_mon === null) continue;

        if (!menu.cac_loai_suat[item.loai_suat]) {
            menu.cac_loai_suat[item.loai_suat] = [];
        }

        menu.cac_loai_suat[item.loai_suat].push({
            ma_mon: item.ma_mon,
            ten_mon: item.ten_mon,
            mo_ta: item.mo_ta,
            gia: item.gia,
            anh_url: item.anh_url,
            nguyen_lieu: item.nguyen_lieu,
            canh_bao_di_ung: item.canh_bao_di_ung
        });
    }

    return menu;
};

// Tạo thực đơn
const createMenu = async (data, user) => {
    validateMenuData(data);

    const maNhaMay = getFactoryScope(user) ?? data.ma_nha_may;

    if (!isValidId(maNhaMay)) {
        throw createError('Mã nhà máy không hợp lệ', 400);
    }

    const client = await db.pool.connect();

    try {
        await client.query('BEGIN');

        await validateDishes(client, data.cac_mon);

        const result = await client.query(
            `INSERT INTO public.menu
                (ma_nha_may, ngay_ap_dung, thoi_diem_chot, ghi_chu)
             VALUES ($1, $2, $3, $4)
             RETURNING ma_menu`,
            [
                maNhaMay,
                data.ngay_ap_dung,
                data.thoi_diem_chot,
                data.ghi_chu || null
            ]
        );

        const maMenu = result.rows[0].ma_menu;

        await insertMenuDishes(client, maMenu, data.cac_mon);

        await client.query('COMMIT');

        return { ma_menu: maMenu };
    } catch (error) {
        await client.query('ROLLBACK');

        if (error.code === '23505') {
            throw createError(
                'Nhà máy đã có thực đơn cho ngày này',
                409
            );
        }

        if (error.code === '23503') {
            throw createError('Nhà máy hoặc món ăn không tồn tại', 400);
        }

        throw error;
    } finally {
        client.release();
    }
};

// Cập nhật thực đơn
const updateMenu = async (id, data, user) => {
    if (!isValidId(id)) {
        throw createError('Mã thực đơn không hợp lệ', 400);
    }

    validateMenuData(data);

    const maNhaMay = getFactoryScope(user);
    const client = await db.pool.connect();

    try {
        await client.query('BEGIN');

        const menuResult = await client.query(
            `SELECT ma_menu, ma_nha_may
             FROM public.menu
             WHERE ma_menu = $1
               AND ($2::int IS NULL OR ma_nha_may = $2)
             FOR UPDATE`,
            [id, maNhaMay]
        );

        if (menuResult.rows.length === 0) {
            throw createError('Không tìm thấy thực đơn', 404);
        }

        const registrationResult = await client.query(
            `SELECT 1
             FROM public.dang_ky_suat_an
             WHERE ma_menu = $1
             LIMIT 1`,
            [id]
        );

        if (registrationResult.rows.length > 0) {
            throw createError(
                'Không thể sửa thực đơn đã có đăng ký suất ăn',
                409
            );
        }

        await validateDishes(client, data.cac_mon);

        await client.query(
            `UPDATE public.menu
             SET ngay_ap_dung = $1,
                 thoi_diem_chot = $2,
                 ghi_chu = $3
             WHERE ma_menu = $4`,
            [
                data.ngay_ap_dung,
                data.thoi_diem_chot,
                data.ghi_chu || null,
                id
            ]
        );

        await client.query(
            `DELETE FROM public.menu_mon_an
             WHERE ma_menu = $1`,
            [id]
        );

        await insertMenuDishes(client, id, data.cac_mon);

        await client.query('COMMIT');

        return { ma_menu: Number(id) };
    } catch (error) {
        await client.query('ROLLBACK');

        if (error.code === '23505') {
            throw createError(
                'Nhà máy đã có thực đơn cho ngày này',
                409
            );
        }

        throw error;
    } finally {
        client.release();
    }
};

// Xóa thực đơn
const deleteMenu = async (id, user) => {
    if (!isValidId(id)) {
        throw createError('Mã thực đơn không hợp lệ', 400);
    }

    const maNhaMay = getFactoryScope(user);
    const client = await db.pool.connect();

    try {
        await client.query('BEGIN');

        const menuResult = await client.query(
            `SELECT ma_menu
             FROM public.menu
             WHERE ma_menu = $1
               AND ($2::int IS NULL OR ma_nha_may = $2)
             FOR UPDATE`,
            [id, maNhaMay]
        );

        if (menuResult.rows.length === 0) {
            throw createError('Không tìm thấy thực đơn', 404);
        }

        const registrationResult = await client.query(
            `SELECT 1
             FROM public.dang_ky_suat_an
             WHERE ma_menu = $1
             LIMIT 1`,
            [id]
        );

        if (registrationResult.rows.length > 0) {
            throw createError(
                'Không thể xóa thực đơn đã có đăng ký suất ăn',
                409
            );
        }

        await client.query(
            `DELETE FROM public.menu_mon_an WHERE ma_menu = $1`,
            [id]
        );

        await client.query(
            `DELETE FROM public.menu WHERE ma_menu = $1`,
            [id]
        );

        await client.query('COMMIT');

        return { ma_menu: Number(id) };
    } catch (error) {
        await client.query('ROLLBACK');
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
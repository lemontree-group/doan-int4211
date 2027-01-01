
const crypto = require('crypto');
const db = require('../config/db');

const createError = (message, statusCode = 400) => {
    const error = new Error(message);
    error.statusCode = statusCode;
    return error;
};

const handleDatabaseError = (error) => {
    if (error.statusCode) return error;

    if (error.code === 'PZ001') {
        return createError(error.message, 409);
    }

    if (error.code === '23505') {
        return createError(
            'Phiếu đăng ký đã tồn tại hoặc dữ liệu bị trùng',
            409
        );
    }

    if (error.code === 'P0001') {
        return createError(error.message, 400);
    }

    return error;
};

const withTransaction = async (callback) => {
    const client = await db.pool.connect();

    try {
        await client.query('BEGIN');

        const result = await callback(client);

        await client.query('COMMIT');
        return result;
    } catch (error) {
        try {
            await client.query('ROLLBACK');
        } catch (rollbackError) {
            console.error('Lỗi ROLLBACK:', rollbackError);
        }

        throw handleDatabaseError(error);
    } finally {
        client.release();
    }
};

// Khóa công nhân để tuần tự hóa thao tác đăng ký cùng ngày.
const lockWorker = async (client, congNhanId, nhaMayId) => {
    const result = await client.query(
        `SELECT id, nha_may_id
         FROM public.cong_nhan
         WHERE id = $1
         FOR UPDATE`,
        [congNhanId]
    );

    if (result.rows.length === 0) {
        throw createError('Không tìm thấy công nhân', 404);
    }

    if (Number(result.rows[0].nha_may_id) !== Number(nhaMayId)) {
        throw createError('Công nhân không thuộc nhà máy hợp lệ', 403);
    }
};

// Khóa các dòng thực đơn theo thứ tự ID để đồng bộ kiểm tra sức chứa.
const lockMealMenus = async (client, menuIds) => {
    const ids = [...new Set(menuIds.map(Number))]
        .sort((a, b) => a - b);

    if (ids.length === 0) {
        throw createError('Danh sách thực đơn không hợp lệ');
    }

    const result = await client.query(
        `SELECT id
         FROM public.thuc_don_ngay
         WHERE id = ANY($1::bigint[])
         ORDER BY id
         FOR UPDATE`,
        [ids]
    );

    if (result.rows.length !== ids.length) {
        throw createError(
            'Có thực đơn không tồn tại hoặc đã bị xóa',
            404
        );
    }
};

// Kiểm tra danh sách thực đơn được chọn.
const validateMenus = async (
    client,
    menuIds,
    nhaMayId,
    expectedDate = null,
    excludeRegistrationId = null,
    checkCapacity = true
) => {
    const result = await client.query(
        `SELECT
            td.id AS thuc_don_ngay_id,
            TO_CHAR(td.ngay, 'YYYY-MM-DD') AS ngay,
            td.nha_may_id,
            td.da_khoa,
            td.gioi_han_suat,
            nm.gio_khoa_so,
            nm.don_gia_suat,
            ma.id AS mon_an_id,
            ma.ten AS ten_mon,
            ma.loai AS loai_mon,
            (
                (NOW() AT TIME ZONE 'Asia/Ho_Chi_Minh')
                < (
                    (td.ngay - INTERVAL '2 day')::date
                    + nm.gio_khoa_so
                )
            ) AS con_han
         FROM public.thuc_don_ngay td
         JOIN public.nha_may nm ON nm.id = td.nha_may_id
         JOIN public.mon_an ma ON ma.id = td.mon_an_id
         WHERE td.id = ANY($1::bigint[])
         ORDER BY td.id`,
        [menuIds]
    );

    if (result.rows.length !== menuIds.length) {
        throw createError('Có món không tồn tại trong thực đơn', 404);
    }

    const menus = result.rows;

    for (const menu of menus) {
        if (Number(menu.nha_may_id) !== Number(nhaMayId)) {
            throw createError(
                'Có món không thuộc nhà máy của bạn',
                403
            );
        }

        if (menu.da_khoa) {
            throw createError(
                `Thực đơn ${menu.ten_mon} đã khóa sổ`
            );
        }

        if (!menu.con_han) {
            throw createError(
                `Đã quá giờ khóa sổ của món ${menu.ten_mon}`
            );
        }

        if (expectedDate && menu.ngay !== expectedDate) {
            throw createError(
                'Các món phải thuộc cùng ngày đăng ký'
            );
        }
    }

    const dates = new Set(menus.map(menu => menu.ngay));

    if (dates.size !== 1) {
        throw createError(
            'Không thể chọn món thuộc nhiều ngày khác nhau'
        );
    }

    if (checkCapacity) {
        const capacityResult = await client.query(
            `SELECT
                ct.thuc_don_ngay_id,
                COUNT(DISTINCT dk.id)::int AS so_suat_da_dang_ky
             FROM public.chi_tiet_dang_ky_suat ct
             JOIN public.dang_ky_suat dk
                 ON dk.id = ct.dang_ky_suat_id
             WHERE ct.thuc_don_ngay_id = ANY($1::bigint[])
                AND dk.trang_thai IN ('DANG_KY', 'DA_NHAN')
                AND (
                    $2::bigint IS NULL
                    OR dk.id <> $2::bigint
                )
             GROUP BY ct.thuc_don_ngay_id`,
            [menuIds, excludeRegistrationId]
        );

        const registeredCounts = new Map(
            capacityResult.rows.map(row => [
                Number(row.thuc_don_ngay_id),
                Number(row.so_suat_da_dang_ky)
            ])
        );

        for (const menu of menus) {
            if (menu.gioi_han_suat === null) {
                continue;
            }

            const limit = Number(menu.gioi_han_suat);
            const registeredCount =
                registeredCounts.get(Number(menu.thuc_don_ngay_id)) || 0;

            if (registeredCount >= limit) {
                throw createError(
                    `Món ${menu.ten_mon} đã hết suất (${registeredCount}/${limit})`,
                    409
                );
            }
        }
    }

    return menus;
};

// Ảnh chụp danh sách món hiện tại của phiếu.
const getSnapshot = async (client, registrationId) => {
    const result = await client.query(
        `SELECT
            TO_CHAR(td.ngay, 'YYYY-MM-DD') AS ngay,
            td.id AS thuc_don_ngay_id,
            ma.id AS mon_an_id,
            ma.ten AS ten_mon,
            ma.loai AS loai_mon
         FROM public.chi_tiet_dang_ky_suat ct
         JOIN public.thuc_don_ngay td
             ON td.id = ct.thuc_don_ngay_id
         JOIN public.mon_an ma
             ON ma.id = td.mon_an_id
         WHERE ct.dang_ky_suat_id = $1
         ORDER BY td.id`,
        [registrationId]
    );

    return result.rows;
};


// Ghi một sự kiện lịch sử.
const insertHistory = async (
    client,
    {
        registrationId,
        action,
        oldStatus,
        newStatus,
        oldDetails,
        newDetails,
        workerId,
        actorType = 'CONG_NHAN',
        note = null
    }
) => {
    await client.query(
        `INSERT INTO public.lich_su_dang_ky_suat (
            dang_ky_suat_id,
            hanh_dong,
            trang_thai_cu,
            trang_thai_moi,
            chi_tiet_cu,
            chi_tiet_moi,
            nguoi_thuc_hien_id,
            loai_nguoi_thuc_hien,
            ghi_chu
        )
        VALUES (
            $1, $2, $3, $4,
            $5::jsonb, $6::jsonb,
            $7, $8, $9
        )`,
        [
            registrationId,
            action,
            oldStatus,
            newStatus,
            JSON.stringify(oldDetails),
            JSON.stringify(newDetails),
            workerId,
            actorType,
            note
        ]
    );
};

// Đồng bộ danh sách món theo cấu trúc khóa chính kép hiện tại.
const syncDetails = async (client, registrationId, menuIds) => {
    const currentResult = await client.query(
        `SELECT thuc_don_ngay_id
         FROM public.chi_tiet_dang_ky_suat
         WHERE dang_ky_suat_id = $1
         ORDER BY thuc_don_ngay_id
         FOR UPDATE`,
        [registrationId]
    );

    const currentIds = new Set(
        currentResult.rows.map(row => Number(row.thuc_don_ngay_id))
    );

    const desiredIds = new Set(menuIds.map(Number));

    // Thêm món mới trước để phiếu luôn có ít nhất một món.
    for (const menuId of desiredIds) {
        if (!currentIds.has(menuId)) {
            await client.query(
                `INSERT INTO public.chi_tiet_dang_ky_suat (
                    dang_ky_suat_id,
                    thuc_don_ngay_id
                )
                VALUES ($1, $2)`,
                [registrationId, menuId]
            );
        }
    }

    // Xóa các món không còn được chọn.
    for (const menuId of currentIds) {
        if (!desiredIds.has(menuId)) {
            await client.query(
                `DELETE FROM public.chi_tiet_dang_ky_suat
                 WHERE dang_ky_suat_id = $1
                   AND thuc_don_ngay_id = $2`,
                [registrationId, menuId]
            );
        }
    }
};

// Truy vấn chi tiết phiếu, món và lịch sử.
const getRegistrationData = async (
    client,
    registrationId,
    congNhanId
) => {
    const result = await client.query(
        `SELECT
            dk.id,
            dk.id AS ma_dang_ky,
            dk.cong_nhan_id,
            dk.ngay,
            TO_CHAR(dk.ngay, 'YYYY-MM-DD') AS ngay_ap_dung,
            dk.trang_thai,
            dk.ma_qr,
            dk.created_at,
            dk.created_at AS thoi_gian_dang_ky,
            dk.da_nhan_luc,
            dk.da_nhan_luc AS thoi_gian_nhan,
            nm.ten AS ten_nha_may,
            nm.ma_nha_may,
            nm.don_gia_suat,
            nm.gio_khoa_so AS thoi_diem_chot,

            COALESCE((
                SELECT JSONB_AGG(
                    JSONB_BUILD_OBJECT(
                        'thuc_don_ngay_id', td.id,
                        'mon_an_id', ma.id,
                        'ten_mon', ma.ten,
                        'loai_mon', ma.loai,
                        'ngay', TO_CHAR(td.ngay, 'YYYY-MM-DD')
                    )
                    ORDER BY ma.ten
                )
                FROM public.chi_tiet_dang_ky_suat ct
                JOIN public.thuc_don_ngay td
                    ON td.id = ct.thuc_don_ngay_id
                JOIN public.mon_an ma
                    ON ma.id = td.mon_an_id
                WHERE ct.dang_ky_suat_id = dk.id
            ), '[]'::jsonb) AS cac_mon,

            COALESCE((
                SELECT JSONB_AGG(
                    JSONB_BUILD_OBJECT(
                        'id', ls.id,
                        'hanh_dong', ls.hanh_dong,
                        'trang_thai_cu', ls.trang_thai_cu,
                        'trang_thai_moi', ls.trang_thai_moi,
                        'chi_tiet_cu', ls.chi_tiet_cu,
                        'chi_tiet_moi', ls.chi_tiet_moi,
                        'thoi_diem', ls.thoi_diem,
                        'loai_nguoi_thuc_hien',
                            ls.loai_nguoi_thuc_hien,
                        'ghi_chu', ls.ghi_chu
                    )
                    ORDER BY ls.thoi_diem, ls.id
                )
                FROM public.lich_su_dang_ky_suat ls
                WHERE ls.dang_ky_suat_id = dk.id
            ), '[]'::jsonb) AS lich_su

         FROM public.dang_ky_suat dk
         JOIN public.cong_nhan cn
             ON cn.id = dk.cong_nhan_id
         JOIN public.nha_may nm
             ON nm.id = cn.nha_may_id
         WHERE dk.id = $1
           AND dk.cong_nhan_id = $2`,
        [registrationId, congNhanId]
    );

    if (result.rows.length === 0) {
        throw createError('Không tìm thấy đăng ký suất ăn', 404);
    }

    return result.rows[0];
};

// 1. Đăng ký lần đầu hoặc đăng ký lại sau khi hủy.
const createRegistration = async (
    congNhanId,
    nhaMayId,
    menuIds
) => {
    return withTransaction(async client => {
        await lockWorker(client, congNhanId, nhaMayId);

        // Kiểm tra dữ liệu món trước khi lấy khóa sức chứa.
        const menus = await validateMenus(
            client,
            menuIds,
            nhaMayId,
            null,
            null,
            false
        );

        const ngay = menus[0].ngay;

        // Khóa các thực đơn được chọn trước khi kiểm tra sức chứa.
        await lockMealMenus(client, menuIds);

        // Kiểm tra lại dữ liệu và sức chứa sau khi đã lấy khóa.
        await validateMenus(
            client,
            menuIds,
            nhaMayId,
            ngay,
            null,
            true
        );

        const oldMenuId = menuIds[0];

        const existingResult = await client.query(
            `SELECT id, trang_thai, thuc_don_ngay_id
             FROM public.dang_ky_suat
             WHERE cong_nhan_id = $1
               AND ngay = $2::date
             FOR UPDATE`,
            [congNhanId, ngay]
        );

        let registrationId;
        let oldStatus = null;
        let oldDetails = [];
        let action = 'DANG_KY';

        if (existingResult.rows.length > 0) {
            const existing = existingResult.rows[0];

            registrationId = Number(existing.id);
            oldStatus = existing.trang_thai;

            if (oldStatus === 'DANG_KY') {
                throw createError(
                    'Bạn đã đăng ký suất ăn cho ngày này',
                    409
                );
            }

            if (oldStatus === 'DA_NHAN') {
                throw createError(
                    'Bạn đã nhận suất ăn, không thể đăng ký lại',
                    409
                );
            }

            if (oldStatus !== 'DA_HUY') {
                throw createError(
                    'Trạng thái phiếu không hợp lệ',
                    409
                );
            }

            oldDetails = await getSnapshot(
                client,
                registrationId
            );

            // Kích hoạt lại phiếu cũ, giữ nguyên ID và QR.
            await client.query(
                `UPDATE public.dang_ky_suat
                 SET trang_thai = 'DANG_KY',
                     thuc_don_ngay_id = $1
                 WHERE id = $2`,
                [oldMenuId, registrationId]
            );

            action = 'DANG_KY_LAI';
        } else {
            const qr = `QR_${crypto.randomUUID()}`;

            const insertResult = await client.query(
                `INSERT INTO public.dang_ky_suat (
                    cong_nhan_id,
                    thuc_don_ngay_id,
                    ngay,
                    trang_thai,
                    ma_qr
                )
                VALUES ($1, $2, $3::date, 'DANG_KY', $4)
                RETURNING id`,
                [congNhanId, oldMenuId, ngay, qr]
            );

            registrationId = Number(insertResult.rows[0].id);
        }

        await syncDetails(client, registrationId, menuIds);

        const newDetails = await getSnapshot(
            client,
            registrationId
        );

        await insertHistory(client, {
            registrationId,
            action,
            oldStatus,
            newStatus: 'DANG_KY',
            oldDetails,
            newDetails,
            workerId: congNhanId
        });

        return getRegistrationData(
            client,
            registrationId,
            congNhanId
        );
    });
};

// 2. Thay đổi danh sách món.
const updateRegistrationItems = async (
    registrationId,
    congNhanId,
    nhaMayId,
    menuIds
) => {
    return withTransaction(async client => {
        await lockWorker(client, congNhanId, nhaMayId);

        // Đọc ngày ăn trước, chưa khóa dòng phiếu.
        const identityResult = await client.query(
            `SELECT ngay
             FROM public.dang_ky_suat
             WHERE id = $1
               AND cong_nhan_id = $2`,
            [registrationId, congNhanId]
        );

        if (identityResult.rows.length === 0) {
            throw createError('Không tìm thấy đăng ký suất ăn', 404);
        }

        const ngay = identityResult.rows[0].ngay;

        // Đọc danh sách món hiện tại trước khi khóa các dòng thực đơn.
        const oldDetails = await getSnapshot(
            client,
            registrationId
        );

        if (oldDetails.length === 0) {
            throw createError('Phiếu không có chi tiết món ăn');
        }

        // Khóa cả món cũ và món mới theo thứ tự ID tăng dần.
        const oldMenuIds = oldDetails.map(
            item => Number(item.thuc_don_ngay_id)
        );

        await lockMealMenus(
            client,
            [...oldMenuIds, ...menuIds]
        );

        // Khóa phiếu sau khi đã khóa các dòng thực đơn.
        const parentResult = await client.query(
            `SELECT
                id,
                TO_CHAR(ngay, 'YYYY-MM-DD') AS ngay,
                trang_thai,
                thuc_don_ngay_id
            FROM public.dang_ky_suat
            WHERE id = $1
            AND cong_nhan_id = $2
            FOR UPDATE`,
            [registrationId, congNhanId]
        );

        if (parentResult.rows.length === 0) {
            throw createError('Không tìm thấy đăng ký suất ăn', 404);
        }

        const parent = parentResult.rows[0];

        if (parent.trang_thai !== 'DANG_KY') {
            throw createError(
                'Chỉ được thay đổi món khi phiếu đang ở trạng thái DANG_KY'
            );
        }

        const menus = await validateMenus(
            client,
            menuIds,
            nhaMayId,
            parent.ngay,
            registrationId
        );

        const oldIds = oldDetails
            .map(item => Number(item.thuc_don_ngay_id))
            .sort((a, b) => a - b);

        const newIds = [...menuIds].sort((a, b) => a - b);

        if (
            oldIds.length === newIds.length &&
            oldIds.every((id, index) => id === newIds[index])
        ) {
            throw createError(
                'Danh sách món không có thay đổi',
                400
            );
        }

        // Giữ cột tương thích cũ trỏ tới món đầu tiên.
        await client.query(
            `UPDATE public.dang_ky_suat
             SET thuc_don_ngay_id = $1
             WHERE id = $2`,
            [menuIds[0], registrationId]
        );

        await syncDetails(client, registrationId, menuIds);

        const newDetails = await getSnapshot(
            client,
            registrationId
        );

        await insertHistory(client, {
            registrationId,
            action: 'THAY_DOI_MON',
            oldStatus: 'DANG_KY',
            newStatus: 'DANG_KY',
            oldDetails,
            newDetails,
            workerId: congNhanId
        });

        return getRegistrationData(
            client,
            registrationId,
            congNhanId
        );
    });
};

// 3. Danh sách đăng ký.
const getRegistrations = async congNhanId => {
    const result = await db.query(
        `SELECT
            dk.id,
            dk.id AS ma_dang_ky,
            dk.ngay,
            TO_CHAR(dk.ngay, 'YYYY-MM-DD') AS ngay_ap_dung,
            dk.trang_thai,
            dk.ma_qr,
            dk.created_at,
            dk.created_at AS thoi_gian_dang_ky,
            dk.da_nhan_luc,
            dk.da_nhan_luc AS thoi_gian_nhan,
            nm.ten AS ten_nha_may,
            nm.don_gia_suat,
            nm.gio_khoa_so AS thoi_diem_chot,

            COALESCE((
                SELECT JSONB_AGG(
                    JSONB_BUILD_OBJECT(
                        'thuc_don_ngay_id', td.id,
                        'mon_an_id', ma.id,
                        'ten_mon', ma.ten,
                        'loai_mon', ma.loai,
                        'ngay', TO_CHAR(td.ngay, 'YYYY-MM-DD')
                    )
                    ORDER BY ma.ten
                )
                FROM public.chi_tiet_dang_ky_suat ct
                JOIN public.thuc_don_ngay td
                    ON td.id = ct.thuc_don_ngay_id
                JOIN public.mon_an ma
                    ON ma.id = td.mon_an_id
                WHERE ct.dang_ky_suat_id = dk.id
            ), '[]'::jsonb) AS cac_mon

         FROM public.dang_ky_suat dk
         JOIN public.cong_nhan cn
             ON cn.id = dk.cong_nhan_id
         JOIN public.nha_may nm
             ON nm.id = cn.nha_may_id
         WHERE dk.cong_nhan_id = $1
         ORDER BY dk.ngay DESC, dk.created_at DESC`,
        [congNhanId]
    );

    return result.rows;
};

// 4. Chi tiết một phiếu và lịch sử.
const getRegistrationById = async (
    registrationId,
    congNhanId
) => {
    return getRegistrationData(
        db,
        registrationId,
        congNhanId
    );
};

// 5. Hủy đăng ký.
const cancelRegistration = async (
    registrationId,
    congNhanId,
    nhaMayId
) => {
    return withTransaction(async client => {
        await lockWorker(client, congNhanId, nhaMayId);

        // Đọc ngày ăn trước, chưa khóa dòng phiếu.
        const identityResult = await client.query(
            `SELECT ngay
             FROM public.dang_ky_suat
             WHERE id = $1
               AND cong_nhan_id = $2`,
            [registrationId, congNhanId]
        );

        if (identityResult.rows.length === 0) {
            throw createError('Không tìm thấy đăng ký suất ăn', 404);
        }

        const ngay = identityResult.rows[0].ngay;

        // Đọc danh sách món hiện tại.
        const oldDetails = await getSnapshot(
            client,
            registrationId
        );

        if (oldDetails.length === 0) {
            throw createError('Phiếu không có chi tiết món ăn');
        }

        // Khóa tất cả thực đơn của phiếu trước khi khóa phiếu.
        const menuIds = oldDetails.map(
            item => Number(item.thuc_don_ngay_id)
        );

        await lockMealMenus(client, menuIds);

        // Khóa phiếu.
        const parentResult = await client.query(
            `SELECT
                id,
                trang_thai,
                TO_CHAR(ngay, 'YYYY-MM-DD') AS ngay
            FROM public.dang_ky_suat
            WHERE id = $1
            AND cong_nhan_id = $2
            FOR UPDATE`,
            [registrationId, congNhanId]
        );

        if (parentResult.rows.length === 0) {
            throw createError('Không tìm thấy đăng ký suất ăn', 404);
        }

        const parent = parentResult.rows[0];

        if (parent.trang_thai !== 'DANG_KY') {
            throw createError(
                'Chỉ có thể hủy phiếu chưa nhận suất ăn'
            );
        }

        await validateMenus(
            client,
            menuIds,
            nhaMayId,
            parent.ngay,
            null,
            false
        );

        // Trigger cũ vẫn kiểm tra thuc_don_ngay_id tương thích.
        await client.query(
            `UPDATE public.dang_ky_suat
             SET trang_thai = 'DA_HUY'
             WHERE id = $1`,
            [registrationId]
        );

        await insertHistory(client, {
            registrationId,
            action: 'HUY_DANG_KY',
            oldStatus: 'DANG_KY',
            newStatus: 'DA_HUY',
            oldDetails,
            newDetails: oldDetails,
            workerId: congNhanId
        });

        return getRegistrationData(
            client,
            registrationId,
            congNhanId
        );
    });
};

// 6. Hoàn tác hủy đăng ký.
const restoreRegistration = async (
    registrationId,
    congNhanId,
    nhaMayId
) => {
    return withTransaction(async client => {
        await lockWorker(client, congNhanId, nhaMayId);

        const identityResult = await client.query(
            `SELECT ngay
             FROM public.dang_ky_suat
             WHERE id = $1
               AND cong_nhan_id = $2`,
            [registrationId, congNhanId]
        );

        if (identityResult.rows.length === 0) {
            throw createError('Không tìm thấy đăng ký suất ăn', 404);
        }

        const oldDetails = await getSnapshot(client, registrationId);

        if (oldDetails.length === 0) {
            throw createError('Phiếu không có chi tiết món ăn');
        }

        const menuIds = oldDetails.map(
            item => Number(item.thuc_don_ngay_id)
        );

        await lockMealMenus(client, menuIds);

        const parentResult = await client.query(
            `SELECT
                id,
                trang_thai,
                TO_CHAR(ngay, 'YYYY-MM-DD') AS ngay
             FROM public.dang_ky_suat
             WHERE id = $1
               AND cong_nhan_id = $2
             FOR UPDATE`,
            [registrationId, congNhanId]
        );

        if (parentResult.rows.length === 0) {
            throw createError('Không tìm thấy đăng ký suất ăn', 404);
        }

        const parent = parentResult.rows[0];

        if (parent.trang_thai !== 'DA_HUY') {
            throw createError(
                'Chỉ có thể hoàn tác phiếu đang ở trạng thái DA_HUY',
                409
            );
        }

        await validateMenus(
            client,
            menuIds,
            nhaMayId,
            parent.ngay,
            registrationId
        );

        await client.query(
            `UPDATE public.dang_ky_suat
             SET trang_thai = 'DANG_KY'
             WHERE id = $1`,
            [registrationId]
        );

        await insertHistory(client, {
            registrationId,
            action: 'HOAN_TAC_HUY',
            oldStatus: 'DA_HUY',
            newStatus: 'DANG_KY',
            oldDetails,
            newDetails: oldDetails,
            workerId: congNhanId
        });

        return getRegistrationData(
            client,
            registrationId,
            congNhanId
        );
    });
};

module.exports = {
    createRegistration,
    updateRegistrationItems,
    getRegistrations,
    getRegistrationById,
    cancelRegistration,
    restoreRegistration
};
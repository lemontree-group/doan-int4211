const db = require('../config/db');

const VALID_TYPES = [
    'THONG_TIN',
    'CANH_BAO',
    'KHAN_CAP',
    'MENU',
    'PHAN_ANH',
    'DANG_KY',
    'HE_THONG'
];

const VALID_AUDIENCES = [
    'TAT_CA',
    'CONG_NHAN',
    'QUAN_LY_NHA_MAY',
    'QUAN_TRI_HE_THONG',
    'NHAN_VIEN_CAN_TIN',
    'TAI_KHOAN'
];

const isPositiveId = (value) =>
    /^\d+$/.test(String(value)) &&
    Number.isSafeInteger(Number(value)) &&
    Number(value) > 0;

const createError = (message, statusCode = 400) => {
    const error = new Error(message);
    error.statusCode = statusCode;
    return error;
};

const createNotification = async (data, actor) => {
    const title = (data?.tieu_de ?? data?.title)?.trim();
    const content = (data?.noi_dung ?? data?.content)?.trim();
    const type = data?.loai ?? data?.type ?? 'THONG_TIN';
    const audience = data?.doi_tuong ?? data?.audience ?? 'TAT_CA';

    if (!title || title.length > 200) {
        throw createError('Tiêu đề thông báo phải từ 1 đến 200 ký tự');
    }

    if (!content || content.length > 5000) {
        throw createError('Nội dung thông báo phải từ 1 đến 5000 ký tự');
    }

    if (!VALID_TYPES.includes(type)) {
        throw createError('Loại thông báo không hợp lệ');
    }

    if (!VALID_AUDIENCES.includes(audience)) {
        throw createError('Đối tượng nhận thông báo không hợp lệ');
    }

    let factoryId = data?.nha_may_id ?? data?.factory_id ?? null;
    let accountId = data?.tai_khoan_id ?? data?.account_id ?? null;

    if (actor.vai_tro === 'QUAN_LY_NHA_MAY') {
        factoryId = Number(actor.nha_may_id);
    } else if (factoryId != null && !isPositiveId(factoryId)) {
        throw createError('Mã nhà máy không hợp lệ');
    }

    if (factoryId != null) factoryId = Number(factoryId);
    if (accountId != null) {
        if (!isPositiveId(accountId)) {
            throw createError('Mã tài khoản nhận thông báo không hợp lệ');
        }
        accountId = Number(accountId);
    }

    if (audience !== 'TAI_KHOAN') accountId = null;
    const sql = `
        INSERT INTO public.thong_bao (
            tieu_de,
            noi_dung,
            loai,
            doi_tuong,
            nha_may_id,
            tai_khoan_id,
            nguoi_tao_tai_khoan_id,
            lien_ket
        )
        VALUES ($1, $2, $3, $4, $5, $6, $7, $8)
        RETURNING
            id,
            tieu_de,
            noi_dung,
            loai,
            doi_tuong,
            nha_may_id,
            tai_khoan_id,
            lien_ket,
            created_at;
    `;

    const link = data?.lien_ket ?? data?.link ?? null;
    const { rows } = await db.query(sql, [
        title,
        content,
        type,
        audience,
        factoryId,
        accountId,
        Number(actor.tai_khoan_id),
        typeof link === 'string' && link.trim()
            ? link.trim().slice(0, 500)
            : null
    ]);

    return rows[0];
};

const getNotificationScope = (user) => {
    if (user.vai_tro === 'CONG_NHAN') {
        return {
            workerId: Number(user.cong_nhan_id),
            factoryId: Number(user.nha_may_id),
            role: 'CONG_NHAN'
        };
    }

    return {
        accountId: Number(user.tai_khoan_id),
        factoryId: user.nha_may_id != null ? Number(user.nha_may_id) : null,
        role: user.vai_tro
    };
};

const getNotifications = async (user, { limit = 50, unreadOnly = false } = {}) => {
    const scope = getNotificationScope(user);
    const safeLimit = Math.min(Math.max(Number(limit) || 50, 1), 200);
    const params = [];
    let conditions;

    if (scope.role === 'CONG_NHAN') {
        params.push(scope.factoryId, scope.workerId);
        conditions = `
            (
                tb.doi_tuong = 'TAT_CA'
                OR tb.doi_tuong = 'CONG_NHAN'
            )
            AND (tb.nha_may_id IS NULL OR tb.nha_may_id = $1)
        `;
    } else if (scope.role === 'QUAN_TRI_HE_THONG') {
        conditions = `
            (
                tb.doi_tuong = 'TAT_CA'
                OR tb.doi_tuong = 'QUAN_TRI_HE_THONG'
                OR tb.doi_tuong = 'QUAN_LY_NHA_MAY'
                OR tb.doi_tuong = 'NHAN_VIEN_CAN_TIN'
                OR (
                    tb.doi_tuong = 'TAI_KHOAN'
                    AND tb.tai_khoan_id = $1
                )
            )
        `;
        params.push(scope.accountId);
    } else {
        params.push(scope.factoryId, scope.accountId);
        conditions = `
            (
                tb.doi_tuong = 'TAT_CA'
                OR tb.doi_tuong = $3
                OR (
                    tb.doi_tuong = 'TAI_KHOAN'
                    AND tb.tai_khoan_id = $2
                )
            )
            AND (tb.nha_may_id IS NULL OR tb.nha_may_id = $1)
        `;
        params.push(scope.role);
    }

    let readJoin;
    if (scope.role === 'CONG_NHAN') {
        readJoin = `
            LEFT JOIN public.thong_bao_da_doc tbd
              ON tbd.thong_bao_id = tb.id
             AND tbd.cong_nhan_id = $2
        `;
    } else {
        readJoin = `
            LEFT JOIN public.thong_bao_da_doc tbd
              ON tbd.thong_bao_id = tb.id
             AND tbd.tai_khoan_id = $${scope.role === 'QUAN_TRI_HE_THONG' ? 1 : 2}
        `;
    }

    if (unreadOnly) {
        conditions += ' AND tbd.thong_bao_id IS NULL';
    }

    params.push(safeLimit);
    const limitParam = `$${params.length}`;

    const sql = `
        SELECT
            tb.id,
            tb.tieu_de,
            tb.noi_dung,
            tb.loai,
            tb.doi_tuong,
            tb.nha_may_id,
            tb.lien_ket,
            tb.created_at,
            (tbd.thong_bao_id IS NOT NULL) AS da_doc,
            tbd.da_doc_luc
        FROM public.thong_bao tb
        ${readJoin}
        WHERE ${conditions}
        ORDER BY tb.created_at DESC, tb.id DESC
        LIMIT ${limitParam};
    `;

    const { rows } = await db.query(sql, params);
    return rows;
};

const markNotificationRead = async (notificationId, user) => {
    const scope = getNotificationScope(user);
    const notifications = await getNotifications(user, { limit: 200 });
    if (!notifications.some((item) => Number(item.id) === Number(notificationId))) {
        return null;
    }

    let sql;
    let params;

    if (scope.role === 'CONG_NHAN') {
        sql = `
            INSERT INTO public.thong_bao_da_doc (thong_bao_id, cong_nhan_id)
            VALUES ($1, $2)
            ON CONFLICT (thong_bao_id, cong_nhan_id)
            WHERE cong_nhan_id IS NOT NULL
            DO UPDATE SET da_doc_luc = CURRENT_TIMESTAMP
            RETURNING thong_bao_id, cong_nhan_id, da_doc_luc;
        `;
        params = [Number(notificationId), scope.workerId];
    } else {
        sql = `
            INSERT INTO public.thong_bao_da_doc (thong_bao_id, tai_khoan_id)
            VALUES ($1, $2)
            ON CONFLICT (thong_bao_id, tai_khoan_id)
            WHERE tai_khoan_id IS NOT NULL
            DO UPDATE SET da_doc_luc = CURRENT_TIMESTAMP
            RETURNING thong_bao_id, tai_khoan_id, da_doc_luc;
        `;
        params = [Number(notificationId), scope.accountId];
    }

    const { rows } = await db.query(sql, params);
    return rows[0];
};

const markAllRead = async (user) => {
    const notifications = await getNotifications(user, { limit: 200, unreadOnly: true });
    const scope = getNotificationScope(user);

    for (const notification of notifications) {
        await markNotificationRead(notification.id, user);
    }

    return { da_doc: notifications.length, nguoi_nhan_id: scope.workerId || scope.accountId };
};

module.exports = {
    VALID_TYPES,
    VALID_AUDIENCES,
    createNotification,
    getNotifications,
    markNotificationRead,
    markAllRead
};

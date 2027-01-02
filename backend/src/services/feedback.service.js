const db = require('../config/db');

const createFeedback = async ({ nhaMayId, noiDung, mucDo }) => {
    const sql = `
        INSERT INTO public.phan_anh (
            nha_may_id,
            ngay,
            noi_dung,
            muc_do,
            trang_thai_xu_ly
        )
        VALUES (
            $1,
            (NOW() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date,
            $2,
            $3,
            'CHUA_XU_LY'
        )
        RETURNING
            id,
            nha_may_id,
            ngay,
            noi_dung,
            muc_do,
            trang_thai_xu_ly,
            trang_thai_xu_ly AS status,
            created_at,
            created_at_vn;
    `;

    const { rows } = await db.query(sql, [nhaMayId, noiDung, mucDo]);
    return rows[0];
};

const getFeedbacks = async ({ nhaMayId, tuNgay, denNgay, mucDo, trangThai }) => {
    const conditions = [];
    const params = [];

    if (nhaMayId) {
        params.push(nhaMayId);
        conditions.push(`pa.nha_may_id = $${params.length}`);
    }

    if (tuNgay) {
        params.push(tuNgay);
        conditions.push(`pa.ngay >= $${params.length}::date`);
    }

    if (denNgay) {
        params.push(denNgay);
        conditions.push(`pa.ngay <= $${params.length}::date`);
    }

    if (mucDo) {
        params.push(mucDo);
        conditions.push(`pa.muc_do = $${params.length}`);
    }

    if (trangThai) {
        params.push(trangThai);
        conditions.push(`pa.trang_thai_xu_ly = $${params.length}`);
    }

    const where = conditions.length
        ? `WHERE ${conditions.join(' AND ')}`
        : '';

    const sql = `
        SELECT
            pa.id,
            pa.nha_may_id,
            nm.ma_nha_may,
            nm.ten AS ten_nha_may,
            pa.ngay,
            pa.noi_dung,
            pa.muc_do,
            pa.trang_thai_xu_ly,
            pa.trang_thai_xu_ly AS status,
            pa.created_at,
            pa.created_at_vn
        FROM public.phan_anh pa
        JOIN public.nha_may nm
            ON nm.id = pa.nha_may_id
        ${where}
        ORDER BY
            CASE pa.muc_do
                WHEN 'KHAN_CAP' THEN 1
                WHEN 'CAO' THEN 2
                WHEN 'TRUNG_BINH' THEN 3
                WHEN 'THAP' THEN 4
                ELSE 5
            END,
            pa.created_at DESC;
    `;

    const { rows } = await db.query(sql, params);
    return rows;
};

const updateFeedbackStatus = async ({
    feedbackId,
    nhaMayId,
    trangThai
}) => {
    const params = [feedbackId, trangThai];
    let factoryCondition = '';

    if (nhaMayId) {
        params.push(nhaMayId);
        factoryCondition = `AND nha_may_id = $${params.length}`;
    }

    const sql = `
        UPDATE public.phan_anh
        SET trang_thai_xu_ly = $2
        WHERE id = $1
        ${factoryCondition}
        RETURNING
            id,
            nha_may_id,
            ngay,
            noi_dung,
            muc_do,
            trang_thai_xu_ly,
            trang_thai_xu_ly AS status,
            created_at,
            created_at_vn;
    `;

    const { rows } = await db.query(sql, params);
    return rows[0] || null;
};

module.exports = {
    createFeedback,
    getFeedbacks,
    updateFeedbackStatus
};

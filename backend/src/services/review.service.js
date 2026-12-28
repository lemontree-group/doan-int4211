const db = require('../config/db');

const createReview = async ({
    registrationId,
    workerId,
    rating,
    content,
    imageUrl
}) => {
    const sql = `
        INSERT INTO public.danh_gia (
            dang_ky_suat_id,
            so_sao,
            noi_dung,
            anh_url
        )
        SELECT
            ds.id,
            $3,
            $4,
            $5
        FROM public.dang_ky_suat ds
        WHERE ds.id = $1
          AND ds.cong_nhan_id = $2
          AND ds.trang_thai = 'DA_NHAN'
        RETURNING
            id,
            dang_ky_suat_id,
            so_sao,
            noi_dung,
            anh_url,
            created_at,
            created_at_vn;
    `;

    try {
        const { rows } = await db.query(sql, [
            registrationId,
            workerId,
            rating,
            content,
            imageUrl
        ]);

        if (rows.length) return rows[0];

        const registration = await db.query(
            `SELECT id, cong_nhan_id, trang_thai
             FROM public.dang_ky_suat
             WHERE id = $1`,
            [registrationId]
        );

        if (!registration.rows.length ||
            Number(registration.rows[0].cong_nhan_id) !== Number(workerId)) {
            const error = new Error('Không tìm thấy phiếu đăng ký của bạn');
            error.statusCode = 404;
            throw error;
        }

        if (registration.rows[0].trang_thai !== 'DA_NHAN') {
            const error = new Error('Chỉ được đánh giá phiếu đã nhận suất ăn');
            error.statusCode = 400;
            throw error;
        }

        const existing = await db.query(
            `SELECT id
             FROM public.danh_gia
             WHERE dang_ky_suat_id = $1`,
            [registrationId]
        );

        if (existing.rows.length) {
            const error = new Error('Phiếu này đã được đánh giá');
            error.statusCode = 409;
            throw error;
        }

        const error = new Error('Không thể tạo đánh giá cho phiếu này');
        error.statusCode = 400;
        throw error;
    } catch (error) {
        if (error.code === '23505') {
            const conflict = new Error('Phiếu này đã được đánh giá');
            conflict.statusCode = 409;
            throw conflict;
        }
        throw error;
    }
};

const getMyReviews = async (workerId) => {
    const sql = `
        SELECT
            dg.id,
            dg.dang_ky_suat_id,
            dg.so_sao,
            dg.noi_dung,
            dg.anh_url,
            dg.created_at,
            dg.created_at_vn,
            ds.ngay,
            ds.trang_thai,
            COALESCE(
                json_agg(
                    DISTINCT jsonb_build_object(
                        'thuc_don_ngay_id', tdn.id,
                        'mon_an_id', ma.id,
                        'ten_mon_an', ma.ten,
                        'loai', ma.loai
                    )
                ) FILTER (WHERE ma.id IS NOT NULL),
                '[]'::json
            ) AS mon_an
        FROM public.danh_gia dg
        JOIN public.dang_ky_suat ds
            ON ds.id = dg.dang_ky_suat_id
        LEFT JOIN public.chi_tiet_dang_ky_suat ct
            ON ct.dang_ky_suat_id = ds.id
        LEFT JOIN public.thuc_don_ngay tdn
            ON tdn.id = ct.thuc_don_ngay_id
        LEFT JOIN public.mon_an ma
            ON ma.id = tdn.mon_an_id
        WHERE ds.cong_nhan_id = $1
        GROUP BY dg.id, ds.id
        ORDER BY dg.created_at DESC;
    `;

    const { rows } = await db.query(sql, [workerId]);
    return rows;
};

const getReviews = async ({
    nhaMayId,
    tuNgay,
    denNgay,
    monAnId,
    soSao
}) => {
    const conditions = [];
    const params = [];

    if (nhaMayId) {
        params.push(nhaMayId);
        conditions.push(`cn.nha_may_id = $${params.length}`);
    }

    if (tuNgay) {
        params.push(tuNgay);
        conditions.push(`ds.ngay >= $${params.length}::date`);
    }

    if (denNgay) {
        params.push(denNgay);
        conditions.push(`ds.ngay <= $${params.length}::date`);
    }

    if (monAnId) {
        params.push(monAnId);
        conditions.push(`
            EXISTS (
                SELECT 1
                FROM public.chi_tiet_dang_ky_suat ct_filter
                JOIN public.thuc_don_ngay tdn_filter
                    ON tdn_filter.id = ct_filter.thuc_don_ngay_id
                WHERE ct_filter.dang_ky_suat_id = ds.id
                  AND tdn_filter.mon_an_id = $${params.length}
            )
        `);
    }

    if (soSao) {
        params.push(soSao);
        conditions.push(`dg.so_sao = $${params.length}`);
    }

    const where = conditions.length
        ? `WHERE ${conditions.join(' AND ')}`
        : '';

    const sql = `
        SELECT
            dg.id,
            dg.dang_ky_suat_id,
            dg.so_sao,
            dg.noi_dung,
            dg.anh_url,
            dg.created_at,
            dg.created_at_vn,
            ds.ngay,
            ds.trang_thai,
            cn.id AS cong_nhan_id,
            cn.ho_ten AS ten_cong_nhan,
            nm.id AS nha_may_id,
            nm.ten AS ten_nha_may,
            COALESCE(
                json_agg(
                    DISTINCT jsonb_build_object(
                        'mon_an_id', ma.id,
                        'ten_mon_an', ma.ten,
                        'loai', ma.loai
                    )
                ) FILTER (WHERE ma.id IS NOT NULL),
                '[]'::json
            ) AS mon_an
        FROM public.danh_gia dg
        JOIN public.dang_ky_suat ds
            ON ds.id = dg.dang_ky_suat_id
        JOIN public.cong_nhan cn
            ON cn.id = ds.cong_nhan_id
        JOIN public.nha_may nm
            ON nm.id = cn.nha_may_id
        LEFT JOIN public.chi_tiet_dang_ky_suat ct
            ON ct.dang_ky_suat_id = ds.id
        LEFT JOIN public.thuc_don_ngay tdn
            ON tdn.id = ct.thuc_don_ngay_id
        LEFT JOIN public.mon_an ma
            ON ma.id = tdn.mon_an_id
        ${where}
        GROUP BY dg.id, ds.id, cn.id, nm.id
        ORDER BY dg.created_at DESC;
    `;

    const { rows } = await db.query(sql, params);
    return rows;
};

const getReviewSummary = async ({ nhaMayId, tuNgay, denNgay }) => {
    const conditions = [];
    const params = [];

    if (nhaMayId) {
        params.push(nhaMayId);
        conditions.push(`cn.nha_may_id = $${params.length}`);
    }

    if (tuNgay) {
        params.push(tuNgay);
        conditions.push(`ds.ngay >= $${params.length}::date`);
    }

    if (denNgay) {
        params.push(denNgay);
        conditions.push(`ds.ngay <= $${params.length}::date`);
    }

    const where = conditions.length
        ? `WHERE ${conditions.join(' AND ')}`
        : '';

    const sql = `
        SELECT
            ma.id AS mon_an_id,
            ma.ten AS ten_mon_an,
            ma.loai,
            COUNT(DISTINCT dg.id) AS tong_danh_gia,
            ROUND(AVG(dg.so_sao)::numeric, 2) AS diem_trung_binh,
            COUNT(DISTINCT dg.id) FILTER (WHERE dg.so_sao = 1) AS mot_sao,
            COUNT(DISTINCT dg.id) FILTER (WHERE dg.so_sao = 2) AS hai_sao,
            COUNT(DISTINCT dg.id) FILTER (WHERE dg.so_sao = 3) AS ba_sao,
            COUNT(DISTINCT dg.id) FILTER (WHERE dg.so_sao = 4) AS bon_sao,
            COUNT(DISTINCT dg.id) FILTER (WHERE dg.so_sao = 5) AS nam_sao
        FROM public.danh_gia dg
        JOIN public.dang_ky_suat ds
            ON ds.id = dg.dang_ky_suat_id
        JOIN public.cong_nhan cn
            ON cn.id = ds.cong_nhan_id
        JOIN public.chi_tiet_dang_ky_suat ct
            ON ct.dang_ky_suat_id = ds.id
        JOIN public.thuc_don_ngay tdn
            ON tdn.id = ct.thuc_don_ngay_id
        JOIN public.mon_an ma
            ON ma.id = tdn.mon_an_id
        ${where}
        GROUP BY ma.id, ma.ten, ma.loai
        ORDER BY diem_trung_binh DESC NULLS LAST, tong_danh_gia DESC;
    `;

    const { rows } = await db.query(sql, params);
    return rows;
};

module.exports = {
    createReview,
    getMyReviews,
    getReviews,
    getReviewSummary
};

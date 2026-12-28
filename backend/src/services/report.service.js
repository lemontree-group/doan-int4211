const db = require('../config/db');

const buildFilters = ({ nhaMayId, tuNgay, denNgay }) => {
    const conditions = [];
    const params = [];

    if (nhaMayId) {
        params.push(nhaMayId);
        conditions.push(`tdn.nha_may_id = $${params.length}`);
    }

    if (tuNgay) {
        params.push(tuNgay);
        conditions.push(`tdn.ngay >= $${params.length}::date`);
    }

    if (denNgay) {
        params.push(denNgay);
        conditions.push(`tdn.ngay <= $${params.length}::date`);
    }

    return {
        where: conditions.length
            ? `WHERE ${conditions.join(' AND ')}`
            : '',
        params
    };
};

// GET /api/reports/summary
const getSummary = async (filters) => {
    const { where, params } = buildFilters(filters);

    const sql = `
        SELECT
            tdn.ngay,
            nm.id AS nha_may_id,
            nm.ma_nha_may,
            nm.ten AS ten_nha_may,
            ma.id AS mon_an_id,
            ma.ten AS ten_mon_an,
            ma.loai,
            COUNT(DISTINCT ds.id) AS tong_phieu,
            COUNT(DISTINCT ds.id)
                FILTER (WHERE ds.trang_thai = 'DANG_KY') AS dang_ky,
            COUNT(DISTINCT ds.id)
                FILTER (WHERE ds.trang_thai = 'DA_NHAN') AS da_nhan,
            COUNT(DISTINCT ds.id)
                FILTER (WHERE ds.trang_thai = 'DA_HUY') AS da_huy
        FROM public.thuc_don_ngay tdn
        JOIN public.nha_may nm
            ON nm.id = tdn.nha_may_id
        JOIN public.mon_an ma
            ON ma.id = tdn.mon_an_id
        LEFT JOIN public.chi_tiet_dang_ky_suat ct
            ON ct.thuc_don_ngay_id = tdn.id
        LEFT JOIN public.dang_ky_suat ds
            ON ds.id = ct.dang_ky_suat_id
        ${where}
        GROUP BY
            tdn.ngay,
            nm.id,
            nm.ma_nha_may,
            nm.ten,
            ma.id,
            ma.ten,
            ma.loai
        ORDER BY tdn.ngay DESC, nm.ten, ma.ten;
    `;

    const { rows } = await db.query(sql, params);
    return rows;
};

// GET /api/reports/ingredients
const getIngredientSummary = async (filters) => {
    const { where, params } = buildFilters(filters);

    const sql = `
        WITH so_suat_theo_mon AS (
            SELECT
                tdn.id AS thuc_don_ngay_id,
                tdn.ngay,
                tdn.nha_may_id,
                tdn.mon_an_id,
                COUNT(DISTINCT ds.id)
                    FILTER (
                        WHERE ds.trang_thai IN ('DANG_KY', 'DA_NHAN')
                    ) AS so_suat_can_chuan_bi,
                COUNT(DISTINCT ds.id)
                    FILTER (WHERE ds.trang_thai = 'DA_NHAN') AS so_suat_da_nhan
            FROM public.thuc_don_ngay tdn
            JOIN public.chi_tiet_dang_ky_suat ct
                ON ct.thuc_don_ngay_id = tdn.id
            JOIN public.dang_ky_suat ds
                ON ds.id = ct.dang_ky_suat_id
            ${where}
            GROUP BY
                tdn.id,
                tdn.ngay,
                tdn.nha_may_id,
                tdn.mon_an_id
        )
        SELECT
            s.ngay,
            nm.id AS nha_may_id,
            nm.ma_nha_may,
            nm.ten AS ten_nha_may,
            ma.id AS mon_an_id,
            ma.ten AS ten_mon_an,
            dm.nguyen_lieu,
            dm.so_gam_moi_suat,
            s.so_suat_can_chuan_bi,
            s.so_suat_da_nhan,
            s.so_suat_can_chuan_bi * dm.so_gam_moi_suat
                AS tong_so_gam
        FROM so_suat_theo_mon s
        JOIN public.nha_may nm
            ON nm.id = s.nha_may_id
        JOIN public.mon_an ma
            ON ma.id = s.mon_an_id
        JOIN public.dinh_muc dm
            ON dm.mon_an_id = ma.id
        WHERE s.so_suat_can_chuan_bi > 0
        ORDER BY s.ngay DESC, nm.ten, ma.ten, dm.nguyen_lieu;
    `;

    const { rows } = await db.query(sql, params);
    return rows;
};

module.exports = {
    getSummary,
    getIngredientSummary
};

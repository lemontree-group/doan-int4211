
const db = require('../config/db');

// Lấy thực đơn theo ID nhà máy và khoảng ngày
const getMenusByFactory = async (nhaMayId, tuNgay = null, denNgay = null) => {
    const sql = `
        SELECT
            td.id AS thuc_don_ngay_id,
            TO_CHAR(td.ngay, 'YYYY-MM-DD') AS ngay,
            td.nha_may_id,
            nm.ma_nha_may,
            nm.ten AS ten_nha_may,
            nm.gio_khoa_so,
            nm.don_gia_suat,
            td.da_khoa,
	    td.gioi_han_suat,

            ma.id AS mon_an_id,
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

        WHERE td.nha_may_id = $1
          AND ($2::date IS NULL OR td.ngay >= $2::date)
          AND ($3::date IS NULL OR td.ngay <= $3::date)

        ORDER BY
            td.ngay,
            ma.loai,
            ma.ten,
            td.id;
    `;

    const result = await db.query(sql, [
        nhaMayId,
        tuNgay,
        denNgay
    ]);

    return result.rows;
};

module.exports = {
    getMenusByFactory
};

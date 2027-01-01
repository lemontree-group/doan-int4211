const db = require('../config/db');

const createError = (message, statusCode = 400) => {
    const error = new Error(message);
    error.statusCode = statusCode;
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
        await client.query('ROLLBACK').catch(() => { });
        throw error;
    } finally {
        client.release();
    }
};

// Lấy thông tin phiếu và danh sách món theo schema hiện tại.
const getReceipt = async (client, registrationId, nhaMayId, lock = false) => {
    const result = await client.query(
        `SELECT
            dk.id,
            dk.cong_nhan_id,
            dk.thuc_don_ngay_id,
            dk.trang_thai,
            dk.ma_qr,
            dk.ngay,
            dk.da_nhan_luc,
            dk.created_at,
            cn.ma_nhan_vien,
            cn.ho_ten,
            cn.ca_lam,
            nm.id AS nha_may_id,
            nm.ma_nha_may,
            nm.ten AS ten_nha_may
         FROM public.dang_ky_suat dk
         JOIN public.cong_nhan cn
             ON cn.id = dk.cong_nhan_id
         JOIN public.nha_may nm
             ON nm.id = cn.nha_may_id
         WHERE dk.id = $1
           AND nm.id = $2
         ${lock ? 'FOR UPDATE OF dk' : ''}`,
        [registrationId, nhaMayId]
    );

    if (result.rows.length === 0) {
        throw createError('Không tìm thấy phiếu trong nhà máy này', 404);
    }

    const receipt = result.rows[0];

    const detailsResult = await client.query(
        `SELECT
            td.id AS thuc_don_ngay_id,
            td.ngay,
            td.mon_an_id,
            ma.ten AS ten_mon,
            ma.loai,
            ma.mo_ta,
            ma.anh_url,
            ma.calo,
            ma.canh_bao_di_ung
         FROM public.chi_tiet_dang_ky_suat ct
         JOIN public.thuc_don_ngay td
             ON td.id = ct.thuc_don_ngay_id
         JOIN public.mon_an ma
             ON ma.id = td.mon_an_id
         WHERE ct.dang_ky_suat_id = $1
            AND td.nha_may_id = $2
            AND td.ngay = $3
         ORDER BY td.id`,
        [registrationId, nhaMayId, receipt.ngay]
    );

    receipt.mon_an = detailsResult.rows;

    return receipt;
};

// Tra cứu bằng mã QR hoặc mã phiếu.
const lookupReceipt = async (code, nhaMayId) => {
    const normalizedCode = String(code || '').trim();

    if (!normalizedCode) {
        throw createError('Vui lòng nhập mã QR hoặc mã phiếu', 400);
    }

    const result = await db.query(
        `SELECT dk.id
     FROM public.dang_ky_suat dk
     JOIN public.cong_nhan cn
         ON cn.id = dk.cong_nhan_id
     WHERE cn.nha_may_id = $1
       AND (
           dk.ma_qr = $2
           OR dk.id::text = $2
       )
     ORDER BY
         CASE WHEN dk.ma_qr = $2 THEN 0 ELSE 1 END
     LIMIT 1`,
        [nhaMayId, normalizedCode]
    );

    if (result.rows.length === 0) {
        throw createError('Không tìm thấy phiếu trong nhà máy này', 404);
    }

    return getReceipt(
        { query: db.query },
        Number(result.rows[0].id),
        nhaMayId
    );
};

// Lấy snapshot chi tiết để ghi lịch sử.
const getDetailSnapshot = async (client, registrationId) => {
    const result = await client.query(
        `SELECT
            td.id AS thuc_don_ngay_id,
            td.ngay,
            td.mon_an_id,
            ma.ten AS ten_mon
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

const insertReceiptHistory = async (
    client,
    {
        registrationId,
        action,
        oldStatus,
        newStatus,
        details,
        actorId,
        actorType,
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
            JSON.stringify(details),
            JSON.stringify(details),
            actorId,
            actorType,
            note
        ]
    );
};

// Nhân viên căn tin xác nhận công nhân đã nhận suất.
const confirmReceipt = async (registrationId, nhaMayId, actorId) => {
    return withTransaction(async (client) => {
        const receipt = await getReceipt(
            client,
            registrationId,
            nhaMayId,
            true
        );

        if (receipt.trang_thai !== 'DANG_KY') {
            throw createError(
                receipt.trang_thai === 'DA_NHAN'
                    ? 'Phiếu này đã được xác nhận nhận suất'
                    : 'Phiếu không ở trạng thái được phép xác nhận',
                409
            );
        }

        const details = await getDetailSnapshot(client, registrationId);

        if (details.length === 0) {
            throw createError('Phiếu chưa có món ăn', 400);
        }

        const updateResult = await client.query(
            `UPDATE public.dang_ky_suat
     SET trang_thai = 'DA_NHAN',
         da_nhan_luc = NOW()
     WHERE id = $1
       AND trang_thai = 'DANG_KY'`,
            [registrationId]
        );

        if (updateResult.rowCount !== 1) {
            throw createError('Không thể xác nhận phiếu, vui lòng tải lại dữ liệu', 409);
        }

        await insertReceiptHistory(client, {
            registrationId,
            action: 'XAC_NHAN_NHAN_SUAT',
            oldStatus: 'DANG_KY',
            newStatus: 'DA_NHAN',
            details,
            actorId,
            actorType: 'NHAN_VIEN_CAN_TIN'
        });

        return getReceipt(
            client,
            registrationId,
            nhaMayId
        );
    });
};

// Quản lý nhà máy điều chỉnh xác nhận nhận suất bị nhầm.
const adjustReceipt = async (
    registrationId,
    nhaMayId,
    actorId,
    reason
) => {
    const normalizedReason = String(reason || '').trim();

    if (normalizedReason.length < 5) {
        throw createError('Lý do điều chỉnh phải có ít nhất 5 ký tự', 400);
    }

    if (normalizedReason.length > 500) {
        throw createError('Lý do điều chỉnh không được vượt quá 500 ký tự', 400);
    }

    return withTransaction(async (client) => {
        const receipt = await getReceipt(
            client,
            registrationId,
            nhaMayId,
            true
        );

        if (receipt.trang_thai !== 'DA_NHAN') {
            throw createError(
                'Chỉ được điều chỉnh phiếu đã xác nhận nhận suất',
                409
            );
        }

        const details = await getDetailSnapshot(client, registrationId);

        await client.query(
            `SET LOCAL app.receipt_adjustment = 'on'`
        );

        const updateResult = await client.query(
            `UPDATE public.dang_ky_suat
     SET trang_thai = 'DANG_KY',
         da_nhan_luc = NULL
     WHERE id = $1
       AND trang_thai = 'DA_NHAN'`,
            [registrationId]
        );

        if (updateResult.rowCount !== 1) {
            throw createError('Không thể điều chỉnh phiếu, vui lòng tải lại dữ liệu', 409);
        }
        await insertReceiptHistory(client, {
            registrationId,
            action: 'DIEU_CHINH_XAC_NHAN',
            oldStatus: 'DA_NHAN',
            newStatus: 'DANG_KY',
            details,
            actorId,
            actorType: 'QUAN_LY',
            note: normalizedReason
        });

        return getReceipt(
            client,
            registrationId,
            nhaMayId
        );
    });
};

module.exports = {
    lookupReceipt,
    confirmReceipt,
    adjustReceiptConfirmation: adjustReceipt
};
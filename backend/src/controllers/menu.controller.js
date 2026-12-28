
const menuService = require('../services/menu.service');

// API lấy danh sách thực đơn
const getMenus = async (req, res, next) => {
    try {
        // Lấy ID nhà máy từ JWT
        const nhaMayId = Number(req.user.nha_may_id);

        const { tuNgay, denNgay } = req.query;

        if (!Number.isInteger(nhaMayId) || nhaMayId <= 0) {
            return res.status(403).json({
                success: false,
                message: 'Tài khoản không thuộc nhà máy hợp lệ'
            });
        }

        // Kiểm tra định dạng ngày nếu có truyền lên
        const isValidDate = (value) => {
            if (value == null || value === '') return true;

            if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) {
                return false;
            }

            const date = new Date(`${value}T00:00:00Z`);

            return !Number.isNaN(date.getTime()) &&
                date.toISOString().slice(0, 10) === value;
        };

        if (!isValidDate(tuNgay) || !isValidDate(denNgay)) {
            return res.status(400).json({
                success: false,
                message: 'Ngày lọc không hợp lệ. Định dạng yêu cầu YYYY-MM-DD'
            });
        }

        if (tuNgay && denNgay && tuNgay > denNgay) {
            return res.status(400).json({
                success: false,
                message: 'Ngày bắt đầu không được lớn hơn ngày kết thúc'
            });
        }

        const rows = await menuService.getMenusByFactory(
            nhaMayId,
            tuNgay || null,
            denNgay || null
        );

        // Gom các món theo ngày thực đơn
        const menusMap = new Map();

        for (const row of rows) {
            if (!menusMap.has(row.ngay)) {
                menusMap.set(row.ngay, {
                    ngay: row.ngay,
                    ngay_ap_dung: row.ngay,
                    nha_may_id: row.nha_may_id,
                    ma_nha_may: row.ma_nha_may,
                    ten_nha_may: row.ten_nha_may,
                    gio_khoa_so: row.gio_khoa_so,
                    thoi_diem_chot: row.gio_khoa_so,
                    don_gia_suat: row.don_gia_suat,
                    cac_loai_suat: {
                        THUONG: [],
                        CHAY: []
                    }
                });
            }

            const menu = menusMap.get(row.ngay);

            const loaiMon = row.loai_mon;

            if (!menu.cac_loai_suat[loaiMon]) {
                continue;
            }

            menu.cac_loai_suat[loaiMon].push({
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

        return res.status(200).json({
            success: true,
            message: 'Lấy danh sách thực đơn thành công',
            data: Array.from(menusMap.values())
        });
    } catch (error) {
        next(error);
    }
};

module.exports = {
    getMenus
};

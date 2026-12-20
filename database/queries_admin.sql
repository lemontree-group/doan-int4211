-- ============================================================================
-- 03_queries_admin.sql
-- Bo cau truy van SQL trong tam cho Backend / App Admin (De 3 - INT4211)
-- Gồm: Khoa so theo gio, Chot suat, Phieu di cho (JOIN nhieu bang),
--      Cong no theo thang, Bao cao hai long & mon bi che nhieu nhat.
-- ============================================================================

-- 1. KIEM TRA QUY TAC KHOA SO (dung trong API POST/DELETE /dang-ky-suat)
-- Tra ve cho phep dang ky / huy hay khong (backend chan neu cho_phep = false)
SELECT
    m.ma_menu,
    m.ngay_ap_dung,
    m.thoi_diem_chot,
    m.da_khoa_so,
    (NOT m.da_khoa_so AND CURRENT_TIMESTAMP <= m.thoi_diem_chot) AS cho_phep_thay_doi
FROM menu m
WHERE m.ma_menu = 1; -- thay bang tham so $1

-- 2. KHOA SO THUC DON (API POST /chot-suat/khoa)
UPDATE menu
SET da_khoa_so = TRUE
WHERE ma_nha_may = 1 AND ngay_ap_dung = DATE '2026-12-22';

-- 3. CHOT SO SUAT THEO NHA MAY / CA / MON (API GET /chot-suat?nhaMay=&ngay=)
SELECT
    nm.ma_nha_may_code,
    nm.ten_nha_may,
    m.ngay_ap_dung,
    cn.ca_lam_viec,
    ma.ten_mon,
    dk.loai_suat,
    COUNT(*) AS tong_suat
FROM dang_ky_suat_an dk
JOIN menu m ON m.ma_menu = dk.ma_menu
JOIN nha_may nm ON nm.ma_nha_may = m.ma_nha_may
JOIN cong_nhan cn ON cn.ma_cn = dk.ma_cn
JOIN mon_an ma ON ma.ma_mon = dk.ma_mon
WHERE m.ngay_ap_dung = DATE '2026-12-22'
  AND dk.trang_thai IN ('DA_DANG_KY', 'DA_NHAN')
GROUP BY nm.ma_nha_may_code, nm.ten_nha_may, m.ngay_ap_dung, cn.ca_lam_viec, ma.ten_mon, dk.loai_suat
ORDER BY nm.ma_nha_may_code, cn.ca_lam_viec, dk.loai_suat, ma.ten_mon;

-- 4. XUAT PHIEU DI CHO (API GET /phieu-di-cho?ngay=)
-- Tong hop nguyen lieu = dinh_muc.so_luong * so_suat bang SQL JOIN nhieu bang
SELECT
    m.ngay_ap_dung,
    dm.ten_nguyen_lieu,
    dm.don_vi,
    SUM(dm.so_luong) AS tong_so_luong_can_mua
FROM dang_ky_suat_an dk
JOIN menu m ON m.ma_menu = dk.ma_menu
JOIN dinh_muc dm ON dm.ma_mon = dk.ma_mon
WHERE m.ngay_ap_dung = DATE '2026-12-22'
  AND dk.trang_thai IN ('DA_DANG_KY', 'DA_NHAN')
GROUP BY m.ngay_ap_dung, dm.ten_nguyen_lieu, dm.don_vi
ORDER BY dm.ten_nguyen_lieu;

-- 5. CONG NO THEO NHA MAY VA THANG (API GET /cong-no?nhaMay=&thang=)
SELECT
    nm.ma_nha_may_code,
    nm.ten_nha_may,
    TO_CHAR(m.ngay_ap_dung, 'YYYY-MM') AS thang,
    COUNT(*) AS so_suat_da_nhan,
    nm.don_gia_suat,
    COUNT(*) * nm.don_gia_suat AS thanh_tien
FROM dang_ky_suat_an dk
JOIN menu m ON m.ma_menu = dk.ma_menu
JOIN nha_may nm ON nm.ma_nha_may = m.ma_nha_may
WHERE dk.trang_thai = 'DA_NHAN'
  AND TO_CHAR(m.ngay_ap_dung, 'YYYY-MM') = '2026-12'
GROUP BY nm.ma_nha_may_code, nm.ten_nha_may, TO_CHAR(m.ngay_ap_dung, 'YYYY-MM'), nm.don_gia_suat
ORDER BY nm.ma_nha_may_code;

-- 6. BAO CAO DIEM HAI LONG TRUNG BINH THEO MON (API GET /bao-cao/hai-long?tu=&den=)
SELECT
    ma.ma_mon,
    ma.ten_mon,
    ma.loai_suat,
    COUNT(dg.ma_danh_gia) AS so_luot_danh_gia,
    ROUND(AVG(dg.diem_so)::numeric, 2) AS diem_trung_binh
FROM danh_gia dg
JOIN dang_ky_suat_an dk ON dk.ma_cn = dg.ma_cn AND dk.ma_menu = dg.ma_menu
JOIN mon_an ma ON ma.ma_mon = dk.ma_mon
JOIN menu m ON m.ma_menu = dg.ma_menu
WHERE m.ngay_ap_dung BETWEEN DATE '2026-12-01' AND DATE '2026-12-14'
GROUP BY ma.ma_mon, ma.ten_mon, ma.loai_suat
ORDER BY diem_trung_binh ASC, so_luot_danh_gia DESC;

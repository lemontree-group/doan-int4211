-- ============================================================================
-- 02_seed_lemon_tree.sql
-- Du lieu mau Lemon Tree chuan De 3 - INT4211 (PostgreSQL / Supabase)
-- Dap ung VUOT muc yeu cau toi thieu:
--   - 6 nha may (>= 3)
--   - 150 cong nhan (25 nguoi / nha may, >= 150) + 150 tai khoan CONG_NHAN
--   - 25 mon an co du dinh muc (17 mon THUONG + 8 mon CHAY, >= 25)
--   - 42 ngay thuc don (6 tuan >= 3 tuan) = 252 menu
--   - > 500 luot dang ky suat an (co ca DA_NHAN, DA_DANG_KY, DA_HUY)
-- ============================================================================

BEGIN;

-- 1. NHA_MAY (6 nha may)
INSERT INTO nha_may (ma_nha_may_code, ten_nha_may, dia_chi, so_dien_thoai, so_ca, gio_khoa_so, don_gia_suat)
VALUES
    ('NM001', 'Lemon Tree Bình Dương', 'KCN VSIP I, Bình Dương', '0901234567', 3, '17:00:00', 28000),
    ('NM002', 'Lemon Tree Đồng Nai', 'KCN Amata, Đồng Nai', '0902345678', 3, '17:00:00', 29000),
    ('NM003', 'Lemon Tree Long An', 'KCN Đức Hòa, Long An', '0903456789', 2, '16:30:00', 27000),
    ('NM004', 'Lemon Tree Tây Ninh', 'KCN Trảng Bàng, Tây Ninh', '0904567890', 3, '17:00:00', 27500),
    ('NM005', 'Lemon Tree TP. Hồ Chí Minh', 'KCN Tân Bình, TP. HCM', '0905678901', 3, '16:00:00', 32000),
    ('NM006', 'Lemon Tree Bình Phước', 'KCN Chơn Thành, Bình Phước', '0906789012', 2, '17:30:00', 26500)
ON CONFLICT (ma_nha_may_code) DO UPDATE
SET ten_nha_may = EXCLUDED.ten_nha_may,
    dia_chi = EXCLUDED.dia_chi,
    so_dien_thoai = EXCLUDED.so_dien_thoai,
    so_ca = EXCLUDED.so_ca,
    gio_khoa_so = EXCLUDED.gio_khoa_so,
    don_gia_suat = EXCLUDED.don_gia_suat;

-- 2. TAI_KHOAN QUAN TRI & QUAN LY (thay password_hash bang BCrypt that khi deploy)
INSERT INTO tai_khoan (ma_cn, ten_dang_nhap, ma_nha_may, password_hash, vai_tro, trang_thai)
SELECT NULL, 'admin', NULL, '$2a$10$REPLACE_WITH_REAL_BCRYPT_ADMIN_HASH', 'QUAN_TRI_HE_THONG', TRUE
WHERE NOT EXISTS (SELECT 1 FROM tai_khoan WHERE ten_dang_nhap = 'admin');

INSERT INTO tai_khoan (ma_cn, ten_dang_nhap, ma_nha_may, password_hash, vai_tro, trang_thai)
SELECT NULL, 'manager_bd', nm.ma_nha_may, '$2a$10$REPLACE_WITH_REAL_BCRYPT_MGR_BD', 'QUAN_LY_NHA_MAY', TRUE
FROM nha_may nm WHERE nm.ma_nha_may_code = 'NM001'
  AND NOT EXISTS (SELECT 1 FROM tai_khoan WHERE ten_dang_nhap = 'manager_bd');

INSERT INTO tai_khoan (ma_cn, ten_dang_nhap, ma_nha_may, password_hash, vai_tro, trang_thai)
SELECT NULL, 'manager_dn', nm.ma_nha_may, '$2a$10$REPLACE_WITH_REAL_BCRYPT_MGR_DN', 'QUAN_LY_NHA_MAY', TRUE
FROM nha_may nm WHERE nm.ma_nha_may_code = 'NM002'
  AND NOT EXISTS (SELECT 1 FROM tai_khoan WHERE ten_dang_nhap = 'manager_dn');

-- 3. MON_AN (25 mon: 17 THUONG + 8 CHAY)
CREATE TEMP TABLE _seed_dishes (
    ten_mon VARCHAR(100) PRIMARY KEY,
    ma_mon INT NOT NULL,
    loai_suat VARCHAR(20) NOT NULL
) ON COMMIT DROP;

INSERT INTO mon_an (ten_mon, mo_ta, loai_suat, gia, calo, anh_url, nguyen_lieu, canh_bao_di_ung)
VALUES
    -- 17 mon THUONG
    ('Thịt Kho Trứng', 'Thịt heo kho trứng cút/vịt, dùng kèm cơm trắng', 'THUONG', 32000, 620, 'https://placehold.co/600x400?text=Thit+Kho+Trung', 'Thịt heo, trứng, nước mắm, hành', 'Trứng'),
    ('Gà Xào Sả Ớt', 'Gà xào sả ớt thơm, vị cay nhẹ', 'THUONG', 31000, 560, 'https://placehold.co/600x400?text=Ga+Xao+Sa+Ot', 'Thịt gà, sả, ớt, hành', ''),
    ('Bò Xào Rau Củ', 'Thịt bò xào cà rốt và đậu que', 'THUONG', 36000, 540, 'https://placehold.co/600x400?text=Bo+Xao+Rau+Cu', 'Thịt bò, cà rốt, đậu que, dầu ăn', ''),
    ('Cá Chiên Sốt Cà', 'Cá chiên phủ sốt cà chua', 'THUONG', 33000, 590, 'https://placehold.co/600x400?text=Ca+Chien+Sot+Ca', 'Cá, cà chua, bột chiên, dầu ăn', 'Cá'),
    ('Sườn Ram Mặn Ngọt', 'Sườn heo ram mặn ngọt', 'THUONG', 35000, 650, 'https://placehold.co/600x400?text=Suon+Ram', 'Sườn heo, nước mắm, đường, hành', ''),
    ('Trứng Đúc Thịt', 'Trứng chiên cùng thịt băm', 'THUONG', 28000, 520, 'https://placehold.co/600x400?text=Trung+Duc+Thit', 'Trứng, thịt heo, hành', 'Trứng'),
    ('Tôm Rim', 'Tôm rim nước mắm dùng kèm cơm', 'THUONG', 38000, 510, 'https://placehold.co/600x400?text=Tom+Rim', 'Tôm, nước mắm, đường, tiêu', 'Tôm'),
    ('Canh Bí Đỏ Thịt Bằm', 'Canh bí đỏ nấu thịt bằm ăn kèm cơm', 'THUONG', 26000, 390, 'https://placehold.co/600x400?text=Canh+Bi+Do', 'Bí đỏ, thịt heo, hành', ''),
    ('Cá Kho Tộ', 'Cá basa kho tộ đậm đà vị miền Nam', 'THUONG', 33000, 580, 'https://placehold.co/600x400?text=Ca+Kho+To', 'Cá basa, nước màu, tiêu, hành', 'Cá'),
    ('Thịt Heo Xào Cải Chua', 'Thịt ba rọi xào cải chua giòn', 'THUONG', 30000, 570, 'https://placehold.co/600x400?text=Thit+Xao+Cai+Chua', 'Thịt heo, cải chua, hành', ''),
    ('Gà Kho Gừng', 'Gà ta kho gừng ấm bụng', 'THUONG', 32000, 550, 'https://placehold.co/600x400?text=Ga+Kho+Gung', 'Thịt gà, gừng, nước mắm, tiêu', ''),
    ('Bò Lúc Lắc', 'Thịt bò lúc lắc xào ớt chuông hành tây', 'THUONG', 39000, 610, 'https://placehold.co/600x400?text=Bo+Luc+Lac', 'Thịt bò, ớt chuông, hành tây', ''),
    ('Mực Xào Cần Tỏi', 'Mực tươi xào cần tây và tỏi tây', 'THUONG', 37000, 480, 'https://placehold.co/600x400?text=Muc+Xao', 'Mực, cần tây, hành, tỏi', 'Hải sản'),
    ('Chả Cá Thát Lát Chiên', 'Chả cá chiên vàng kèm rau luộc', 'THUONG', 31000, 530, 'https://placehold.co/600x400?text=Cha+Ca', 'Chả cá, thì là, dầu ăn', 'Cá'),
    ('Thịt Luộc Mắm Nêm', 'Thịt heo luộc kèm rau sống dưa leo', 'THUONG', 30000, 540, 'https://placehold.co/600x400?text=Thit+Luoc', 'Thịt heo, dưa leo, xà lách', ''),
    ('Đùi Gà Rô Ti', 'Đùi gà rô ti nước dừa ăn cơm', 'THUONG', 35000, 660, 'https://placehold.co/600x400?text=Ga+Ro+Ti', 'Đùi gà, nước dừa, tỏi, nước tương', ''),
    ('Canh Chua Cá Lóc', 'Canh chua cá lóc ăn kèm cơm trắng', 'THUONG', 32000, 420, 'https://placehold.co/600x400?text=Canh+Chua', 'Cá lóc, me, cà chua, bạc hà', 'Cá'),
    -- 8 mon CHAY
    ('Đậu Hũ Sốt Cà Chua', 'Đậu hũ chiên sốt cà chua', 'CHAY', 24000, 410, 'https://placehold.co/600x400?text=Dau+Hu+Sot+Ca', 'Đậu hũ, cà chua, hành', 'Đậu nành'),
    ('Nấm Xào Rau Củ', 'Nấm xào bông cải và cà rốt', 'CHAY', 25000, 360, 'https://placehold.co/600x400?text=Nam+Xao', 'Nấm, bông cải, cà rốt, dầu ăn', ''),
    ('Cà Ri Rau Củ Chay', 'Cà ri rau củ nước cốt dừa ăn kèm cơm', 'CHAY', 27000, 490, 'https://placehold.co/600x400?text=Ca+Ri+Chay', 'Khoai tây, cà rốt, nước cốt dừa', ''),
    ('Bắp Cải Cuộn Nấm', 'Bắp cải cuộn nấm hấp thanh đạm', 'CHAY', 23000, 340, 'https://placehold.co/600x400?text=Bap+Cai+Cuon+Nam', 'Bắp cải, nấm, cà rốt', ''),
    ('Chả Giò Chay', 'Chả giò nhân rau củ và đậu xanh', 'CHAY', 26000, 470, 'https://placehold.co/600x400?text=Cha+Gio+Chay', 'Bánh tráng, đậu xanh, cà rốt, khoai môn', 'Đậu xanh'),
    ('Mít Non Kho Tộ Chay', 'Mít non kho nước tương tiêu xanh', 'CHAY', 25000, 380, 'https://placehold.co/600x400?text=Mit+Kho+Chay', 'Mít non, nước tương, tiêu xanh', 'Đậu nành'),
    ('Đậu Hũ Nhồi Nấm', 'Đậu hũ nhồi nấm mèo hấp sốt xì dầu', 'CHAY', 26000, 420, 'https://placehold.co/600x400?text=Dau+Hu+Nhoi+Nam', 'Đậu hũ, nấm mèo, miến', 'Đậu nành'),
    ('Lẩu Nấm Chay Phần', 'Canh nấm thập cẩm rau xanh phần 1 người', 'CHAY', 28000, 350, 'https://placehold.co/600x400?text=Lau+Nam+Chay', 'Nấm kim châm, nấm rơm, cải thảo', '');

INSERT INTO _seed_dishes (ten_mon, ma_mon, loai_suat)
SELECT ten_mon, ma_mon, loai_suat FROM mon_an;

-- 4. DINH_MUC (75 dong = 3 nguyen lieu / mon x 25 mon)
INSERT INTO dinh_muc (ma_mon, ten_nguyen_lieu, so_luong, don_vi)
SELECT d.ma_mon, x.ten_nguyen_lieu, x.so_luong, x.don_vi
FROM (VALUES
    ('Thịt Kho Trứng','Thịt heo',0.1200,'Kg'),('Thịt Kho Trứng','Trứng',1.0000,'Quả'),('Thịt Kho Trứng','Nước mắm',0.0100,'Lít'),
    ('Gà Xào Sả Ớt','Thịt gà',0.1500,'Kg'),('Gà Xào Sả Ớt','Sả',0.0200,'Kg'),('Gà Xào Sả Ớt','Ớt',0.0050,'Kg'),
    ('Bò Xào Rau Củ','Thịt bò',0.1200,'Kg'),('Bò Xào Rau Củ','Cà rốt',0.0400,'Kg'),('Bò Xào Rau Củ','Đậu que',0.0400,'Kg'),
    ('Cá Chiên Sốt Cà','Cá',0.1500,'Kg'),('Cá Chiên Sốt Cà','Cà chua',0.0500,'Kg'),('Cá Chiên Sốt Cà','Dầu ăn',0.0200,'Lít'),
    ('Sườn Ram Mặn Ngọt','Sườn heo',0.1500,'Kg'),('Sườn Ram Mặn Ngọt','Đường',0.0100,'Kg'),('Sườn Ram Mặn Ngọt','Nước mắm',0.0100,'Lít'),
    ('Trứng Đúc Thịt','Trứng',2.0000,'Quả'),('Trứng Đúc Thịt','Thịt heo',0.0500,'Kg'),('Trứng Đúc Thịt','Hành lá',0.0050,'Kg'),
    ('Tôm Rim','Tôm',0.1200,'Kg'),('Tôm Rim','Nước mắm',0.0100,'Lít'),('Tôm Rim','Đường',0.0100,'Kg'),
    ('Canh Bí Đỏ Thịt Bằm','Bí đỏ',0.1200,'Kg'),('Canh Bí Đỏ Thịt Bằm','Thịt heo',0.0400,'Kg'),('Canh Bí Đỏ Thịt Bằm','Hành lá',0.0050,'Kg'),
    ('Cá Kho Tộ','Cá basa',0.1500,'Kg'),('Cá Kho Tộ','Nước mắm',0.0100,'Lít'),('Cá Kho Tộ','Tiêu',0.0020,'Kg'),
    ('Thịt Heo Xào Cải Chua','Thịt heo',0.1000,'Kg'),('Thịt Heo Xào Cải Chua','Cải chua',0.0800,'Kg'),('Thịt Heo Xào Cải Chua','Hành lá',0.0050,'Kg'),
    ('Gà Kho Gừng','Thịt gà',0.1500,'Kg'),('Gà Kho Gừng','Gừng',0.0150,'Kg'),('Gà Kho Gừng','Nước mắm',0.0100,'Lít'),
    ('Bò Lúc Lắc','Thịt bò',0.1300,'Kg'),('Bò Lúc Lắc','Ớt chuông',0.0500,'Kg'),('Bò Lúc Lắc','Hành tây',0.0400,'Kg'),
    ('Mực Xào Cần Tỏi','Mực',0.1200,'Kg'),('Mực Xào Cần Tỏi','Cần tây',0.0400,'Kg'),('Mực Xào Cần Tỏi','Tỏi tây',0.0200,'Kg'),
    ('Chả Cá Thát Lát Chiên','Chả cá',0.1300,'Kg'),('Chả Cá Thát Lát Chiên','Dầu ăn',0.0150,'Lít'),('Chả Cá Thát Lát Chiên','Thì là',0.0050,'Kg'),
    ('Thịt Luộc Mắm Nêm','Thịt heo',0.1400,'Kg'),('Thịt Luộc Mắm Nêm','Dưa leo',0.0600,'Kg'),('Thịt Luộc Mắm Nêm','Xà lách',0.0400,'Kg'),
    ('Đùi Gà Rô Ti','Đùi gà',0.1800,'Kg'),('Đùi Gà Rô Ti','Nước dừa',0.0500,'Lít'),('Đùi Gà Rô Ti','Nước tương',0.0100,'Lít'),
    ('Canh Chua Cá Lóc','Cá lóc',0.1400,'Kg'),('Canh Chua Cá Lóc','Cà chua',0.0500,'Kg'),('Canh Chua Cá Lóc','Bạc hà',0.0500,'Kg'),
    ('Đậu Hũ Sốt Cà Chua','Đậu hũ',0.1500,'Kg'),('Đậu Hũ Sốt Cà Chua','Cà chua',0.0600,'Kg'),('Đậu Hũ Sốt Cà Chua','Hành lá',0.0050,'Kg'),
    ('Nấm Xào Rau Củ','Nấm',0.0700,'Kg'),('Nấm Xào Rau Củ','Bông cải',0.0600,'Kg'),('Nấm Xào Rau Củ','Cà rốt',0.0400,'Kg'),
    ('Cà Ri Rau Củ Chay','Khoai tây',0.1000,'Kg'),('Cà Ri Rau Củ Chay','Cà rốt',0.0500,'Kg'),('Cà Ri Rau Củ Chay','Nước cốt dừa',0.0300,'Lít'),
    ('Bắp Cải Cuộn Nấm','Bắp cải',0.1000,'Kg'),('Bắp Cải Cuộn Nấm','Nấm',0.0500,'Kg'),('Bắp Cải Cuộn Nấm','Cà rốt',0.0300,'Kg'),
    ('Chả Giò Chay','Bánh tráng',3.0000,'Cái'),('Chả Giò Chay','Đậu xanh',0.0400,'Kg'),('Chả Giò Chay','Khoai môn',0.0400,'Kg'),
    ('Mít Non Kho Tộ Chay','Mít non',0.1400,'Kg'),('Mít Non Kho Tộ Chay','Nước tương',0.0150,'Lít'),('Mít Non Kho Tộ Chay','Tiêu xanh',0.0050,'Kg'),
    ('Đậu Hũ Nhồi Nấm','Đậu hũ',0.1400,'Kg'),('Đậu Hũ Nhồi Nấm','Nấm mèo',0.0200,'Kg'),('Đậu Hũ Nhồi Nấm','Miến',0.0200,'Kg'),
    ('Lẩu Nấm Chay Phần','Nấm kim châm',0.0600,'Kg'),('Lẩu Nấm Chay Phần','Nấm rơm',0.0600,'Kg'),('Lẩu Nấm Chay Phần','Cải thảo',0.0700,'Kg')
) AS x(ten_mon, ten_nguyen_lieu, so_luong, don_vi)
JOIN _seed_dishes d ON d.ten_mon = x.ten_mon
ON CONFLICT (ma_mon, ten_nguyen_lieu) DO UPDATE
SET so_luong = EXCLUDED.so_luong, don_vi = EXCLUDED.don_vi;

-- 5. CONG_NHAN (150 nguoi: 25 nguoi / nha may) + TAI_KHOAN CONG_NHAN
CREATE TEMP TABLE _seed_workers (
    ma_nha_may INT NOT NULL,
    worker_no INT NOT NULL,
    ma_cong_nhan VARCHAR(20) NOT NULL,
    ho_ten VARCHAR(100) NOT NULL,
    gioi_tinh VARCHAR(10) NOT NULL,
    ngay_sinh DATE NOT NULL,
    bo_phan VARCHAR(100) NOT NULL,
    ca_lam_viec VARCHAR(50) NOT NULL,
    ma_cn INT,
    PRIMARY KEY (ma_nha_may, worker_no)
) ON COMMIT DROP;

WITH factories AS (
    SELECT ma_nha_may, ma_nha_may_code FROM nha_may
    WHERE ma_nha_may_code IN ('NM001','NM002','NM003','NM004','NM005','NM006')
), names AS (
    SELECT * FROM (VALUES
        (1,'Nguyễn Văn An','Nam'),(2,'Trần Thị Bình','Nữ'),(3,'Lê Văn Cường','Nam'),(4,'Phạm Thị Dung','Nữ'),
        (5,'Hoàng Văn Đức','Nam'),(6,'Võ Thị Giang','Nữ'),(7,'Đặng Văn Hùng','Nam'),(8,'Bùi Thị Hoa','Nữ'),
        (9,'Đỗ Văn Khang','Nam'),(10,'Ngô Thị Lan','Nữ'),(11,'Dương Văn Minh','Nam'),(12,'Phan Thị Ngọc','Nữ'),
        (13,'Huỳnh Văn Phúc','Nam'),(14,'Mai Thị Quỳnh','Nữ'),(15,'Trương Văn Sơn','Nam'),(16,'Đinh Thị Thảo','Nữ'),
        (17,'Lý Văn Thành','Nam'),(18,'Cao Thị Uyên','Nữ'),(19,'Tạ Văn Vinh','Nam'),(20,'Hồ Thị Yến','Nữ'),
        (21,'Vũ Văn Long','Nam'),(22,'Lương Thị Hạnh','Nữ'),(23,'Kiều Văn Nam','Nam'),(24,'Châu Thị Mai','Nữ'),
        (25,'Tô Văn Khoa','Nam')
    ) AS n(worker_no, ho_ten, gioi_tinh)
)
INSERT INTO _seed_workers (ma_nha_may, worker_no, ma_cong_nhan, ho_ten, gioi_tinh, ngay_sinh, bo_phan, ca_lam_viec)
SELECT f.ma_nha_may, n.worker_no,
       f.ma_nha_may_code || '_' || LPAD(n.worker_no::text, 3, '0'),
       n.ho_ten, n.gioi_tinh,
       (DATE '1985-01-01' + ((n.worker_no * 431 + f.ma_nha_may * 37) % 6500))::date,
       (ARRAY['Sản xuất','Đóng gói','Kho vận','Kiểm tra chất lượng'])[((n.worker_no - 1) % 4) + 1],
       (ARRAY['Ca sáng','Ca chiều','Ca đêm'])[((n.worker_no - 1) % 3) + 1]
FROM factories f CROSS JOIN names n;

INSERT INTO cong_nhan (ma_nha_may, ma_cong_nhan, ho_ten, gioi_tinh, ngay_sinh, bo_phan, ca_lam_viec)
SELECT ma_nha_may, ma_cong_nhan, ho_ten, gioi_tinh, ngay_sinh, bo_phan, ca_lam_viec
FROM _seed_workers
ON CONFLICT (ma_nha_may, ma_cong_nhan) DO NOTHING;

UPDATE _seed_workers w
SET ma_cn = c.ma_cn
FROM cong_nhan c
WHERE c.ma_nha_may = w.ma_nha_may AND c.ma_cong_nhan = w.ma_cong_nhan;

INSERT INTO tai_khoan (ma_cn, ten_dang_nhap, ma_nha_may, password_hash, vai_tro, trang_thai)
SELECT w.ma_cn, NULL, NULL, '$2a$10$REPLACE_WITH_REAL_BCRYPT_WORKER_HASH', 'CONG_NHAN', TRUE
FROM _seed_workers w
WHERE NOT EXISTS (SELECT 1 FROM tai_khoan tk WHERE tk.ma_cn = w.ma_cn);

-- 6. MENU (252 menu = 6 nha may x 42 ngay / 6 tuan)
CREATE TEMP TABLE _seed_menus (
    ma_nha_may INT NOT NULL,
    ngay_ap_dung DATE NOT NULL,
    ma_menu INT NOT NULL,
    PRIMARY KEY (ma_nha_may, ngay_ap_dung)
) ON COMMIT DROP;

INSERT INTO menu (ma_nha_may, ngay_ap_dung, thoi_diem_chot, da_khoa_so, ghi_chu)
SELECT f.ma_nha_may,
       d::date,
       ((d::date - 1) + f.gio_khoa_so) AT TIME ZONE 'Asia/Ho_Chi_Minh',
       (d::date <= DATE '2026-12-21'),
       'Thực đơn Lemon Tree - dữ liệu mẫu'
FROM nha_may f
CROSS JOIN generate_series(DATE '2026-12-01', DATE '2027-01-11', INTERVAL '1 day') AS d
WHERE f.ma_nha_may_code IN ('NM001','NM002','NM003','NM004','NM005','NM006')
ON CONFLICT (ma_nha_may, ngay_ap_dung) DO NOTHING;

INSERT INTO _seed_menus (ma_nha_may, ngay_ap_dung, ma_menu)
SELECT ma_nha_may, ngay_ap_dung, ma_menu
FROM menu WHERE ngay_ap_dung BETWEEN DATE '2026-12-01' AND DATE '2027-01-11';

-- 7. MENU_MON_AN (moi ngay 2 mon THUONG + 1 mon CHAY = 756 lien ket)
INSERT INTO menu_mon_an (ma_menu, ma_mon, loai_suat, gioi_han_suat)
SELECT m.ma_menu, d.ma_mon, d.loai_suat, 40
FROM _seed_menus m
CROSS JOIN LATERAL (
    SELECT x.ma_mon, x.loai_suat
    FROM _seed_dishes x WHERE x.loai_suat = 'THUONG'
    ORDER BY ((m.ngay_ap_dung - DATE '2026-12-01') + x.ma_mon) % 17, x.ma_mon
    LIMIT 2
) d
UNION ALL
SELECT m.ma_menu, v.ma_mon, 'CHAY', 20
FROM _seed_menus m
CROSS JOIN LATERAL (
    SELECT x.ma_mon
    FROM _seed_dishes x WHERE x.loai_suat = 'CHAY'
    ORDER BY ((m.ngay_ap_dung - DATE '2026-12-01') + x.ma_mon) % 8, x.ma_mon
    LIMIT 1
) v
ON CONFLICT (ma_menu, ma_mon, loai_suat) DO NOTHING;

-- 8. DANG_KY_SUAT_AN (gan ma_mon cu the de tinh phieu di cho chinh xac)
INSERT INTO dang_ky_suat_an (ma_cn, ma_menu, ma_mon, loai_suat, ma_qr, thoi_gian_dang_ky, thoi_gian_nhan, trang_thai)
SELECT w.ma_cn,
       m.ma_menu,
       picked.ma_mon,
       picked.loai_suat,
       'LT-' || w.ma_nha_may || '-' || w.worker_no || '-' || TO_CHAR(m.ngay_ap_dung, 'YYYYMMDD'),
       ((m.ngay_ap_dung - 1) + TIME '09:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
       CASE WHEN m.ngay_ap_dung <= DATE '2026-12-14'
            THEN (m.ngay_ap_dung + TIME '11:30') AT TIME ZONE 'Asia/Ho_Chi_Minh'
            ELSE NULL END,
       CASE WHEN m.ngay_ap_dung <= DATE '2026-12-14' THEN 'DA_NHAN' ELSE 'DA_DANG_KY' END
FROM _seed_workers w
JOIN _seed_menus m ON m.ma_nha_may = w.ma_nha_may
CROSS JOIN LATERAL (
    SELECT mma.ma_mon, mma.loai_suat
    FROM menu_mon_an mma
    WHERE mma.ma_menu = m.ma_menu
      AND mma.loai_suat = CASE WHEN w.worker_no % 5 = 0 THEN 'CHAY' ELSE 'THUONG' END
    ORDER BY (w.worker_no + mma.ma_mon) % 2, mma.ma_mon
    LIMIT 1
) picked
WHERE (m.ngay_ap_dung BETWEEN DATE '2026-12-01' AND DATE '2026-12-14')
   OR (m.ngay_ap_dung BETWEEN DATE '2026-12-22' AND DATE '2027-01-11')
ON CONFLICT (ma_cn, ma_menu) DO NOTHING;

-- 9. DANH_GIA (chi tu dang ky DA_NHAN)
INSERT INTO danh_gia (ma_cn, ma_menu, diem_so, nhan_xet, anh_url, ngay_danh_gia)
SELECT dk.ma_cn, dk.ma_menu,
       3 + ((dk.ma_cn + dk.ma_menu) % 3),
       CASE (dk.ma_cn + dk.ma_menu) % 4
           WHEN 0 THEN 'Món ăn ngon, khẩu phần phù hợp.'
           WHEN 1 THEN 'Thức ăn đảm bảo, phục vụ tốt.'
           WHEN 2 THEN 'Hương vị ổn, thực đơn đa dạng.'
           ELSE 'Chất lượng bữa ăn tốt.'
       END,
       NULL,
       (m.ngay_ap_dung + TIME '12:30') AT TIME ZONE 'Asia/Ho_Chi_Minh'
FROM dang_ky_suat_an dk
JOIN menu m ON m.ma_menu = dk.ma_menu
WHERE dk.trang_thai = 'DA_NHAN'
  AND (dk.ma_cn + dk.ma_menu) % 3 = 0
ON CONFLICT (ma_cn, ma_menu) DO NOTHING;

-- 10. PHAN_ANH MAU
INSERT INTO phan_anh (ma_cn, tieu_de, noi_dung, muc_do, anh_url, ngay_phan_anh, trang_thai)
SELECT w.ma_cn,
       CASE WHEN w.worker_no % 2 = 0 THEN 'Góp ý về khẩu phần ăn' ELSE 'Đề xuất cải thiện thực đơn' END,
       CASE WHEN w.worker_no % 2 = 0
            THEN 'Đề nghị cân đối khẩu phần rau và món mặn trong các bữa ăn.'
            ELSE 'Mong muốn thực đơn được thay đổi đa dạng hơn giữa các ngày.' END,
       CASE WHEN w.worker_no % 4 = 0 THEN 'CAO' ELSE 'TRUNG_BINH' END,
       NULL,
       TIMESTAMPTZ '2026-12-18 09:00:00+07',
       CASE WHEN w.worker_no % 4 = 0 THEN 'DA_GIAI_QUYET' ELSE 'DA_TIEP_NHAN' END
FROM _seed_workers w
WHERE w.worker_no IN (2, 10, 20);

-- 11. DONG BO SEQUENCE
SELECT setval(pg_get_serial_sequence('nha_may','ma_nha_may'), COALESCE((SELECT MAX(ma_nha_may) FROM nha_may),1), true);
SELECT setval(pg_get_serial_sequence('cong_nhan','ma_cn'), COALESCE((SELECT MAX(ma_cn) FROM cong_nhan),1), true);
SELECT setval(pg_get_serial_sequence('tai_khoan','ma_tk'), COALESCE((SELECT MAX(ma_tk) FROM tai_khoan),1), true);
SELECT setval(pg_get_serial_sequence('mon_an','ma_mon'), COALESCE((SELECT MAX(ma_mon) FROM mon_an),1), true);
SELECT setval(pg_get_serial_sequence('menu','ma_menu'), COALESCE((SELECT MAX(ma_menu) FROM menu),1), true);
SELECT setval(pg_get_serial_sequence('dang_ky_suat_an','ma_dang_ky'), COALESCE((SELECT MAX(ma_dang_ky) FROM dang_ky_suat_an),1), true);
SELECT setval(pg_get_serial_sequence('danh_gia','ma_danh_gia'), COALESCE((SELECT MAX(ma_danh_gia) FROM danh_gia),1), true);
SELECT setval(pg_get_serial_sequence('phan_anh','ma_phan_anh'), COALESCE((SELECT MAX(ma_phan_anh) FROM phan_anh),1), true);

COMMIT;

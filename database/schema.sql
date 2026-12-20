-- ============================================================================
-- 01_schema.sql
-- DO AN INT4211 - DE 3: HE THONG DAT SUAT AN CONG NGHIEP (LEMON TREE)
-- PostgreSQL / Supabase
-- Ban nang cap: giu nguyen 10 bang goc, bo sung cot nghiep vu & rang buoc
-- dap ung day du API va yeu cau cham diem cua giang vien.
-- ============================================================================

-- 1. NHA_MAY
CREATE TABLE nha_may (
    ma_nha_may SERIAL PRIMARY KEY,
    ma_nha_may_code VARCHAR(20) NOT NULL UNIQUE,
    ten_nha_may VARCHAR(100) NOT NULL,
    dia_chi TEXT,
    so_dien_thoai VARCHAR(20),
    so_ca INT NOT NULL DEFAULT 3 CHECK (so_ca > 0),
    gio_khoa_so TIME NOT NULL DEFAULT '17:00:00',
    don_gia_suat NUMERIC(10,2) NOT NULL DEFAULT 28000 CHECK (don_gia_suat >= 0)
);

-- 2. CONG_NHAN
CREATE TABLE cong_nhan (
    ma_cn SERIAL PRIMARY KEY,
    ma_nha_may INT NOT NULL,
    ma_cong_nhan VARCHAR(20) NOT NULL,
    ho_ten VARCHAR(100) NOT NULL,
    gioi_tinh VARCHAR(10),
    ngay_sinh DATE,
    bo_phan VARCHAR(100),
    ca_lam_viec VARCHAR(50),

    CONSTRAINT fk_cong_nhan_nha_may
        FOREIGN KEY (ma_nha_may)
        REFERENCES nha_may(ma_nha_may),

    CONSTRAINT uq_ma_cong_nhan
        UNIQUE (ma_nha_may, ma_cong_nhan)
);

-- 3. TAI_KHOAN
CREATE TABLE tai_khoan (
    ma_tk SERIAL PRIMARY KEY,
    ma_cn INT UNIQUE,
    ten_dang_nhap VARCHAR(50) UNIQUE,
    ma_nha_may INT,
    password_hash VARCHAR(255) NOT NULL,
    vai_tro VARCHAR(30) NOT NULL
        CHECK (
            vai_tro IN (
                'QUAN_TRI_HE_THONG',
                'QUAN_LY_NHA_MAY',
                'CONG_NHAN'
            )
        ),
    trang_thai BOOLEAN NOT NULL DEFAULT TRUE,

    CONSTRAINT fk_tai_khoan_cong_nhan
        FOREIGN KEY (ma_cn)
        REFERENCES cong_nhan(ma_cn)
        ON DELETE CASCADE,

    CONSTRAINT fk_tai_khoan_nha_may
        FOREIGN KEY (ma_nha_may)
        REFERENCES nha_may(ma_nha_may),

    CONSTRAINT chk_tai_khoan_phan_quyen
        CHECK (
            (
                vai_tro = 'QUAN_TRI_HE_THONG'
                AND ma_cn IS NULL
                AND ma_nha_may IS NULL
                AND ten_dang_nhap IS NOT NULL
            )
            OR
            (
                vai_tro = 'QUAN_LY_NHA_MAY'
                AND ma_cn IS NULL
                AND ma_nha_may IS NOT NULL
                AND ten_dang_nhap IS NOT NULL
            )
            OR
            (
                vai_tro = 'CONG_NHAN'
                AND ma_cn IS NOT NULL
                AND ma_nha_may IS NULL
                AND ten_dang_nhap IS NULL
            )
        )
);

-- 4. MON_AN
CREATE TABLE mon_an (
    ma_mon SERIAL PRIMARY KEY,
    ten_mon VARCHAR(100) NOT NULL,
    mo_ta TEXT,
    loai_suat VARCHAR(20) NOT NULL DEFAULT 'THUONG'
        CHECK (loai_suat IN ('THUONG', 'CHAY')),
    gia NUMERIC(10,2) NOT NULL CHECK (gia >= 0),
    calo INT CHECK (calo IS NULL OR calo > 0),
    anh_url TEXT,
    nguyen_lieu TEXT,
    canh_bao_di_ung TEXT
);

-- 5. MENU
CREATE TABLE menu (
    ma_menu SERIAL PRIMARY KEY,
    ma_nha_may INT NOT NULL,
    ngay_ap_dung DATE NOT NULL,
    thoi_diem_chot TIMESTAMPTZ NOT NULL,
    da_khoa_so BOOLEAN NOT NULL DEFAULT FALSE,
    ghi_chu TEXT,

    CONSTRAINT fk_menu_nha_may
        FOREIGN KEY (ma_nha_may)
        REFERENCES nha_may(ma_nha_may),

    CONSTRAINT uq_menu_nha_may_ngay
        UNIQUE (ma_nha_may, ngay_ap_dung)
);

-- 6. MENU_MON_AN
CREATE TABLE menu_mon_an (
    ma_menu INT NOT NULL,
    ma_mon INT NOT NULL,
    loai_suat VARCHAR(20) NOT NULL
        CHECK (loai_suat IN ('THUONG', 'CHAY')),
    gioi_han_suat INT CHECK (gioi_han_suat IS NULL OR gioi_han_suat > 0),

    PRIMARY KEY (ma_menu, ma_mon, loai_suat),

    CONSTRAINT fk_mma_menu
        FOREIGN KEY (ma_menu)
        REFERENCES menu(ma_menu)
        ON DELETE CASCADE,

    CONSTRAINT fk_mma_mon
        FOREIGN KEY (ma_mon)
        REFERENCES mon_an(ma_mon)
);

-- 7. DANG_KY_SUAT_AN
CREATE TABLE dang_ky_suat_an (
    ma_dang_ky SERIAL PRIMARY KEY,
    ma_cn INT NOT NULL,
    ma_menu INT NOT NULL,
    ma_mon INT,
    loai_suat VARCHAR(20) NOT NULL
        CHECK (loai_suat IN ('THUONG', 'CHAY')),
    ma_qr VARCHAR(255) UNIQUE,
    thoi_gian_dang_ky TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    thoi_gian_nhan TIMESTAMPTZ,
    trang_thai VARCHAR(20) NOT NULL DEFAULT 'DA_DANG_KY'
        CHECK (
            trang_thai IN (
                'DA_DANG_KY',
                'DA_HUY',
                'DA_NHAN'
            )
        ),

    CONSTRAINT uq_dang_ky
        UNIQUE (ma_cn, ma_menu),

    CONSTRAINT chk_dksa_thoi_gian_nhan
        CHECK (
            (trang_thai = 'DA_NHAN' AND thoi_gian_nhan IS NOT NULL)
            OR (trang_thai <> 'DA_NHAN' AND thoi_gian_nhan IS NULL)
        ),

    CONSTRAINT chk_dksa_thu_tu_thoi_gian
        CHECK (
            thoi_gian_nhan IS NULL
            OR thoi_gian_nhan >= thoi_gian_dang_ky
        ),

    CONSTRAINT fk_dksa_congnhan
        FOREIGN KEY (ma_cn)
        REFERENCES cong_nhan(ma_cn),

    CONSTRAINT fk_dksa_menu
        FOREIGN KEY (ma_menu)
        REFERENCES menu(ma_menu),

    CONSTRAINT fk_dksa_mon_an
        FOREIGN KEY (ma_mon)
        REFERENCES mon_an(ma_mon)
);

-- 8. DANH_GIA
CREATE TABLE danh_gia (
    ma_danh_gia SERIAL PRIMARY KEY,
    ma_cn INT NOT NULL,
    ma_menu INT NOT NULL,
    diem_so INT NOT NULL CHECK (diem_so BETWEEN 1 AND 5),
    nhan_xet TEXT,
    anh_url TEXT,
    ngay_danh_gia TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_danh_gia_cong_nhan_menu
        UNIQUE (ma_cn, ma_menu),

    CONSTRAINT fk_danhgia_congnhan
        FOREIGN KEY (ma_cn)
        REFERENCES cong_nhan(ma_cn),

    CONSTRAINT fk_danhgia_menu
        FOREIGN KEY (ma_menu)
        REFERENCES menu(ma_menu)
);

-- 9. PHAN_ANH
CREATE TABLE phan_anh (
    ma_phan_anh SERIAL PRIMARY KEY,
    ma_cn INT NOT NULL,
    tieu_de VARCHAR(200) NOT NULL,
    noi_dung TEXT NOT NULL,
    muc_do VARCHAR(20) NOT NULL DEFAULT 'TRUNG_BINH'
        CHECK (muc_do IN ('THAP', 'TRUNG_BINH', 'CAO', 'KHAN_CAP')),
    anh_url TEXT,
    ngay_phan_anh TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    trang_thai VARCHAR(30) NOT NULL DEFAULT 'DA_TIEP_NHAN'
        CHECK (
            trang_thai IN (
                'DA_TIEP_NHAN',
                'DANG_XU_LY',
                'DA_GIAI_QUYET'
            )
        ),

    CONSTRAINT fk_phananh_congnhan
        FOREIGN KEY (ma_cn)
        REFERENCES cong_nhan(ma_cn)
);

-- 10. DINH_MUC
CREATE TABLE dinh_muc (
    ma_mon INT NOT NULL,
    ten_nguyen_lieu VARCHAR(100) NOT NULL,
    so_luong NUMERIC(10,4) NOT NULL CHECK (so_luong > 0),
    don_vi VARCHAR(20) NOT NULL,

    PRIMARY KEY (ma_mon, ten_nguyen_lieu),

    CONSTRAINT fk_dinh_muc_mon_an
        FOREIGN KEY (ma_mon)
        REFERENCES mon_an(ma_mon)
        ON DELETE CASCADE
);

-- ============================================================================
-- INDEX TOI UU TRUY VAN
-- ============================================================================
CREATE INDEX idx_cong_nhan_nha_may ON cong_nhan(ma_nha_may);
CREATE INDEX idx_tai_khoan_nha_may ON tai_khoan(ma_nha_may);
CREATE INDEX idx_tai_khoan_vai_tro ON tai_khoan(vai_tro);
CREATE INDEX idx_menu_ngay_ap_dung ON menu(ngay_ap_dung);
CREATE INDEX idx_dang_ky_ma_cn ON dang_ky_suat_an(ma_cn);
CREATE INDEX idx_dang_ky_ma_menu ON dang_ky_suat_an(ma_menu);
CREATE INDEX idx_dang_ky_ma_mon ON dang_ky_suat_an(ma_mon);
CREATE INDEX idx_dang_ky_trang_thai ON dang_ky_suat_an(trang_thai);
CREATE INDEX idx_danh_gia_ma_menu ON danh_gia(ma_menu);
CREATE INDEX idx_phan_anh_ma_cn ON phan_anh(ma_cn);
CREATE INDEX idx_phan_anh_trang_thai ON phan_anh(trang_thai);

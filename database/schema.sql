-- ============================================================================
-- LEMON TREE - INT4211
-- schema.sql: Cấu trúc bảng, khóa, ràng buộc và chỉ mục cho Database mới.
-- PostgreSQL / Supabase
--
-- Lưu ý:
--   1. File này tạo 12 bảng nghiệp vụ theo cấu trúc Supabase mới.
--   2. Các VIEW, function và trigger nghiệp vụ đang có trên Supabase được
--      quản lý riêng; không tự dựng lại khi chưa có định nghĩa SQL gốc.
--   3. Các function/trigger kiểm tra hạn đăng ký, khóa thực đơn và đồng bộ
--      thời gian VN phải được triển khai bằng migration tương ứng.
--   4. Chạy trên database mới, rỗng. Không chạy đè lên database đang có dữ liệu.
-- ============================================================================

BEGIN;

CREATE TABLE public.nha_may (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ma_nha_may VARCHAR NOT NULL UNIQUE,
    ten VARCHAR NOT NULL,
    dia_chi TEXT,
    so_ca INTEGER NOT NULL CHECK (so_ca BETWEEN 1 AND 4),
    gio_khoa_so TIME NOT NULL,
    don_gia_suat NUMERIC NOT NULL CHECK (don_gia_suat > 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE public.ca_an_nha_may (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nha_may_id BIGINT NOT NULL
        REFERENCES public.nha_may(id) ON DELETE CASCADE,
    so_ca INTEGER NOT NULL CHECK (so_ca >= 1),
    gio_bat_dau TIME NOT NULL,
    gio_ket_thuc TIME NOT NULL,
    CONSTRAINT uq_ca_an_nha_may UNIQUE (nha_may_id, so_ca),
    CONSTRAINT ck_ca_an_gio CHECK (gio_ket_thuc > gio_bat_dau)
);

CREATE TABLE public.cong_nhan (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nha_may_id BIGINT NOT NULL
        REFERENCES public.nha_may(id) ON DELETE CASCADE,
    ma_nhan_vien VARCHAR NOT NULL,
    ho_ten VARCHAR NOT NULL,
    mat_khau_hash TEXT NOT NULL,
    ca_lam INTEGER NOT NULL CHECK (ca_lam >= 1),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_cong_nhan_nha_may_ma UNIQUE (nha_may_id, ma_nhan_vien)
);

CREATE TABLE public.tai_khoan (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ten_dang_nhap VARCHAR NOT NULL UNIQUE,
    ho_ten VARCHAR NOT NULL,
    mat_khau_hash TEXT NOT NULL,
    vai_tro VARCHAR NOT NULL,
    nha_may_id BIGINT
        REFERENCES public.nha_may(id) ON DELETE RESTRICT,
    trang_thai BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_tai_khoan_vai_tro_nha_may CHECK (
        (vai_tro = 'QUAN_TRI_HE_THONG' AND nha_may_id IS NULL)
        OR
        (vai_tro IN ('QUAN_LY_NHA_MAY', 'NHAN_VIEN_CAN_TIN')
            AND nha_may_id IS NOT NULL)
    )
);

CREATE UNIQUE INDEX uq_tai_khoan_quan_ly_nha_may
    ON public.tai_khoan(nha_may_id)
    WHERE vai_tro = 'QUAN_LY_NHA_MAY';

CREATE UNIQUE INDEX uq_tai_khoan_quan_tri
    ON public.tai_khoan(vai_tro)
    WHERE vai_tro = 'QUAN_TRI_HE_THONG';

CREATE TABLE public.mon_an (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ten VARCHAR NOT NULL UNIQUE,
    mo_ta TEXT,
    anh_url TEXT,
    loai VARCHAR NOT NULL CHECK (loai IN ('THUONG', 'CHAY')),
    calo INTEGER CHECK (calo >= 0),
    canh_bao_di_ung TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE public.dinh_muc (
    mon_an_id BIGINT NOT NULL
        REFERENCES public.mon_an(id) ON DELETE CASCADE,
    nguyen_lieu VARCHAR NOT NULL,
    so_gam_moi_suat NUMERIC NOT NULL CHECK (so_gam_moi_suat > 0),
    PRIMARY KEY (mon_an_id, nguyen_lieu)
);

CREATE TABLE public.thuc_don_ngay (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ngay DATE NOT NULL,
    nha_may_id BIGINT NOT NULL
        REFERENCES public.nha_may(id) ON DELETE CASCADE,
    mon_an_id BIGINT NOT NULL
        REFERENCES public.mon_an(id) ON DELETE RESTRICT,
    gioi_han_suat INTEGER CHECK (gioi_han_suat IS NULL OR gioi_han_suat > 0),
    da_khoa BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_thuc_don_nha_may_ngay_mon
        UNIQUE (nha_may_id, ngay, mon_an_id)
);

CREATE TABLE public.dang_ky_suat (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cong_nhan_id BIGINT NOT NULL
        REFERENCES public.cong_nhan(id) ON DELETE CASCADE,
    thuc_don_ngay_id BIGINT NOT NULL
        REFERENCES public.thuc_don_ngay(id) ON DELETE RESTRICT,
    trang_thai VARCHAR NOT NULL DEFAULT 'DANG_KY'
        CHECK (trang_thai IN ('DANG_KY', 'DA_HUY', 'DA_NHAN')),
    ma_qr VARCHAR NOT NULL UNIQUE,
    da_nhan_luc TIMESTAMPTZ,
    da_nhan_luc_vn TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at_vn TEXT,
    ngay DATE NOT NULL,
    CONSTRAINT uq_dang_ky_cong_nhan_thuc_don
        UNIQUE (cong_nhan_id, thuc_don_ngay_id),
    CONSTRAINT uq_dang_ky_cong_nhan_ngay
        UNIQUE (cong_nhan_id, ngay)
);

CREATE TABLE public.chi_tiet_dang_ky_suat (
    dang_ky_suat_id BIGINT NOT NULL
        REFERENCES public.dang_ky_suat(id) ON DELETE CASCADE,
    thuc_don_ngay_id BIGINT NOT NULL
        REFERENCES public.thuc_don_ngay(id) ON DELETE RESTRICT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (dang_ky_suat_id, thuc_don_ngay_id)
);

CREATE TABLE public.lich_su_dang_ky_suat (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    dang_ky_suat_id BIGINT NOT NULL
        REFERENCES public.dang_ky_suat(id) ON DELETE RESTRICT,
    hanh_dong VARCHAR NOT NULL CHECK (hanh_dong IN (
        'KHOI_TAO_DU_LIEU_CU',
        'DANG_KY',
        'THAY_DOI_MON',
        'HUY_DANG_KY',
        'DANG_KY_LAI',
        'HOAN_TAC_HUY',
        'XAC_NHAN_NHAN_SUAT',
        'DIEU_CHINH_XAC_NHAN'
    )),
    trang_thai_cu VARCHAR,
    trang_thai_moi VARCHAR,
    chi_tiet_cu JSONB NOT NULL DEFAULT '[]'::JSONB,
    chi_tiet_moi JSONB NOT NULL DEFAULT '[]'::JSONB,
    thoi_diem TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    nguoi_thuc_hien_id BIGINT,
    loai_nguoi_thuc_hien VARCHAR NOT NULL CHECK (loai_nguoi_thuc_hien IN (
        'CONG_NHAN', 'QUAN_LY', 'QUAN_TRI',
        'NHAN_VIEN_CAN_TIN', 'HE_THONG'
    )),
    ghi_chu TEXT
);

CREATE TABLE public.danh_gia (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    dang_ky_suat_id BIGINT NOT NULL UNIQUE
        REFERENCES public.dang_ky_suat(id) ON DELETE CASCADE,
    so_sao INTEGER NOT NULL CHECK (so_sao BETWEEN 1 AND 5),
    noi_dung TEXT,
    anh_url TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at_vn TEXT
);

CREATE TABLE public.phan_anh (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nha_may_id BIGINT NOT NULL
        REFERENCES public.nha_may(id) ON DELETE CASCADE,
    ngay DATE NOT NULL,
    noi_dung TEXT NOT NULL,
    muc_do VARCHAR NOT NULL DEFAULT 'TRUNG_BINH'
        CHECK (muc_do IN ('THAP', 'TRUNG_BINH', 'CAO', 'KHAN_CAP')),
    trang_thai_xu_ly VARCHAR NOT NULL DEFAULT 'CHUA_XU_LY'
        CHECK (trang_thai_xu_ly IN ('CHUA_XU_LY', 'DANG_XU_LY', 'DA_XU_LY')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at_vn TEXT
);

-- Các chỉ mục phục vụ truy vấn thường dùng.
CREATE INDEX idx_cong_nhan_nha_may
    ON public.cong_nhan(nha_may_id);
CREATE INDEX idx_thuc_don_ngay_lookup
    ON public.thuc_don_ngay(nha_may_id, ngay);
CREATE INDEX idx_chi_tiet_dang_ky_thuc_don
    ON public.chi_tiet_dang_ky_suat(thuc_don_ngay_id);
CREATE INDEX idx_dang_ky_cong_nhan
    ON public.dang_ky_suat(cong_nhan_id);
CREATE INDEX idx_dang_ky_thuc_don
    ON public.dang_ky_suat(thuc_don_ngay_id, trang_thai);
CREATE INDEX idx_lich_su_dang_ky_hanh_dong
    ON public.lich_su_dang_ky_suat(hanh_dong);
CREATE INDEX idx_lich_su_dang_ky_phieu_thoi_diem
    ON public.lich_su_dang_ky_suat(dang_ky_suat_id, thoi_diem DESC);
CREATE INDEX idx_phan_anh_nha_may_ngay
    ON public.phan_anh(nha_may_id, ngay);

COMMIT;

-- Kết thúc schema bảng/constraint/index.
-- Không bao gồm VIEW, function và trigger vì cần lấy định nghĩa SQL gốc
-- từ Supabase để bảo đảm đồng nhất tuyệt đối với môi trường đang chạy.

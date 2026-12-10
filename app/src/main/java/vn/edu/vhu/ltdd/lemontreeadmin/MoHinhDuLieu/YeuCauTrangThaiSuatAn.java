package vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu;

import com.google.gson.annotations.SerializedName;

public class YeuCauTrangThaiSuatAn {
    @SerializedName("dang_phuc_vu")
    private boolean dangPhucVu;

    public YeuCauTrangThaiSuatAn(boolean dangPhucVu) {
        this.dangPhucVu = dangPhucVu;
    }
}
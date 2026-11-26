package vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu;

import com.google.gson.annotations.SerializedName;

public class YeuCauDangNhap {

    @SerializedName("tenDangNhap")
    private String tenDangNhap;

    @SerializedName("matKhau")
    private String matKhau;

    public YeuCauDangNhap(String tenDangNhap, String matKhau) {
        this.tenDangNhap = tenDangNhap;
        this.matKhau = matKhau;
    }
}
package vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu;

import com.google.gson.annotations.SerializedName;

public class YeuCauTaoSuatAn {
    @SerializedName("ten_suat")
    private String tenSuat;

    @SerializedName("gia_tien")
    private int giaTien;

    @SerializedName("mo_ta")
    private String moTa;

    @SerializedName("anh_url")
    private String anhUrl;

    @SerializedName("dang_phuc_vu")
    private boolean dangPhucVu;

    public YeuCauTaoSuatAn(String tenSuat, int giaTien, String moTa, String anhUrl, boolean dangPhucVu) {
        this.tenSuat = tenSuat;
        this.giaTien = giaTien;
        this.moTa = moTa;
        this.anhUrl = anhUrl;
        this.dangPhucVu = dangPhucVu;
    }
}
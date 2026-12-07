package vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu;

import com.google.gson.annotations.SerializedName;

public class YeuCauCapNhatSuatAn {
    @SerializedName("ten_suat")
    private String tenSuat;

    @SerializedName("gia_tien")
    private int giaTien;

    public YeuCauCapNhatSuatAn(String tenSuat, int giaTien) {
        this.tenSuat = tenSuat;
        this.giaTien = giaTien;
    }
}
package vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu;

import com.google.gson.annotations.SerializedName;

public class PhanHoiSuatAn {
    @SerializedName("success")
    private boolean success;

    @SerializedName("message")
    private String message;

    @SerializedName("data")
    private MonAn data;

    @SerializedName("id")
    private int id;

    @SerializedName("ma_mon")
    private int maMon;

    @SerializedName("ten_mon")
    private String tenMon;

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public MonAn getData() {
        return data;
    }

    public int getId() {
        if (data != null && data.maMon != 0) {
            return data.maMon;
        }
        if (maMon != 0) {
            return maMon;
        }
        return id;
    }

    public String getTenMon() {
        if (data != null && data.tenMon != null) {
            return data.tenMon;
        }
        return tenMon;
    }
}
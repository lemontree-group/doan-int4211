package vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu;

import com.google.gson.annotations.SerializedName;

public class NhaMay {
    @SerializedName(value = "id", alternate = {"nha_may_id", "ma_nha_may_id"})
    public int maNhaMay;

    @SerializedName(value = "ma_nha_may", alternate = {"maNhaMayCode", "code"})
    public String maNhaMayCode;

    @SerializedName(value = "ten", alternate = {"ten_nha_may", "tenNhaMay", "name"})
    public String tenNhaMay;

    @SerializedName(value = "dia_chi", alternate = {"diaChi", "address"})
    public String diaChi;

    @SerializedName(value = "so_dien_thoai", alternate = {"sdt", "phone"})
    public String soDienThoai;

    @SerializedName(value = "gio_khoa_so", alternate = {"gioKhoaSo"})
    public String gioKhoaSo;

    @SerializedName(value = "don_gia_suat", alternate = {"donGiaSuat"})
    public String donGiaSuat;
}

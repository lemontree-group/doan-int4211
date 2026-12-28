package vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu;

import com.google.gson.annotations.SerializedName;

public class MonAn {
    @SerializedName(value = "id", alternate = {"ma_mon", "maMon"})
    public int maMon;

    @SerializedName(value = "ten", alternate = {"ten_mon", "tenMon", "name", "title"})
    public String tenMon;

    @SerializedName(value = "mo_ta", alternate = {"moTa", "description", "desc"})
    public String moTa;

    @SerializedName(value = "loai", alternate = {"type", "category"})
    public String loai;

    @SerializedName(value = "calo", alternate = {"calories", "kcal"})
    public int calo;

    @SerializedName(value = "gia", alternate = {"price", "donGia", "don_gia"})
    public double gia;

    @SerializedName(value = "anh_url", alternate = {"anhUrl", "image", "image_url", "hinh_anh"})
    public String anhUrl;

    @SerializedName(value = "nguyen_lieu", alternate = {"nguyenLieu", "ingredients"})
    public String nguyenLieu;

    @SerializedName(value = "canh_bao_di_ung", alternate = {"canhBaoDiUng", "allergen", "allergens", "di_ung"})
    public String canhBaoDiUng;
}

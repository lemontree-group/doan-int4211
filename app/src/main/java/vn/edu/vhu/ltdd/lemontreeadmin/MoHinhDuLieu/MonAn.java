package vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu;

import com.google.gson.annotations.SerializedName;

public class MonAn {
    @SerializedName(value = "ma_mon", alternate = {"maMon", "id"})
    public int maMon;

    @SerializedName(value = "ten_mon", alternate = {"tenMon", "name", "title"})
    public String tenMon;

    @SerializedName(value = "mo_ta", alternate = {"moTa", "description", "desc"})
    public String moTa;

    @SerializedName(value = "gia", alternate = {"price", "donGia", "don_gia"})
    public double gia;

    @SerializedName(value = "anh_url", alternate = {"anhUrl", "image", "image_url", "hinh_anh"})
    public String anhUrl;

    @SerializedName(value = "nguyen_lieu", alternate = {"nguyenLieu", "ingredients"})
    public String nguyenLieu;

    @SerializedName(value = "canh_bao_di_ung", alternate = {"canhBaoDiUng", "allergen", "allergens", "di_ung"})
    public String canhBaoDiUng;
}
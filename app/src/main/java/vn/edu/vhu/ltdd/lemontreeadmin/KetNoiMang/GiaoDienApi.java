package vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang;

import com.google.gson.JsonElement;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.DuLieuChotSuat;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.MonAn;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.NhaMay;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.PhanHoiDangNhap;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.PhanHoiSuatAn;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.YeuCauDangNhap;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.YeuCauTaoSuatAn;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.YeuCauTrangThaiSuatAn;

public interface GiaoDienApi {

    // --- 0. Auth / Staff ---
    @POST("api/auth/staff/login")
    Call<PhanHoiDangNhap> dangNhapStaff(@Body YeuCauDangNhap body);

    @POST("api/auth/admin/login")
    Call<PhanHoiDangNhap> dangNhapAdmin(@Body YeuCauDangNhap body);

    @POST("api/auth/login")
    Call<PhanHoiDangNhap> dangNhapChung(@Body YeuCauDangNhap body);

    // --- 1. Admin Menu ---
    @GET("api/admin/menus")
    Call<JsonElement> layDanhSachMenus(@Header("Authorization") String authHeader);

    @GET("api/admin/menus/{id}")
    Call<MonAn> layChiTietMenu(
            @Header("Authorization") String authHeader,
            @Path("id") int id
    );

    @POST("api/admin/menus")
    Call<PhanHoiSuatAn> taoSuatAn(
            @Header("Authorization") String authHeader,
            @Body YeuCauTaoSuatAn body
    );

    @PUT("api/admin/menus/{id}")
    Call<PhanHoiSuatAn> capNhatSuatAn(
            @Header("Authorization") String authHeader,
            @Path("id") int id,
            @Body YeuCauTaoSuatAn body
    );

    @PATCH("api/admin/menus/{id}")
    Call<PhanHoiSuatAn> capNhatTrangThaiSuatAn(
            @Header("Authorization") String authHeader,
            @Path("id") int id,
            @Body YeuCauTrangThaiSuatAn body
    );

    @DELETE("api/admin/menus/{id}")
    Call<Void> xoaSuatAn(
            @Header("Authorization") String authHeader,
            @Path("id") int id
    );

    // --- 2. Admin Factory ---
    @GET("api/admin/factories")
    Call<List<NhaMay>> layDanhSachNhaMay(@Header("Authorization") String authHeader);

    @GET("api/admin/factories/{id}")
    Call<NhaMay> layChiTietNhaMay(
            @Header("Authorization") String authHeader,
            @Path("id") int id
    );

    @POST("api/admin/factories")
    Call<NhaMay> themNhaMay(
            @Header("Authorization") String authHeader,
            @Body NhaMay body
    );

    @PUT("api/admin/factories/{id}")
    Call<NhaMay> capNhatNhaMay(
            @Header("Authorization") String authHeader,
            @Path("id") int id,
            @Body NhaMay body
    );

    @DELETE("api/admin/factories/{id}")
    Call<Void> xoaNhaMay(
            @Header("Authorization") String authHeader,
            @Path("id") int id
    );

    // --- 3. Chốt suất ---
    @GET("api/admin/confirmations")
    Call<List<DuLieuChotSuat>> layDanhSachChotSuat(@Header("Authorization") String authHeader);
}
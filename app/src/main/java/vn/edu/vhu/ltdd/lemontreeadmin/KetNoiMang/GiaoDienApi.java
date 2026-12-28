package vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.PhanHoiDangNhap;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.PhanHoiSuatAn;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.YeuCauDangNhap;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.YeuCauTaoSuatAn;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.YeuCauTrangThaiSuatAn;

public interface GiaoDienApi {

    @GET("/api/health")
    Call<ResponseBody> kiemTraHeThong();

    @POST("/api/auth/staff/login")
    Call<PhanHoiDangNhap> dangNhapStaff(@Body YeuCauDangNhap yeuCau);

    @GET("/api/auth/me")
    Call<ResponseBody> layThongTinTaiKhoan(@Header("Authorization") String token);

    @GET("/api/auth/admin-only")
    Call<ResponseBody> kiemTraQuyenQuanTri(@Header("Authorization") String token);

    @GET("/api/admin/factories")
    Call<JsonElement> layDanhSachNhaMay(@Header("Authorization") String token);

    @GET("/api/admin/factories/{id}")
    Call<ResponseBody> layChiTietNhaMay(@Header("Authorization") String token, @Path("id") String id);

    @POST("/api/admin/factories")
    Call<ResponseBody> taoNhaMay(@Header("Authorization") String token, @Body Map<String, Object> duLieu);

    @PUT("/api/admin/factories/{id}")
    Call<ResponseBody> capNhatNhaMay(@Header("Authorization") String token, @Path("id") String id, @Body Map<String, Object> duLieu);

    @DELETE("/api/admin/factories/{id}")
    Call<ResponseBody> xoaNhaMay(@Header("Authorization") String token, @Path("id") String id);

    @POST("/api/admin/dishes")
    Call<PhanHoiSuatAn> taoSuatAn(
            @Header("Authorization") String token,
            @Body YeuCauTaoSuatAn yeuCau
    );

    @POST("/api/admin/dishes")
    Call<PhanHoiSuatAn> taoSuatAnJson(
            @Header("Authorization") String token,
            @Body JsonObject body
    );

    @PUT("/api/admin/dishes/{id}")
    Call<PhanHoiSuatAn> capNhatSuatAn(
            @Header("Authorization") String token,
            @Path("id") String id,
            @Body YeuCauTaoSuatAn body
    );

    @GET("/api/admin/dishes")
    Call<JsonElement> layDanhSachMenus(@Header("Authorization") String token);

    @PUT("/api/admin/dishes/{id}")
    Call<PhanHoiSuatAn> capNhatTrangThaiSuatAn(
            @Header("Authorization") String token,
            @Path("id") String id,
            @Body YeuCauTrangThaiSuatAn body
    );

    @GET("/api/admin/dishes/{id}")
    Call<ResponseBody> layChiTietMonAn(@Header("Authorization") String token, @Path("id") String id);

    @PUT("/api/admin/dishes/{id}")
    Call<ResponseBody> capNhatMonAn(@Header("Authorization") String token, @Path("id") String id, @Body Map<String, Object> duLieu);

    @DELETE("/api/admin/dishes/{id}")
    Call<ResponseBody> xoaMonAn(@Header("Authorization") String token, @Path("id") String id);

    @GET("/api/admin/norms")
    Call<ResponseBody> layDanhSachDinhMuc(@Header("Authorization") String token);

    @GET("/api/admin/shifts")
    Call<ResponseBody> layDanhSachCaAn(@Header("Authorization") String token);

    @GET("/api/admin/menus")
    Call<ResponseBody> layDanhSachThucDon(@Header("Authorization") String token);

    // Chốt suất: đổi đường dẫn dưới đây theo đúng route thật của backend trước khi chạy
    @POST("/api/admin/menus/{id}/lock")
    Call<ResponseBody> chotSuatThucDon(
            @Header("Authorization") String token,
            @Path("id") String id,
            @Body Map<String, Object> duLieu
    );

    @GET("/api/receipts/lookup")
    Call<ResponseBody> traCuuPhieuSuatAn(@Header("Authorization") String token, @Query("code") String maPhieu);

    @POST("/api/receipts/{id}/confirm")
    Call<ResponseBody> xacNhanNhanSuatAn(@Header("Authorization") String token, @Path("id") String id);

    @POST("/api/receipts/{id}/adjustment")
    Call<ResponseBody> dieuChinhNhanNham(@Header("Authorization") String token, @Path("id") String id, @Body Map<String, Object> duLieu);

    @GET("/api/reports/summary")
    Call<ResponseBody> layBaoCaoTongHop(
            @Header("Authorization") String token,
            @Query("factoryId") String maNhaMay,
            @Query("date") String ngay
    );

    @GET("/api/reports/ingredients")
    Call<ResponseBody> layBaoCaoNguyenLieu(
            @Header("Authorization") String token,
            @Query("factoryId") String maNhaMay,
            @Query("date") String ngay
    );

    @GET("/api/feedback")
    Call<ResponseBody> layDanhSachPhanAnh(@Header("Authorization") String token);

    @PATCH("/api/feedback/{id}")
    Call<ResponseBody> capNhatTrangThaiPhanAnh(@Header("Authorization") String token, @Path("id") String id, @Body Map<String, Object> duLieu);
}

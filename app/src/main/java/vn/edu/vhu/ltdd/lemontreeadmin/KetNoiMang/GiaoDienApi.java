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

    // --- He thong & Xac thuc ---
    @GET("/api/health")
    Call<ResponseBody> kiemTraHeThong();

    @POST("/api/auth/staff/login")
    Call<PhanHoiDangNhap> dangNhapStaff(@Body YeuCauDangNhap yeuCau);

    @GET("/api/auth/me")
    Call<ResponseBody> layThongTinTaiKhoan(@Header("Authorization") String token);

    @GET("/api/auth/admin-only")
    Call<ResponseBody> kiemTraQuyenQuanTri(@Header("Authorization") String token);

    // --- 3.1. Quan ly nha may ---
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

    // --- 3.2. Quan ly tai khoan nhan vien can tin ---
    @GET("/api/admin/accounts")
    Call<JsonElement> layDanhSachTaiKhoan(@Header("Authorization") String token);

    @GET("/api/admin/accounts/{id}")
    Call<ResponseBody> layChiTietTaiKhoan(@Header("Authorization") String token, @Path("id") String id);

    @POST("/api/admin/accounts")
    Call<ResponseBody> taoTaiKhoan(@Header("Authorization") String token, @Body Map<String, Object> duLieu);

    @PUT("/api/admin/accounts/{id}")
    Call<ResponseBody> capNhatTaiKhoan(@Header("Authorization") String token, @Path("id") String id, @Body Map<String, Object> duLieu);

    @PATCH("/api/admin/accounts/{id}/password")
    Call<ResponseBody> datLaiMatKhauTaiKhoan(@Header("Authorization") String token, @Path("id") String id, @Body Map<String, Object> duLieu);

    @DELETE("/api/admin/accounts/{id}")
    Call<ResponseBody> xoaTaiKhoan(@Header("Authorization") String token, @Path("id") String id);

    // --- 3.3. Quan ly mon an ---
    @GET("/api/admin/dishes")
    Call<JsonElement> layDanhSachMenus(@Header("Authorization") String token);

    @GET("/api/admin/dishes/{id}")
    Call<ResponseBody> layChiTietMonAn(@Header("Authorization") String token, @Path("id") String id);

    @POST("/api/admin/dishes")
    Call<PhanHoiSuatAn> taoSuatAn(@Header("Authorization") String token, @Body YeuCauTaoSuatAn body);

    @POST("/api/admin/dishes")
    Call<PhanHoiSuatAn> taoSuatAnJson(@Header("Authorization") String token, @Body JsonObject body);

    @PUT("/api/admin/dishes/{id}")
    Call<PhanHoiSuatAn> capNhatSuatAn(@Header("Authorization") String token, @Path("id") String id, @Body YeuCauTaoSuatAn body);

    @PUT("/api/admin/dishes/{id}")
    Call<PhanHoiSuatAn> capNhatTrangThaiSuatAn(@Header("Authorization") String token, @Path("id") String id, @Body YeuCauTrangThaiSuatAn body);

    @PUT("/api/admin/dishes/{id}")
    Call<ResponseBody> capNhatMonAn(@Header("Authorization") String token, @Path("id") String id, @Body Map<String, Object> duLieu);

    @DELETE("/api/admin/dishes/{id}")
    Call<ResponseBody> xoaMonAn(@Header("Authorization") String token, @Path("id") String id);

    // --- 3.4. Quan ly dinh muc nguyen lieu ---
    @GET("/api/admin/norms")
    Call<JsonElement> layDanhSachDinhMuc(@Header("Authorization") String token);

    @GET("/api/admin/norms/{monAnId}")
    Call<JsonElement> layDinhMucTheoMon(@Header("Authorization") String token, @Path("monAnId") String monAnId);

    @POST("/api/admin/norms")
    Call<ResponseBody> taoDinhMuc(@Header("Authorization") String token, @Body Map<String, Object> duLieu);

    @PUT("/api/admin/norms/{monAnId}/{nguyenLieu}")
    Call<ResponseBody> capNhatDinhMuc(
            @Header("Authorization") String token,
            @Path("monAnId") String monAnId,
            @Path(value = "nguyenLieu", encoded = true) String nguyenLieu,
            @Body Map<String, Object> duLieu
    );

    @DELETE("/api/admin/norms/{monAnId}/{nguyenLieu}")
    Call<ResponseBody> xoaDinhMuc(
            @Header("Authorization") String token,
            @Path("monAnId") String monAnId,
            @Path(value = "nguyenLieu", encoded = true) String nguyenLieu
    );

    // --- 3.5. Quan ly ca an ---
    @GET("/api/admin/shifts")
    Call<JsonElement> layDanhSachCaAn(
            @Header("Authorization") String token,
            @Query("nha_may_id") String nhaMayId
    );

    @GET("/api/admin/shifts")
    Call<JsonElement> layDanhSachCaAn(
            @Header("Authorization") String token,
            @Query("nha_may_id") String nhaMayId,
            @Query("factoryId") String factoryId
    );

    @GET("/api/admin/shifts/{id}")
    Call<ResponseBody> layChiTietCaAn(@Header("Authorization") String token, @Path("id") String id);

    @POST("/api/admin/shifts")
    Call<ResponseBody> taoCaAn(@Header("Authorization") String token, @Body Map<String, Object> duLieu);

    @PUT("/api/admin/shifts/{id}")
    Call<ResponseBody> capNhatCaAn(@Header("Authorization") String token, @Path("id") String id, @Body Map<String, Object> duLieu);

    @DELETE("/api/admin/shifts/{id}")
    Call<ResponseBody> xoaCaAn(@Header("Authorization") String token, @Path("id") String id);

    // --- 3.6. Quan ly thuc don ---
    @GET("/api/admin/menus")
    Call<JsonElement> layDanhSachThucDon(@Header("Authorization") String token);

    @GET("/api/admin/menus/{id}")
    Call<ResponseBody> layChiTietThucDon(@Header("Authorization") String token, @Path("id") String id);

    @POST("/api/admin/menus")
    Call<ResponseBody> taoThucDon(@Header("Authorization") String token, @Body Map<String, Object> duLieu);

    @PUT("/api/admin/menus/{id}")
    Call<ResponseBody> capNhatThucDon(@Header("Authorization") String token, @Path("id") String id, @Body Map<String, Object> duLieu);

    @DELETE("/api/admin/menus/{id}")
    Call<ResponseBody> xoaThucDon(@Header("Authorization") String token, @Path("id") String id);

    // --- 3.7. Tra cuu va xac nhan nhan suat an ---
    @GET("/api/receipts/lookup")
    Call<ResponseBody> traCuuPhieuSuatAn(@Header("Authorization") String token, @Query("code") String maPhieu);

    @POST("/api/receipts/{id}/confirm")
    Call<ResponseBody> xacNhanNhanSuatAn(@Header("Authorization") String token, @Path("id") String id);

    @POST("/api/receipts/{id}/adjustment")
    Call<ResponseBody> dieuChinhNhanNham(@Header("Authorization") String token, @Path("id") String id, @Body Map<String, Object> duLieu);

    // --- 3.8. Bao cao va thong ke ---
    @GET("/api/reports/summary")
    Call<JsonElement> layBaoCaoTongHop(
            @Header("Authorization") String token,
            @Query("factoryId") String maNhaMay,
            @Query("date") String ngay
    );

    @GET("/api/reports/ingredients")
    Call<JsonElement> layBaoCaoNguyenLieu(
            @Header("Authorization") String token,
            @Query("factoryId") String maNhaMay,
            @Query("date") String ngay
    );

    // --- 3.9. Quan ly danh gia ---
    @GET("/api/reviews")
    Call<JsonElement> layDanhSachDanhGia(@Header("Authorization") String token);

    @GET("/api/reviews/summary")
    Call<JsonElement> layTongHopDanhGia(@Header("Authorization") String token);

    // --- 3.10. Quan ly phan anh ---
    @GET("/api/feedback")
    Call<JsonElement> layDanhSachPhanAnh(@Header("Authorization") String token);

    @PATCH("/api/feedback/{id}")
    Call<ResponseBody> capNhatTrangThaiPhanAnh(@Header("Authorization") String token, @Path("id") String id, @Body Map<String, Object> duLieu);
}

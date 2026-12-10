package vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.MonAn;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.PhanHoiDangNhap;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.PhanHoiSuatAn;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.YeuCauCapNhatSuatAn;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.YeuCauDangNhap;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.YeuCauTaoSuatAn;
import retrofit2.http.PATCH;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.YeuCauTrangThaiSuatAn;
public interface GiaoDienApi {

    @POST("api/admins/login")
    Call<PhanHoiDangNhap> dangNhap(@Body YeuCauDangNhap yeuCau);

    @POST("api/auth/staff/login")
    Call<PhanHoiDangNhap> dangNhapStaff(@Body YeuCauDangNhap yeuCau);

    @POST("api/workers/login")
    Call<PhanHoiDangNhap> dangNhapWorker(@Body YeuCauDangNhap yeuCau);

    @GET("api/menus")
    Call<List<MonAn>> layDanhSachMenus();

    @PUT("api/menus/{id}")
    Call<PhanHoiSuatAn> capNhatSuatAn(
            @Header("Authorization") String bearerToken,
            @Path("id") int maSuatAn,
            @Body YeuCauCapNhatSuatAn body
    );
    @PATCH("api/menus/{id}")
    Call<PhanHoiSuatAn> capNhatTrangThaiSuatAn(
            @Header("Authorization") String bearerToken,
            @Path("id") int maSuatAn,
            @Body YeuCauTrangThaiSuatAn body
    );
    @POST("api/menus")
    Call<PhanHoiSuatAn> taoSuatAn(
            @Header("Authorization") String bearerToken,
            @Body YeuCauTaoSuatAn yeuCau
    );
}
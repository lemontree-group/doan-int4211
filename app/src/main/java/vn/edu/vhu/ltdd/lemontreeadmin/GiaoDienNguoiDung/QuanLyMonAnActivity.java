package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;
import vn.edu.vhu.ltdd.lemontreeadmin.Adapter.MonAnAdapter;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.CauHinhApiClient;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.GiaoDienApi;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.MonAn;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.YeuCauTrangThaiSuatAn;
import vn.edu.vhu.ltdd.lemontreeadmin.R;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import android.widget.Toast;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.PhanHoiSuatAn;

public class QuanLyMonAnActivity extends AppCompatActivity {
    private GiaoDienApi giaoDienApi;
    private RecyclerView rvMonAn;
    private ProgressBar progressBar;
    private TextView tvTrong;
    private MonAnAdapter adapter;
    private final List<MonAn> danhSachMonAn = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quan_ly_mon_an);

        rvMonAn = findViewById(R.id.rvMonAn);
        progressBar = findViewById(R.id.progressBarMonAn);
        tvTrong = findViewById(R.id.tvTrongMonAn);
        giaoDienApi = CauHinhApiClient.getClient().create(GiaoDienApi.class);
        rvMonAn.setLayoutManager(new LinearLayoutManager(this));


        rvMonAn.setAdapter(adapter);
        adapter.setOnDoiTrangThaiListener((monAn, trangThaiMoi) -> {
            doiTrangThaiSuatAn(monAn.maMon, trangThaiMoi); // đổi monAn.id thành tên field mã suất ăn trong class MonAn nếu khác
        });
        adapter = new MonAnAdapter(danhSachMonAn);
        taiDuLieuMau();
    }

    private void taiDuLieuMau() {
        progressBar.setVisibility(View.VISIBLE);
        danhSachMonAn.clear();

        MonAn m1 = new MonAn();
        m1.maMon = 1;
        m1.tenMon = "Cơm Gà Chiên";
        m1.moTa = "Cơm gà chiên giòn";
        m1.gia = 30000;
        m1.nguyenLieu = "Gà, Cơm, Dầu ăn";
        m1.canhBaoDiUng = null;

        MonAn m2 = new MonAn();
        m2.maMon = 2;
        m2.tenMon = "Cá Kho Tộ";
        m2.moTa = "Cá kho truyền thống";
        m2.gia = 32000;
        m2.nguyenLieu = "Cá, Nước mắm";
        m2.canhBaoDiUng = "Cá";

        MonAn m3 = new MonAn();
        m3.maMon = 3;
        m3.tenMon = "Đậu Hũ Kho";
        m3.moTa = "Suất ăn chay";
        m3.gia = 25000;
        m3.nguyenLieu = "Đậu hũ, Nấm";
        m3.canhBaoDiUng = "Đậu nành";

        danhSachMonAn.add(m1);
        danhSachMonAn.add(m2);
        danhSachMonAn.add(m3);

        progressBar.setVisibility(View.GONE);
        adapter.notifyDataSetChanged();
        tvTrong.setVisibility(danhSachMonAn.isEmpty() ? View.VISIBLE : View.GONE);
    }
    private void doiTrangThaiSuatAn(int maSuatAn, boolean dangPhucVuMoi) {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "");
        if (TextUtils.isEmpty(token)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }

        String authHeader = token.startsWith("Bearer ") ? token : "Bearer " + token;
        YeuCauTrangThaiSuatAn body = new YeuCauTrangThaiSuatAn(dangPhucVuMoi);

        giaoDienApi.capNhatTrangThaiSuatAn(authHeader, maSuatAn, body).enqueue(new Callback<PhanHoiSuatAn>() {
            @Override
            public void onResponse(@NonNull Call<PhanHoiSuatAn> call, @NonNull Response<PhanHoiSuatAn> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Toast.makeText(
                            QuanLyMonAnActivity.this,
                            dangPhucVuMoi ? "Đã bật phục vụ suất ăn" : "Đã tắt phục vụ suất ăn",
                            Toast.LENGTH_SHORT
                    ).show();
                } else {
                    Toast.makeText(QuanLyMonAnActivity.this, "Lỗi cập nhật trạng thái: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<PhanHoiSuatAn> call, @NonNull Throwable t) {
                Toast.makeText(QuanLyMonAnActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
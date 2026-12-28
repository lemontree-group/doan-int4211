package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.util.HashMap;
import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.CauHinhApiClient;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.GiaoDienApi;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class TraCuuSuatAnActivity extends AppCompatActivity {

    private GiaoDienApi giaoDienApi;
    private EditText edtMaPhieu;
    private TextView tvKetQuaPhieu;
    private String phieuIdHienTai = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tra_cuu_suat_an);

        giaoDienApi = CauHinhApiClient.getClient(this).create(GiaoDienApi.class);
        edtMaPhieu = findViewById(R.id.edtMaPhieu);
        tvKetQuaPhieu = findViewById(R.id.tvKetQuaPhieu);

        Button btnQuayLai = findViewById(R.id.btnQuayLaiPhieu);
        Button btnTraCuu = findViewById(R.id.btnTraCuuPhieu);
        Button btnXacNhan = findViewById(R.id.btnXacNhanNhanSuat);
        Button btnDieuChinh = findViewById(R.id.btnDieuChinhNhanNham);

        if (btnQuayLai != null) btnQuayLai.setOnClickListener(v -> finish());
        if (btnTraCuu != null) btnTraCuu.setOnClickListener(v -> traCuuPhieu());
        if (btnXacNhan != null) btnXacNhan.setOnClickListener(v -> xacNhanNhanSuat());
        if (btnDieuChinh != null) btnDieuChinh.setOnClickListener(v -> hienHopThoaiDieuChinh());
    }

    private String layAuthHeader() {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token)) return "";
        return token.startsWith("Bearer ") ? token : "Bearer " + token;
    }

    private String layVaiTro() {
        return getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("role", "").trim().toUpperCase();
    }

    private void traCuuPhieu() {
        String ma = edtMaPhieu != null ? edtMaPhieu.getText().toString().trim() : "";
        if (ma.isEmpty()) {
            Toast.makeText(this, "Nhập mã phiếu hoặc mã QR", Toast.LENGTH_SHORT).show();
            return;
        }
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }

        giaoDienApi.traCuuPhieuSuatAn(auth, ma).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    Toast.makeText(TraCuuSuatAnActivity.this, "Không tìm thấy phiếu: " + response.code(), Toast.LENGTH_SHORT).show();
                    return;
                }
                try {
                    String raw = response.body().string();
                    phieuIdHienTai = ma;
                    if (tvKetQuaPhieu != null) tvKetQuaPhieu.setText(raw);
                } catch (Exception e) {
                    Toast.makeText(TraCuuSuatAnActivity.this, "Lỗi đọc dữ liệu phiếu", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                Toast.makeText(TraCuuSuatAnActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void xacNhanNhanSuat() {
        if (TextUtils.isEmpty(phieuIdHienTai)) {
            Toast.makeText(this, "Hãy tra cứu phiếu trước", Toast.LENGTH_SHORT).show();
            return;
        }
        giaoDienApi.xacNhanNhanSuatAn(layAuthHeader(), phieuIdHienTai).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                Toast.makeText(
                        TraCuuSuatAnActivity.this,
                        response.isSuccessful() ? "Đã xác nhận nhận suất ăn" : "Lỗi xác nhận: " + response.code(),
                        Toast.LENGTH_SHORT
                ).show();
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                Toast.makeText(TraCuuSuatAnActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void hienHopThoaiDieuChinh() {
        String vaiTro = layVaiTro();
        if ("STAFF".equals(vaiTro) || "NHAN_VIEN_CAN_TIN".equals(vaiTro)) {
            Toast.makeText(this, "Nhân viên căn tin không được tự điều chỉnh xác nhận nhầm", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(phieuIdHienTai)) {
            Toast.makeText(this, "Hãy tra cứu phiếu trước", Toast.LENGTH_SHORT).show();
            return;
        }

        EditText edtLyDo = new EditText(this);
        edtLyDo.setHint("Nhập lý do điều chỉnh (bắt buộc)");
        new AlertDialog.Builder(this)
                .setTitle("Điều chỉnh xác nhận nhầm")
                .setView(edtLyDo)
                .setPositiveButton("Gửi điều chỉnh", (d, w) -> {
                    String lyDo = edtLyDo.getText().toString().trim();
                    if (lyDo.isEmpty()) {
                        Toast.makeText(this, "Bắt buộc nhập lý do", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Map<String, Object> body = new HashMap<>();
                    body.put("reason", lyDo);
                    body.put("ly_do", lyDo);

                    giaoDienApi.dieuChinhNhanNham(layAuthHeader(), phieuIdHienTai, body).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                            Toast.makeText(
                                    TraCuuSuatAnActivity.this,
                                    response.isSuccessful() ? "Đã đưa phiếu về DANG_KY" : "Lỗi điều chỉnh: " + response.code(),
                                    Toast.LENGTH_SHORT
                            ).show();
                        }

                        @Override
                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                            Toast.makeText(TraCuuSuatAnActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }
}

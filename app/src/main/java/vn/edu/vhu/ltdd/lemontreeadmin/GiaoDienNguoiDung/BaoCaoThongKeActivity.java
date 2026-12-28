package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.JsonElement;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.CauHinhApiClient;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.GiaoDienApi;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class BaoCaoThongKeActivity extends AppCompatActivity {

    private GiaoDienApi giaoDienApi;
    private EditText edtNhaMay, edtNgay;
    private TextView tvNoiDungBaoCao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bao_cao_thong_ke);

        giaoDienApi = CauHinhApiClient.getClient(this).create(GiaoDienApi.class);
        edtNhaMay = findViewById(R.id.edtMaNhaMayBaoCao);
        edtNgay = findViewById(R.id.edtNgayBaoCao);
        tvNoiDungBaoCao = findViewById(R.id.tvNoiDungBaoCao);

        Button btnQuayLai = findViewById(R.id.btnQuayLaiBaoCao);
        Button btnTongHop = findViewById(R.id.btnBaoCaoTongHop);
        Button btnNguyenLieu = findViewById(R.id.btnBaoCaoNguyenLieu);

        if (btnQuayLai != null) btnQuayLai.setOnClickListener(v -> finish());
        if (btnTongHop != null) btnTongHop.setOnClickListener(v -> taiTongHop());
        if (btnNguyenLieu != null) btnNguyenLieu.setOnClickListener(v -> taiNguyenLieu());
    }

    private String layAuthHeader() {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token)) return "";
        return token.startsWith("Bearer ") ? token : "Bearer " + token;
    }

    private void taiTongHop() {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }
        String factoryId = edtNhaMay != null ? edtNhaMay.getText().toString().trim() : "";
        String date = edtNgay != null ? edtNgay.getText().toString().trim() : "";

        giaoDienApi.layBaoCaoTongHop(auth, factoryId, date).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (response.isSuccessful() && response.body() != null && tvNoiDungBaoCao != null) {
                    tvNoiDungBaoCao.setText(response.body().toString());
                } else {
                    Toast.makeText(BaoCaoThongKeActivity.this, "Lỗi báo cáo: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                Toast.makeText(BaoCaoThongKeActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void taiNguyenLieu() {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }
        String factoryId = edtNhaMay != null ? edtNhaMay.getText().toString().trim() : "";
        String date = edtNgay != null ? edtNgay.getText().toString().trim() : "";

        giaoDienApi.layBaoCaoNguyenLieu(auth, factoryId, date).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (response.isSuccessful() && response.body() != null && tvNoiDungBaoCao != null) {
                    tvNoiDungBaoCao.setText(response.body().toString());
                } else {
                    Toast.makeText(BaoCaoThongKeActivity.this, "Lỗi nguyên liệu: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                Toast.makeText(BaoCaoThongKeActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }
}

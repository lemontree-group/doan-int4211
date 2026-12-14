package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import vn.edu.vhu.ltdd.lemontreeadmin.Adapter.NhaMayAdapter;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.CauHinhApiClient;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.GiaoDienApi;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.NhaMay;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class QuanLyNhaMayActivity extends AppCompatActivity {
    private static final String TAG_FACTORY = "FACTORY_API";

    private GiaoDienApi giaoDienApi;
    private RecyclerView rvNhaMay;
    private ProgressBar progressBar;
    private TextView tvTrong;
    private Button btnQuayLai;
    private NhaMayAdapter adapter;
    private final List<NhaMay> danhSachNhaMay = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quan_ly_nha_may);

        rvNhaMay = findViewById(R.id.rvNhaMay);
        progressBar = findViewById(R.id.progressBarNhaMay);
        tvTrong = findViewById(R.id.tvTrongNhaMay);
        btnQuayLai = findViewById(R.id.btnQuayLaiNhaMay);

        giaoDienApi = CauHinhApiClient.getClient().create(GiaoDienApi.class);
        rvNhaMay.setLayoutManager(new LinearLayoutManager(this));

        adapter = new NhaMayAdapter(danhSachNhaMay);
        rvNhaMay.setAdapter(adapter);

        if (btnQuayLai != null) {
            btnQuayLai.setOnClickListener(v -> finish());
        }

        taiDanhSachNhaMayTuApi();
    }

    private void taiDanhSachNhaMayTuApi() {
        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
        }
        if (tvTrong != null) {
            tvTrong.setVisibility(View.GONE);
        }

        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token)) {
            if (progressBar != null) {
                progressBar.setVisibility(View.GONE);
            }
            Toast.makeText(this, "Chưa có token đăng nhập, dùng dữ liệu mẫu", Toast.LENGTH_SHORT).show();
            taiDuLieuMau();
            return;
        }

        if ("test_token_local".equals(token)) {
            if (progressBar != null) {
                progressBar.setVisibility(View.GONE);
            }
            Toast.makeText(this, "Đang dùng dữ liệu mẫu (chế độ test)", Toast.LENGTH_SHORT).show();
            taiDuLieuMau();
            return;
        }

        String authHeader = token.startsWith("Bearer ") ? token : "Bearer " + token;

        giaoDienApi.layDanhSachNhaMay(authHeader).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }

                if (response.isSuccessful() && response.body() != null) {
                    List<NhaMay> dsMoi = tachDanhSachNhaMay(response.body());
                    danhSachNhaMay.clear();
                    danhSachNhaMay.addAll(dsMoi);
                    adapter.notifyDataSetChanged();

                    if (tvTrong != null) {
                        tvTrong.setVisibility(danhSachNhaMay.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                } else if (response.code() == 401 || response.code() == 403) {
                    Log.e(TAG_FACTORY, "GET /api/admin/factories code=" + response.code()
                            + " | body=" + docErrorBody(response));
                    Toast.makeText(
                            QuanLyNhaMayActivity.this,
                            "Không đủ quyền hoặc token bị từ chối (" + response.code() + "), dùng dữ liệu mẫu",
                            Toast.LENGTH_SHORT
                    ).show();
                    taiDuLieuMau();
                } else {
                    Log.e(TAG_FACTORY, "GET /api/admin/factories code=" + response.code()
                            + " | body=" + docErrorBody(response));
                    Toast.makeText(
                            QuanLyNhaMayActivity.this,
                            "Lỗi tải danh sách nhà máy: " + response.code(),
                            Toast.LENGTH_SHORT
                    ).show();
                    if (tvTrong != null) {
                        tvTrong.setVisibility(danhSachNhaMay.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }
                Log.e(TAG_FACTORY, "GET /api/admin/factories failure: " + t.getMessage(), t);
                Toast.makeText(
                        QuanLyNhaMayActivity.this,
                        "Không kết nối được /api/admin/factories, dùng dữ liệu mẫu",
                        Toast.LENGTH_SHORT
                ).show();
                taiDuLieuMau();
            }
        });
    }

    private List<NhaMay> tachDanhSachNhaMay(JsonElement root) {
        Gson gson = new Gson();
        Type listType = new TypeToken<List<NhaMay>>() {}.getType();

        if (root != null && root.isJsonArray()) {
            return gson.fromJson(root, listType);
        }

        if (root != null && root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            String[] keys = {"data", "factories", "items", "results"};
            for (String key : keys) {
                if (obj.has(key) && obj.get(key).isJsonArray()) {
                    JsonArray arr = obj.getAsJsonArray(key);
                    return gson.fromJson(arr, listType);
                }
            }
        }

        return new ArrayList<>();
    }

    private void taiDuLieuMau() {
        danhSachNhaMay.clear();

        NhaMay nm1 = new NhaMay();
        nm1.maNhaMay = 1;
        nm1.maNhaMayCode = "NM01";
        nm1.tenNhaMay = "Nhà Máy Chế Biến Số 1";
        nm1.diaChi = "KCN Tân Bình, TP.HCM";
        nm1.soDienThoai = "02838123456";

        NhaMay nm2 = new NhaMay();
        nm2.maNhaMay = 2;
        nm2.maNhaMayCode = "NM02";
        nm2.tenNhaMay = "Nhà Máy Đóng Gói Số 2";
        nm2.diaChi = "KCN Hiệp Phước, Nhà Bè, TP.HCM";
        nm2.soDienThoai = "02837890123";

        danhSachNhaMay.add(nm1);
        danhSachNhaMay.add(nm2);

        adapter.notifyDataSetChanged();
        if (tvTrong != null) {
            tvTrong.setVisibility(danhSachNhaMay.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private String docErrorBody(Response<?> response) {
        try {
            if (response.errorBody() != null) {
                return response.errorBody().string();
            }
        } catch (Exception ignored) {
        }
        return "";
    }
}
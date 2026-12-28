package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.CauHinhApiClient;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.GiaoDienApi;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class QuanLyDanhGiaActivity extends AppCompatActivity {

    private GiaoDienApi giaoDienApi;
    private TextView tvTongHop;
    private final List<String> dsHienThi = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quan_ly_danh_gia);

        giaoDienApi = CauHinhApiClient.getClient(this).create(GiaoDienApi.class);
        tvTongHop = findViewById(R.id.tvTongHopDanhGia);
        ListView lvDanhGia = findViewById(R.id.lvDanhGia);
        Button btnQuayLai = findViewById(R.id.btnQuayLaiDanhGia);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, dsHienThi);
        if (lvDanhGia != null) lvDanhGia.setAdapter(adapter);
        if (btnQuayLai != null) btnQuayLai.setOnClickListener(v -> finish());

        taiTongHop();
        taiDanhSach();
    }

    private String layAuthHeader() {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token)) return "";
        return token.startsWith("Bearer ") ? token : "Bearer " + token;
    }

    private void taiTongHop() {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) return;
        giaoDienApi.layTongHopDanhGia(auth).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (response.isSuccessful() && response.body() != null && tvTongHop != null) {
                    tvTongHop.setText("Thống kê: " + response.body().toString());
                }
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
            }
        });
    }

    private void taiDanhSach() {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }
        giaoDienApi.layDanhSachDanhGia(auth).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    Toast.makeText(QuanLyDanhGiaActivity.this, "Lỗi tải đánh giá: " + response.code(), Toast.LENGTH_SHORT).show();
                    return;
                }
                dsHienThi.clear();
                JsonArray arr = tachMang(response.body());
                for (JsonElement el : arr) {
                    if (!el.isJsonObject()) continue;
                    JsonObject obj = el.getAsJsonObject();
                    String sao = obj.has("rating") && !obj.get("rating").isJsonNull() ? obj.get("rating").getAsString() : "?";
                    String binhLuan = obj.has("comment") && !obj.get("comment").isJsonNull() ? obj.get("comment").getAsString() : "";
                    dsHienThi.add(sao + "★ - " + binhLuan);
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                Toast.makeText(QuanLyDanhGiaActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private JsonArray tachMang(JsonElement root) {
        if (root != null && root.isJsonArray()) return root.getAsJsonArray();
        if (root != null && root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            for (String k : new String[]{"data", "reviews", "items", "results"}) {
                if (obj.has(k) && obj.get(k).isJsonArray()) return obj.getAsJsonArray(k);
            }
        }
        return new JsonArray();
    }
}

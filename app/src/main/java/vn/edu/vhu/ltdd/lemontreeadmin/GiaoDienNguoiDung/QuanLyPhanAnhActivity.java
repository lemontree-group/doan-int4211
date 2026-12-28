package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.CauHinhApiClient;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.GiaoDienApi;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class QuanLyPhanAnhActivity extends AppCompatActivity {

    private GiaoDienApi giaoDienApi;
    private final List<JsonObject> dsPhanAnh = new ArrayList<>();
    private final List<String> dsHienThi = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quan_ly_phan_anh);

        giaoDienApi = CauHinhApiClient.getClient(this).create(GiaoDienApi.class);
        ListView lvPhanAnh = findViewById(R.id.lvPhanAnh);
        Button btnQuayLai = findViewById(R.id.btnQuayLaiPhanAnh);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, dsHienThi);
        if (lvPhanAnh != null) lvPhanAnh.setAdapter(adapter);
        if (btnQuayLai != null) btnQuayLai.setOnClickListener(v -> finish());

        if (lvPhanAnh != null) {
            lvPhanAnh.setOnItemClickListener((parent, view, position, id) -> {
                if (position >= 0 && position < dsPhanAnh.size()) {
                    hienHopThoaiCapNhatTrangThai(dsPhanAnh.get(position));
                }
            });
        }

        taiDanhSachPhanAnh();
    }

    private String layAuthHeader() {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token)) return "";
        return token.startsWith("Bearer ") ? token : "Bearer " + token;
    }

    private void taiDanhSachPhanAnh() {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }
        giaoDienApi.layDanhSachPhanAnh(auth).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    Toast.makeText(QuanLyPhanAnhActivity.this, "Lỗi tải phản ánh: " + response.code(), Toast.LENGTH_SHORT).show();
                    return;
                }
                dsPhanAnh.clear();
                dsHienThi.clear();
                JsonArray arr = tachMang(response.body());
                for (JsonElement el : arr) {
                    if (!el.isJsonObject()) continue;
                    JsonObject obj = el.getAsJsonObject();
                    dsPhanAnh.add(obj);
                    String id = obj.has("id") && !obj.get("id").isJsonNull() ? obj.get("id").getAsString() : "";
                    String trangThai = obj.has("status") && !obj.get("status").isJsonNull() ? obj.get("status").getAsString() : "MOI";
                    String noiDung = obj.has("content") && !obj.get("content").isJsonNull() ? obj.get("content").getAsString() : "";
                    dsHienThi.add("#" + id + " [" + trangThai + "] " + noiDung);
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                Toast.makeText(QuanLyPhanAnhActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void hienHopThoaiCapNhatTrangThai(JsonObject item) {
        String id = item.has("id") && !item.get("id").isJsonNull() ? item.get("id").getAsString() : "";
        String[] trangThai = {"DANG_XU_LY", "DA_GIAI_QUYET", "TU_CHOI"};
        new AlertDialog.Builder(this)
                .setTitle("Cập nhật phản ánh #" + id)
                .setItems(trangThai, (d, which) -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put("status", trangThai[which]);
                    body.put("trang_thai", trangThai[which]);
                    giaoDienApi.capNhatTrangThaiPhanAnh(layAuthHeader(), id, body).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                            Toast.makeText(
                                    QuanLyPhanAnhActivity.this,
                                    response.isSuccessful() ? "Đã cập nhật trạng thái" : "Lỗi: " + response.code(),
                                    Toast.LENGTH_SHORT
                            ).show();
                            if (response.isSuccessful()) taiDanhSachPhanAnh();
                        }

                        @Override
                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                            Toast.makeText(QuanLyPhanAnhActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .show();
    }

    private JsonArray tachMang(JsonElement root) {
        if (root != null && root.isJsonArray()) return root.getAsJsonArray();
        if (root != null && root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            for (String k : new String[]{"data", "feedbacks", "items", "results"}) {
                if (obj.has(k) && obj.get(k).isJsonArray()) return obj.getAsJsonArray(k);
            }
        }
        return new JsonArray();
    }
}

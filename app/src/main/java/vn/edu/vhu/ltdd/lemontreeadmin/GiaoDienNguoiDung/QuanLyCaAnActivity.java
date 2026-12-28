package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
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

public class QuanLyCaAnActivity extends AppCompatActivity {

    private GiaoDienApi giaoDienApi;
    private ListView lvCaAn;
    private final List<JsonObject> danhSachCaAn = new ArrayList<>();
    private final List<String> hienThiCaAn = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quan_ly_ca_an);

        giaoDienApi = CauHinhApiClient.getClient(this).create(GiaoDienApi.class);
        lvCaAn = findViewById(R.id.lvCaAn);
        Button btnQuayLai = findViewById(R.id.btnQuayLaiCaAn);
        Button btnThem = findViewById(R.id.btnThemCaAn);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, hienThiCaAn);
        lvCaAn.setAdapter(adapter);

        if (btnQuayLai != null) btnQuayLai.setOnClickListener(v -> finish());
        if (btnThem != null) btnThem.setOnClickListener(v -> hienHopThoaiTaoCaAn());

        lvCaAn.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < danhSachCaAn.size()) {
                hienMenuCaAn(danhSachCaAn.get(position));
            }
        });

        taiDanhSachCaAn();
    }

    private String layAuthHeader() {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token)) return "";
        return token.startsWith("Bearer ") ? token : "Bearer " + token;
    }

    private void taiDanhSachCaAn() {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }
        giaoDienApi.layDanhSachCaAn(auth).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    Toast.makeText(QuanLyCaAnActivity.this, "Lỗi tải ca ăn: " + response.code(), Toast.LENGTH_SHORT).show();
                    return;
                }
                danhSachCaAn.clear();
                hienThiCaAn.clear();
                JsonArray arr = tachMang(response.body());
                for (JsonElement el : arr) {
                    if (!el.isJsonObject()) continue;
                    JsonObject obj = el.getAsJsonObject();
                    danhSachCaAn.add(obj);
                    String id = layChuoi(obj, "id", "ma_ca", "");
                    String ten = layChuoi(obj, "ten_ca", "name", "Ca ăn");
                    String gio = layChuoi(obj, "gio_bat_dau", "start_time", "") + " - " + layChuoi(obj, "gio_ket_thuc", "end_time", "");
                    hienThiCaAn.add("#" + id + " - " + ten + " (" + gio + ")");
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                Toast.makeText(QuanLyCaAnActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void hienHopThoaiTaoCaAn() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        EditText edtTen = new EditText(this);
        edtTen.setHint("Tên ca ăn (VD: Ca trưa)");
        box.addView(edtTen);

        EditText edtBatDau = new EditText(this);
        edtBatDau.setHint("Giờ bắt đầu (VD: 11:00)");
        box.addView(edtBatDau);

        EditText edtKetThuc = new EditText(this);
        edtKetThuc.setHint("Giờ kết thúc (VD: 13:30)");
        box.addView(edtKetThuc);

        new AlertDialog.Builder(this)
                .setTitle("Tạo ca ăn")
                .setView(box)
                .setPositiveButton("Lưu", (d, w) -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put("ten_ca", edtTen.getText().toString().trim());
                    body.put("gio_bat_dau", edtBatDau.getText().toString().trim());
                    body.put("gio_ket_thuc", edtKetThuc.getText().toString().trim());
                    giaoDienApi.taoCaAn(layAuthHeader(), body).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                            Toast.makeText(
                                    QuanLyCaAnActivity.this,
                                    response.isSuccessful() ? "Đã tạo ca ăn" : "Lỗi: " + response.code(),
                                    Toast.LENGTH_SHORT
                            ).show();
                            if (response.isSuccessful()) taiDanhSachCaAn();
                        }

                        @Override
                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                            Toast.makeText(QuanLyCaAnActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void hienMenuCaAn(JsonObject item) {
        String id = layChuoi(item, "id", "ma_ca", "");
        String ten = layChuoi(item, "ten_ca", "name", "");
        new AlertDialog.Builder(this)
                .setTitle("Ca #" + id + " - " + ten)
                .setItems(new String[]{"Cập nhật tên ca", "Xóa ca ăn"}, (d, which) -> {
                    if (which == 0) {
                        EditText edt = new EditText(this);
                        edt.setText(ten);
                        new AlertDialog.Builder(this)
                                .setTitle("Cập nhật ca ăn")
                                .setView(edt)
                                .setPositiveButton("Lưu", (dd, ww) -> {
                                    Map<String, Object> body = new HashMap<>();
                                    body.put("ten_ca", edt.getText().toString().trim());
                                    giaoDienApi.capNhatCaAn(layAuthHeader(), id, body).enqueue(new Callback<ResponseBody>() {
                                        @Override
                                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                                            Toast.makeText(QuanLyCaAnActivity.this, response.isSuccessful() ? "Đã cập nhật" : "Lỗi: " + response.code(), Toast.LENGTH_SHORT).show();
                                            if (response.isSuccessful()) taiDanhSachCaAn();
                                        }

                                        @Override
                                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                                            Toast.makeText(QuanLyCaAnActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                                        }
                                    });
                                })
                                .setNegativeButton("Hủy", null)
                                .show();
                    } else {
                        giaoDienApi.xoaCaAn(layAuthHeader(), id).enqueue(new Callback<ResponseBody>() {
                            @Override
                            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                                Toast.makeText(QuanLyCaAnActivity.this, response.isSuccessful() ? "Đã xóa ca ăn" : "Lỗi: " + response.code(), Toast.LENGTH_SHORT).show();
                                if (response.isSuccessful()) taiDanhSachCaAn();
                            }

                            @Override
                            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                                Toast.makeText(QuanLyCaAnActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                })
                .show();
    }

    private JsonArray tachMang(JsonElement root) {
        if (root != null && root.isJsonArray()) return root.getAsJsonArray();
        if (root != null && root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            for (String k : new String[]{"data", "shifts", "items", "results"}) {
                if (obj.has(k) && obj.get(k).isJsonArray()) return obj.getAsJsonArray(k);
            }
        }
        return new JsonArray();
    }

    private String layChuoi(JsonObject obj, String k1, String k2, String macDinh) {
        if (obj.has(k1) && !obj.get(k1).isJsonNull()) return obj.get(k1).getAsString();
        if (obj.has(k2) && !obj.get(k2).isJsonNull()) return obj.get(k2).getAsString();
        return macDinh;
    }
}

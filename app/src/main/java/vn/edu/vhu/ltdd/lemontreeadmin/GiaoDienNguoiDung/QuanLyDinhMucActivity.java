package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Log;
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

public class QuanLyDinhMucActivity extends AppCompatActivity {
    private static final String TAG = "DINH_MUC_3_4";

    private GiaoDienApi giaoDienApi;
    private ListView lvDinhMuc;
    private final List<JsonObject> danhSachDinhMuc = new ArrayList<>();
    private final List<String> hienThiDinhMuc = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quan_ly_dinh_muc);

        giaoDienApi = CauHinhApiClient.getClient(this).create(GiaoDienApi.class);
        lvDinhMuc = findViewById(R.id.lvDinhMuc);
        Button btnQuayLai = findViewById(R.id.btnQuayLaiDinhMuc);
        Button btnThem = findViewById(R.id.btnThemDinhMuc);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, hienThiDinhMuc);
        lvDinhMuc.setAdapter(adapter);

        if (btnQuayLai != null) btnQuayLai.setOnClickListener(v -> finish());
        if (btnThem != null) btnThem.setOnClickListener(v -> hienHopThoaiThemDinhMuc());

        lvDinhMuc.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < danhSachDinhMuc.size()) {
                hienMenuDinhMuc(danhSachDinhMuc.get(position));
            }
        });

        taiDanhSachDinhMuc();
    }

    private String layAuthHeader() {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token)) return "";
        return token.startsWith("Bearer ") ? token : "Bearer " + token;
    }

    private void taiDanhSachDinhMuc() {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }
        giaoDienApi.layDanhSachDinhMuc(auth).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    Log.e(TAG, "GET /api/admin/norms " + response.code());
                    Toast.makeText(QuanLyDinhMucActivity.this, "Lỗi tải định mức: " + response.code(), Toast.LENGTH_SHORT).show();
                    return;
                }
                danhSachDinhMuc.clear();
                hienThiDinhMuc.clear();
                JsonArray arr = tachMang(response.body());
                for (JsonElement el : arr) {
                    if (!el.isJsonObject()) continue;
                    JsonObject obj = el.getAsJsonObject();
                    danhSachDinhMuc.add(obj);
                    String monAnId = layChuoi(obj, "mon_an_id", "dish_id", "");
                    String nguyenLieu = layChuoi(obj, "nguyen_lieu", "ingredient", "");
                    String soLuong = layChuoi(obj, "so_luong", "quantity", "0");
                    String donVi = layChuoi(obj, "don_vi", "unit", "");
                    hienThiDinhMuc.add("Món #" + monAnId + " • " + nguyenLieu + ": " + soLuong + " " + donVi);
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                Toast.makeText(QuanLyDinhMucActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void hienHopThoaiThemDinhMuc() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        EditText edtMonId = new EditText(this);
        edtMonId.setHint("Mã món ăn (mon_an_id)");
        edtMonId.setInputType(InputType.TYPE_CLASS_NUMBER);
        box.addView(edtMonId);

        EditText edtNguyenLieu = new EditText(this);
        edtNguyenLieu.setHint("Tên nguyên liệu (VD: Thit_Bo)");
        box.addView(edtNguyenLieu);

        EditText edtSoLuong = new EditText(this);
        edtSoLuong.setHint("Số lượng (VD: 0.25)");
        edtSoLuong.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        box.addView(edtSoLuong);

        EditText edtDonVi = new EditText(this);
        edtDonVi.setHint("Đơn vị (VD: kg, g, ml)");
        box.addView(edtDonVi);

        new AlertDialog.Builder(this)
                .setTitle("Thêm định mức nguyên liệu")
                .setView(box)
                .setPositiveButton("Lưu", (d, w) -> {
                    String monId = edtMonId.getText().toString().trim();
                    String nl = edtNguyenLieu.getText().toString().trim();
                    String sl = edtSoLuong.getText().toString().trim();
                    String dv = edtDonVi.getText().toString().trim();
                    if (monId.isEmpty() || nl.isEmpty() || sl.isEmpty()) {
                        Toast.makeText(this, "Nhập đủ mã món, nguyên liệu và số lượng", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Map<String, Object> body = new HashMap<>();
                    body.put("mon_an_id", Integer.parseInt(monId));
                    body.put("nguyen_lieu", nl);
                    body.put("so_luong", Double.parseDouble(sl));
                    body.put("don_vi", dv);

                    giaoDienApi.taoDinhMuc(layAuthHeader(), body).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                            Toast.makeText(
                                    QuanLyDinhMucActivity.this,
                                    response.isSuccessful() ? "Đã thêm định mức" : "Lỗi: " + response.code(),
                                    Toast.LENGTH_SHORT
                            ).show();
                            if (response.isSuccessful()) taiDanhSachDinhMuc();
                        }

                        @Override
                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                            Toast.makeText(QuanLyDinhMucActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void hienMenuDinhMuc(JsonObject item) {
        String monId = layChuoi(item, "mon_an_id", "dish_id", "");
        String nl = layChuoi(item, "nguyen_lieu", "ingredient", "");
        String slCu = layChuoi(item, "so_luong", "quantity", "");
        String dvCu = layChuoi(item, "don_vi", "unit", "");

        new AlertDialog.Builder(this)
                .setTitle("Món #" + monId + " - " + nl)
                .setItems(new String[]{"Cập nhật định mức", "Xóa định mức"}, (d, which) -> {
                    if (which == 0) {
                        hienHopThoaiSuaDinhMuc(monId, nl, slCu, dvCu);
                    } else {
                        giaoDienApi.xoaDinhMuc(layAuthHeader(), monId, nl).enqueue(new Callback<ResponseBody>() {
                            @Override
                            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                                Toast.makeText(
                                        QuanLyDinhMucActivity.this,
                                        response.isSuccessful() ? "Đã xóa định mức" : "Lỗi xóa: " + response.code(),
                                        Toast.LENGTH_SHORT
                                ).show();
                                if (response.isSuccessful()) taiDanhSachDinhMuc();
                            }

                            @Override
                            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                                Toast.makeText(QuanLyDinhMucActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                })
                .show();
    }

    private void hienHopThoaiSuaDinhMuc(String monId, String nl, String slCu, String dvCu) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        EditText edtSl = new EditText(this);
        edtSl.setText(slCu);
        edtSl.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        box.addView(edtSl);

        EditText edtDv = new EditText(this);
        edtDv.setText(dvCu);
        box.addView(edtDv);

        new AlertDialog.Builder(this)
                .setTitle("Cập nhật định mức")
                .setView(box)
                .setPositiveButton("Lưu", (d, w) -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put("so_luong", Double.parseDouble(edtSl.getText().toString().trim()));
                    body.put("don_vi", edtDv.getText().toString().trim());
                    giaoDienApi.capNhatDinhMuc(layAuthHeader(), monId, nl, body).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                            Toast.makeText(
                                    QuanLyDinhMucActivity.this,
                                    response.isSuccessful() ? "Đã cập nhật định mức" : "Lỗi: " + response.code(),
                                    Toast.LENGTH_SHORT
                            ).show();
                            if (response.isSuccessful()) taiDanhSachDinhMuc();
                        }

                        @Override
                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                            Toast.makeText(QuanLyDinhMucActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private JsonArray tachMang(JsonElement root) {
        if (root != null && root.isJsonArray()) return root.getAsJsonArray();
        if (root != null && root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            for (String k : new String[]{"data", "norms", "items", "results"}) {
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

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

public class QuanLyThucDonActivity extends AppCompatActivity {

    private GiaoDienApi giaoDienApi;
    private ListView lvThucDon;
    private final List<JsonObject> danhSachThucDon = new ArrayList<>();
    private final List<String> hienThiThucDon = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quan_ly_thuc_don);

        giaoDienApi = CauHinhApiClient.getClient(this).create(GiaoDienApi.class);
        lvThucDon = findViewById(R.id.lvThucDon);
        Button btnQuayLai = findViewById(R.id.btnQuayLaiThucDon);
        Button btnThem = findViewById(R.id.btnThemThucDon);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, hienThiThucDon);
        lvThucDon.setAdapter(adapter);

        if (btnQuayLai != null) btnQuayLai.setOnClickListener(v -> finish());
        if (btnThem != null) btnThem.setOnClickListener(v -> hienHopThoaiTaoThucDon());

        lvThucDon.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < danhSachThucDon.size()) {
                hienMenuThucDon(danhSachThucDon.get(position));
            }
        });

        taiDanhSachThucDon();
    }

    private String layAuthHeader() {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token)) return "";
        return token.startsWith("Bearer ") ? token : "Bearer " + token;
    }

    private void taiDanhSachThucDon() {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }
        giaoDienApi.layDanhSachThucDon(auth).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    Toast.makeText(QuanLyThucDonActivity.this, "Lỗi tải thực đơn: " + response.code(), Toast.LENGTH_SHORT).show();
                    return;
                }
                danhSachThucDon.clear();
                hienThiThucDon.clear();
                JsonArray arr = tachMang(response.body());
                for (JsonElement el : arr) {
                    if (!el.isJsonObject()) continue;
                    JsonObject obj = el.getAsJsonObject();
                    danhSachThucDon.add(obj);
                    String id = layChuoi(obj, "id", "ma_thuc_don", "");
                    String ngay = layChuoi(obj, "ngay", "date", "");
                    String nhaMay = layChuoi(obj, "nha_may_id", "factory_id", "");
                    hienThiThucDon.add("#" + id + " • Ngày: " + ngay + " • Nhà máy: " + nhaMay);
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                Toast.makeText(QuanLyThucDonActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void hienHopThoaiTaoThucDon() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        EditText edtNgay = new EditText(this);
        edtNgay.setHint("Ngày (YYYY-MM-DD)");
        box.addView(edtNgay);

        EditText edtNhaMay = new EditText(this);
        edtNhaMay.setHint("Mã nhà máy");
        box.addView(edtNhaMay);

        EditText edtMonIds = new EditText(this);
        edtMonIds.setHint("Danh sách ID món ăn (VD: 1,2,3)");
        box.addView(edtMonIds);

        new AlertDialog.Builder(this)
                .setTitle("Tạo thực đơn")
                .setView(box)
                .setPositiveButton("Lưu", (d, w) -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put("ngay", edtNgay.getText().toString().trim());
                    body.put("nha_may_id", edtNhaMay.getText().toString().trim());
                    body.put("mon_an_ids", edtMonIds.getText().toString().trim());
                    giaoDienApi.taoThucDon(layAuthHeader(), body).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                            Toast.makeText(
                                    QuanLyThucDonActivity.this,
                                    response.isSuccessful() ? "Đã tạo thực đơn" : "Lỗi: " + response.code(),
                                    Toast.LENGTH_SHORT
                            ).show();
                            if (response.isSuccessful()) taiDanhSachThucDon();
                        }

                        @Override
                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                            Toast.makeText(QuanLyThucDonActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void hienMenuThucDon(JsonObject item) {
        String id = layChuoi(item, "id", "ma_thuc_don", "");
        String ngayCu = layChuoi(item, "ngay", "date", "");
        new AlertDialog.Builder(this)
                .setTitle("Thực đơn #" + id)
                .setItems(new String[]{"Cập nhật ngày thực đơn", "Xóa thực đơn"}, (d, which) -> {
                    if (which == 0) {
                        EditText edt = new EditText(this);
                        edt.setText(ngayCu);
                        new AlertDialog.Builder(this)
                                .setTitle("Cập nhật ngày thực đơn")
                                .setView(edt)
                                .setPositiveButton("Lưu", (dd, ww) -> {
                                    Map<String, Object> body = new HashMap<>();
                                    body.put("ngay", edt.getText().toString().trim());
                                    giaoDienApi.capNhatThucDon(layAuthHeader(), id, body).enqueue(new Callback<ResponseBody>() {
                                        @Override
                                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                                            Toast.makeText(QuanLyThucDonActivity.this, response.isSuccessful() ? "Đã cập nhật" : "Lỗi: " + response.code(), Toast.LENGTH_SHORT).show();
                                            if (response.isSuccessful()) taiDanhSachThucDon();
                                        }

                                        @Override
                                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                                            Toast.makeText(QuanLyThucDonActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                                        }
                                    });
                                })
                                .setNegativeButton("Hủy", null)
                                .show();
                    } else {
                        giaoDienApi.xoaThucDon(layAuthHeader(), id).enqueue(new Callback<ResponseBody>() {
                            @Override
                            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                                Toast.makeText(QuanLyThucDonActivity.this, response.isSuccessful() ? "Đã xóa thực đơn" : "Lỗi: " + response.code(), Toast.LENGTH_SHORT).show();
                                if (response.isSuccessful()) taiDanhSachThucDon();
                            }

                            @Override
                            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                                Toast.makeText(QuanLyThucDonActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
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
            for (String k : new String[]{"data", "menus", "items", "results"}) {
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

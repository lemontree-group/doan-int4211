package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.app.AlertDialog;
import android.os.Bundle;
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

public class QuanLyTaiKhoanActivity extends AppCompatActivity {
    private static final String TAG = "TAI_KHOAN_3_2";

    private GiaoDienApi giaoDienApi;
    private ListView lvTaiKhoan;
    private final List<JsonObject> danhSachTaiKhoan = new ArrayList<>();
    private final List<String> hienThiTaiKhoan = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quan_ly_tai_khoan);

        giaoDienApi = CauHinhApiClient.getClient(this).create(GiaoDienApi.class);
        lvTaiKhoan = findViewById(R.id.lvTaiKhoan);
        Button btnQuayLai = findViewById(R.id.btnQuayLaiTaiKhoan);
        Button btnThem = findViewById(R.id.btnThemTaiKhoan);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, hienThiTaiKhoan);
        lvTaiKhoan.setAdapter(adapter);

        if (btnQuayLai != null) btnQuayLai.setOnClickListener(v -> finish());
        if (btnThem != null) btnThem.setOnClickListener(v -> hienHopThoaiTaoTaiKhoan());

        lvTaiKhoan.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < danhSachTaiKhoan.size()) {
                hienMenuThaoTacTaiKhoan(danhSachTaiKhoan.get(position));
            }
        });

        taiDanhSachTaiKhoan();
    }

    private String layAuthHeader() {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token)) return "";
        return token.startsWith("Bearer ") ? token : "Bearer " + token;
    }

    private void taiDanhSachTaiKhoan() {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }
        giaoDienApi.layDanhSachTaiKhoan(auth).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    Log.e(TAG, "GET /api/admin/accounts " + response.code());
                    Toast.makeText(QuanLyTaiKhoanActivity.this, "Lỗi tải tài khoản: " + response.code(), Toast.LENGTH_SHORT).show();
                    return;
                }
                danhSachTaiKhoan.clear();
                hienThiTaiKhoan.clear();
                JsonArray arr = tachMang(response.body());
                for (JsonElement el : arr) {
                    if (!el.isJsonObject()) continue;
                    JsonObject obj = el.getAsJsonObject();
                    danhSachTaiKhoan.add(obj);
                    String id = layChuoi(obj, "id", "ma_tai_khoan", "");
                    String hoTen = layChuoi(obj, "ho_ten", "full_name", "Chưa rõ tên");
                    String tenDangNhap = layChuoi(obj, "ten_dang_nhap", "username", "email");
                    boolean biKhoa = obj.has("bi_khoa") && !obj.get("bi_khoa").isJsonNull() && obj.get("bi_khoa").getAsBoolean();
                    hienThiTaiKhoan.add("#" + id + " - " + hoTen + " (" + tenDangNhap + ") • " + (biKhoa ? "Đã khóa" : "Hoạt động"));
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                Toast.makeText(QuanLyTaiKhoanActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void hienHopThoaiTaoTaiKhoan() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        EditText edtHoTen = new EditText(this);
        edtHoTen.setHint("Họ tên nhân viên căn tin");
        box.addView(edtHoTen);

        EditText edtTenDangNhap = new EditText(this);
        edtTenDangNhap.setHint("Tên đăng nhập / email");
        box.addView(edtTenDangNhap);

        EditText edtMatKhau = new EditText(this);
        edtMatKhau.setHint("Mật khẩu khởi tạo");
        box.addView(edtMatKhau);

        EditText edtNhaMay = new EditText(this);
        edtNhaMay.setHint("Mã nhà máy (nếu quản lý nhà máy)");
        box.addView(edtNhaMay);

        new AlertDialog.Builder(this)
                .setTitle("Tạo tài khoản nhân viên căn tin")
                .setView(box)
                .setPositiveButton("Tạo", (d, w) -> {
                    String hoTen = edtHoTen.getText().toString().trim();
                    String username = edtTenDangNhap.getText().toString().trim();
                    String matKhau = edtMatKhau.getText().toString().trim();
                    String maNhaMay = edtNhaMay.getText().toString().trim();
                    if (hoTen.isEmpty() || username.isEmpty() || matKhau.isEmpty()) {
                        Toast.makeText(this, "Nhập đủ họ tên, tên đăng nhập và mật khẩu", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Map<String, Object> body = new HashMap<>();
                    body.put("ho_ten", hoTen);
                    body.put("ten_dang_nhap", username);
                    body.put("mat_khau", matKhau);
                    if (!maNhaMay.isEmpty()) body.put("nha_may_id", maNhaMay);

                    giaoDienApi.taoTaiKhoan(layAuthHeader(), body).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                            if (response.isSuccessful()) {
                                Toast.makeText(QuanLyTaiKhoanActivity.this, "Tạo tài khoản thành công", Toast.LENGTH_SHORT).show();
                                taiDanhSachTaiKhoan();
                            } else {
                                Toast.makeText(QuanLyTaiKhoanActivity.this, "Lỗi tạo tài khoản: " + response.code(), Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                            Toast.makeText(QuanLyTaiKhoanActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void hienMenuThaoTacTaiKhoan(JsonObject tk) {
        String id = layChuoi(tk, "id", "ma_tai_khoan", "");
        String hoTen = layChuoi(tk, "ho_ten", "full_name", "");
        boolean biKhoa = tk.has("bi_khoa") && !tk.get("bi_khoa").isJsonNull() && tk.get("bi_khoa").getAsBoolean();

        String[] luaChon = {
                "Cập nhật họ tên",
                biKhoa ? "Mở khóa tài khoản" : "Khóa tài khoản",
                "Đặt lại mật khẩu"
        };
        new AlertDialog.Builder(this)
                .setTitle("Tài khoản #" + id + " - " + hoTen)
                .setItems(luaChon, (d, which) -> {
                    if (which == 0) hienHopThoaiSuaHoTen(id, hoTen, biKhoa);
                    else if (which == 1) doiTrangThaiKhoa(id, hoTen, !biKhoa);
                    else if (which == 2) hienHopThoaiDatLaiMatKhau(id);
                })
                .show();
    }

    private void hienHopThoaiSuaHoTen(String id, String hoTenCu, boolean biKhoa) {
        EditText edt = new EditText(this);
        edt.setText(hoTenCu);
        new AlertDialog.Builder(this)
                .setTitle("Cập nhật họ tên")
                .setView(edt)
                .setPositiveButton("Lưu", (d, w) -> {
                    String moi = edt.getText().toString().trim();
                    if (moi.isEmpty()) return;
                    Map<String, Object> body = new HashMap<>();
                    body.put("ho_ten", moi);
                    body.put("bi_khoa", biKhoa);
                    guiCapNhatTaiKhoan(id, body);
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void doiTrangThaiKhoa(String id, String hoTen, boolean khoaMoi) {
        Map<String, Object> body = new HashMap<>();
        body.put("ho_ten", hoTen);
        body.put("bi_khoa", khoaMoi);
        guiCapNhatTaiKhoan(id, body);
    }

    private void guiCapNhatTaiKhoan(String id, Map<String, Object> body) {
        giaoDienApi.capNhatTaiKhoan(layAuthHeader(), id, body).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(QuanLyTaiKhoanActivity.this, "Đã cập nhật tài khoản", Toast.LENGTH_SHORT).show();
                    taiDanhSachTaiKhoan();
                } else {
                    Toast.makeText(QuanLyTaiKhoanActivity.this, "Lỗi cập nhật: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                Toast.makeText(QuanLyTaiKhoanActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void hienHopThoaiDatLaiMatKhau(String id) {
        EditText edt = new EditText(this);
        edt.setHint("Mật khẩu mới");
        new AlertDialog.Builder(this)
                .setTitle("Đặt lại mật khẩu #" + id)
                .setView(edt)
                .setPositiveButton("Cập nhật", (d, w) -> {
                    String mkMoi = edt.getText().toString().trim();
                    if (mkMoi.isEmpty()) return;
                    Map<String, Object> body = new HashMap<>();
                    body.put("mat_khau_moi", mkMoi);
                    giaoDienApi.datLaiMatKhauTaiKhoan(layAuthHeader(), id, body).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                            Toast.makeText(
                                    QuanLyTaiKhoanActivity.this,
                                    response.isSuccessful() ? "Đã đặt lại mật khẩu" : "Lỗi: " + response.code(),
                                    Toast.LENGTH_SHORT
                            ).show();
                        }

                        @Override
                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                            Toast.makeText(QuanLyTaiKhoanActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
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
            for (String k : new String[]{"data", "accounts", "items", "results"}) {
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

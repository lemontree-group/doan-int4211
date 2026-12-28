package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import vn.edu.vhu.ltdd.lemontreeadmin.Adapter.MonAnAdapter;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.CauHinhApiClient;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.GiaoDienApi;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.MonAn;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.PhanHoiSuatAn;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class QuanLyMonAnActivity extends AppCompatActivity {
    private static final String TAG_403 = "MENU_403";

    private GiaoDienApi giaoDienApi;
    private RecyclerView rvMonAn;
    private ProgressBar progressBar;
    private TextView tvTrong;
    private Button btnQuayLai, btnThemSuatAn;
    private MonAnAdapter adapter;
    private final Gson gson = new Gson();
    private final List<MonAn> danhSachMonAn = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quan_ly_mon_an);

        rvMonAn = findViewById(R.id.rvMonAn);
        progressBar = findViewById(R.id.progressBarMonAn);
        tvTrong = findViewById(R.id.tvTrongMonAn);
        btnQuayLai = findViewById(R.id.btnQuayLaiMonAn);
        btnThemSuatAn = findViewById(R.id.btnThemSuatAn);

        giaoDienApi = CauHinhApiClient.getClient(this).create(GiaoDienApi.class);
        rvMonAn.setLayoutManager(new LinearLayoutManager(this));

        adapter = new MonAnAdapter(danhSachMonAn);
        adapter.setOnDoiTrangThaiListener((monAn, trangThaiMoi) ->
                doiTrangThaiSuatAn(monAn, trangThaiMoi)
        );
        adapter.setOnXoaMonListener((monAn, position) ->
                xacNhanXoaMonAn(monAn, position)
        );
        rvMonAn.setAdapter(adapter);

        if (btnQuayLai != null) {
            btnQuayLai.setOnClickListener(v -> finish());
        }

        if (btnThemSuatAn != null) {
            btnThemSuatAn.setOnClickListener(v -> hienHopThoaiThemSuatAn());
        }

        taiDanhSachMonAnTuApi();
    }

    private void hienHopThoaiThemSuatAn() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad, pad, pad);

        EditText edtTenMon = new EditText(this);
        edtTenMon.setHint("Tên món ăn (VD: Cơm Sườn Nướng)");
        layout.addView(edtTenMon);

        EditText edtLoai = new EditText(this);
        edtLoai.setHint("Loại món: THUONG hoặc CHAY");
        layout.addView(edtLoai);

        EditText edtCalo = new EditText(this);
        edtCalo.setHint("Calo (VD: 680)");
        edtCalo.setInputType(InputType.TYPE_CLASS_NUMBER);
        layout.addView(edtCalo);

        EditText edtMoTa = new EditText(this);
        edtMoTa.setHint("Mô tả món ăn");
        layout.addView(edtMoTa);

        EditText edtDiUng = new EditText(this);
        edtDiUng.setHint("Cảnh báo dị ứng (bỏ trống nếu không có)");
        layout.addView(edtDiUng);

        new AlertDialog.Builder(this)
                .setTitle("Thêm Món Ăn Mới")
                .setView(layout)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String tenMon = edtTenMon.getText().toString().trim();
                    String loaiRaw = edtLoai.getText().toString().trim().toUpperCase();
                    String loai = ("CHAY".equals(loaiRaw) || "THUONG".equals(loaiRaw)) ? loaiRaw : "THUONG";
                    String caloStr = edtCalo.getText().toString().trim();
                    String moTa = edtMoTa.getText().toString().trim();
                    String diUng = edtDiUng.getText().toString().trim();

                    if (tenMon.isEmpty()) {
                        Toast.makeText(this, "Vui lòng nhập tên món ăn", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    int calo = 0;
                    if (!caloStr.isEmpty()) {
                        try {
                            calo = Integer.parseInt(caloStr);
                        } catch (NumberFormatException e) {
                            Toast.makeText(this, "Calo không hợp lệ", Toast.LENGTH_SHORT).show();
                            return;
                        }
                    }

                    guiYeuCauTaoSuatAn(tenMon, loai, calo, moTa, diUng.isEmpty() ? null : diUng);
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void guiYeuCauTaoSuatAn(String tenMon, String loai, int calo, String moTa, String canhBaoDiUng) {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }

        MonAn monMoi = new MonAn();
        monMoi.maMon = danhSachMonAn.size() + 1;
        monMoi.tenMon = tenMon;
        monMoi.loai = loai;
        monMoi.calo = calo;
        monMoi.moTa = moTa;
        monMoi.nguyenLieu = loai;
        monMoi.canhBaoDiUng = canhBaoDiUng;

        if ("test_token_local".equals(token)) {
            danhSachMonAn.add(0, monMoi);
            adapter.capNhatDanhSach(danhSachMonAn);
            rvMonAn.scrollToPosition(0);
            if (tvTrong != null) tvTrong.setVisibility(View.GONE);
            Toast.makeText(this, "Đã thêm món ăn mới (chế độ test)", Toast.LENGTH_SHORT).show();
            return;
        }

        String authHeader = token.startsWith("Bearer ") ? token : "Bearer " + token;

        JsonObject body = new JsonObject();
        body.addProperty("ten", tenMon);
        body.addProperty("ten_mon", tenMon);
        body.addProperty("mo_ta", moTa);
        body.addProperty("loai", loai);
        body.addProperty("calo", calo);
        if (canhBaoDiUng != null) {
            body.addProperty("canh_bao_di_ung", canhBaoDiUng);
        }

        Log.d(TAG_403, "POST /api/admin/dishes body=" + body);

        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        giaoDienApi.taoSuatAnJson(authHeader, body).enqueue(new Callback<PhanHoiSuatAn>() {
            @Override
            public void onResponse(@NonNull Call<PhanHoiSuatAn> call, @NonNull Response<PhanHoiSuatAn> response) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    Toast.makeText(QuanLyMonAnActivity.this, "Thêm món ăn thành công!", Toast.LENGTH_SHORT).show();
                    taiDanhSachMonAnTuApi();
                } else if (response.code() == 401 || response.code() == 403) {
                    Log.e(TAG_403, "POST /api/admin/dishes " + response.code() + ": " + docErrorBody(response));
                    danhSachMonAn.add(0, monMoi);
                    adapter.capNhatDanhSach(danhSachMonAn);
                    rvMonAn.scrollToPosition(0);
                    if (tvTrong != null) tvTrong.setVisibility(View.GONE);
                    Toast.makeText(
                            QuanLyMonAnActivity.this,
                            "Server từ chối (" + response.code() + "), đã thêm tạm trên giao diện",
                            Toast.LENGTH_SHORT
                    ).show();
                } else {
                    Log.e(TAG_403, "POST /api/admin/dishes " + response.code() + ": " + docErrorBody(response));
                    Toast.makeText(QuanLyMonAnActivity.this, "Lỗi thêm món ăn: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<PhanHoiSuatAn> call, @NonNull Throwable t) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                Log.e(TAG_403, "POST /api/admin/dishes failure: " + t.getMessage(), t);
                Toast.makeText(QuanLyMonAnActivity.this, "Lỗi kết nối máy chủ", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void taiDanhSachMonAnTuApi() {
        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        if (tvTrong != null) tvTrong.setVisibility(View.GONE);

        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "");
        if (TextUtils.isEmpty(token)) {
            if (progressBar != null) progressBar.setVisibility(View.GONE);
            Toast.makeText(this, "Chưa có token đăng nhập, dùng dữ liệu mẫu", Toast.LENGTH_SHORT).show();
            taiDuLieuMau();
            return;
        }

        String cleanToken = token.trim();
        String authHeader = cleanToken.startsWith("Bearer ") ? cleanToken : "Bearer " + cleanToken;

        giaoDienApi.layDanhSachMenus(authHeader).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    List<MonAn> dsMoi = tachDanhSachMonAn(response.body());
                    danhSachMonAn.clear();
                    danhSachMonAn.addAll(dsMoi);
                    adapter.capNhatDanhSach(danhSachMonAn);
                    if (tvTrong != null) {
                        tvTrong.setVisibility(danhSachMonAn.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                } else if (response.code() == 401 || response.code() == 403) {
                    String errBody = docErrorBody(response);
                    Log.e(TAG_403, "GET /api/admin/dishes code=" + response.code()
                            + " | body=" + errBody
                            + " | tokenLen=" + cleanToken.length());
                    Toast.makeText(
                            QuanLyMonAnActivity.this,
                            "Không đủ quyền hoặc token bị từ chối (" + response.code() + "), dùng dữ liệu mẫu",
                            Toast.LENGTH_SHORT
                    ).show();
                    taiDuLieuMau();
                } else {
                    Log.e(TAG_403, "GET /api/admin/dishes code=" + response.code() + " | body=" + docErrorBody(response));
                    Toast.makeText(QuanLyMonAnActivity.this, "Lỗi tải danh sách món ăn: " + response.code(), Toast.LENGTH_SHORT).show();
                    if (tvTrong != null) {
                        tvTrong.setVisibility(danhSachMonAn.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                Log.e(TAG_403, "GET /api/admin/dishes failure: " + t.getMessage(), t);
                Toast.makeText(QuanLyMonAnActivity.this, "Không kết nối được /api/admin/dishes, dùng dữ liệu mẫu", Toast.LENGTH_SHORT).show();
                taiDuLieuMau();
            }
        });
    }

    private List<MonAn> tachDanhSachMonAn(JsonElement root) {
        if (root == null || root.isJsonNull()) {
            return new ArrayList<>();
        }
        Type listType = new TypeToken<List<MonAn>>() {}.getType();
        try {
            if (root.isJsonArray()) {
                return locMonHopLe(gson.fromJson(root, listType));
            }
            if (root.isJsonObject()) {
                JsonObject obj = root.getAsJsonObject();
                String[] keys = {"data", "dishes", "menus", "items", "results"};
                for (String key : keys) {
                    if (obj.has(key) && obj.get(key).isJsonArray()) {
                        JsonArray arr = obj.getAsJsonArray(key);
                        return locMonHopLe(gson.fromJson(arr, listType));
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG_403, "Lỗi parse JSON món ăn: " + e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    private List<MonAn> locMonHopLe(List<MonAn> raw) {
        List<MonAn> res = new ArrayList<>();
        if (raw == null) return res;
        for (MonAn m : raw) {
            if (m != null) res.add(m);
        }
        return res;
    }

    private void taiDuLieuMau() {
        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        danhSachMonAn.clear();

        MonAn m1 = new MonAn();
        m1.maMon = 1;
        m1.tenMon = "Cơm Gà Chiên";
        m1.loai = "THUONG";
        m1.calo = 650;
        m1.moTa = "Cơm gà chiên giòn";
        m1.nguyenLieu = "THUONG";
        m1.canhBaoDiUng = null;

        MonAn m2 = new MonAn();
        m2.maMon = 2;
        m2.tenMon = "Cá Kho Tộ";
        m2.loai = "THUONG";
        m2.calo = 620;
        m2.moTa = "Cá kho truyền thống";
        m2.nguyenLieu = "THUONG";
        m2.canhBaoDiUng = "Cá";

        MonAn m3 = new MonAn();
        m3.maMon = 3;
        m3.tenMon = "Đậu Hũ Kho";
        m3.loai = "CHAY";
        m3.calo = 480;
        m3.moTa = "Món ăn chay";
        m3.nguyenLieu = "CHAY";
        m3.canhBaoDiUng = "Đậu nành";

        danhSachMonAn.add(m1);
        danhSachMonAn.add(m2);
        danhSachMonAn.add(m3);

        if (progressBar != null) progressBar.setVisibility(View.GONE);
        adapter.capNhatDanhSach(danhSachMonAn);
        if (tvTrong != null) {
            tvTrong.setVisibility(danhSachMonAn.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private void doiTrangThaiSuatAn(MonAn monAn, boolean dangPhucVuMoi) {
        if (monAn == null) return;
        int maSuatAn = monAn.maMon;

        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "");
        if (TextUtils.isEmpty(token)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }

        String cleanToken = token.trim();
        if ("test_token_local".equals(cleanToken)) {
            Toast.makeText(
                    this,
                    dangPhucVuMoi ? "Đã bật phục vụ món ăn (chế độ test)" : "Đã tắt phục vụ món ăn (chế độ test)",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String authHeader = cleanToken.startsWith("Bearer ") ? cleanToken : "Bearer " + cleanToken;
        String tenHienTai = (monAn.tenMon != null && !monAn.tenMon.trim().isEmpty())
                ? monAn.tenMon.trim()
                : "Món ăn #" + maSuatAn;

        Map<String, Object> body = new HashMap<>();
        body.put("ten", tenHienTai);
        body.put("ten_mon", tenHienTai);
        body.put("mo_ta", monAn.moTa != null ? monAn.moTa : "");
        body.put("loai", (monAn.loai != null && !monAn.loai.trim().isEmpty()) ? monAn.loai.trim() : "THUONG");
        body.put("calo", monAn.calo);
        if (monAn.canhBaoDiUng != null && !monAn.canhBaoDiUng.trim().isEmpty()) {
            body.put("canh_bao_di_ung", monAn.canhBaoDiUng.trim());
        }
        body.put("dang_phuc_vu", dangPhucVuMoi);

        giaoDienApi.capNhatMonAn(authHeader, String.valueOf(maSuatAn), body)
                .enqueue(new Callback<ResponseBody>() {
                    @Override
                    public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                        if (response.isSuccessful()) {
                            Toast.makeText(
                                    QuanLyMonAnActivity.this,
                                    dangPhucVuMoi ? "Đã bật phục vụ món ăn" : "Đã tắt phục vụ món ăn",
                                    Toast.LENGTH_SHORT
                            ).show();
                            taiDanhSachMonAnTuApi();
                        } else if (response.code() == 401) {
                            Log.e(TAG_403, "PUT /api/admin/dishes/" + maSuatAn + " 401: " + docErrorBody(response));
                            Toast.makeText(QuanLyMonAnActivity.this, "Token hết hạn hoặc không hợp lệ (401)", Toast.LENGTH_SHORT).show();
                        } else if (response.code() == 403) {
                            Log.e(TAG_403, "PUT /api/admin/dishes/" + maSuatAn + " 403: " + docErrorBody(response));
                            Toast.makeText(QuanLyMonAnActivity.this, "Tài khoản không có quyền đổi trạng thái món ăn (403)", Toast.LENGTH_SHORT).show();
                        } else {
                            Log.e(TAG_403, "PUT /api/admin/dishes/" + maSuatAn + " " + response.code() + ": " + docErrorBody(response));
                            Toast.makeText(QuanLyMonAnActivity.this, "Lỗi cập nhật trạng thái: " + response.code(), Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                        Log.e(TAG_403, "PUT /api/admin/dishes/" + maSuatAn + " failure: " + t.getMessage(), t);
                        Toast.makeText(QuanLyMonAnActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void xacNhanXoaMonAn(MonAn monAn, int position) {
        if (monAn == null) return;
        String tenHienThi = (monAn.tenMon != null && !monAn.tenMon.trim().isEmpty())
                ? monAn.tenMon.trim()
                : ("Món #" + monAn.maMon);

        new AlertDialog.Builder(this)
                .setTitle("Xóa món ăn")
                .setMessage("Bạn có chắc muốn xóa \"" + tenHienThi + "\" không?")
                .setPositiveButton("Xóa", (dialog, which) -> thucHienXoaMonAn(monAn, position))
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void thucHienXoaMonAn(MonAn monAn, int position) {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }

        if ("test_token_local".equals(token)) {
            xoaMonTrongDanhSachLocal(monAn, position);
            Toast.makeText(this, "Đã xóa món ăn (chế độ test)", Toast.LENGTH_SHORT).show();
            return;
        }

        String authHeader = token.startsWith("Bearer ") ? token : "Bearer " + token;
        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);

        giaoDienApi.xoaMonAn(authHeader, String.valueOf(monAn.maMon))
                .enqueue(new Callback<ResponseBody>() {
                    @Override
                    public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                        if (progressBar != null) progressBar.setVisibility(View.GONE);
                        if (response.isSuccessful()) {
                            Toast.makeText(QuanLyMonAnActivity.this, "Đã xóa món ăn!", Toast.LENGTH_SHORT).show();
                            taiDanhSachMonAnTuApi();
                        } else if (response.code() == 401 || response.code() == 403) {
                            Log.e(TAG_403, "DELETE /api/admin/dishes/" + monAn.maMon + " " + response.code()
                                    + ": " + docErrorBody(response));
                            Toast.makeText(
                                    QuanLyMonAnActivity.this,
                                    "Không đủ quyền xóa món ăn (" + response.code() + ")",
                                    Toast.LENGTH_SHORT
                            ).show();
                        } else {
                            Log.e(TAG_403, "DELETE /api/admin/dishes/" + monAn.maMon + " " + response.code()
                                    + ": " + docErrorBody(response));
                            Toast.makeText(
                                    QuanLyMonAnActivity.this,
                                    "Lỗi xóa món ăn: " + response.code(),
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                        if (progressBar != null) progressBar.setVisibility(View.GONE);
                        Log.e(TAG_403, "DELETE /api/admin/dishes/" + monAn.maMon + " failure: " + t.getMessage(), t);
                        Toast.makeText(QuanLyMonAnActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void xoaMonTrongDanhSachLocal(MonAn monAn, int position) {
        danhSachMonAn.remove(monAn);
        if (position >= 0 && position < danhSachMonAn.size() && danhSachMonAn.get(position) == monAn) {
            danhSachMonAn.remove(position);
        }
        adapter.capNhatDanhSach(danhSachMonAn);
        if (tvTrong != null) {
            tvTrong.setVisibility(danhSachMonAn.isEmpty() ? View.VISIBLE : View.GONE);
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

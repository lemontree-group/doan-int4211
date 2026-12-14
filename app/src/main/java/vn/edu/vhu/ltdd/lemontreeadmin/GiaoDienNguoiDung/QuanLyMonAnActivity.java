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
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import vn.edu.vhu.ltdd.lemontreeadmin.Adapter.MonAnAdapter;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.CauHinhApiClient;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.GiaoDienApi;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.MonAn;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.PhanHoiSuatAn;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.YeuCauTaoSuatAn;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.YeuCauTrangThaiSuatAn;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class QuanLyMonAnActivity extends AppCompatActivity {
    private static final String TAG_403 = "MENU_403";

    private GiaoDienApi giaoDienApi;
    private RecyclerView rvMonAn;
    private ProgressBar progressBar;
    private TextView tvTrong;
    private Button btnQuayLai, btnThemSuatAn;
    private MonAnAdapter adapter;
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

        giaoDienApi = CauHinhApiClient.getClient().create(GiaoDienApi.class);
        rvMonAn.setLayoutManager(new LinearLayoutManager(this));

        adapter = new MonAnAdapter(danhSachMonAn);
        adapter.setOnDoiTrangThaiListener((monAn, trangThaiMoi) ->
                doiTrangThaiSuatAn(monAn.maMon, trangThaiMoi)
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
        edtTenMon.setHint("Tên suất ăn (VD: Cơm Sườn Nướng)");
        layout.addView(edtTenMon);

        EditText edtMoTa = new EditText(this);
        edtMoTa.setHint("Mô tả suất ăn");
        layout.addView(edtMoTa);

        EditText edtGia = new EditText(this);
        edtGia.setHint("Giá tiền (VNĐ)");
        edtGia.setInputType(InputType.TYPE_CLASS_NUMBER);
        layout.addView(edtGia);

        EditText edtNguyenLieu = new EditText(this);
        edtNguyenLieu.setHint("Món ăn / Nguyên liệu (VD: Sườn, Cơm, Canh)");
        layout.addView(edtNguyenLieu);

        EditText edtDiUng = new EditText(this);
        edtDiUng.setHint("Cảnh báo dị ứng (bỏ trống nếu không có)");
        layout.addView(edtDiUng);

        new AlertDialog.Builder(this)
                .setTitle("Thêm Suất Ăn Mới")
                .setView(layout)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String tenMon = edtTenMon.getText().toString().trim();
                    String moTa = edtMoTa.getText().toString().trim();
                    String giaStr = edtGia.getText().toString().trim();
                    String nguyenLieu = edtNguyenLieu.getText().toString().trim();
                    String diUng = edtDiUng.getText().toString().trim();

                    if (tenMon.isEmpty() || giaStr.isEmpty()) {
                        Toast.makeText(this, "Vui lòng nhập tên suất ăn và giá tiền", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    int gia;
                    try {
                        gia = Integer.parseInt(giaStr);
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Giá tiền không hợp lệ", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    guiYeuCauTaoSuatAn(tenMon, moTa, gia, nguyenLieu, diUng.isEmpty() ? null : diUng);
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void guiYeuCauTaoSuatAn(String tenMon, String moTa, int gia, String nguyenLieu, String canhBaoDiUng) {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }

        MonAn monMoi = new MonAn();
        monMoi.maMon = danhSachMonAn.size() + 1;
        monMoi.tenMon = tenMon;
        monMoi.moTa = moTa;
        monMoi.gia = gia;
        monMoi.nguyenLieu = nguyenLieu;
        monMoi.canhBaoDiUng = canhBaoDiUng;

        if ("test_token_local".equals(token)) {
            danhSachMonAn.add(0, monMoi);
            adapter.notifyItemInserted(0);
            rvMonAn.scrollToPosition(0);
            tvTrong.setVisibility(View.GONE);
            Toast.makeText(this, "Đã thêm suất ăn mới (chế độ test)", Toast.LENGTH_SHORT).show();
            return;
        }

        String authHeader = token.startsWith("Bearer ") ? token : "Bearer " + token;
        YeuCauTaoSuatAn yeuCau = new YeuCauTaoSuatAn(tenMon, moTa, gia, nguyenLieu, canhBaoDiUng);

        progressBar.setVisibility(View.VISIBLE);
        giaoDienApi.taoSuatAn(authHeader, yeuCau).enqueue(new Callback<PhanHoiSuatAn>() {
            @Override
            public void onResponse(@NonNull Call<PhanHoiSuatAn> call, @NonNull Response<PhanHoiSuatAn> response) {
                progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    Toast.makeText(QuanLyMonAnActivity.this, "Thêm suất ăn thành công!", Toast.LENGTH_SHORT).show();
                    taiDanhSachMonAnTuApi();
                } else if (response.code() == 401 || response.code() == 403) {
                    Log.e(TAG_403, "POST /api/admin/menus " + response.code() + ": " + docErrorBody(response));
                    danhSachMonAn.add(0, monMoi);
                    adapter.notifyItemInserted(0);
                    rvMonAn.scrollToPosition(0);
                    tvTrong.setVisibility(View.GONE);
                    Toast.makeText(
                            QuanLyMonAnActivity.this,
                            "Server từ chối (" + response.code() + "), đã thêm tạm trên giao diện",
                            Toast.LENGTH_SHORT
                    ).show();
                } else {
                    Log.e(TAG_403, "POST /api/admin/menus " + response.code() + ": " + docErrorBody(response));
                    Toast.makeText(QuanLyMonAnActivity.this, "Lỗi thêm suất ăn: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<PhanHoiSuatAn> call, @NonNull Throwable t) {
                progressBar.setVisibility(View.GONE);
                Log.e(TAG_403, "POST /api/admin/menus failure: " + t.getMessage(), t);
                Toast.makeText(QuanLyMonAnActivity.this, "Lỗi kết nối máy chủ", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void taiDanhSachMonAnTuApi() {
        progressBar.setVisibility(View.VISIBLE);
        tvTrong.setVisibility(View.GONE);

        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "");
        if (TextUtils.isEmpty(token)) {
            progressBar.setVisibility(View.GONE);
            Toast.makeText(this, "Chưa có token đăng nhập, dùng dữ liệu mẫu", Toast.LENGTH_SHORT).show();
            taiDuLieuMau();
            return;
        }

        String cleanToken = token.trim();
        String authHeader = cleanToken.startsWith("Bearer ") ? cleanToken : "Bearer " + cleanToken;

        giaoDienApi.layDanhSachMenus(authHeader).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    List<MonAn> dsMoi = tachDanhSachMonAn(response.body());
                    danhSachMonAn.clear();
                    danhSachMonAn.addAll(dsMoi);
                    adapter.notifyDataSetChanged();
                    tvTrong.setVisibility(danhSachMonAn.isEmpty() ? View.VISIBLE : View.GONE);
                } else if (response.code() == 401 || response.code() == 403) {
                    String errBody = docErrorBody(response);
                    Log.e(TAG_403, "GET /api/admin/menus code=" + response.code()
                            + " | body=" + errBody
                            + " | tokenLen=" + cleanToken.length());
                    Toast.makeText(
                            QuanLyMonAnActivity.this,
                            "Không đủ quyền hoặc token bị từ chối (" + response.code() + "), dùng dữ liệu mẫu",
                            Toast.LENGTH_SHORT
                    ).show();
                    taiDuLieuMau();
                } else {
                    Log.e(TAG_403, "GET /api/admin/menus code=" + response.code() + " | body=" + docErrorBody(response));
                    Toast.makeText(QuanLyMonAnActivity.this, "Lỗi tải thực đơn: " + response.code(), Toast.LENGTH_SHORT).show();
                    tvTrong.setVisibility(danhSachMonAn.isEmpty() ? View.VISIBLE : View.GONE);
                }
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                progressBar.setVisibility(View.GONE);
                Log.e(TAG_403, "GET /api/admin/menus failure: " + t.getMessage(), t);
                Toast.makeText(QuanLyMonAnActivity.this, "Không kết nối được /api/admin/menus, dùng dữ liệu mẫu", Toast.LENGTH_SHORT).show();
                taiDuLieuMau();
            }
        });
    }

    private List<MonAn> tachDanhSachMonAn(JsonElement root) {
        Gson gson = new Gson();
        Type listType = new TypeToken<List<MonAn>>() {}.getType();

        if (root != null && root.isJsonArray()) {
            return gson.fromJson(root, listType);
        }

        if (root != null && root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            String[] keys = {"data", "menus", "items", "results"};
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
        progressBar.setVisibility(View.VISIBLE);
        danhSachMonAn.clear();

        MonAn m1 = new MonAn();
        m1.maMon = 1;
        m1.tenMon = "Cơm Gà Chiên";
        m1.moTa = "Cơm gà chiên giòn";
        m1.gia = 30000;
        m1.nguyenLieu = "Gà, Cơm, Dầu ăn";
        m1.canhBaoDiUng = null;

        MonAn m2 = new MonAn();
        m2.maMon = 2;
        m2.tenMon = "Cá Kho Tộ";
        m2.moTa = "Cá kho truyền thống";
        m2.gia = 32000;
        m2.nguyenLieu = "Cá, Nước mắm";
        m2.canhBaoDiUng = "Cá";

        MonAn m3 = new MonAn();
        m3.maMon = 3;
        m3.tenMon = "Đậu Hũ Kho";
        m3.moTa = "Suất ăn chay";
        m3.gia = 25000;
        m3.nguyenLieu = "Đậu hũ, Nấm";
        m3.canhBaoDiUng = "Đậu nành";

        danhSachMonAn.add(m1);
        danhSachMonAn.add(m2);
        danhSachMonAn.add(m3);

        progressBar.setVisibility(View.GONE);
        adapter.notifyDataSetChanged();
        tvTrong.setVisibility(danhSachMonAn.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void doiTrangThaiSuatAn(int maSuatAn, boolean dangPhucVuMoi) {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "");
        if (TextUtils.isEmpty(token)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }

        String cleanToken = token.trim();
        if ("test_token_local".equals(cleanToken)) {
            Toast.makeText(
                    this,
                    dangPhucVuMoi ? "Đã bật phục vụ suất ăn (chế độ test)" : "Đã tắt phục vụ suất ăn (chế độ test)",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String authHeader = cleanToken.startsWith("Bearer ") ? cleanToken : "Bearer " + cleanToken;
        YeuCauTrangThaiSuatAn body = new YeuCauTrangThaiSuatAn(dangPhucVuMoi);

        giaoDienApi.capNhatTrangThaiSuatAn(authHeader, maSuatAn, body).enqueue(new Callback<PhanHoiSuatAn>() {
            @Override
            public void onResponse(@NonNull Call<PhanHoiSuatAn> call, @NonNull Response<PhanHoiSuatAn> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Toast.makeText(
                            QuanLyMonAnActivity.this,
                            dangPhucVuMoi ? "Đã bật phục vụ suất ăn" : "Đã tắt phục vụ suất ăn",
                            Toast.LENGTH_SHORT
                    ).show();
                } else if (response.code() == 401) {
                    Log.e(TAG_403, "PATCH /api/admin/menus/" + maSuatAn + " 401: " + docErrorBody(response));
                    Toast.makeText(QuanLyMonAnActivity.this, "Token hết hạn hoặc không hợp lệ (401)", Toast.LENGTH_SHORT).show();
                } else if (response.code() == 403) {
                    Log.e(TAG_403, "PATCH /api/admin/menus/" + maSuatAn + " 403: " + docErrorBody(response));
                    Toast.makeText(QuanLyMonAnActivity.this, "Tài khoản không có quyền đổi trạng thái suất ăn (403)", Toast.LENGTH_SHORT).show();
                } else {
                    Log.e(TAG_403, "PATCH /api/admin/menus/" + maSuatAn + " " + response.code() + ": " + docErrorBody(response));
                    Toast.makeText(QuanLyMonAnActivity.this, "Lỗi cập nhật trạng thái: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<PhanHoiSuatAn> call, @NonNull Throwable t) {
                Log.e(TAG_403, "PATCH /api/admin/menus/" + maSuatAn + " failure: " + t.getMessage(), t);
                Toast.makeText(QuanLyMonAnActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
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

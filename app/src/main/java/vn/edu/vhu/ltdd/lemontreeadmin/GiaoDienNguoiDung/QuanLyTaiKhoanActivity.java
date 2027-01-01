package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.app.AlertDialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Collections;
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
    private static final String TAG = "ACCOUNT_API";
    private static final String VAI_TRO_CAN_TIN = "NHAN_VIEN_CAN_TIN";

    private static class FactoryOption {
        final int id;
        final String label;

        FactoryOption(int id, String label) {
            this.id = id;
            this.label = label;
        }
    }

    private static class TaiKhoanItem {
        String id;
        String tenDangNhap;
        String hoTen;
        String vaiTro;
        String matKhauHash;
        String nhaMayId;
        boolean trangThai;
    }

    private GiaoDienApi giaoDienApi;
    private ListView lvTaiKhoan;
    private ProgressBar progressBar;
    private TextView tvTrong;
    private Button btnQuayLai;
    private Button btnThemTaiKhoan;
    private Button btnSortNhaMay;

    private final List<TaiKhoanItem> danhSachGoc = new ArrayList<>();
    private final List<TaiKhoanItem> danhSach = new ArrayList<>();
    private final List<FactoryOption> danhSachNhaMay = new ArrayList<>();
    private TaiKhoanListAdapter adapter;

    private int cheDoSapXepNhaMay = 0; // 0: mặc định, 1: NM tăng dần, 2: NM giảm dần
    private Integer locNhaMayId = null;  // null: tất cả nhà máy

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quan_ly_tai_khoan);

        lvTaiKhoan = findViewById(R.id.lvTaiKhoan);
        progressBar = findViewById(R.id.progressBarTaiKhoan);
        tvTrong = findViewById(R.id.tvTrongTaiKhoan);
        btnQuayLai = findViewById(R.id.btnQuayLaiTaiKhoan);
        btnThemTaiKhoan = findViewById(R.id.btnThemTaiKhoan);
        btnSortNhaMay = findViewById(R.id.btnSortNhaMayTaiKhoan);

        giaoDienApi = CauHinhApiClient.getClient(this).create(GiaoDienApi.class);

        khoiTaoDanhSachNhaMayMacDinh();

        if (lvTaiKhoan != null) {
            adapter = new TaiKhoanListAdapter();
            lvTaiKhoan.setAdapter(adapter);
            lvTaiKhoan.setOnItemClickListener((parent, view, position, id) -> {
                if (position >= 0 && position < danhSach.size()) {
                    showChiTietDialog(danhSach.get(position));
                }
            });
        }

        if (btnQuayLai != null) {
            btnQuayLai.setOnClickListener(v -> finish());
        }
        if (btnThemTaiKhoan != null) {
            btnThemTaiKhoan.setOnClickListener(v -> showTaoTaiKhoanDialog());
        }
        if (btnSortNhaMay != null) {
            capNhatNhanSortNhaMay();
            btnSortNhaMay.setOnClickListener(v -> showSortLocNhaMayDialog());
        }

        taiDanhSachNhaMay();
        taiDanhSachTaiKhoan();
    }

    private void khoiTaoDanhSachNhaMayMacDinh() {
        danhSachNhaMay.clear();
        danhSachNhaMay.add(new FactoryOption(1, "Nhà máy 1"));
        danhSachNhaMay.add(new FactoryOption(2, "Nhà máy 2"));
        danhSachNhaMay.add(new FactoryOption(3, "Nhà máy 3"));
    }

    private String layAuthHeader() {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token) || "test_token_local".equals(token)) return "";
        return token.startsWith("Bearer ") ? token : "Bearer " + token;
    }

    private void taiDanhSachNhaMay() {
        String authHeader = layAuthHeader();
        if (TextUtils.isEmpty(authHeader)) return;

        giaoDienApi.layDanhSachNhaMay(authHeader).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (!response.isSuccessful() || response.body() == null) return;
                JsonArray arr = layMangJson(response.body(), "data", "factories", "nha_may", "items", "results");
                if (arr == null || arr.size() == 0) return;

                List<FactoryOption> parsed = new ArrayList<>();
                for (JsonElement el : arr) {
                    if (!el.isJsonObject()) continue;
                    JsonObject o = el.getAsJsonObject();
                    String idStr = layChuoi(o, "id", "ma_nha_may_id");
                    if (TextUtils.isEmpty(idStr)) continue;
                    try {
                        int id = Integer.parseInt(idStr.trim());
                        String ten = layChuoi(o, "ten", "ten_nha_may", "ma_nha_may");
                        parsed.add(new FactoryOption(id, "Nhà máy " + id + (TextUtils.isEmpty(ten) ? "" : " - " + ten)));
                    } catch (NumberFormatException ignored) {
                    }
                }
                if (!parsed.isEmpty()) {
                    danhSachNhaMay.clear();
                    danhSachNhaMay.addAll(parsed);
                }
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                Log.w(TAG, "Không tải được danh sách nhà máy, giữ lựa chọn 1, 2, 3");
            }
        });
    }

    private void taiDanhSachTaiKhoan() {
        String authHeader = layAuthHeader();
        if (TextUtils.isEmpty(authHeader)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            capNhatTrong();
            return;
        }

        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        giaoDienApi.layDanhSachTaiKhoan(authHeader).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    danhSachGoc.clear();
                    danhSachGoc.addAll(parseDanhSach(response.body()));
                    apDungLocVaSapXep();
                } else {
                    Log.e(TAG, "GET /api/admin/accounts " + response.code() + ": " + docErrorBody(response));
                    Toast.makeText(QuanLyTaiKhoanActivity.this, "Lỗi tải tài khoản: " + response.code(), Toast.LENGTH_SHORT).show();
                    capNhatTrong();
                }
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                Log.e(TAG, "GET /api/admin/accounts failure", t);
                Toast.makeText(QuanLyTaiKhoanActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                capNhatTrong();
            }
        });
    }

    private void showSortLocNhaMayDialog() {
        List<String> labels = new ArrayList<>();
        labels.add("Mặc định (theo API)");
        labels.add("Sắp xếp NM tăng dần (1 → 3, NULL cuối)");
        labels.add("Sắp xếp NM giảm dần (3 → 1, NULL cuối)");
        labels.add("Lọc: Tất cả nhà máy");
        for (FactoryOption opt : danhSachNhaMay) {
            labels.add("Lọc: " + opt.label);
        }

        new AlertDialog.Builder(this)
                .setTitle("Sort & Lọc tài khoản theo nhà máy")
                .setItems(labels.toArray(new String[0]), (dialog, which) -> {
                    if (which == 0) {
                        cheDoSapXepNhaMay = 0;
                    } else if (which == 1) {
                        cheDoSapXepNhaMay = 1;
                    } else if (which == 2) {
                        cheDoSapXepNhaMay = 2;
                    } else if (which == 3) {
                        locNhaMayId = null;
                    } else {
                        int idx = which - 4;
                        if (idx >= 0 && idx < danhSachNhaMay.size()) {
                            locNhaMayId = danhSachNhaMay.get(idx).id;
                        }
                    }
                    capNhatNhanSortNhaMay();
                    apDungLocVaSapXep();
                })
                .show();
    }

    private void capNhatNhanSortNhaMay() {
        if (btnSortNhaMay == null) return;
        String prefix = locNhaMayId == null ? "NM: Tất cả" : ("NM #" + locNhaMayId);
        if (cheDoSapXepNhaMay == 1) {
            btnSortNhaMay.setText(prefix + " ↑");
        } else if (cheDoSapXepNhaMay == 2) {
            btnSortNhaMay.setText(prefix + " ↓");
        } else {
            btnSortNhaMay.setText(prefix);
        }
    }

    private void apDungLocVaSapXep() {
        danhSach.clear();
        for (TaiKhoanItem item : danhSachGoc) {
            if (locNhaMayId != null) {
                Integer itemNm = parseNhaMayId(item.nhaMayId);
                if (itemNm == null || !itemNm.equals(locNhaMayId)) {
                    continue;
                }
            }
            danhSach.add(item);
        }

        if (cheDoSapXepNhaMay == 1) {
            Collections.sort(danhSach, (a, b) -> {
                Integer nmA = parseNhaMayId(a.nhaMayId);
                Integer nmB = parseNhaMayId(b.nhaMayId);
                if (nmA == null && nmB == null) return 0;
                if (nmA == null) return 1;
                if (nmB == null) return -1;
                return Integer.compare(nmA, nmB);
            });
        } else if (cheDoSapXepNhaMay == 2) {
            Collections.sort(danhSach, (a, b) -> {
                Integer nmA = parseNhaMayId(a.nhaMayId);
                Integer nmB = parseNhaMayId(b.nhaMayId);
                if (nmA == null && nmB == null) return 0;
                if (nmA == null) return 1;
                if (nmB == null) return -1;
                return Integer.compare(nmB, nmA);
            });
        }

        if (adapter != null) adapter.notifyDataSetChanged();
        capNhatTrong();
    }

    private void capNhatTrong() {
        if (tvTrong != null) {
            tvTrong.setVisibility(danhSach.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private Integer parseNhaMayId(String raw) {
        if (TextUtils.isEmpty(raw)) return null;
        String s = raw.trim();
        if ("null".equalsIgnoreCase(s)) return null;
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private JsonArray layMangJson(JsonElement root, String... keys) {
        if (root == null || root.isJsonNull()) return null;
        if (root.isJsonArray()) return root.getAsJsonArray();
        if (root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            for (String k : keys) {
                if (obj.has(k) && obj.get(k).isJsonArray()) {
                    return obj.getAsJsonArray(k);
                }
            }
        }
        return null;
    }

    private List<TaiKhoanItem> parseDanhSach(JsonElement root) {
        List<TaiKhoanItem> out = new ArrayList<>();
        JsonArray arr = layMangJson(root, "data", "accounts", "tai_khoan", "items", "results");
        if (arr == null) return out;

        for (JsonElement el : arr) {
            if (!el.isJsonObject()) continue;
            JsonObject o = el.getAsJsonObject();
            TaiKhoanItem item = new TaiKhoanItem();
            item.id = layChuoi(o, "id", "ma_tai_khoan");
            item.tenDangNhap = layChuoi(o, "ten_dang_nhap", "username");
            item.hoTen = layChuoi(o, "ho_ten", "full_name", "ten");
            item.vaiTro = layChuoi(o, "vai_tro", "role");
            item.matKhauHash = layChuoi(o, "mat_khau_hash", "password_hash");
            item.nhaMayId = layChuoi(o, "nha_may_id", "factory_id");
            item.trangThai = layBoolean(o, "trang_thai", "active", true);
            out.add(item);
        }
        return out;
    }

    private void showChiTietDialog(TaiKhoanItem item) {
        int pad = (int) (18 * getResources().getDisplayMetrics().density);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(pad, pad, pad, pad);

        TextView tvHeader = new TextView(this);
        tvHeader.setText(item.hoTen + " — " + dinhDangVaiTro(item.vaiTro));
        tvHeader.setTypeface(null, Typeface.BOLD);
        tvHeader.setTextSize(17f);
        tvHeader.setTextColor(getColor(R.color.chu_chinh));
        layout.addView(tvHeader);

        layout.addView(taoDongThongTin("Tài khoản", item.tenDangNhap));
        String mkHienThi = TextUtils.isEmpty(item.matKhauHash)
                ? "•••••••• (đã mã hóa trên máy chủ)"
                : "Đã băm (bcrypt) — không thể giải mã";
        layout.addView(taoDongThongTin("Mật khẩu", mkHienThi));
        layout.addView(taoDongThongTin("Nhà máy", TextUtils.isEmpty(item.nhaMayId) ? "Không gắn" : ("Nhà máy " + item.nhaMayId)));

        LinearLayout switchRow = new LinearLayout(this);
        switchRow.setOrientation(LinearLayout.HORIZONTAL);
        switchRow.setGravity(Gravity.CENTER_VERTICAL);
        int topMargin = (int) (12 * getResources().getDisplayMetrics().density);
        switchRow.setPadding(0, topMargin, 0, 0);

        TextView tvTrangThai = new TextView(this);
        tvTrangThai.setTextSize(14.5f);
        tvTrangThai.setTypeface(null, Typeface.BOLD);
        tvTrangThai.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        capNhatNhanTrangThai(tvTrangThai, item.trangThai);

        SwitchCompat swTrangThai = new SwitchCompat(this);
        swTrangThai.setChecked(item.trangThai);

        switchRow.addView(tvTrangThai);
        switchRow.addView(swTrangThai);
        layout.addView(switchRow);

        final boolean[] updatingSwitch = new boolean[]{false};
        swTrangThai.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (updatingSwitch[0]) return;

            if (!isChecked) {
                new AlertDialog.Builder(this)
                        .setTitle("Xác nhận khóa tài khoản")
                        .setMessage("Bạn chắc chắn muốn khóa tài khoản này chứ?")
                        .setCancelable(false)
                        .setPositiveButton("Khóa", (d, w) -> capNhatTrangThaiTaiKhoan(item, false, swTrangThai, tvTrangThai, updatingSwitch))
                        .setNegativeButton("Hủy", (d, w) -> {
                            updatingSwitch[0] = true;
                            swTrangThai.setChecked(true);
                            updatingSwitch[0] = false;
                            capNhatNhanTrangThai(tvTrangThai, true);
                        })
                        .show();
            } else {
                capNhatTrangThaiTaiKhoan(item, true, swTrangThai, tvTrangThai, updatingSwitch);
            }
        });

        Button btnSuaHoTen = new Button(this);
        btnSuaHoTen.setText("Cập nhật họ tên");
        btnSuaHoTen.setAllCaps(false);
        LinearLayout.LayoutParams lpSuaTen = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpSuaTen.topMargin = (int) (16 * getResources().getDisplayMetrics().density);
        btnSuaHoTen.setLayoutParams(lpSuaTen);
        layout.addView(btnSuaHoTen);

        Button btnReset = new Button(this);
        btnReset.setText("Cài lại mật khẩu nhân viên");
        btnReset.setAllCaps(false);
        LinearLayout.LayoutParams lpReset = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpReset.topMargin = (int) (8 * getResources().getDisplayMetrics().density);
        btnReset.setLayoutParams(lpReset);
        layout.addView(btnReset);

        Button btnXoaTaiKhoan = new Button(this);
        btnXoaTaiKhoan.setText("Xóa tài khoản");
        btnXoaTaiKhoan.setAllCaps(false);
        btnXoaTaiKhoan.setTextColor(0xFFB91C1C);
        LinearLayout.LayoutParams lpXoa = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpXoa.topMargin = (int) (8 * getResources().getDisplayMetrics().density);
        btnXoaTaiKhoan.setLayoutParams(lpXoa);
        layout.addView(btnXoaTaiKhoan);

        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(layout);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Chi tiết nhân viên")
                .setView(scrollView)
                .setPositiveButton("Đóng", null)
                .create();

        btnSuaHoTen.setOnClickListener(v -> showSuaHoTenDialog(item, tvHeader));

        btnReset.setOnClickListener(v -> {
            dialog.dismiss();
            showDatLaiMatKhauDialog(item);
        });

        btnXoaTaiKhoan.setOnClickListener(v -> {
            dialog.dismiss();
            xacNhanXoaTaiKhoan(item);
        });

        dialog.show();
    }

    private void xacNhanXoaTaiKhoan(TaiKhoanItem item) {
        if (item == null) return;
        if (TextUtils.isEmpty(item.id)) {
            Toast.makeText(this, "Không xác định được ID tài khoản", Toast.LENGTH_SHORT).show();
            return;
        }

        String tenHienThi = !TextUtils.isEmpty(item.hoTen)
                ? item.hoTen
                : (!TextUtils.isEmpty(item.tenDangNhap) ? item.tenDangNhap : ("#" + item.id));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Xác nhận xóa tài khoản")
                .setMessage("Bạn có chắc chắn muốn xóa tài khoản \"" + tenHienThi + "\" không?")
                .setPositiveButton("Xóa", (d, w) -> guiYeuCauXoaTaiKhoan(item))
                .setNegativeButton("Hủy", null)
                .create();

        dialog.show();
        Button btnPos = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        if (btnPos != null) {
            btnPos.setTextColor(0xFFB91C1C);
        }
    }

    private void guiYeuCauXoaTaiKhoan(TaiKhoanItem item) {
        String authHeader = layAuthHeader();
        if (TextUtils.isEmpty(authHeader)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }

        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        giaoDienApi.xoaTaiKhoan(authHeader, item.id).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                if (response.isSuccessful()) {
                    danhSachGoc.remove(item);
                    apDungLocVaSapXep();
                    Toast.makeText(QuanLyTaiKhoanActivity.this, "Đã xóa tài khoản", Toast.LENGTH_SHORT).show();
                } else {
                    String err = docErrorBody(response);
                    Log.e(TAG, "DELETE /api/admin/accounts/" + item.id + " " + response.code() + ": " + err);
                    String thongBao = response.code() == 409
                            ? "Không thể xóa tài khoản đang có dữ liệu liên quan"
                            : "Xóa tài khoản thất bại (" + response.code() + ")";
                    Toast.makeText(QuanLyTaiKhoanActivity.this, thongBao, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                Log.e(TAG, "DELETE /api/admin/accounts/" + item.id + " failure", t);
                Toast.makeText(QuanLyTaiKhoanActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private TextView taoDongThongTin(String nhan, String giaTri) {
        TextView tv = new TextView(this);
        tv.setText(nhan + ": " + (TextUtils.isEmpty(giaTri) ? "---" : giaTri));
        tv.setTextColor(getColor(R.color.chu_phu));
        tv.setTextSize(14f);
        int top = (int) (6 * getResources().getDisplayMetrics().density);
        tv.setPadding(0, top, 0, 0);
        return tv;
    }

    private void showSuaHoTenDialog(TaiKhoanItem item, TextView tvHeader) {
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);

        EditText edtHoTenMoi = taoOnhapDialog("Nhập họ tên mới", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME, 0);
        edtHoTenMoi.setText(item.hoTen);
        edtHoTenMoi.setSelection(edtHoTenMoi.getText().length());
        box.addView(edtHoTenMoi);

        new AlertDialog.Builder(this)
                .setTitle("Cập nhật họ tên: " + item.tenDangNhap)
                .setView(box)
                .setPositiveButton("Lưu", (d, w) -> {
                    String hoTenMoi = edtHoTenMoi.getText().toString().trim();
                    if (TextUtils.isEmpty(hoTenMoi)) {
                        Toast.makeText(this, "Họ tên không được để trống", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (hoTenMoi.equals(item.hoTen)) {
                        Toast.makeText(this, "Họ tên chưa thay đổi", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    capNhatHoTenTaiKhoan(item, hoTenMoi, tvHeader);
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void capNhatHoTenTaiKhoan(TaiKhoanItem item, String hoTenMoi, TextView tvHeader) {
        String authHeader = layAuthHeader();
        if (TextUtils.isEmpty(authHeader)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(item.id)) {
            Toast.makeText(this, "Không xác định được ID tài khoản", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> body = new HashMap<>();
        body.put("ho_ten", hoTenMoi);

        Log.d(TAG, "PUT /api/admin/accounts/" + item.id + " body=" + body);
        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        giaoDienApi.capNhatTaiKhoan(authHeader, item.id, body).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                if (response.isSuccessful()) {
                    item.hoTen = hoTenMoi;
                    if (tvHeader != null) {
                        tvHeader.setText(item.hoTen + " — " + dinhDangVaiTro(item.vaiTro));
                    }
                    if (adapter != null) adapter.notifyDataSetChanged();
                    Toast.makeText(QuanLyTaiKhoanActivity.this, "Đã cập nhật họ tên", Toast.LENGTH_SHORT).show();
                } else {
                    String err = docErrorBody(response);
                    Log.e(TAG, "PUT /api/admin/accounts/" + item.id + " " + response.code() + ": " + err);
                    Toast.makeText(
                            QuanLyTaiKhoanActivity.this,
                            "Cập nhật họ tên thất bại (" + response.code() + ")",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                Log.e(TAG, "PUT /api/admin/accounts/" + item.id + " failure", t);
                Toast.makeText(QuanLyTaiKhoanActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void capNhatNhanTrangThai(TextView tv, boolean active) {
        tv.setText("Trạng thái: " + (active ? "Hoạt động" : "Ngừng hoạt động"));
        tv.setTextColor(getColor(active ? R.color.xanh_thanh_cong : R.color.cam_canh_bao));
    }

    private void capNhatTrangThaiTaiKhoan(
            TaiKhoanItem item,
            boolean trangThaiMoi,
            SwitchCompat swTrangThai,
            TextView tvTrangThai,
            boolean[] updatingSwitch
    ) {
        String authHeader = layAuthHeader();
        if (TextUtils.isEmpty(authHeader)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            resetSwitch(swTrangThai, tvTrangThai, item.trangThai, updatingSwitch);
            return;
        }
        if (TextUtils.isEmpty(item.id)) {
            Toast.makeText(this, "Không xác định được ID tài khoản", Toast.LENGTH_SHORT).show();
            resetSwitch(swTrangThai, tvTrangThai, item.trangThai, updatingSwitch);
            return;
        }

        Map<String, Object> body = new HashMap<>();
        body.put("trang_thai", trangThaiMoi);
        body.put("active", trangThaiMoi);

        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        giaoDienApi.capNhatTaiKhoan(authHeader, item.id, body).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                if (response.isSuccessful()) {
                    item.trangThai = trangThaiMoi;
                    capNhatNhanTrangThai(tvTrangThai, trangThaiMoi);
                    if (adapter != null) adapter.notifyDataSetChanged();
                    Toast.makeText(
                            QuanLyTaiKhoanActivity.this,
                            trangThaiMoi ? "Đã mở khóa tài khoản" : "Đã khóa tài khoản",
                            Toast.LENGTH_SHORT
                    ).show();
                } else {
                    String err = docErrorBody(response);
                    Log.e(TAG, "PUT /api/admin/accounts/" + item.id + " " + response.code() + ": " + err);
                    resetSwitch(swTrangThai, tvTrangThai, item.trangThai, updatingSwitch);
                    Toast.makeText(
                            QuanLyTaiKhoanActivity.this,
                            "Cập nhật trạng thái thất bại (" + response.code() + ")",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                Log.e(TAG, "PUT /api/admin/accounts/" + item.id + " failure", t);
                resetSwitch(swTrangThai, tvTrangThai, item.trangThai, updatingSwitch);
                Toast.makeText(QuanLyTaiKhoanActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void resetSwitch(SwitchCompat sw, TextView tv, boolean oldState, boolean[] updatingSwitch) {
        updatingSwitch[0] = true;
        sw.setChecked(oldState);
        updatingSwitch[0] = false;
        capNhatNhanTrangThai(tv, oldState);
    }

    private void showDatLaiMatKhauDialog(TaiKhoanItem item) {
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);

        EditText edtMatKhauMoi = taoOnhapDialog(
                "Nhập mật khẩu mới (tối thiểu 6 ký tự)",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD,
                0
        );
        box.addView(edtMatKhauMoi);

        new AlertDialog.Builder(this)
                .setTitle("Cài lại mật khẩu: " + item.tenDangNhap)
                .setView(box)
                .setPositiveButton("Xác nhận", (d, w) -> {
                    String mkMoi = edtMatKhauMoi.getText().toString().trim();
                    if (mkMoi.length() < 6) {
                        Toast.makeText(this, "Mật khẩu mới phải từ 6 ký tự", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    guiDatLaiMatKhau(item, mkMoi);
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void guiDatLaiMatKhau(TaiKhoanItem item, String matKhauMoi) {
        String authHeader = layAuthHeader();
        if (TextUtils.isEmpty(authHeader)) return;

        Map<String, Object> body = new HashMap<>();
        body.put("mat_khau_moi", matKhauMoi);
        body.put("password", matKhauMoi);

        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        giaoDienApi.datLaiMatKhauTaiKhoan(authHeader, item.id, body).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                if (response.isSuccessful()) {
                    Toast.makeText(QuanLyTaiKhoanActivity.this, "Đã cài lại mật khẩu nhân viên", Toast.LENGTH_SHORT).show();
                } else {
                    Log.e(TAG, "PATCH /api/admin/accounts/" + item.id + "/password " + response.code()
                            + ": " + docErrorBody(response));
                    Toast.makeText(QuanLyTaiKhoanActivity.this, "Đặt lại mật khẩu thất bại: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                Log.e(TAG, "PATCH password failure", t);
                Toast.makeText(QuanLyTaiKhoanActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showTaoTaiKhoanDialog() {
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        int gap = (int) (8 * getResources().getDisplayMetrics().density);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);

        EditText edtHoTen = taoOnhapDialog("Họ tên", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME, gap);
        EditText edtUser = taoOnhapDialog("Tên đăng nhập (VD: canteen_nm01_04)", InputType.TYPE_CLASS_TEXT, gap);
        EditText edtPass = taoOnhapDialog("Mật khẩu (tối thiểu 6 ký tự)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD, gap);
        EditText edtNhapLaiPass = taoOnhapDialog("Nhập lại mật khẩu", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD, gap);

        TextView tvVaiTroCoDinh = new TextView(this);
        tvVaiTroCoDinh.setText("Vai trò: Nhân viên căn tin (" + VAI_TRO_CAN_TIN + ")");
        tvVaiTroCoDinh.setTypeface(null, Typeface.BOLD);
        tvVaiTroCoDinh.setTextColor(getColor(R.color.xanh_dam));
        tvVaiTroCoDinh.setBackgroundResource(R.drawable.nhan_xanh_duong);
        int padBadge = (int) (12 * getResources().getDisplayMetrics().density);
        tvVaiTroCoDinh.setPadding(padBadge, padBadge, padBadge, padBadge);
        LinearLayout.LayoutParams lpBadge = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpBadge.bottomMargin = gap;
        tvVaiTroCoDinh.setLayoutParams(lpBadge);

        EditText edtNhaMay = taoOnhapDialog("Chọn nhà máy (1, 2, 3)", InputType.TYPE_NULL, 0);
        edtNhaMay.setFocusable(false);
        edtNhaMay.setClickable(true);

        final Integer[] selectedNhaMayId = new Integer[]{null};
        edtNhaMay.setOnClickListener(v -> showChonNhaMayDialog(selectedNhaMayId, edtNhaMay));

        box.addView(edtHoTen);
        box.addView(edtUser);
        box.addView(edtPass);
        box.addView(edtNhapLaiPass);
        box.addView(tvVaiTroCoDinh);
        box.addView(edtNhaMay);

        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(box);

        new AlertDialog.Builder(this)
                .setTitle("Thêm tài khoản nhân viên")
                .setView(scrollView)
                .setPositiveButton("Tạo", (d, w) -> {
                    String authHeader = layAuthHeader();
                    if (TextUtils.isEmpty(authHeader)) {
                        Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String hoTen = edtHoTen.getText().toString().trim();
                    String user = edtUser.getText().toString().trim();
                    String pass = edtPass.getText().toString().trim();
                    String nhapLaiPass = edtNhapLaiPass.getText().toString().trim();

                    if (TextUtils.isEmpty(hoTen) || TextUtils.isEmpty(user)) {
                        Toast.makeText(this, "Vui lòng nhập họ tên và tên đăng nhập", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (pass.length() < 6) {
                        Toast.makeText(this, "Mật khẩu phải từ 6 ký tự", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (!pass.equals(nhapLaiPass)) {
                        Toast.makeText(this, "Mật khẩu nhập lại không khớp", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Map<String, Object> body = new HashMap<>();
                    body.put("ho_ten", hoTen);
                    body.put("ten_dang_nhap", user);
                    body.put("mat_khau", pass);
                    body.put("password", pass);
                    body.put("vai_tro", VAI_TRO_CAN_TIN);
                    body.put("role", VAI_TRO_CAN_TIN);
                    body.put("trang_thai", true);
                    if (selectedNhaMayId[0] != null) {
                        body.put("nha_may_id", selectedNhaMayId[0]);
                    }

                    if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
                    giaoDienApi.taoTaiKhoan(authHeader, body).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                            if (progressBar != null) progressBar.setVisibility(View.GONE);
                            if (response.isSuccessful()) {
                                Toast.makeText(QuanLyTaiKhoanActivity.this, "Đã tạo tài khoản", Toast.LENGTH_SHORT).show();
                                taiDanhSachTaiKhoan();
                            } else {
                                Log.e(TAG, "POST /api/admin/accounts " + response.code() + ": " + docErrorBody(response));
                                Toast.makeText(QuanLyTaiKhoanActivity.this, "Tạo tài khoản thất bại: " + response.code(), Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                            if (progressBar != null) progressBar.setVisibility(View.GONE);
                            Log.e(TAG, "POST /api/admin/accounts failure", t);
                            Toast.makeText(QuanLyTaiKhoanActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void showChonNhaMayDialog(Integer[] selectedHolder, EditText target) {
        List<String> labels = new ArrayList<>();
        labels.add("Không gắn nhà máy");
        int checked = 0;
        for (int i = 0; i < danhSachNhaMay.size(); i++) {
            FactoryOption opt = danhSachNhaMay.get(i);
            labels.add(opt.label);
            if (selectedHolder[0] != null && selectedHolder[0] == opt.id) {
                checked = i + 1;
            }
        }

        new AlertDialog.Builder(this)
                .setTitle("Chọn nhà máy")
                .setSingleChoiceItems(labels.toArray(new String[0]), checked, (dialog, which) -> {
                    if (which == 0) {
                        selectedHolder[0] = null;
                        target.setText("");
                    } else {
                        FactoryOption opt = danhSachNhaMay.get(which - 1);
                        selectedHolder[0] = opt.id;
                        target.setText(opt.label);
                    }
                    dialog.dismiss();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private EditText taoOnhapDialog(String hint, int inputType, int bottomMargin) {
        EditText edt = new EditText(this);
        edt.setHint(hint);
        if (inputType != InputType.TYPE_NULL) {
            edt.setInputType(inputType);
        }
        if (bottomMargin > 0) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = bottomMargin;
            edt.setLayoutParams(lp);
        }
        return edt;
    }

    private String dinhDangVaiTro(String vaiTro) {
        if (VAI_TRO_CAN_TIN.equalsIgnoreCase(vaiTro)) return "Nhân viên căn tin";
        return TextUtils.isEmpty(vaiTro) ? "Nhân viên" : vaiTro;
    }

    private String layChuoi(JsonObject o, String k1, String k2) {
        return layChuoi(o, k1, k2, "");
    }

    private String layChuoi(JsonObject o, String k1, String k2, String macDinh) {
        if (o.has(k1) && !o.get(k1).isJsonNull() && o.get(k1).isJsonPrimitive()) {
            return o.get(k1).getAsString().trim();
        }
        if (o.has(k2) && !o.get(k2).isJsonNull() && o.get(k2).isJsonPrimitive()) {
            return o.get(k2).getAsString().trim();
        }
        return macDinh;
    }

    private boolean layBoolean(JsonObject o, String k1, String k2, boolean macDinh) {
        for (String k : new String[]{k1, k2}) {
            if (o.has(k) && !o.get(k).isJsonNull() && o.get(k).isJsonPrimitive()) {
                try {
                    return o.get(k).getAsBoolean();
                } catch (Exception ignored) {
                    String s = o.get(k).getAsString().trim().toLowerCase();
                    if ("active".equals(s) || "1".equals(s) || "true".equals(s)) return true;
                    if ("inactive".equals(s) || "locked".equals(s) || "0".equals(s) || "false".equals(s)) return false;
                }
            }
        }
        return macDinh;
    }

    private String docErrorBody(Response<?> response) {
        try {
            if (response.errorBody() != null) return response.errorBody().string();
        } catch (Exception ignored) {
        }
        return "";
    }

    private class TaiKhoanListAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return danhSach.size();
        }

        @Override
        public TaiKhoanItem getItem(int position) {
            return danhSach.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View row = convertView;
            if (row == null) {
                row = LayoutInflater.from(QuanLyTaiKhoanActivity.this)
                        .inflate(android.R.layout.simple_list_item_2, parent, false);
            }
            TaiKhoanItem item = getItem(position);
            TextView t1 = row.findViewById(android.R.id.text1);
            TextView t2 = row.findViewById(android.R.id.text2);
            String ten = TextUtils.isEmpty(item.hoTen) ? ("Tài khoản #" + item.id) : item.hoTen;
            String nm = TextUtils.isEmpty(item.nhaMayId) ? "Không gắn NM" : ("NM #" + item.nhaMayId);
            String tt = item.trangThai ? "Hoạt động" : "Ngừng hoạt động";
            t1.setText(ten + " (" + tt + ")");
            t2.setText(item.tenDangNhap + " • " + nm);
            return row;
        }
    }
}

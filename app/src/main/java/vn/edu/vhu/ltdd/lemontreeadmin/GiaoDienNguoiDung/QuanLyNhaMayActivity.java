package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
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
import java.util.Locale;
import java.util.Map;

import okhttp3.ResponseBody;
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
    private static final double DON_GIA_MAC_DINH = 28000.0;

    private GiaoDienApi giaoDienApi;
    private RecyclerView rvNhaMay;
    private ProgressBar progressBar;
    private TextView tvTrong;
    private Button btnQuayLai;
    private Button btnThemNhaMay;
    private EditText edtTimNhaMay;

    private NhaMayAdapter adapter;
    private final Gson gson = new Gson();
    private final List<NhaMay> danhSachGoc = new ArrayList<>();
    private final List<NhaMay> danhSachNhaMay = new ArrayList<>();
    private final Map<Integer, String[]> thongTinCaMap = new HashMap<>();
    private final Map<Integer, Double> donGiaSuatMap = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quan_ly_nha_may);

        rvNhaMay = findViewById(R.id.rvNhaMay);
        progressBar = findViewById(R.id.progressBarNhaMay);
        tvTrong = findViewById(R.id.tvTrongNhaMay);
        btnQuayLai = findViewById(R.id.btnQuayLaiNhaMay);
        btnThemNhaMay = findViewById(R.id.btnThemNhaMay);
        edtTimNhaMay = findViewById(R.id.edtTimNhaMay);

        giaoDienApi = CauHinhApiClient.getClient(this).create(GiaoDienApi.class);
        rvNhaMay.setLayoutManager(new LinearLayoutManager(this));

        adapter = new NhaMayAdapter(danhSachNhaMay);
        adapter.setOnNhaMayClickListener(new NhaMayAdapter.OnNhaMayClickListener() {
            @Override
            public void onClick(NhaMay nhaMay, int position) {
                hienMenuNhaMay(nhaMay, position);
            }

            @Override
            public void onDeleteClick(NhaMay nhaMay, int position) {
                xacNhanXoaNhaMay(nhaMay, position);
            }
        });
        rvNhaMay.setAdapter(adapter);

        if (btnQuayLai != null) {
            btnQuayLai.setOnClickListener(v -> finish());
        }

        if (btnThemNhaMay != null) {
            btnThemNhaMay.setOnClickListener(v -> showFormDialog(null, -1));
        }

        if (edtTimNhaMay != null) {
            edtTimNhaMay.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override public void afterTextChanged(Editable s) {
                    locDanhSach(s.toString());
                }
            });
        }

        taiDanhSachNhaMayTuApi();
    }

    private void hienMenuNhaMay(NhaMay nm, int position) {
        if (nm == null) return;

        String ma = !TextUtils.isEmpty(nm.maNhaMayCode) ? nm.maNhaMayCode : "---";
        String ten = !TextUtils.isEmpty(nm.tenNhaMay) ? nm.tenNhaMay : ("Nhà máy #" + nm.maNhaMay);
        String diaChi = !TextUtils.isEmpty(nm.diaChi) ? nm.diaChi : "Chưa cập nhật";
        String sdt = !TextUtils.isEmpty(nm.soDienThoai) ? nm.soDienThoai : "Chưa cập nhật";
        String gioKhoaSo = !TextUtils.isEmpty(nm.gioKhoaSo) ? nm.gioKhoaSo : "---";

        String[] caInfo = thongTinCaMap.get(nm.maNhaMay);
        String soCa = caInfo != null ? caInfo[0] : "---";
        if (caInfo != null && !TextUtils.isEmpty(caInfo[1])) {
            gioKhoaSo = caInfo[1];
        }

        Double donGia = donGiaSuatMap.get(nm.maNhaMay);
        String donGiaText = "---";
        if (donGia != null) {
            double giaVal = donGia;
            donGiaText = (giaVal == Math.rint(giaVal))
                    ? String.format(Locale.getDefault(), "%,d đ", (long) giaVal)
                    : String.format(Locale.getDefault(), "%,.2f đ", giaVal);
        }

        String chiTiet = "ID: " + nm.maNhaMay + "\n"
                + "Mã nhà máy: " + ma + "\n"
                + "Tên nhà máy: " + ten + "\n"
                + "Địa chỉ: " + diaChi + "\n"
                + "Số điện thoại: " + sdt + "\n"
                + "Số ca: " + soCa + "\n"
                + "Giờ khóa sổ: " + gioKhoaSo + "\n"
                + "Đơn giá suất: " + donGiaText;

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Chi tiết nhà máy")
                .setMessage(chiTiet)
                .setPositiveButton("Cập nhật", (d, w) -> showFormDialog(nm, position))
                .setNegativeButton("Xóa", (d, w) -> xacNhanXoaNhaMay(nm, position))
                .setNeutralButton("Đóng", null)
                .create();

        dialog.show();
        Button btnXoa = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
        if (btnXoa != null) {
            btnXoa.setTextColor(0xFFB91C1C);
        }
    }

    private String layAuthHeader() {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token) || "test_token_local".equals(token)) return "";
        return token.startsWith("Bearer ") ? token : "Bearer " + token;
    }

    private void taiDanhSachNhaMayTuApi() {
        if (progressBar != null) progressBar.setVisibility(ProgressBar.VISIBLE);
        if (tvTrong != null) tvTrong.setVisibility(TextView.GONE);

        String authHeader = layAuthHeader();
        if (TextUtils.isEmpty(authHeader)) {
            if (progressBar != null) progressBar.setVisibility(ProgressBar.GONE);
            Toast.makeText(this, "Chưa có token đăng nhập, dùng dữ liệu mẫu", Toast.LENGTH_SHORT).show();
            taiDuLieuMau();
            return;
        }

        giaoDienApi.layDanhSachNhaMay(authHeader).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (progressBar != null) progressBar.setVisibility(ProgressBar.GONE);

                if (response.isSuccessful() && response.body() != null) {
                    Log.d(TAG_FACTORY, "GET /api/admin/factories 200: " + response.body());
                    List<NhaMay> dsMoi = tachDanhSachNhaMay(response.body());
                    danhSachGoc.clear();
                    danhSachGoc.addAll(dsMoi);
                    locDanhSach(edtTimNhaMay != null ? edtTimNhaMay.getText().toString() : "");
                } else if (response.code() == 401 || response.code() == 403) {
                    Log.e(TAG_FACTORY, "GET /api/admin/factories " + response.code() + ": " + docErrorBody(response));
                    Toast.makeText(
                            QuanLyNhaMayActivity.this,
                            "Không đủ quyền hoặc token bị từ chối (" + response.code() + "), dùng dữ liệu mẫu",
                            Toast.LENGTH_SHORT
                    ).show();
                    taiDuLieuMau();
                } else {
                    Log.e(TAG_FACTORY, "GET /api/admin/factories " + response.code() + ": " + docErrorBody(response));
                    Toast.makeText(
                            QuanLyNhaMayActivity.this,
                            "Lỗi tải danh sách nhà máy: " + response.code(),
                            Toast.LENGTH_SHORT
                    ).show();
                    capNhatTrangThaiTrong();
                }
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                if (progressBar != null) progressBar.setVisibility(ProgressBar.GONE);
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
        if (root == null || root.isJsonNull()) {
            return new ArrayList<>();
        }

        JsonArray arr = null;
        if (root.isJsonArray()) {
            arr = root.getAsJsonArray();
        } else if (root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            String[] keys = {"data", "factories", "nha_may", "items", "results"};
            for (String key : keys) {
                if (obj.has(key) && obj.get(key).isJsonArray()) {
                    arr = obj.getAsJsonArray(key);
                    break;
                }
            }
        }
        if (arr == null) return new ArrayList<>();

        dongBoThongTinTuJson(arr);

        Type listType = new TypeToken<List<NhaMay>>() {}.getType();
        try {
            return locItemHopLe(gson.fromJson(arr, listType));
        } catch (Exception e) {
            Log.e(TAG_FACTORY, "Lỗi parse JSON nhà máy: " + e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    private void dongBoThongTinTuJson(JsonArray arr) {
        thongTinCaMap.clear();
        donGiaSuatMap.clear();
        for (JsonElement el : arr) {
            if (!el.isJsonObject()) continue;
            JsonObject o = el.getAsJsonObject();
            int id = parseIntSafe(layChuoi(o, "id", "ma_nha_may"), -1);
            if (id < 0) continue;

            String soCa = layChuoi(o, "so_ca", "shift_count");
            String gioKhoaSo = chuanHoaGio(layChuoi(o, "gio_khoa_so", "lock_time"));
            if (!TextUtils.isEmpty(soCa) || !TextUtils.isEmpty(gioKhoaSo)) {
                thongTinCaMap.put(id, new String[]{
                        TextUtils.isEmpty(soCa) ? "1" : soCa,
                        gioKhoaSo
                });
            }

            String donGiaStr = layChuoi(o, "don_gia_suat", "unit_price");
            if (!TextUtils.isEmpty(donGiaStr)) {
                try {
                    donGiaSuatMap.put(id, Double.parseDouble(donGiaStr.replace(",", ".")));
                } catch (NumberFormatException ignored) {
                }
            }
        }
    }

    private List<NhaMay> locItemHopLe(List<NhaMay> raw) {
        List<NhaMay> ketQua = new ArrayList<>();
        if (raw == null) return ketQua;
        for (NhaMay nm : raw) {
            if (nm != null) ketQua.add(nm);
        }
        return ketQua;
    }

    private void taiDuLieuMau() {
        danhSachGoc.clear();
        thongTinCaMap.clear();
        donGiaSuatMap.clear();

        NhaMay nm1 = new NhaMay();
        nm1.maNhaMay = 1;
        nm1.maNhaMayCode = "NM01";
        nm1.tenNhaMay = "Công ty TNHH May Mặc Việt Tiến Phát";
        nm1.diaChi = "KCN VSIP 1, Thuận An, TP.HCM";
        nm1.gioKhoaSo = "16:00:00";
        thongTinCaMap.put(1, new String[]{"3", "16:00:00"});
        donGiaSuatMap.put(1, 28000.0);

        NhaMay nm2 = new NhaMay();
        nm2.maNhaMay = 2;
        nm2.maNhaMayCode = "NM02";
        nm2.tenNhaMay = "Công ty CP Linh Kiện Điện Tử Sóng Thần";
        nm2.diaChi = "KCN Sóng Thần 2, Dĩ An, TP.HCM";
        nm2.gioKhoaSo = "15:30:00";
        thongTinCaMap.put(2, new String[]{"3", "15:30:00"});
        donGiaSuatMap.put(2, 32000.0);

        danhSachGoc.add(nm1);
        danhSachGoc.add(nm2);

        locDanhSach(edtTimNhaMay != null ? edtTimNhaMay.getText().toString() : "");
    }

    private void locDanhSach(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        danhSachNhaMay.clear();

        for (NhaMay nm : danhSachGoc) {
            if (nm == null) continue;
            String[] caInfo = thongTinCaMap.get(nm.maNhaMay);
            String caStr = caInfo != null ? (caInfo[0] + " " + caInfo[1]) : "";
            String hay = ((nm.maNhaMayCode != null ? nm.maNhaMayCode : "") + " "
                    + (nm.tenNhaMay != null ? nm.tenNhaMay : "") + " "
                    + (nm.diaChi != null ? nm.diaChi : "") + " "
                    + caStr).toLowerCase(Locale.ROOT);

            if (q.isEmpty() || hay.contains(q)) {
                danhSachNhaMay.add(nm);
            }
        }

        if (adapter != null) {
            adapter.capNhatDanhSach(danhSachNhaMay);
        }
        capNhatTrangThaiTrong();
    }

    private void capNhatTrangThaiTrong() {
        if (tvTrong != null) {
            tvTrong.setVisibility(danhSachNhaMay.isEmpty() ? TextView.VISIBLE : TextView.GONE);
        }
    }

    private void showFormDialog(NhaMay existing, int position) {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad, pad, pad);

        EditText edtCode = new EditText(this);
        edtCode.setHint("Mã nhà máy (VD: NM04)");
        EditText edtTen = new EditText(this);
        edtTen.setHint("Tên nhà máy");
        EditText edtDiaChi = new EditText(this);
        edtDiaChi.setHint("Địa chỉ");
        EditText edtSoCa = new EditText(this);
        edtSoCa.setHint("Số ca (VD: 3)");
        edtSoCa.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText edtGioAn = new EditText(this);
        edtGioAn.setHint("Giờ khóa sổ (VD: 16:00:00)");
        EditText edtDonGia = new EditText(this);
        edtDonGia.setHint("Đơn giá suất (VD: 28000)");
        edtDonGia.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        if (existing != null) {
            edtCode.setText(existing.maNhaMayCode);
            edtTen.setText(existing.tenNhaMay);
            edtDiaChi.setText(existing.diaChi);
            edtGioAn.setText(existing.gioKhoaSo);
            String[] caInfo = thongTinCaMap.get(existing.maNhaMay);
            if (caInfo != null) {
                edtSoCa.setText(caInfo[0]);
                if (TextUtils.isEmpty(existing.gioKhoaSo)) {
                    edtGioAn.setText(caInfo[1]);
                }
            }
            Double donGia = donGiaSuatMap.get(existing.maNhaMay);
            double giaHienThi = donGia != null ? donGia : DON_GIA_MAC_DINH;
            edtDonGia.setText(giaHienThi == Math.rint(giaHienThi)
                    ? String.valueOf((long) giaHienThi)
                    : String.valueOf(giaHienThi));
        } else {
            edtSoCa.setText("3");
            edtGioAn.setText("16:00:00");
            edtDonGia.setText("28000");
        }

        container.addView(edtCode);
        container.addView(edtTen);
        container.addView(edtDiaChi);
        container.addView(edtSoCa);
        container.addView(edtGioAn);
        container.addView(edtDonGia);

        new AlertDialog.Builder(this)
                .setTitle(existing == null ? "Thêm nhà máy mới" : "Cập nhật nhà máy")
                .setView(container)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String code = edtCode.getText().toString().trim();
                    String ten = edtTen.getText().toString().trim();
                    String diaChi = edtDiaChi.getText().toString().trim();
                    String soCaStr = edtSoCa.getText().toString().trim();
                    String gioAn = chuanHoaGio(edtGioAn.getText().toString().trim());
                    String donGiaStr = edtDonGia.getText().toString().trim();

                    if (TextUtils.isEmpty(code) || TextUtils.isEmpty(ten)) {
                        Toast.makeText(this, "Vui lòng nhập mã và tên nhà máy", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    int soCa = 1;
                    if (!TextUtils.isEmpty(soCaStr)) {
                        try {
                            soCa = Math.max(1, Integer.parseInt(soCaStr));
                        } catch (NumberFormatException ignored) {
                        }
                    }

                    double donGia = DON_GIA_MAC_DINH;
                    if (!TextUtils.isEmpty(donGiaStr)) {
                        try {
                            donGia = Double.parseDouble(donGiaStr.replace(",", "."));
                        } catch (NumberFormatException ignored) {
                        }
                    }

                    NhaMay target = (existing != null) ? existing : new NhaMay();
                    if (existing == null) {
                        target.maNhaMay = danhSachGoc.size() + 100;
                    }
                    target.maNhaMayCode = code;
                    target.tenNhaMay = ten;
                    target.diaChi = diaChi;
                    target.gioKhoaSo = gioAn;

                    thongTinCaMap.put(target.maNhaMay, new String[]{String.valueOf(soCa), gioAn});
                    donGiaSuatMap.put(target.maNhaMay, donGia);

                    if (existing == null) {
                        guiYeuCauTaoNhaMay(target, soCa, donGia);
                    } else {
                        guiYeuCauCapNhatNhaMay(target, position, soCa, donGia);
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private String chuanHoaGio(String raw) {
        if (TextUtils.isEmpty(raw)) return "16:00:00";
        String s = raw.trim();
        if (s.matches("^\\d{1,2}:\\d{2}$")) {
            String[] parts = s.split(":");
            return String.format(Locale.US, "%02d:%02d:00",
                    Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
        }
        if (s.matches("^\\d{1,2}:\\d{2}:\\d{2}$")) {
            String[] parts = s.split(":");
            return String.format(Locale.US, "%02d:%02d:%02d",
                    Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
        }
        return s;
    }

    private Map<String, Object> taoBodyNhaMay(NhaMay nm, int soCa, double donGia) {
        int safeSoCa = Math.max(1, soCa);
        Map<String, Object> body = new HashMap<>();
        body.put("ma_nha_may", nm.maNhaMayCode != null ? nm.maNhaMayCode.trim() : "");
        body.put("ten", nm.tenNhaMay != null ? nm.tenNhaMay.trim() : "");
        body.put("dia_chi", nm.diaChi != null ? nm.diaChi.trim() : "");
        body.put("so_ca", safeSoCa);
        body.put("gio_khoa_so", chuanHoaGio(nm.gioKhoaSo));
        body.put("don_gia_suat", donGia);
        return body;
    }

    private void guiYeuCauTaoNhaMay(NhaMay nm, int soCa, double donGia) {
        String authHeader = layAuthHeader();
        if (TextUtils.isEmpty(authHeader)) {
            danhSachGoc.add(0, nm);
            locDanhSach(edtTimNhaMay != null ? edtTimNhaMay.getText().toString() : "");
            Toast.makeText(this, "Đã thêm nhà máy (chế độ test)", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> body = taoBodyNhaMay(nm, soCa, donGia);
        Log.d(TAG_FACTORY, "POST /api/admin/factories body=" + gson.toJson(body));

        if (progressBar != null) progressBar.setVisibility(ProgressBar.VISIBLE);
        giaoDienApi.taoNhaMay(authHeader, body).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (progressBar != null) progressBar.setVisibility(ProgressBar.GONE);
                if (response.isSuccessful()) {
                    Toast.makeText(QuanLyNhaMayActivity.this, "Đã tạo nhà máy mới", Toast.LENGTH_SHORT).show();
                    taiDanhSachNhaMayTuApi();
                } else {
                    String err = docErrorBody(response);
                    Log.e(TAG_FACTORY, "POST /api/admin/factories " + response.code() + ": " + err);
                    String thongBao = response.code() == 409
                            ? "Mã nhà máy đã tồn tại, hãy chọn mã khác"
                            : "Lỗi tạo nhà máy (" + response.code() + "): " + (err.isEmpty() ? "kiểm tra dữ liệu" : err);
                    Toast.makeText(QuanLyNhaMayActivity.this, thongBao, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                if (progressBar != null) progressBar.setVisibility(ProgressBar.GONE);
                Log.e(TAG_FACTORY, "POST /api/admin/factories failure: " + t.getMessage(), t);
                Toast.makeText(QuanLyNhaMayActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void guiYeuCauCapNhatNhaMay(NhaMay nm, int position, int soCa, double donGia) {
        String authHeader = layAuthHeader();
        if (TextUtils.isEmpty(authHeader)) {
            if (position >= 0 && position < danhSachGoc.size()) {
                danhSachGoc.set(position, nm);
            }
            locDanhSach(edtTimNhaMay != null ? edtTimNhaMay.getText().toString() : "");
            Toast.makeText(this, "Đã cập nhật nhà máy (chế độ test)", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> body = taoBodyNhaMay(nm, soCa, donGia);
        if (progressBar != null) progressBar.setVisibility(ProgressBar.VISIBLE);
        giaoDienApi.capNhatNhaMay(authHeader, String.valueOf(nm.maNhaMay), body)
                .enqueue(new Callback<ResponseBody>() {
                    @Override
                    public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                        if (progressBar != null) progressBar.setVisibility(ProgressBar.GONE);
                        if (response.isSuccessful()) {
                            Toast.makeText(QuanLyNhaMayActivity.this, "Đã cập nhật nhà máy", Toast.LENGTH_SHORT).show();
                            taiDanhSachNhaMayTuApi();
                        } else {
                            Log.e(TAG_FACTORY, "PUT /api/admin/factories/" + nm.maNhaMay + " " + response.code()
                                    + ": " + docErrorBody(response));
                            Toast.makeText(QuanLyNhaMayActivity.this, "Lỗi cập nhật: " + response.code(), Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                        if (progressBar != null) progressBar.setVisibility(ProgressBar.GONE);
                        Log.e(TAG_FACTORY, "PUT /api/admin/factories failure: " + t.getMessage(), t);
                        Toast.makeText(QuanLyNhaMayActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void xacNhanXoaNhaMay(NhaMay nm, int position) {
        if (nm == null) return;
        String ten = !TextUtils.isEmpty(nm.tenNhaMay) ? nm.tenNhaMay : ("Nhà máy #" + nm.maNhaMay);
        new AlertDialog.Builder(this)
                .setTitle("Xóa nhà máy")
                .setMessage("Bạn có chắc muốn xóa \"" + ten + "\" không?")
                .setPositiveButton("Xóa", (d, w) -> guiYeuCauXoaNhaMay(nm, position))
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void guiYeuCauXoaNhaMay(NhaMay nm, int position) {
        String authHeader = layAuthHeader();
        if (TextUtils.isEmpty(authHeader)) {
            danhSachGoc.remove(nm);
            locDanhSach(edtTimNhaMay != null ? edtTimNhaMay.getText().toString() : "");
            Toast.makeText(this, "Đã xóa nhà máy (chế độ test)", Toast.LENGTH_SHORT).show();
            return;
        }

        if (progressBar != null) progressBar.setVisibility(ProgressBar.VISIBLE);
        giaoDienApi.xoaNhaMay(authHeader, String.valueOf(nm.maNhaMay)).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (progressBar != null) progressBar.setVisibility(ProgressBar.GONE);
                if (response.isSuccessful()) {
                    Toast.makeText(QuanLyNhaMayActivity.this, "Đã xóa nhà máy", Toast.LENGTH_SHORT).show();
                    taiDanhSachNhaMayTuApi();
                } else {
                    Log.e(TAG_FACTORY, "DELETE /api/admin/factories/" + nm.maNhaMay + " " + response.code()
                            + ": " + docErrorBody(response));
                    Toast.makeText(QuanLyNhaMayActivity.this, "Lỗi xóa nhà máy: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                if (progressBar != null) progressBar.setVisibility(ProgressBar.GONE);
                Log.e(TAG_FACTORY, "DELETE /api/admin/factories failure: " + t.getMessage(), t);
                Toast.makeText(QuanLyNhaMayActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String layChuoi(JsonObject o, String k1, String k2) {
        if (o.has(k1) && !o.get(k1).isJsonNull() && o.get(k1).isJsonPrimitive()) {
            return o.get(k1).getAsString().trim();
        }
        if (o.has(k2) && !o.get(k2).isJsonNull() && o.get(k2).isJsonPrimitive()) {
            return o.get(k2).getAsString().trim();
        }
        return "";
    }

    private int parseIntSafe(String s, int macDinh) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return macDinh;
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

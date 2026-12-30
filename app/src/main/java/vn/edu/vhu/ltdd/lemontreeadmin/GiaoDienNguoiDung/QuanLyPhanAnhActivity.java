package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.app.AlertDialog;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.CauHinhApiClient;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.GiaoDienApi;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class QuanLyPhanAnhActivity extends AppCompatActivity {
    private static final String TAG = "FEEDBACK_3_10";
    private static final String ALL_KEY = "__ALL__";

    private GiaoDienApi giaoDienApi;
    private TextView tvTongHop;
    private EditText edtLoc;
    private Spinner spNhaMay;
    private Spinner spMucDo;
    private Spinner spTrangThai;
    private Spinner spSapXep;
    private Button btnTaiLai;

    private final List<JsonObject> dsPhanAnh = new ArrayList<>();
    private final List<JsonObject> dsLoc = new ArrayList<>();
    private PhanAnhAdapter adapter;

    private final List<String> danhSachKhoaNhaMay = new ArrayList<>();
    private ArrayAdapter<String> nhaMayAdapter;

    private String nhaMayLoc = ALL_KEY;
    private String mucDoLoc = "ALL"; // ALL | CAO | TRUNG_BINH | THAP
    private String trangThaiLoc = "ALL"; // ALL | MOI | DANG_XU_LY | DA_GIAI_QUYET | TU_CHOI
    private int cheDoSapXep = 0; // 0: mac dinh, 1: nha may A-Z, 2: muc do cao->thap, 3: muc do thap->cao

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quan_ly_phan_anh);

        giaoDienApi = CauHinhApiClient.getClient(this).create(GiaoDienApi.class);
        tvTongHop = findViewById(R.id.tvTongHopPhanAnh);
        edtLoc = findViewById(R.id.edtLocPhanAnh);
        spNhaMay = findViewById(R.id.spNhaMayPhanAnh);
        spMucDo = findViewById(R.id.spMucDoPhanAnh);
        spTrangThai = findViewById(R.id.spTrangThaiPhanAnh);
        spSapXep = findViewById(R.id.spSapXepPhanAnh);
        btnTaiLai = findViewById(R.id.btnTaiLaiPhanAnh);
        ListView lvPhanAnh = findViewById(R.id.lvPhanAnh);
        TextView tvTrong = findViewById(R.id.tvTrongPhanAnh);
        Button btnQuayLai = findViewById(R.id.btnQuayLaiPhanAnh);

        if (tvTrong != null && lvPhanAnh != null) {
            lvPhanAnh.setEmptyView(tvTrong);
        }

        adapter = new PhanAnhAdapter(dsLoc);
        if (lvPhanAnh != null) {
            lvPhanAnh.setAdapter(adapter);
            lvPhanAnh.setOnItemClickListener((parent, view, position, id) -> {
                if (position >= 0 && position < dsLoc.size()) {
                    hienHopThoaiCapNhatTrangThai(dsLoc.get(position));
                }
            });
        }

        if (btnQuayLai != null) btnQuayLai.setOnClickListener(v -> finish());
        if (btnTaiLai != null) btnTaiLai.setOnClickListener(v -> taiDanhSachPhanAnh());

        cauHinhBoLocVaSapXep();

        if (edtLoc != null) {
            edtLoc.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    renderDanhSach();
                }

                @Override
                public void afterTextChanged(Editable s) { }
            });
        }

        taiDanhSachPhanAnh();
    }

    private void cauHinhBoLocVaSapXep() {
        if (spNhaMay != null) {
            danhSachKhoaNhaMay.clear();
            danhSachKhoaNhaMay.add(ALL_KEY);
            List<String> labels = new ArrayList<>();
            labels.add("Tất cả nhà máy");
            nhaMayAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, labels);
            spNhaMay.setAdapter(nhaMayAdapter);
            spNhaMay.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    nhaMayLoc = (position >= 0 && position < danhSachKhoaNhaMay.size())
                            ? danhSachKhoaNhaMay.get(position)
                            : ALL_KEY;
                    renderDanhSach();
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) { }
            });
        }

        if (spMucDo != null) {
            String[] labels = new String[]{"Tất cả mức độ", "Mức độ: Cao", "Mức độ: Trung bình", "Mức độ: Thấp"};
            ArrayAdapter<String> spAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, labels);
            spMucDo.setAdapter(spAdapter);
            spMucDo.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    if (position == 1) mucDoLoc = "CAO";
                    else if (position == 2) mucDoLoc = "TRUNG_BINH";
                    else if (position == 3) mucDoLoc = "THAP";
                    else mucDoLoc = "ALL";
                    renderDanhSach();
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) { }
            });
        }

        if (spTrangThai != null) {
            String[] labels = new String[]{
                    "Tất cả trạng thái",
                    "Mới / Chờ xử lý",
                    "Đang xử lý",
                    "Đã giải quyết",
                    "Từ chối"
            };
            ArrayAdapter<String> spAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, labels);
            spTrangThai.setAdapter(spAdapter);
            spTrangThai.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    if (position == 1) trangThaiLoc = "MOI";
                    else if (position == 2) trangThaiLoc = "DANG_XU_LY";
                    else if (position == 3) trangThaiLoc = "DA_GIAI_QUYET";
                    else if (position == 4) trangThaiLoc = "TU_CHOI";
                    else trangThaiLoc = "ALL";
                    renderDanhSach();
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) { }
            });
        }

        if (spSapXep != null) {
            String[] labels = new String[]{
                    "Sắp xếp: Mặc định",
                    "Sort: Nhà máy (A-Z)",
                    "Sort: Mức độ (Cao -> Thấp)",
                    "Sort: Mức độ (Thấp -> Cao)"
            };
            ArrayAdapter<String> spAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, labels);
            spSapXep.setAdapter(spAdapter);
            spSapXep.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    cheDoSapXep = position;
                    renderDanhSach();
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) { }
            });
        }
    }

    private void capNhatSpinnerNhaMay() {
        if (nhaMayAdapter == null || spNhaMay == null) return;

        Set<String> keys = new LinkedHashSet<>();
        for (JsonObject obj : dsPhanAnh) {
            String key = dinhDangNhaMay(obj);
            if (!TextUtils.isEmpty(key)) {
                keys.add(key);
            }
        }
        List<String> sortedKeys = new ArrayList<>(keys);
        Collections.sort(sortedKeys, String::compareToIgnoreCase);

        danhSachKhoaNhaMay.clear();
        danhSachKhoaNhaMay.add(ALL_KEY);
        danhSachKhoaNhaMay.addAll(sortedKeys);

        nhaMayAdapter.clear();
        nhaMayAdapter.add("Tất cả nhà máy");
        nhaMayAdapter.addAll(sortedKeys);
        nhaMayAdapter.notifyDataSetChanged();

        int idx = danhSachKhoaNhaMay.indexOf(nhaMayLoc);
        if (idx >= 0) {
            spNhaMay.setSelection(idx, false);
        } else {
            nhaMayLoc = ALL_KEY;
            spNhaMay.setSelection(0, false);
        }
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
        if (btnTaiLai != null) btnTaiLai.setEnabled(false);

        giaoDienApi.layDanhSachPhanAnh(auth).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (btnTaiLai != null) btnTaiLai.setEnabled(true);
                if (!response.isSuccessful() || response.body() == null) {
                    Log.e(TAG, "GET /api/feedback " + response.code() + " " + docError(response));
                    Toast.makeText(QuanLyPhanAnhActivity.this, "Lỗi tải phản ánh: " + response.code(), Toast.LENGTH_SHORT).show();
                    return;
                }
                dsPhanAnh.clear();
                JsonArray arr = tachMang(response.body());
                for (JsonElement el : arr) {
                    if (el.isJsonObject()) dsPhanAnh.add(el.getAsJsonObject());
                }
                capNhatSpinnerNhaMay();
                renderDanhSach();
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                if (btnTaiLai != null) btnTaiLai.setEnabled(true);
                Log.e(TAG, "GET /api/feedback failure", t);
                Toast.makeText(QuanLyPhanAnhActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void renderDanhSach() {
        String keyword = edtLoc != null ? edtLoc.getText().toString().trim().toLowerCase(Locale.ROOT) : "";
        dsLoc.clear();

        for (JsonObject obj : dsPhanAnh) {
            String nhaMay = dinhDangNhaMay(obj);
            String mucDoKey = chuanHoaMucDo(layChuoi(obj, "muc_do", "severity", "level", "priority"));
            String rawStatus = layChuoi(obj, "status", "trang_thai", "state");
            String statusKey = chuanHoaTrangThai(rawStatus);

            boolean khopNhaMay = ALL_KEY.equals(nhaMayLoc) || nhaMayLoc.equalsIgnoreCase(nhaMay);
            boolean khopMucDo = "ALL".equals(mucDoLoc) || mucDoLoc.equals(mucDoKey);
            boolean khopTrangThai = "ALL".equals(trangThaiLoc) || trangThaiLoc.equals(statusKey);
            boolean khopTuKhoa = TextUtils.isEmpty(keyword)
                    || obj.toString().toLowerCase(Locale.ROOT).contains(keyword)
                    || nhaMay.toLowerCase(Locale.ROOT).contains(keyword);

            if (khopNhaMay && khopMucDo && khopTrangThai && khopTuKhoa) {
                dsLoc.add(obj);
            }
        }

        if (cheDoSapXep == 1) {
            Collections.sort(dsLoc, (a, b) -> dinhDangNhaMay(a).compareToIgnoreCase(dinhDangNhaMay(b)));
        } else if (cheDoSapXep == 2) {
            Collections.sort(dsLoc, (a, b) -> Integer.compare(trongSoMucDo(b), trongSoMucDo(a)));
        } else if (cheDoSapXep == 3) {
            Collections.sort(dsLoc, (a, b) -> Integer.compare(trongSoMucDo(a), trongSoMucDo(b)));
        }

        if (tvTongHop != null) {
            tvTongHop.setText(String.format(
                    Locale.getDefault(),
                    "Phản ánh hiển thị: %d / %d",
                    dsLoc.size(),
                    dsPhanAnh.size()
            ));
        }
        adapter.notifyDataSetChanged();
    }

    private String dinhDangNhaMay(JsonObject obj) {
        String ma = layChuoi(obj, "ma_nha_may", "factory_code", "code", "nha_may_id", "factory_id");
        String ten = layChuoi(obj, "ten_nha_may", "factory_name", "nha_may_ten");

        if (TextUtils.isEmpty(ma) || TextUtils.isEmpty(ten)) {
            JsonObject nested = layObject(obj, "nha_may", "factory");
            if (nested != null) {
                if (TextUtils.isEmpty(ma)) ma = layChuoi(nested, "ma_nha_may", "code", "id");
                if (TextUtils.isEmpty(ten)) ten = layChuoi(nested, "ten_nha_may", "name", "ten");
            }
        }

        if (!TextUtils.isEmpty(ma) && !TextUtils.isEmpty(ten)) return ma + " - " + ten;
        if (!TextUtils.isEmpty(ten)) return ten;
        if (!TextUtils.isEmpty(ma)) return "NM-" + ma;
        return "Chưa rõ nhà máy";
    }

    private int trongSoMucDo(JsonObject obj) {
        String key = chuanHoaMucDo(layChuoi(obj, "muc_do", "severity", "level", "priority"));
        if ("CAO".equals(key)) return 3;
        if ("TRUNG_BINH".equals(key)) return 2;
        return 1;
    }

    private String chuanHoaMucDo(String raw) {
        String s = raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
        if (s.contains("CAO") || s.contains("HIGH") || s.contains("CRIT") || s.contains("URGENT") || "3".equals(s)) {
            return "CAO";
        }
        if (s.contains("TRUNG") || s.contains("MED") || "2".equals(s)) {
            return "TRUNG_BINH";
        }
        return "THAP";
    }

    private String nhanMucDo(String key) {
        if ("CAO".equals(key)) return "Cao";
        if ("TRUNG_BINH".equals(key)) return "Trung bình";
        return "Thấp";
    }

    private void hienHopThoaiCapNhatTrangThai(JsonObject item) {
        String id = layChuoi(item, "id", "feedback_id", "");
        if (TextUtils.isEmpty(id)) {
            Toast.makeText(this, "Không tìm thấy ID phản ánh", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] trangThai = {"DANG_XU_LY", "DA_GIAI_QUYET", "TU_CHOI"};
        String[] nhan = {"Đang xử lý", "Đã giải quyết", "Từ chối"};
        String current = chuanHoaTrangThai(layChuoi(item, "status", "trang_thai", "state"));
        int checked = 0;
        for (int i = 0; i < trangThai.length; i++) {
            if (trangThai[i].equals(current)) {
                checked = i;
                break;
            }
        }

        new AlertDialog.Builder(this)
                .setTitle("Cập nhật phản ánh #" + id)
                .setSingleChoiceItems(nhan, checked, (d, which) -> {
                    d.dismiss();
                    Map<String, Object> body = new HashMap<>();
                    body.put("status", trangThai[which]);
                    body.put("trang_thai", trangThai[which]);

                    giaoDienApi.capNhatTrangThaiPhanAnh(layAuthHeader(), id, body).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                            if (!response.isSuccessful()) {
                                Log.e(TAG, "PATCH /api/feedback/" + id + " " + response.code() + " " + docError(response));
                            }
                            Toast.makeText(
                                    QuanLyPhanAnhActivity.this,
                                    response.isSuccessful() ? "Đã cập nhật trạng thái" : "Lỗi: " + response.code(),
                                    Toast.LENGTH_SHORT
                            ).show();
                            if (response.isSuccessful()) taiDanhSachPhanAnh();
                        }

                        @Override
                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                            Log.e(TAG, "PATCH /api/feedback/" + id + " failure", t);
                            Toast.makeText(QuanLyPhanAnhActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private String chuanHoaTrangThai(String raw) {
        String s = raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
        if (s.contains("DANG_XU_LY") || s.contains("PROCESS")) return "DANG_XU_LY";
        if (s.contains("DA_GIAI_QUYET") || s.contains("RESOLV") || s.contains("DONE")) return "DA_GIAI_QUYET";
        if (s.contains("TU_CHOI") || s.contains("REJECT") || s.contains("CANCEL")) return "TU_CHOI";
        return "MOI";
    }

    private String nhanTrangThai(String key) {
        if ("DANG_XU_LY".equals(key)) return "Đang xử lý";
        if ("DA_GIAI_QUYET".equals(key)) return "Đã giải quyết";
        if ("TU_CHOI".equals(key)) return "Từ chối";
        return "Mới / Chờ xử lý";
    }

    private String rutGonThoiGian(String raw) {
        if (TextUtils.isEmpty(raw)) return "";
        String s = raw.replace("T", " ").replace("Z", "").trim();
        int dot = s.indexOf('.');
        if (dot > 0) s = s.substring(0, dot);
        return s.length() >= 16 ? s.substring(0, 16) : s;
    }

    private GradientDrawable taoNenBoGoc(int fillColor, int strokeColor) {
        float density = getResources().getDisplayMetrics().density;
        GradientDrawable d = new GradientDrawable();
        d.setColor(fillColor);
        d.setCornerRadius(10f * density);
        d.setStroke(Math.max(1, Math.round(density)), strokeColor);
        return d;
    }

    private JsonArray tachMang(JsonElement root) {
        if (root != null && root.isJsonArray()) return root.getAsJsonArray();
        if (root != null && root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            for (String k : new String[]{"data", "feedback", "feedbacks", "items", "results"}) {
                if (obj.has(k) && obj.get(k).isJsonArray()) return obj.getAsJsonArray(k);
            }
        }
        return new JsonArray();
    }

    private JsonObject layObject(JsonObject obj, String... keys) {
        for (String k : keys) {
            if (obj.has(k) && obj.get(k).isJsonObject()) return obj.getAsJsonObject(k);
        }
        return null;
    }

    private String layChuoi(JsonObject obj, String... keys) {
        for (String k : keys) {
            if (obj.has(k) && !obj.get(k).isJsonNull() && obj.get(k).isJsonPrimitive()) {
                return obj.get(k).getAsString();
            }
        }
        return "";
    }

    private String docError(Response<?> response) {
        try (ResponseBody err = response.errorBody()) {
            return err != null ? err.string() : "";
        } catch (Exception ignored) {
            return "";
        }
    }

    private class PhanAnhAdapter extends BaseAdapter {
        private final List<JsonObject> items;

        PhanAnhAdapter(List<JsonObject> items) {
            this.items = items;
        }

        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public Object getItem(int position) {
            return items.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View v = convertView;
            if (v == null) {
                v = getLayoutInflater().inflate(R.layout.item_phan_anh, parent, false);
            }

            JsonObject obj = items.get(position);
            View vThanh = v.findViewById(R.id.vThanhMucDo);
            TextView tvNhaMay = v.findViewById(R.id.tvNhaMayItem);
            TextView tvMa = v.findViewById(R.id.tvMaPhanAnhItem);
            TextView tvLyDo = v.findViewById(R.id.tvLyDoItem);
            TextView tvMucDo = v.findViewById(R.id.tvMucDoItem);
            TextView tvTrangThai = v.findViewById(R.id.tvTrangThaiItem);
            TextView tvMeta = v.findViewById(R.id.tvMetaItem);

            String id = layChuoi(obj, "id", "feedback_id", "");
            String nhaMay = dinhDangNhaMay(obj);
            String lyDo = layChuoi(obj, "ly_do", "reason", "tieu_de", "subject", "content", "noi_dung", "mo_ta", "message");
            String mucDoKey = chuanHoaMucDo(layChuoi(obj, "muc_do", "severity", "level", "priority"));
            String statusKey = chuanHoaTrangThai(layChuoi(obj, "status", "trang_thai", "state"));
            String nguoiGui = layChuoi(obj, "ten_cong_nhan", "ho_ten", "nguoi_gui", "user_name");
            String thoiGian = rutGonThoiGian(layChuoi(obj, "created_at", "ngay_tao", "thoi_gian"));

            tvNhaMay.setText(nhaMay);
            tvMa.setText(TextUtils.isEmpty(id) ? "" : "#" + id);
            tvLyDo.setText("Lý do: " + (TextUtils.isEmpty(lyDo) ? "Không có" : lyDo));
            tvMucDo.setText("Mức độ: " + nhanMucDo(mucDoKey));
            tvTrangThai.setText(nhanTrangThai(statusKey));

            int mauMucDo;
            int nenMucDo;
            if ("CAO".equals(mucDoKey)) {
                mauMucDo = 0xFFC62828;
                nenMucDo = 0xFFFFEBEE;
            } else if ("TRUNG_BINH".equals(mucDoKey)) {
                mauMucDo = 0xFFEF6C00;
                nenMucDo = 0xFFFFF3E0;
            } else {
                mauMucDo = 0xFF1565C0;
                nenMucDo = 0xFFE3F2FD;
            }
            if (vThanh != null) vThanh.setBackgroundColor(mauMucDo);
            tvMucDo.setTextColor(mauMucDo);
            tvMucDo.setBackground(taoNenBoGoc(nenMucDo, mauMucDo));

            int mauTrangThai;
            int nenTrangThai;
            if ("DA_GIAI_QUYET".equals(statusKey)) {
                mauTrangThai = 0xFF2E7D32;
                nenTrangThai = 0xFFE8F5E9;
            } else if ("DANG_XU_LY".equals(statusKey)) {
                mauTrangThai = 0xFF0277BD;
                nenTrangThai = 0xFFE1F5FE;
            } else if ("TU_CHOI".equals(statusKey)) {
                mauTrangThai = 0xFF6A1B9A;
                nenTrangThai = 0xFFF3E5F5;
            } else {
                mauTrangThai = 0xFFAD5A00;
                nenTrangThai = 0xFFFFF8E1;
            }
            tvTrangThai.setTextColor(mauTrangThai);
            tvTrangThai.setBackground(taoNenBoGoc(nenTrangThai, mauTrangThai));

            StringBuilder meta = new StringBuilder();
            if (!TextUtils.isEmpty(nguoiGui)) meta.append("Người gửi: ").append(nguoiGui);
            if (!TextUtils.isEmpty(thoiGian)) {
                if (meta.length() > 0) meta.append("  •  ");
                meta.append(thoiGian);
            }
            tvMeta.setText(meta.toString());
            tvMeta.setVisibility(meta.length() == 0 ? View.GONE : View.VISIBLE);

            return v;
        }
    }
}

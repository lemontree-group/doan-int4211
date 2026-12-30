package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.app.DatePickerDialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.CauHinhApiClient;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.GiaoDienApi;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class BaoCaoThongKeActivity extends AppCompatActivity {
    private static final String TAG = "REPORT_3_8";

    private static class NhaMayItem {
        final String id;
        final String ten;

        NhaMayItem(String id, String ten) {
            this.id = id;
            this.ten = ten;
        }

        @NonNull
        @Override
        public String toString() {
            if (TextUtils.isEmpty(id)) return ten;
            return TextUtils.isEmpty(ten) ? id : ten + " (" + id + ")";
        }
    }

    private GiaoDienApi giaoDienApi;
    private Spinner spnNhaMay;
    private TextView tvNgayBaoCao;
    private TableLayout tblBaoCao;
    private TextView tvNoiDungBaoCao;
    private Button btnTongHop;
    private Button btnNguyenLieu;

    private final List<NhaMayItem> danhSachNhaMay = new ArrayList<>();
    private String factoryIdDangChon = "";
    private String ngayDangChon = "";
    private boolean dangXemNguyenLieu = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bao_cao_thong_ke);

        giaoDienApi = CauHinhApiClient.getClient(this).create(GiaoDienApi.class);

        spnNhaMay = findViewById(R.id.spnNhaMayBaoCao);
        tvNgayBaoCao = findViewById(R.id.tvNgayBaoCao);
        tblBaoCao = findViewById(R.id.tblBaoCao);
        tvNoiDungBaoCao = findViewById(R.id.tvNoiDungBaoCao);

        Button btnQuayLai = findViewById(R.id.btnQuayLaiBaoCao);
        Button btnChonNgay = findViewById(R.id.btnChonNgayBaoCao);
        btnTongHop = findViewById(R.id.btnBaoCaoTongHop);
        btnNguyenLieu = findViewById(R.id.btnBaoCaoNguyenLieu);

        if (btnQuayLai != null) btnQuayLai.setOnClickListener(v -> finish());

        Calendar cal = Calendar.getInstance();
        ngayDangChon = formatNgay(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        );
        if (tvNgayBaoCao != null) {
            tvNgayBaoCao.setText(ngayDangChon);
            tvNgayBaoCao.setOnClickListener(v -> moLichChonNgay());
        }
        if (btnChonNgay != null) btnChonNgay.setOnClickListener(v -> moLichChonNgay());

        if (spnNhaMay != null) {
            spnNhaMay.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    if (position >= 0 && position < danhSachNhaMay.size()) {
                        factoryIdDangChon = danhSachNhaMay.get(position).id;
                    }
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                    factoryIdDangChon = "";
                }
            });
        }

        if (btnTongHop != null) btnTongHop.setOnClickListener(v -> taiTongHop());
        if (btnNguyenLieu != null) btnNguyenLieu.setOnClickListener(v -> taiNguyenLieu());

        capNhatTrangThaiNut();
        taiDanhSachNhaMay();
    }

    private void capNhatTrangThaiNut() {
        if (btnTongHop != null) {
            btnTongHop.setBackgroundResource(dangXemNguyenLieu ? R.drawable.nut_vien_xanh : R.drawable.nut_xanh_chinh);
            btnTongHop.setTextColor(getColor(dangXemNguyenLieu ? R.color.xanh_dam : R.color.nen_trang));
        }
        if (btnNguyenLieu != null) {
            btnNguyenLieu.setBackgroundResource(dangXemNguyenLieu ? R.drawable.nut_xanh_chinh : R.drawable.nut_vien_xanh);
            btnNguyenLieu.setTextColor(getColor(dangXemNguyenLieu ? R.color.nen_trang : R.color.xanh_dam));
        }
    }

    private String layAuthHeader() {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token)) return "";
        return token.startsWith("Bearer ") ? token : "Bearer " + token;
    }

    private String formatNgay(int year, int monthZeroBased, int day) {
        return String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, day);
    }

    private void moLichChonNgay() {
        Calendar cal = Calendar.getInstance();
        try {
            String[] parts = ngayDangChon.split("-");
            if (parts.length == 3) {
                cal.set(Calendar.YEAR, Integer.parseInt(parts[0]));
                cal.set(Calendar.MONTH, Integer.parseInt(parts[1]) - 1);
                cal.set(Calendar.DAY_OF_MONTH, Integer.parseInt(parts[2]));
            }
        } catch (Exception ignored) {
        }

        new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    ngayDangChon = formatNgay(year, month, dayOfMonth);
                    if (tvNgayBaoCao != null) tvNgayBaoCao.setText(ngayDangChon);
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private void taiDanhSachNhaMay() {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }

        giaoDienApi.layDanhSachNhaMay(auth).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                danhSachNhaMay.clear();
                if (response.isSuccessful() && response.body() != null) {
                    JsonArray arr = tachMangNhaMay(response.body());
                    for (JsonElement el : arr) {
                        if (!el.isJsonObject()) continue;
                        JsonObject obj = el.getAsJsonObject();
                        String id = layChuoi(obj, "id", "factory_id", "nha_may_id", "ma_nha_may");
                        String ten = layChuoi(obj, "ten_nha_may", "name", "ten", "ma_nha_may");
                        if (!TextUtils.isEmpty(id)) {
                            danhSachNhaMay.add(new NhaMayItem(id, ten));
                        }
                    }
                }

                if (danhSachNhaMay.isEmpty()) {
                    danhSachNhaMay.add(new NhaMayItem("", "Không có nhà máy"));
                }

                ArrayAdapter<NhaMayItem> adapter = new ArrayAdapter<>(
                        BaoCaoThongKeActivity.this,
                        android.R.layout.simple_spinner_item,
                        danhSachNhaMay
                );
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                if (spnNhaMay != null) {
                    spnNhaMay.setAdapter(adapter);
                    factoryIdDangChon = danhSachNhaMay.get(0).id;
                }
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                Log.e(TAG, "Lỗi tải danh sách nhà máy", t);
                Toast.makeText(BaoCaoThongKeActivity.this, "Không tải được danh sách nhà máy", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void taiTongHop() {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(factoryIdDangChon)) {
            Toast.makeText(this, "Hãy chọn nhà máy", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(ngayDangChon)) {
            Toast.makeText(this, "Hãy chọn ngày báo cáo", Toast.LENGTH_SHORT).show();
            return;
        }

        dangXemNguyenLieu = false;
        capNhatTrangThaiNut();
        setLoading(true);
        giaoDienApi.layBaoCaoTongHop(auth, factoryIdDangChon, ngayDangChon).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    Log.d(TAG, "Summary JSON: " + response.body());
                    hienThiBaoCao(response.body());
                } else {
                    String err = docError(response);
                    if (tblBaoCao != null) tblBaoCao.removeAllViews();
                    if (tvNoiDungBaoCao != null) tvNoiDungBaoCao.setText("Lỗi báo cáo: " + response.code() + "\n" + err);
                    Toast.makeText(BaoCaoThongKeActivity.this, "Lỗi báo cáo: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                setLoading(false);
                if (tblBaoCao != null) tblBaoCao.removeAllViews();
                if (tvNoiDungBaoCao != null) tvNoiDungBaoCao.setText("Lỗi kết nối mạng: " + t.getMessage());
                Toast.makeText(BaoCaoThongKeActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void taiNguyenLieu() {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(factoryIdDangChon)) {
            Toast.makeText(this, "Hãy chọn nhà máy", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(ngayDangChon)) {
            Toast.makeText(this, "Hãy chọn ngày báo cáo", Toast.LENGTH_SHORT).show();
            return;
        }

        dangXemNguyenLieu = true;
        capNhatTrangThaiNut();
        setLoading(true);
        giaoDienApi.layBaoCaoNguyenLieu(auth, factoryIdDangChon, ngayDangChon).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    Log.d(TAG, "Ingredients JSON: " + response.body());
                    hienThiBaoCao(response.body());
                } else {
                    String err = docError(response);
                    if (tblBaoCao != null) tblBaoCao.removeAllViews();
                    if (tvNoiDungBaoCao != null) tvNoiDungBaoCao.setText("Lỗi nguyên liệu: " + response.code() + "\n" + err);
                    Toast.makeText(BaoCaoThongKeActivity.this, "Lỗi nguyên liệu: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                setLoading(false);
                if (tblBaoCao != null) tblBaoCao.removeAllViews();
                if (tvNoiDungBaoCao != null) tvNoiDungBaoCao.setText("Lỗi kết nối mạng: " + t.getMessage());
                Toast.makeText(BaoCaoThongKeActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void hienThiBaoCao(JsonElement root) {
        if (tblBaoCao == null || tvNoiDungBaoCao == null) return;
        tblBaoCao.removeAllViews();
        tvNoiDungBaoCao.setText("");

        JsonArray allRows = tachMangBaoCao(root);
        if (allRows != null && allRows.size() > 0) {
            List<JsonObject> filtered = new ArrayList<>();
            int countDaNhan = 0;
            int countDangKy = 0;

            for (JsonElement el : allRows) {
                if (!el.isJsonObject()) continue;
                JsonObject obj = el.getAsJsonObject();

                String ngay = catNgay(layChuoi(obj, "ngay", "date", "ngay_ap_dung", "thuc_don_ngay"));
                String nmId = layChuoi(obj, "nha_may_id", "factory_id", "factoryId");

                boolean matchNgay = TextUtils.isEmpty(ngay) || ngay.equals(ngayDangChon);
                boolean matchNm = TextUtils.isEmpty(nmId) || nmId.equals(factoryIdDangChon);
                if (matchNgay && matchNm) {
                    filtered.add(obj);
                }
            }

            boolean dungFallback = filtered.isEmpty();
            List<JsonObject> listHienThi = new ArrayList<>();
            if (dungFallback) {
                for (JsonElement el : allRows) {
                    if (el.isJsonObject()) listHienThi.add(el.getAsJsonObject());
                }
            } else {
                listHienThi.addAll(filtered);
            }

            Map<String, Integer> tongTheoTen = new LinkedHashMap<>();
            Map<String, String> donViTheoTen = new LinkedHashMap<>();

            String tenCongTyChon = layTenCongTyDangChon();
            StringBuilder header = new StringBuilder();
            header.append(dangXemNguyenLieu ? "LIST NGUYÊN LIỆU" : "LIST TỔNG HỢP SUẤT");
            header.append("\nCông ty: ").append(tenCongTyChon);
            header.append("\nNgày: ").append(ngayDangChon);
            if (dungFallback) {
                header.append(" • Fallback: ").append(listHienThi.size()).append("/").append(allRows.size());
            } else {
                header.append(" • Khớp: ").append(listHienThi.size());
            }

            if (!dangXemNguyenLieu) {
                for (JsonObject obj : listHienThi) {
                    String tt = chuanHoaTrangThai(obj);
                    if ("DA_NHAN".equals(tt) || "CONFIRMED".equals(tt)) countDaNhan++;
                    else if ("DANG_KY".equals(tt) || "PENDING".equals(tt)) countDangKy++;
                }
                header.append("\nĐã nhận: ").append(countDaNhan).append(" • Đăng ký: ").append(countDangKy);
            }
            tvNoiDungBaoCao.setText(header.toString());

            themDongHeader("STT", dangXemNguyenLieu ? "Chi tiết nguyên liệu" : "Chi tiết tổng hợp");

            for (int i = 0; i < listHienThi.size(); i++) {
                JsonObject obj = listHienThi.get(i);

                String ngay = catNgay(layChuoi(obj, "ngay", "date", "ngay_ap_dung", "thuc_don_ngay"));
                String tenNm = layChuoi(obj, "ten_nha_may", "nha_may", "factory_name");
                String idNm = layChuoi(obj, "nha_may_id", "factory_id", "factoryId");
                String tenCty = !TextUtils.isEmpty(tenNm)
                        ? tenNm
                        : (!TextUtils.isEmpty(idNm) ? timTenNhaMayTheoId(idNm) : tenCongTyChon);

                String tenMuc = dangXemNguyenLieu
                        ? layChuoi(obj, "ten_nguyen_lieu", "nguyen_lieu", "ingredient", "ingredient_name", "name")
                        : layChuoi(obj, "ten_mon", "mon_an", "dish_name", "loai_suat", "ca_an", "name");

                String slStr = layChuoi(obj, "tong_so_luong", "so_luong", "quantity", "amount", "tong_suat", "total_meals", "so_suat", "count");
                String donVi = layChuoi(obj, "don_vi", "unit", "uom");
                String trangThai = chuanHoaTrangThai(obj);

                if (!TextUtils.isEmpty(tenMuc)) {
                    int sl = 1;
                    try {
                        if (!TextUtils.isEmpty(slStr)) sl = (int) Math.round(Double.parseDouble(slStr));
                    } catch (Exception ignored) {
                    }
                    tongTheoTen.put(tenMuc, tongTheoTen.getOrDefault(tenMuc, 0) + sl);
                    if (!TextUtils.isEmpty(donVi)) donViTheoTen.put(tenMuc, donVi);
                }

                StringBuilder card = new StringBuilder();
                card.append("Công ty: ").append(tenCty);
                if (!TextUtils.isEmpty(ngay)) card.append("\nNgày: ").append(ngay);
                if (!TextUtils.isEmpty(tenMuc)) {
                    card.append("\n").append(dangXemNguyenLieu ? "Nguyên liệu: " : "Món/Suất: ").append(tenMuc);
                }
                if (!TextUtils.isEmpty(slStr)) {
                    card.append(" (SL: ").append(slStr);
                    if (!TextUtils.isEmpty(donVi)) card.append(" ").append(donVi);
                    card.append(")");
                }
                if (!dangXemNguyenLieu && !TextUtils.isEmpty(trangThai)) {
                    card.append("\nTrạng thái: ").append(trangThai);
                }
                themDong("#" + (i + 1), card.toString());
            }

            if (!tongTheoTen.isEmpty()) {
                themDongHeader("Gom", dangXemNguyenLieu ? "List nguyên liệu" : "List tổng hợp suất");
                int idx = 1;
                for (Map.Entry<String, Integer> e : tongTheoTen.entrySet()) {
                    String dv = donViTheoTen.getOrDefault(e.getKey(), dangXemNguyenLieu ? "" : "suất");
                    themDong("Σ" + (idx++), e.getKey() + ": " + e.getValue() + (TextUtils.isEmpty(dv) ? "" : " " + dv));
                }
            }
            return;
        }

        JsonObject dataObj = tachObjectBaoCao(root);
        if (dataObj != null) {
            themDongHeader("Chỉ tiêu", "Giá trị");
            for (Map.Entry<String, JsonElement> entry : dataObj.entrySet()) {
                String val = entry.getValue().isJsonPrimitive()
                        ? entry.getValue().getAsString()
                        : entry.getValue().toString();
                themDong(entry.getKey(), val);
            }
            return;
        }

        tvNoiDungBaoCao.setText("Không có dữ liệu báo cáo");
    }

    private String layTenCongTyDangChon() {
        if (spnNhaMay != null && spnNhaMay.getSelectedItem() != null) {
            return spnNhaMay.getSelectedItem().toString();
        }
        return factoryIdDangChon;
    }

    private String timTenNhaMayTheoId(String id) {
        for (NhaMayItem item : danhSachNhaMay) {
            if (id.equals(item.id)) return item.toString();
        }
        return "NM #" + id;
    }

    private String chuanHoaTrangThai(JsonObject obj) {
        String tt = layChuoi(obj, "trang_thai", "status", "state");
        if (!TextUtils.isEmpty(tt)) return tt;
        if (obj.has("da_nhan") && !obj.get("da_nhan").isJsonNull()) {
            String v = obj.get("da_nhan").getAsString().trim();
            if ("1".equals(v) || "true".equalsIgnoreCase(v)) return "DA_NHAN";
            if ("0".equals(v) || "false".equalsIgnoreCase(v)) return "DANG_KY";
            return v;
        }
        return "";
    }

    private JsonArray tachMangBaoCao(JsonElement root) {
        if (root == null || root.isJsonNull()) return null;
        if (root.isJsonArray()) return root.getAsJsonArray();
        if (root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            for (String k : new String[]{"data", "items", "rows", "report", "summary", "ingredients", "results"}) {
                if (!obj.has(k) || obj.get(k).isJsonNull()) continue;
                JsonElement el = obj.get(k);
                if (el.isJsonArray()) return el.getAsJsonArray();
                if (el.isJsonObject()) {
                    JsonArray inner = tachMangBaoCao(el);
                    if (inner != null && inner.size() > 0) return inner;
                }
            }
        }
        return null;
    }

    private JsonObject tachObjectBaoCao(JsonElement root) {
        if (root == null || !root.isJsonObject()) return null;
        JsonObject obj = root.getAsJsonObject();
        for (String k : new String[]{"data", "report", "summary", "ingredients"}) {
            if (obj.has(k) && obj.get(k).isJsonObject()) {
                return obj.getAsJsonObject(k);
            }
        }
        return obj;
    }

    private String catNgay(String iso) {
        int idx = iso.indexOf('T');
        return idx > 0 ? iso.substring(0, idx) : iso;
    }

    private void themDongHeader(String cot1, String cot2) {
        TableRow row = new TableRow(this);
        int padV = (int) (8 * getResources().getDisplayMetrics().density);
        int padH = (int) (8 * getResources().getDisplayMetrics().density);

        TextView tv1 = new TextView(this);
        tv1.setText(cot1);
        tv1.setTypeface(tv1.getTypeface(), Typeface.BOLD);
        tv1.setTextColor(getColor(R.color.xanh_dam));
        tv1.setPadding(0, padV, padH, padV);

        TextView tv2 = new TextView(this);
        tv2.setText(cot2);
        tv2.setTypeface(tv2.getTypeface(), Typeface.BOLD);
        tv2.setTextColor(getColor(R.color.xanh_dam));
        tv2.setPadding(padH, padV, 0, padV);
        tv2.setSingleLine(false);
        tv2.setEllipsize(null);
        TableRow.LayoutParams lp = new TableRow.LayoutParams(0, TableRow.LayoutParams.WRAP_CONTENT, 1f);
        tv2.setLayoutParams(lp);

        row.addView(tv1);
        row.addView(tv2);
        tblBaoCao.addView(row);
    }

    private void themDong(String cot1, String cot2) {
        TableRow row = new TableRow(this);
        int padV = (int) (6 * getResources().getDisplayMetrics().density);
        int padH = (int) (8 * getResources().getDisplayMetrics().density);

        TextView tv1 = new TextView(this);
        tv1.setText(cot1);
        tv1.setTypeface(tv1.getTypeface(), Typeface.BOLD);
        tv1.setTextColor(getColor(R.color.xanh_chinh));
        tv1.setPadding(0, padV, padH, padV);

        TextView tv2 = new TextView(this);
        tv2.setText(cot2);
        tv2.setTextColor(getColor(R.color.chu_chinh));
        tv2.setPadding(padH, padV, 0, padV);
        tv2.setTextIsSelectable(true);
        tv2.setSingleLine(false);
        tv2.setEllipsize(null);
        TableRow.LayoutParams lp = new TableRow.LayoutParams(0, TableRow.LayoutParams.WRAP_CONTENT, 1f);
        tv2.setLayoutParams(lp);

        row.addView(tv1);
        row.addView(tv2);
        tblBaoCao.addView(row);
    }

    private JsonArray tachMangNhaMay(JsonElement root) {
        if (root.isJsonArray()) return root.getAsJsonArray();
        if (root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            for (String k : new String[]{"data", "factories", "items", "results"}) {
                if (obj.has(k) && obj.get(k).isJsonArray()) {
                    return obj.getAsJsonArray(k);
                }
            }
        }
        return new JsonArray();
    }

    private String layChuoi(JsonObject obj, String... keys) {
        for (String k : keys) {
            if (obj.has(k) && !obj.get(k).isJsonNull() && obj.get(k).isJsonPrimitive()) {
                return obj.get(k).getAsString();
            }
        }
        return "";
    }

    private void setLoading(boolean loading) {
        if (btnTongHop != null) btnTongHop.setEnabled(!loading);
        if (btnNguyenLieu != null) btnNguyenLieu.setEnabled(!loading);
    }

    private String docError(Response<?> response) {
        try (ResponseBody err = response.errorBody()) {
            return err != null ? err.string() : "";
        } catch (Exception ignored) {
            return "";
        }
    }
}

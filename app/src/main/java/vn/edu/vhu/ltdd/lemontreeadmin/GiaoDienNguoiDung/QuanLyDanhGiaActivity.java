package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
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
import java.util.List;
import java.util.Locale;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.CauHinhApiClient;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.GiaoDienApi;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class QuanLyDanhGiaActivity extends AppCompatActivity {
    private static final String TAG = "REVIEW_3_9";

    private GiaoDienApi giaoDienApi;
    private TextView tvTongHop;
    private EditText edtLoc;
    private Spinner spLoaiMon;
    private Button btnThongKe;
    private Button btnDanhSach;

    private final List<JsonObject> duLieuGoc = new ArrayList<>();
    private final List<String> dsHienThi = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private boolean dangXemThongKe = true;
    private String loaiMonDangChon = "all"; // "all" | "chay" | "thuong"

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quan_ly_danh_gia);

        giaoDienApi = CauHinhApiClient.getClient(this).create(GiaoDienApi.class);
        tvTongHop = findViewById(R.id.tvTongHopDanhGia);
        edtLoc = findViewById(R.id.edtLocDanhGia);
        spLoaiMon = findViewById(R.id.spLoaiMonDanhGia);
        btnThongKe = findViewById(R.id.btnThongKeDanhGia);
        btnDanhSach = findViewById(R.id.btnDanhSachDanhGia);
        ListView lvDanhGia = findViewById(R.id.lvDanhGia);
        Button btnQuayLai = findViewById(R.id.btnQuayLaiDanhGia);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, dsHienThi);
        if (lvDanhGia != null) lvDanhGia.setAdapter(adapter);
        if (btnQuayLai != null) btnQuayLai.setOnClickListener(v -> finish());
        if (btnThongKe != null) btnThongKe.setOnClickListener(v -> taiTongHop());
        if (btnDanhSach != null) btnDanhSach.setOnClickListener(v -> taiDanhSach());

        if (spLoaiMon != null) {
            String[] luaChonLoai = new String[]{
                    "Tất cả (Chay & Thường)",
                    "Chay",
                    "Thường"
            };
            ArrayAdapter<String> loaiAdapter = new ArrayAdapter<>(
                    this,
                    android.R.layout.simple_spinner_dropdown_item,
                    luaChonLoai
            );
            spLoaiMon.setAdapter(loaiAdapter);
            spLoaiMon.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    if (position == 1) {
                        loaiMonDangChon = "chay";
                    } else if (position == 2) {
                        loaiMonDangChon = "thuong";
                    } else {
                        loaiMonDangChon = "all";
                    }
                    renderDanhSach();
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) { }
            });
        }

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

        taiTongHop();
    }

    private String layAuthHeader() {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token)) return "";
        return token.startsWith("Bearer ") ? token : "Bearer " + token;
    }

    private void taiTongHop() {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }
        dangXemThongKe = true;
        setLoading(true);

        giaoDienApi.layTongHopDanhGia(auth).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                setLoading(false);
                if (!response.isSuccessful() || response.body() == null) {
                    hienThiLoi("Lỗi thống kê đánh giá: " + response.code(), docError(response));
                    return;
                }
                duLieuGoc.clear();
                JsonArray arr = tachMang(response.body());
                for (JsonElement el : arr) {
                    if (el.isJsonObject()) duLieuGoc.add(el.getAsJsonObject());
                }
                Collections.sort(duLieuGoc, (a, b) -> {
                    int cmpLuot = Integer.compare(tinhTongLuot(b), tinhTongLuot(a));
                    if (cmpLuot != 0) return cmpLuot;
                    return Double.compare(
                            parseDouble(layChuoi(b, "diem_trung_binh", "avg_rating", "average")),
                            parseDouble(layChuoi(a, "diem_trung_binh", "avg_rating", "average"))
                    );
                });
                renderDanhSach();
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                setLoading(false);
                Log.e(TAG, "GET /api/reviews/summary failed", t);
                hienThiLoi("Lỗi kết nối mạng", t.getMessage());
            }
        });
    }

    private void taiDanhSach() {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }
        dangXemThongKe = false;
        setLoading(true);

        giaoDienApi.layDanhSachDanhGia(auth).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                setLoading(false);
                if (!response.isSuccessful() || response.body() == null) {
                    hienThiLoi("Lỗi tải đánh giá: " + response.code(), docError(response));
                    return;
                }
                duLieuGoc.clear();
                JsonArray arr = tachMang(response.body());
                for (JsonElement el : arr) {
                    if (el.isJsonObject()) duLieuGoc.add(el.getAsJsonObject());
                }
                renderDanhSach();
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                setLoading(false);
                Log.e(TAG, "GET /api/reviews failed", t);
                hienThiLoi("Lỗi kết nối mạng", t.getMessage());
            }
        });
    }

    private void renderDanhSach() {
        String keyword = edtLoc != null ? edtLoc.getText().toString().trim().toLowerCase(Locale.ROOT) : "";
        List<JsonObject> filtered = new ArrayList<>();
        for (JsonObject obj : duLieuGoc) {
            boolean khopLoai = khopLoaiMon(obj, loaiMonDangChon);
            boolean khopTuKhoa = TextUtils.isEmpty(keyword) || khopTenHoacId(obj, keyword);
            if (khopLoai && khopTuKhoa) {
                filtered.add(obj);
            }
        }

        dsHienThi.clear();
        if (dangXemThongKe) {
            int tongLuot = 0;
            double tongDiem = 0;
            int coDiem = 0;
            for (int i = 0; i < filtered.size(); i++) {
                JsonObject obj = filtered.get(i);
                tongLuot += tinhTongLuot(obj);
                double diem = parseDouble(layChuoi(obj, "diem_trung_binh", "avg_rating", "average"));
                if (diem > 0) {
                    tongDiem += diem;
                    coDiem++;
                }
                dsHienThi.add(formatThongKe(i + 1, obj));
            }
            double avgAll = coDiem > 0 ? tongDiem / coDiem : 0;
            if (tvTongHop != null) {
                tvTongHop.setText(String.format(
                        Locale.getDefault(),
                        "Thống kê %d món • %d lượt • TB: %.2f★ • %s",
                        filtered.size(), tongLuot, avgAll, nhanLoaiDangChon()
                ));
            }
        } else {
            if (tvTongHop != null) {
                tvTongHop.setText("Danh sách đánh giá: " + filtered.size() + " bản ghi • " + nhanLoaiDangChon());
            }
            for (int i = 0; i < filtered.size(); i++) {
                dsHienThi.add(formatDanhGia(i + 1, filtered.get(i)));
            }
        }

        if (dsHienThi.isEmpty()) {
            dsHienThi.add("Không có dữ liệu phù hợp");
        }
        adapter.notifyDataSetChanged();
    }

    private String nhanLoaiDangChon() {
        if ("chay".equals(loaiMonDangChon)) return "Chay";
        if ("thuong".equals(loaiMonDangChon)) return "Thường";
        return "Tất cả";
    }

    private boolean khopTenHoacId(JsonObject obj, String keyword) {
        String tenMon = layChuoi(obj, "ten_mon_an", "ten_mon", "dish_name", "name").toLowerCase(Locale.ROOT);
        String idMon = layChuoi(obj, "mon_an_id", "dish_id", "id").toLowerCase(Locale.ROOT);
        return tenMon.contains(keyword) || idMon.equals(keyword) || idMon.contains(keyword);
    }

    private boolean khopLoaiMon(JsonObject obj, String loaiChon) {
        if ("all".equals(loaiChon)) return true;

        String raw = layChuoi(obj, "loai", "loai_mon", "meal_type", "type", "is_vegetarian")
                .trim()
                .toLowerCase(Locale.ROOT);

        boolean laChay = raw.contains("chay") || raw.contains("veg") || "1".equals(raw) || "true".equals(raw);
        boolean laThuong = raw.contains("thuong") || raw.contains("thường") || raw.contains("normal")
                || raw.contains("meat") || "0".equals(raw) || "false".equals(raw);

        if ("chay".equals(loaiChon)) return laChay;
        if ("thuong".equals(loaiChon)) return laThuong || (!laChay && raw.isEmpty());
        return true;
    }

    private String formatThongKe(int stt, JsonObject obj) {
        String tenMon = layChuoi(obj, "ten_mon_an", "ten_mon", "dish_name", "name");
        String loai = layChuoi(obj, "loai", "meal_type", "type");
        String diem = layChuoi(obj, "diem_trung_binh", "avg_rating", "average");

        int s5 = parseInt(layChuoi(obj, "nam_sao", "star_5", "5_star"));
        int s4 = parseInt(layChuoi(obj, "bon_sao", "star_4", "4_star"));
        int s3 = parseInt(layChuoi(obj, "ba_sao", "star_3", "3_star"));
        int s2 = parseInt(layChuoi(obj, "hai_sao", "star_2", "2_star"));
        int s1 = parseInt(layChuoi(obj, "mot_sao", "star_1", "1_star"));

        int tong = tinhTongLuot(obj, s5, s4, s3, s2, s1);

        List<StarStat> mucSao = new ArrayList<>();
        mucSao.add(new StarStat(5, s5, tong));
        mucSao.add(new StarStat(4, s4, tong));
        mucSao.add(new StarStat(3, s3, tong));
        mucSao.add(new StarStat(2, s2, tong));
        mucSao.add(new StarStat(1, s1, tong));

        Collections.sort(mucSao, (a, b) -> {
            int cmpPct = Double.compare(b.phanTram, a.phanTram);
            if (cmpPct != 0) return cmpPct;
            int cmpSoLuot = Integer.compare(b.soLuot, a.soLuot);
            if (cmpSoLuot != 0) return cmpSoLuot;
            return Integer.compare(b.sao, a.sao);
        });

        StringBuilder sb = new StringBuilder();
        sb.append("#").append(stt).append(" • ").append(TextUtils.isEmpty(tenMon) ? "Món ăn" : tenMon);
        if (!TextUtils.isEmpty(loai)) sb.append(" [").append(loai).append("]");
        sb.append("\nTB: ").append(TextUtils.isEmpty(diem) ? "0" : diem).append("★  •  ").append(tong).append(" lượt");

        for (StarStat item : mucSao) {
            sb.append("\n").append(item.sao).append("★: ")
                    .append(String.format(Locale.getDefault(), "%.0f%%", item.phanTram))
                    .append(" (").append(item.soLuot).append(" lượt)");
        }
        return sb.toString();
    }

    private int tinhTongLuot(JsonObject obj) {
        int s5 = parseInt(layChuoi(obj, "nam_sao", "star_5", "5_star"));
        int s4 = parseInt(layChuoi(obj, "bon_sao", "star_4", "4_star"));
        int s3 = parseInt(layChuoi(obj, "ba_sao", "star_3", "3_star"));
        int s2 = parseInt(layChuoi(obj, "hai_sao", "star_2", "2_star"));
        int s1 = parseInt(layChuoi(obj, "mot_sao", "star_1", "1_star"));
        return tinhTongLuot(obj, s5, s4, s3, s2, s1);
    }

    private int tinhTongLuot(JsonObject obj, int s5, int s4, int s3, int s2, int s1) {
        int tongApi = parseInt(layChuoi(obj, "tong_danh_gia", "total_reviews", "count"));
        int tongSao = s5 + s4 + s3 + s2 + s1;
        return tongApi > 0 ? tongApi : tongSao;
    }

    private String formatDanhGia(int stt, JsonObject obj) {
        String tenMon = layChuoi(obj, "ten_mon_an", "ten_mon", "dish_name", "mon_an_id");
        String nguoi = layChuoi(obj, "ten_cong_nhan", "ho_ten", "nguoi_danh_gia", "cong_nhan_id");
        String sao = layChuoi(obj, "so_sao", "rating", "stars", "diem");
        String binhLuan = layChuoi(obj, "binh_luan", "nhan_xet", "comment", "noi_dung");
        String thoiGian = layChuoi(obj, "created_at", "ngay_tao", "thoi_gian");

        StringBuilder sb = new StringBuilder();
        sb.append("#").append(stt);
        if (!TextUtils.isEmpty(tenMon)) sb.append(" • ").append(tenMon);
        sb.append(" (").append(TextUtils.isEmpty(sao) ? "?" : sao).append("★)");
        if (!TextUtils.isEmpty(nguoi)) sb.append("\nNgười đánh giá: ").append(nguoi);
        if (!TextUtils.isEmpty(binhLuan)) sb.append("\nNội dung: ").append(binhLuan);
        if (!TextUtils.isEmpty(thoiGian)) sb.append("\nThời gian: ").append(thoiGian);
        return sb.toString();
    }

    private JsonArray tachMang(JsonElement root) {
        if (root == null || root.isJsonNull()) return new JsonArray();
        if (root.isJsonArray()) return root.getAsJsonArray();
        if (root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            for (String k : new String[]{"data", "reviews", "items", "results", "summary"}) {
                if (!obj.has(k) || obj.get(k).isJsonNull()) continue;
                JsonElement el = obj.get(k);
                if (el.isJsonArray()) return el.getAsJsonArray();
                if (el.isJsonObject()) {
                    JsonArray inner = tachMang(el);
                    if (inner.size() > 0) return inner;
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

    private int parseInt(String v) {
        try {
            return Integer.parseInt(v.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private double parseDouble(String v) {
        try {
            return Double.parseDouble(v.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private void setLoading(boolean loading) {
        if (btnThongKe != null) btnThongKe.setEnabled(!loading);
        if (btnDanhSach != null) btnDanhSach.setEnabled(!loading);
    }

    private void hienThiLoi(String title, String detail) {
        if (tvTongHop != null) tvTongHop.setText(title);
        dsHienThi.clear();
        dsHienThi.add(TextUtils.isEmpty(detail) ? title : title + "\n" + detail);
        adapter.notifyDataSetChanged();
        Toast.makeText(this, title, Toast.LENGTH_LONG).show();
    }

    private String docError(Response<?> response) {
        try (ResponseBody err = response.errorBody()) {
            return err != null ? err.string() : "";
        } catch (Exception ignored) {
            return "";
        }
    }

    private static class StarStat {
        final int sao;
        final int soLuot;
        final double phanTram;

        StarStat(int sao, int soLuot, int tongLuot) {
            this.sao = sao;
            this.soLuot = soLuot;
            this.phanTram = tongLuot > 0 ? (soLuot * 100.0) / tongLuot : 0.0;
        }
    }
}

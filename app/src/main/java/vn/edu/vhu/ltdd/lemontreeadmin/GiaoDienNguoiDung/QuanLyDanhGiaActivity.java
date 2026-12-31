package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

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
    private RecyclerView rvDanhGia;

    private final List<JsonObject> duLieuGoc = new ArrayList<>();
    private final List<ReviewRow> dsHienThi = new ArrayList<>();
    private ReviewAdapter adapter;

    private boolean dangXemThongKe = true;
    private String loaiMonDangChon = "all"; // "all" | "chay" | "thuong"

    private static class ReviewRow {
        static final int TYPE_EMPTY = 0;
        static final int TYPE_SUMMARY = 1;
        static final int TYPE_REVIEW = 2;

        final int type;
        final int stt;
        final JsonObject raw;

        ReviewRow(int type, int stt, JsonObject raw) {
            this.type = type;
            this.stt = stt;
            this.raw = raw;
        }
    }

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
        rvDanhGia = findViewById(R.id.rvDanhGia);
        Button btnQuayLai = findViewById(R.id.btnQuayLaiDanhGia);

        if (rvDanhGia != null) {
            rvDanhGia.setLayoutManager(new LinearLayoutManager(this));
            adapter = new ReviewAdapter(dsHienThi);
            rvDanhGia.setAdapter(adapter);
        }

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
                    if (position == 1) loaiMonDangChon = "chay";
                    else if (position == 2) loaiMonDangChon = "thuong";
                    else loaiMonDangChon = "all";
                    renderDanhSach();
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) { }
            });
        }

        if (edtLoc != null) {
            edtLoc.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    renderDanhSach();
                }
                @Override public void afterTextChanged(Editable s) { }
            });
        }

        capNhatTrangThaiTab();
        taiTongHop();
    }

    private void capNhatTrangThaiTab() {
        if (btnThongKe != null) {
            btnThongKe.setAlpha(dangXemThongKe ? 1f : 0.65f);
        }
        if (btnDanhSach != null) {
            btnDanhSach.setAlpha(!dangXemThongKe ? 1f : 0.65f);
        }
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
        capNhatTrangThaiTab();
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
        capNhatTrangThaiTab();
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
            if (khopLoaiMon(obj, loaiMonDangChon) && (TextUtils.isEmpty(keyword) || khopTenHoacId(obj, keyword))) {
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
                dsHienThi.add(new ReviewRow(ReviewRow.TYPE_SUMMARY, i + 1, obj));
            }
            double avgAll = coDiem > 0 ? tongDiem / coDiem : 0;
            if (tvTongHop != null) {
                tvTongHop.setText(String.format(
                        Locale.getDefault(),
                        "Thống kê %d món · %d lượt · TB %.2f★ · %s",
                        filtered.size(), tongLuot, avgAll, nhanLoaiDangChon()
                ));
            }
        } else {
            if (tvTongHop != null) {
                tvTongHop.setText("Danh sách đánh giá: " + filtered.size() + " bản ghi · " + nhanLoaiDangChon());
            }
            for (int i = 0; i < filtered.size(); i++) {
                dsHienThi.add(new ReviewRow(ReviewRow.TYPE_REVIEW, i + 1, filtered.get(i)));
            }
        }

        if (dsHienThi.isEmpty()) {
            JsonObject emptyObj = new JsonObject();
            emptyObj.addProperty("message", "Không có dữ liệu phù hợp");
            dsHienThi.add(new ReviewRow(ReviewRow.TYPE_EMPTY, 0, emptyObj));
        }

        if (adapter != null) adapter.notifyDataSetChanged();
    }

    private class ReviewAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private final List<ReviewRow> rows;

        ReviewAdapter(List<ReviewRow> rows) {
            this.rows = rows;
        }

        @Override
        public int getItemViewType(int position) {
            return rows.get(position).type;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater inflater = LayoutInflater.from(parent.getContext());
            if (viewType == ReviewRow.TYPE_SUMMARY) {
                return new SummaryVH(inflater.inflate(R.layout.item_thong_ke_sao, parent, false));
            }
            if (viewType == ReviewRow.TYPE_REVIEW) {
                return new ReviewVH(inflater.inflate(R.layout.item_danh_gia, parent, false));
            }
            TextView tv = new TextView(parent.getContext());
            tv.setLayoutParams(new RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(24, 48, 24, 48);
            tv.setTextColor(Color.parseColor("#64748B"));
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            return new EmptyVH(tv);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            ReviewRow row = rows.get(position);
            if (holder instanceof EmptyVH) {
                String msg = layChuoi(row.raw, "message");
                ((EmptyVH) holder).tv.setText(TextUtils.isEmpty(msg) ? "Không có dữ liệu" : msg);
                return;
            }
            if (holder instanceof SummaryVH) {
                bindSummary((SummaryVH) holder, row.stt, row.raw);
                return;
            }
            if (holder instanceof ReviewVH) {
                bindReview((ReviewVH) holder, row.stt, row.raw);
            }
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }
    }

    private void bindSummary(SummaryVH vh, int stt, JsonObject obj) {
        String tenMon = layChuoi(obj, "ten_mon_an", "ten_mon", "dish_name", "name");
        String loai = layChuoi(obj, "loai", "meal_type", "type");
        double diem = parseDouble(layChuoi(obj, "diem_trung_binh", "avg_rating", "average"));

        int s5 = parseInt(layChuoi(obj, "nam_sao", "star_5", "5_star"));
        int s4 = parseInt(layChuoi(obj, "bon_sao", "star_4", "4_star"));
        int s3 = parseInt(layChuoi(obj, "ba_sao", "star_3", "3_star"));
        int s2 = parseInt(layChuoi(obj, "hai_sao", "star_2", "2_star"));
        int s1 = parseInt(layChuoi(obj, "mot_sao", "star_1", "1_star"));
        int tong = tinhTongLuot(obj, s5, s4, s3, s2, s1);

        String tieuDe = "#" + stt + " · " + (TextUtils.isEmpty(tenMon) ? "Món ăn" : tenMon);
        if (!TextUtils.isEmpty(loai)) tieuDe += " [" + loai + "]";
        vh.tvTenMon.setText(tieuDe);
        vh.tvDiemTb.setText(String.format(Locale.getDefault(), "%.2f ★", diem));
        vh.tvTongLuot.setText(tong + " lượt đánh giá");

        List<StarStat> mucSao = new ArrayList<>();
        mucSao.add(new StarStat(5, s5, tong));
        mucSao.add(new StarStat(4, s4, tong));
        mucSao.add(new StarStat(3, s3, tong));
        mucSao.add(new StarStat(2, s2, tong));
        mucSao.add(new StarStat(1, s1, tong));
        Collections.sort(mucSao, (a, b) -> {
            int cmp = Double.compare(b.phanTram, a.phanTram);
            if (cmp != 0) return cmp;
            int cmp2 = Integer.compare(b.soLuot, a.soLuot);
            return cmp2 != 0 ? cmp2 : Integer.compare(b.sao, a.sao);
        });

        vh.layoutChiTiet.removeAllViews();
        int padV = dp(3);
        for (StarStat item : mucSao) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, padV, 0, padV);

            TextView tvSao = new TextView(this);
            tvSao.setLayoutParams(new LinearLayout.LayoutParams(dp(42), ViewGroup.LayoutParams.WRAP_CONTENT));
            tvSao.setText(item.sao + "★");
            tvSao.setTextColor(Color.parseColor("#334155"));
            tvSao.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);

            ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(0, dp(8), 1f);
            barLp.setMargins(dp(6), 0, dp(8), 0);
            bar.setLayoutParams(barLp);
            bar.setMax(100);
            bar.setProgress((int) Math.round(item.phanTram));

            TextView tvPct = new TextView(this);
            tvPct.setLayoutParams(new LinearLayout.LayoutParams(dp(92), ViewGroup.LayoutParams.WRAP_CONTENT));
            tvPct.setGravity(Gravity.END);
            tvPct.setText(String.format(Locale.getDefault(), "%.0f%% (%d)", item.phanTram, item.soLuot));
            tvPct.setTextColor(Color.parseColor("#475569"));
            tvPct.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);

            row.addView(tvSao);
            row.addView(bar);
            row.addView(tvPct);
            vh.layoutChiTiet.addView(row);
        }
    }

    private void bindReview(ReviewVH vh, int stt, JsonObject obj) {
        String tenMon = layChuoi(obj, "ten_mon_an", "ten_mon", "dish_name", "mon_an_id");
        String nguoi = layChuoi(obj, "ten_cong_nhan", "ho_ten", "nguoi_danh_gia", "cong_nhan_id");
        int sao = parseInt(layChuoi(obj, "so_sao", "rating", "stars", "diem"));
        String binhLuan = layChuoi(obj, "binh_luan", "nhan_xet", "comment", "noi_dung");
        String thoiGian = dinhDangThoiGianGon(layChuoi(obj, "created_at", "ngay_tao", "thoi_gian"));

        String maMon = "#" + stt + (TextUtils.isEmpty(tenMon) ? "" : " · " + tenMon);
        vh.tvMaVaMon.setText(maMon);

        vh.tvBadgeSao.setText(sao > 0 ? sao + " ★" : "? ★");
        int bgColor;
        int fgColor;
        if (sao >= 4) {
            bgColor = Color.parseColor("#DCFCE7");
            fgColor = Color.parseColor("#15803D");
        } else if (sao == 3) {
            bgColor = Color.parseColor("#FEF3C7");
            fgColor = Color.parseColor("#B45309");
        } else {
            bgColor = Color.parseColor("#FEE2E2");
            fgColor = Color.parseColor("#B91C1C");
        }
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setColor(bgColor);
        badgeBg.setCornerRadius(dp(999));
        vh.tvBadgeSao.setBackground(badgeBg);
        vh.tvBadgeSao.setTextColor(fgColor);

        if (TextUtils.isEmpty(nguoi)) {
            vh.tvNguoi.setVisibility(View.GONE);
        } else {
            vh.tvNguoi.setVisibility(View.VISIBLE);
            vh.tvNguoi.setText("Người đánh giá: " + nguoi);
        }

        vh.tvNoiDung.setText(TextUtils.isEmpty(binhLuan) ? "(Không có nhận xét)" : binhLuan.trim());
        if (TextUtils.isEmpty(thoiGian)) {
            vh.tvThoiGian.setVisibility(View.GONE);
        } else {
            vh.tvThoiGian.setVisibility(View.VISIBLE);
            vh.tvThoiGian.setText(thoiGian);
        }
    }

    private String dinhDangThoiGianGon(String iso) {
        if (TextUtils.isEmpty(iso)) return "";
        String clean = iso.trim();
        String[] patterns = {
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX"
        };
        for (String pattern : patterns) {
            try {
                SimpleDateFormat parser = new SimpleDateFormat(pattern, Locale.US);
                parser.setTimeZone(TimeZone.getTimeZone("UTC"));
                Date date = parser.parse(clean);
                if (date != null) {
                    SimpleDateFormat formatter = new SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.getDefault());
                    formatter.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
                    return formatter.format(date);
                }
            } catch (Exception ignored) {
            }
        }
        return clean.replace("T", " ").replace(".000Z", "").replace("Z", "");
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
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
                .trim().toLowerCase(Locale.ROOT);
        boolean laChay = raw.contains("chay") || raw.contains("veg") || "1".equals(raw) || "true".equals(raw);
        boolean laThuong = raw.contains("thuong") || raw.contains("thường") || raw.contains("normal")
                || raw.contains("meat") || "0".equals(raw) || "false".equals(raw);
        if ("chay".equals(loaiChon)) return laChay;
        if ("thuong".equals(loaiChon)) return laThuong || (!laChay && raw.isEmpty());
        return true;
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
        JsonObject errObj = new JsonObject();
        errObj.addProperty("message", TextUtils.isEmpty(detail) ? title : title + "\n" + detail);
        dsHienThi.add(new ReviewRow(ReviewRow.TYPE_EMPTY, 0, errObj));
        if (adapter != null) adapter.notifyDataSetChanged();
        Toast.makeText(this, title, Toast.LENGTH_LONG).show();
    }

    private String docError(Response<?> response) {
        try (ResponseBody err = response.errorBody()) {
            return err != null ? err.string() : "";
        } catch (Exception ignored) {
            return "";
        }
    }

    private static class SummaryVH extends RecyclerView.ViewHolder {
        final TextView tvTenMon, tvDiemTb, tvTongLuot;
        final LinearLayout layoutChiTiet;

        SummaryVH(@NonNull View itemView) {
            super(itemView);
            tvTenMon = itemView.findViewById(R.id.tvTenMonThongKe);
            tvDiemTb = itemView.findViewById(R.id.tvDiemTrungBinh);
            tvTongLuot = itemView.findViewById(R.id.tvTongLuotThongKe);
            layoutChiTiet = itemView.findViewById(R.id.layoutChiTietSao);
        }
    }

    private static class ReviewVH extends RecyclerView.ViewHolder {
        final TextView tvMaVaMon, tvBadgeSao, tvNguoi, tvNoiDung, tvThoiGian;

        ReviewVH(@NonNull View itemView) {
            super(itemView);
            tvMaVaMon = itemView.findViewById(R.id.tvMaVaMon);
            tvBadgeSao = itemView.findViewById(R.id.tvBadgeSao);
            tvNguoi = itemView.findViewById(R.id.tvNguoiDanhGia);
            tvNoiDung = itemView.findViewById(R.id.tvNoiDungDanhGia);
            tvThoiGian = itemView.findViewById(R.id.tvThoiGianDanhGia);
        }
    }

    private static class EmptyVH extends RecyclerView.ViewHolder {
        final TextView tv;

        EmptyVH(@NonNull View itemView) {
            super(itemView);
            tv = (TextView) itemView;
        }
    }

    private static class StarStat {
        final int sao, soLuot;
        final double phanTram;

        StarStat(int sao, int soLuot, int tongLuot) {
            this.sao = sao;
            this.soLuot = soLuot;
            this.phanTram = tongLuot > 0 ? (soLuot * 100.0) / tongLuot : 0.0;
        }
    }
}

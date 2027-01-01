package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import vn.edu.vhu.ltdd.lemontreeadmin.Adapter.ThucDonAdapter;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.CauHinhApiClient;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.GiaoDienApi;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class QuanLyThucDonActivity extends AppCompatActivity {
    private static final String TAG = "THUC_DON_3_6";
    private static final int MAX_PREFETCH_DETAIL = 30;

    private GiaoDienApi giaoDienApi;
    private ListView lvThucDon;
    private Button btnLocNhaMay;
    private String locNhaMayId = "";
    private String locNgay = "";

    private final List<JsonObject> danhSachThucDon = new ArrayList<>();
    private final List<ThucDonAdapter.ThucDonRow> hienThiRows = new ArrayList<>();
    private final Map<String, String> tenMonTheoId = new HashMap<>();
    private final Set<String> dangTaiChiTietIds = new HashSet<>();
    private final Spinner[] targetSpinnerRef = new Spinner[1];
    private final Gson gson = new Gson();
    private ThucDonAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quan_ly_thuc_don);

        giaoDienApi = CauHinhApiClient.getClient(this).create(GiaoDienApi.class);
        lvThucDon = findViewById(R.id.lvThucDon);
        Button btnQuayLai = findViewById(R.id.btnQuayLaiThucDon);
        Button btnThem = findViewById(R.id.btnThemThucDon);

        int resTrongId = getResources().getIdentifier("tvTrongThucDon", "id", getPackageName());
        if (resTrongId != 0) {
            TextView tvTrong = findViewById(resTrongId);
            if (tvTrong != null) lvThucDon.setEmptyView(tvTrong);
        }

        int resLocId = getResources().getIdentifier("btnLocNhaMayThucDon", "id", getPackageName());
        if (resLocId != 0) {
            btnLocNhaMay = findViewById(resLocId);
            if (btnLocNhaMay != null) {
                capNhatNhanLoc();
                btnLocNhaMay.setOnClickListener(v -> hienHopThoaiLoc());
            }
        }

        adapter = new ThucDonAdapter(this, hienThiRows);
        lvThucDon.setAdapter(adapter);

        if (btnQuayLai != null) btnQuayLai.setOnClickListener(v -> finish());
        if (btnThem != null) btnThem.setOnClickListener(v -> hienHopThoaiTaoThucDon());

        lvThucDon.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < danhSachThucDon.size()) {
                hienMenuThucDon(danhSachThucDon.get(position));
            }
        });

        lvThucDon.setOnItemLongClickListener((parent, view, position, id) -> {
            hienHopThoaiLoc();
            return true;
        });

        taiDanhSachMonAn();
        taiDanhSachThucDon();
    }

    private void taiDanhSachMonAn() {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) return;

        giaoDienApi.layDanhSachMenus(auth).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (!response.isSuccessful() || response.body() == null) return;
                JsonArray arr = tachMang(response.body());
                tenMonTheoId.clear();
                for (JsonElement el : arr) {
                    if (!el.isJsonObject()) continue;
                    JsonObject o = el.getAsJsonObject();
                    String id = layChuoiNhieuKhoa(o, "id", "mon_an_id", "ma_mon").trim();
                    String ten = layChuoiNhieuKhoa(o, "ten_mon", "ten", "name", "dish_name").trim();
                    if (!TextUtils.isEmpty(id) && !TextUtils.isEmpty(ten)) {
                        tenMonTheoId.put(id, ten);
                    }
                }
                rebuildRowsFromCache();
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                Log.w(TAG, "Không tải được danh sách món ăn");
            }
        });
    }

    private void capNhatNhanLoc() {
        if (btnLocNhaMay == null) return;
        String nm = TextUtils.isEmpty(locNhaMayId) ? "Tất cả NM" : "NM #" + locNhaMayId;
        String ng = TextUtils.isEmpty(locNgay) ? "" : " • " + locNgay;
        btnLocNhaMay.setText(nm + ng);
    }

    private void hienHopThoaiLoc() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        List<String> ids = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        ids.add("");
        labels.add("Tất cả nhà máy");
        for (int i = 1; i <= 4; i++) {
            ids.add(String.valueOf(i));
            labels.add(i + " - Nhà máy #" + i);
        }

        Spinner spNm = new Spinner(this);
        ArrayAdapter<String> adapterSp = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                labels
        );
        spNm.setAdapter(adapterSp);
        spNm.setTag(ids);
        int initIdx = ids.indexOf(locNhaMayId);
        if (initIdx >= 0) spNm.setSelection(initIdx);
        box.addView(spNm);

        String auth = layAuthHeader();
        if (!TextUtils.isEmpty(auth)) {
            giaoDienApi.layDanhSachNhaMay(auth).enqueue(new Callback<JsonElement>() {
                @Override
                public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                    if (!response.isSuccessful() || response.body() == null) return;
                    JsonArray arr = tachMang(response.body());
                    List<String> newIds = new ArrayList<>();
                    List<String> newLabels = new ArrayList<>();
                    newIds.add("");
                    newLabels.add("Tất cả nhà máy");
                    for (JsonElement el : arr) {
                        if (!el.isJsonObject()) continue;
                        JsonObject o = el.getAsJsonObject();
                        String id = layChuoiNhieuKhoa(o, "id", "nha_may_id", "ma_nha_may_id").trim();
                        if (TextUtils.isEmpty(id)) continue;
                        String ten = layChuoiNhieuKhoa(o, "ten_nha_may", "ten", "ma_nha_may").trim();
                        newIds.add(id);
                        newLabels.add(TextUtils.isEmpty(ten) ? "Nhà máy #" + id : id + " - " + ten);
                    }
                    if (newIds.size() > 1) {
                        spNm.setTag(newIds);
                        ArrayAdapter<String> ad = new ArrayAdapter<>(
                                QuanLyThucDonActivity.this,
                                android.R.layout.simple_spinner_dropdown_item,
                                newLabels
                        );
                        spNm.setAdapter(ad);
                        int idx = newIds.indexOf(locNhaMayId);
                        if (idx >= 0) spNm.setSelection(idx);
                    }
                }

                @Override
                public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                }
            });
        }

        EditText edtNgay = new EditText(this);
        edtNgay.setHint("Ngày YYYY-MM-DD (để trống = tất cả)");
        edtNgay.setFocusable(false);
        edtNgay.setClickable(true);
        edtNgay.setText(locNgay);
        edtNgay.setOnClickListener(v -> moChonNgay(edtNgay));
        box.addView(edtNgay);

        new AlertDialog.Builder(this)
                .setTitle("Lọc thực đơn")
                .setView(box)
                .setPositiveButton("Áp dụng", (d, w) -> {
                    @SuppressWarnings("unchecked")
                    List<String> nmIds = (List<String>) spNm.getTag();
                    int pos = spNm.getSelectedItemPosition();
                    locNhaMayId = (nmIds != null && pos >= 0 && pos < nmIds.size()) ? nmIds.get(pos) : "";
                    locNgay = edtNgay.getText().toString().trim();
                    capNhatNhanLoc();
                    taiDanhSachThucDon();
                })
                .setNeutralButton("Xóa lọc", (d, w) -> {
                    locNhaMayId = "";
                    locNgay = "";
                    capNhatNhanLoc();
                    taiDanhSachThucDon();
                })
                .setNegativeButton("Hủy", null)
                .show();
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
                    Log.e(TAG, "GET /api/admin/menus " + response.code() + " " + docErrorBody(response));
                    return;
                }
                danhSachThucDon.clear();
                JsonArray arr = tachMang(response.body());
                if (arr.size() > 0 && arr.get(0).isJsonObject()) {
                    Log.d(TAG, "Sample menu item: " + arr.get(0));
                }

                List<JsonObject> flattened = new ArrayList<>();
                for (JsonElement el : arr) {
                    if (!el.isJsonObject()) continue;
                    bungNhomThucDon(el.getAsJsonObject(), flattened);
                }

                for (JsonObject obj : flattened) {
                    String ngay = layChuoiNhieuKhoa(obj, "ngay", "ngay_ap_dung", "date");
                    String nhaMay = layChuoiNhieuKhoa(obj, "nha_may_id", "factory_id");
                    if (!TextUtils.isEmpty(locNhaMayId) && !locNhaMayId.equals(nhaMay)) continue;
                    if (!TextUtils.isEmpty(locNgay) && !ngay.startsWith(locNgay)) continue;
                    danhSachThucDon.add(obj);
                }

                rebuildRowsFromCache();
                napChiTietConThieuChoDanhSach(auth);
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                Log.e(TAG, "GET /api/admin/menus failure", t);
            }
        });
    }

    private void bungNhomThucDon(JsonObject parent, List<JsonObject> out) {
        String parentNgay = layChuoiNhieuKhoa(parent, "ngay", "ngay_ap_dung", "date");
        String parentNm = layChuoiNhieuKhoa(parent, "nha_may_id", "factory_id");
        String parentMaNm = layChuoiNhieuKhoa(parent, "ma_nha_may");
        String parentTenNm = layChuoiNhieuKhoa(parent, "ten_nha_may");
        String parentGh = layGioiHanSuatTrucTiep(parent);

        boolean addedFromCacLoaiSuat = false;
        if (parent.has("cac_loai_suat") && parent.get("cac_loai_suat").isJsonObject()) {
            JsonObject loaiMap = parent.getAsJsonObject("cac_loai_suat");
            for (Map.Entry<String, JsonElement> entry : loaiMap.entrySet()) {
                if (!entry.getValue().isJsonArray()) continue;
                String loaiSuat = entry.getKey();
                for (JsonElement childEl : entry.getValue().getAsJsonArray()) {
                    if (!childEl.isJsonObject()) continue;
                    JsonObject child = childEl.getAsJsonObject().deepCopy();
                    child.addProperty("loai_suat", loaiSuat);
                    if (TextUtils.isEmpty(layChuoiNhieuKhoa(child, "ngay", "date")) && !TextUtils.isEmpty(parentNgay)) {
                        child.addProperty("ngay", parentNgay);
                    }
                    if (TextUtils.isEmpty(layChuoiNhieuKhoa(child, "nha_may_id", "factory_id")) && !TextUtils.isEmpty(parentNm)) {
                        child.addProperty("nha_may_id", parentNm);
                    }
                    if (TextUtils.isEmpty(layChuoiNhieuKhoa(child, "ma_nha_may")) && !TextUtils.isEmpty(parentMaNm)) {
                        child.addProperty("ma_nha_may", parentMaNm);
                    }
                    if (TextUtils.isEmpty(layChuoiNhieuKhoa(child, "ten_nha_may")) && !TextUtils.isEmpty(parentTenNm)) {
                        child.addProperty("ten_nha_may", parentTenNm);
                    }
                    if (TextUtils.isEmpty(layGioiHanSuatTrucTiep(child)) && !TextUtils.isEmpty(parentGh)) {
                        child.addProperty("gioi_han_suat", parentGh);
                    }
                    out.add(child);
                    addedFromCacLoaiSuat = true;
                }
            }
        }
        if (addedFromCacLoaiSuat) return;

        for (String key : new String[]{"menus", "items", "dishes", "mon_an_list", "records", "entries"}) {
            if (parent.has(key) && parent.get(key).isJsonArray()) {
                JsonArray children = parent.getAsJsonArray(key);
                boolean added = false;
                for (JsonElement childEl : children) {
                    if (!childEl.isJsonObject()) continue;
                    JsonObject child = childEl.getAsJsonObject().deepCopy();
                    if (TextUtils.isEmpty(layChuoiNhieuKhoa(child, "ngay", "date")) && !TextUtils.isEmpty(parentNgay)) {
                        child.addProperty("ngay", parentNgay);
                    }
                    if (TextUtils.isEmpty(layChuoiNhieuKhoa(child, "nha_may_id", "factory_id")) && !TextUtils.isEmpty(parentNm)) {
                        child.addProperty("nha_may_id", parentNm);
                    }
                    if (TextUtils.isEmpty(layChuoiNhieuKhoa(child, "ma_nha_may")) && !TextUtils.isEmpty(parentMaNm)) {
                        child.addProperty("ma_nha_may", parentMaNm);
                    }
                    if (TextUtils.isEmpty(layChuoiNhieuKhoa(child, "ten_nha_may")) && !TextUtils.isEmpty(parentTenNm)) {
                        child.addProperty("ten_nha_may", parentTenNm);
                    }
                    if (TextUtils.isEmpty(layGioiHanSuatTrucTiep(child)) && !TextUtils.isEmpty(parentGh)) {
                        child.addProperty("gioi_han_suat", parentGh);
                    }
                    out.add(child);
                    added = true;
                }
                if (added) return;
            }
        }
        out.add(parent);
    }

    private void rebuildRowsFromCache() {
        hienThiRows.clear();
        for (JsonObject obj : danhSachThucDon) {
            hienThiRows.add(buildRow(obj));
        }
        adapter.notifyDataSetChanged();
    }

    private void napChiTietConThieuChoDanhSach(String auth) {
        int fetched = 0;
        for (int i = 0; i < danhSachThucDon.size() && fetched < MAX_PREFETCH_DETAIL; i++) {
            JsonObject obj = danhSachThucDon.get(i);
            String id = layIdThucDon(obj);
            if (TextUtils.isEmpty(id) || dangTaiChiTietIds.contains(id)) continue;

            boolean thieuMon = TextUtils.isEmpty(trichXuatDanhSachMon(obj));
            boolean thieuGh = TextUtils.isEmpty(layGioiHanSuat(obj));
            if (!thieuMon && !thieuGh) continue;

            final int index = i;
            dangTaiChiTietIds.add(id);
            fetched++;

            giaoDienApi.layChiTietThucDon(auth, id).enqueue(new Callback<ResponseBody>() {
                @Override
                public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                    dangTaiChiTietIds.remove(id);
                    JsonObject detail = parseResponseBodyToObject(response, null, id);
                    if (detail == null || index >= danhSachThucDon.size()) return;

                    JsonObject merged = danhSachThucDon.get(index).deepCopy();
                    for (Map.Entry<String, JsonElement> entry : detail.entrySet()) {
                        if (entry.getValue() != null && !entry.getValue().isJsonNull()) {
                            merged.add(entry.getKey(), entry.getValue());
                        }
                    }
                    danhSachThucDon.set(index, merged);
                    rebuildRowsFromCache();
                }

                @Override
                public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                    dangTaiChiTietIds.remove(id);
                }
            });
        }
    }

    private ThucDonAdapter.ThucDonRow buildRow(JsonObject obj) {
        String nhaMayId = layChuoiNhieuKhoa(obj, "nha_may_id", "factory_id").trim();
        String maNm = layChuoiNhieuKhoa(obj, "ma_nha_may").trim();
        String tenNm = layChuoiNhieuKhoa(obj, "ten_nha_may").trim();

        String nhaMayLabel;
        if (!TextUtils.isEmpty(tenNm)) {
            nhaMayLabel = tenNm;
        } else if (!TextUtils.isEmpty(maNm)) {
            nhaMayLabel = maNm;
        } else if (!TextUtils.isEmpty(nhaMayId)) {
            nhaMayLabel = "Nhà máy #" + nhaMayId;
        } else {
            nhaMayLabel = "Nhà máy ?";
        }

        String gh = layGioiHanSuat(obj);
        String ghText = TextUtils.isEmpty(gh) ? "—" : gh + " suất";

        String mon = trichXuatDanhSachMon(obj);
        if (TextUtils.isEmpty(mon)) {
            String monId = layChuoiNhieuKhoa(obj, "mon_an_id", "ma_mon").trim();
            if (!TextUtils.isEmpty(monId)) {
                String mapped = tenMonTheoId.get(monId);
                mon = !TextUtils.isEmpty(mapped) ? mapped : "Món #" + monId;
            } else {
                mon = "—";
            }
        }

        String dong1 = nhaMayLabel + " • " + ghText;
        String dong2 = "Món ăn: " + mon;
        return new ThucDonAdapter.ThucDonRow(dong1, dong2);
    }

    private String layIdThucDon(JsonObject obj) {
        return layChuoiNhieuKhoa(obj, "thuc_don_ngay_id", "id", "ma_thuc_don", "menu_id", "thuc_don_id").trim();
    }

    private String layGioiHanSuatTrucTiep(JsonObject obj) {
        return layChuoiNhieuKhoa(
                obj,
                "gioi_han_suat", "gioi_han", "so_suat", "tong_suat",
                "quota", "limit", "max_servings", "so_luong_gioi_han", "so_luong"
        ).trim();
    }

    private String layGioiHanSuat(JsonObject obj) {
        String gh = layGioiHanSuatTrucTiep(obj);
        if (!TextUtils.isEmpty(gh)) return gh;

        if (obj.has("cac_loai_suat") && obj.get("cac_loai_suat").isJsonObject()) {
            JsonObject loaiMap = obj.getAsJsonObject("cac_loai_suat");
            for (Map.Entry<String, JsonElement> entry : loaiMap.entrySet()) {
                if (!entry.getValue().isJsonArray()) continue;
                for (JsonElement el : entry.getValue().getAsJsonArray()) {
                    if (!el.isJsonObject()) continue;
                    String sub = layGioiHanSuatTrucTiep(el.getAsJsonObject());
                    if (!TextUtils.isEmpty(sub)) return sub;
                }
            }
        }

        for (String key : new String[]{"menus", "items", "dishes", "mon_an_list", "records", "entries"}) {
            if (obj.has(key) && obj.get(key).isJsonArray()) {
                for (JsonElement el : obj.getAsJsonArray(key)) {
                    if (!el.isJsonObject()) continue;
                    String sub = layGioiHanSuatTrucTiep(el.getAsJsonObject());
                    if (!TextUtils.isEmpty(sub)) return sub;
                }
            }
        }
        return "";
    }

    private String trichXuatDanhSachMon(JsonObject obj) {
        String tenMon = layChuoiNhieuKhoa(obj, "ten_mon", "mon_an_ten", "ten_suat", "dish_name").trim();
        String monId = layChuoiNhieuKhoa(obj, "mon_an_id", "mon_an", "ma_mon").trim();
        if (TextUtils.isEmpty(tenMon) && !TextUtils.isEmpty(monId)) tenMon = tenMonTheoId.get(monId);
        if (!TextUtils.isEmpty(tenMon)) return tenMon;
        if (!TextUtils.isEmpty(monId)) return "Món #" + monId;

        if (obj.has("cac_loai_suat") && obj.get("cac_loai_suat").isJsonObject()) {
            List<String> names = new ArrayList<>();
            JsonObject loaiMap = obj.getAsJsonObject("cac_loai_suat");
            for (Map.Entry<String, JsonElement> entry : loaiMap.entrySet()) {
                if (!entry.getValue().isJsonArray()) continue;
                for (JsonElement el : entry.getValue().getAsJsonArray()) {
                    if (!el.isJsonObject()) continue;
                    JsonObject m = el.getAsJsonObject();
                    String ten = layChuoiNhieuKhoa(m, "ten_mon", "ten", "name", "dish_name").trim();
                    String mId = layChuoiNhieuKhoa(m, "mon_an_id", "ma_mon", "id").trim();
                    if (TextUtils.isEmpty(ten) && !TextUtils.isEmpty(mId)) ten = tenMonTheoId.get(mId);
                    if (!TextUtils.isEmpty(ten)) names.add(ten);
                    else if (!TextUtils.isEmpty(mId)) names.add("Món #" + mId);
                }
            }
            if (!names.isEmpty()) return TextUtils.join(", ", names);
        }

        for (String key : new String[]{"mon_an_list", "mon_ans", "dishes", "items", "menus", "records", "entries"}) {
            if (obj.has(key) && obj.get(key).isJsonArray()) {
                List<String> names = new ArrayList<>();
                for (JsonElement el : obj.getAsJsonArray(key)) {
                    if (el.isJsonObject()) {
                        JsonObject m = el.getAsJsonObject();
                        String ten = layChuoiNhieuKhoa(m, "ten_mon", "ten", "name", "dish_name", "ten_suat").trim();
                        String mId = layChuoiNhieuKhoa(m, "mon_an_id", "ma_mon", "dish_id", "id").trim();
                        if (TextUtils.isEmpty(ten) && !TextUtils.isEmpty(mId)) ten = tenMonTheoId.get(mId);
                        if (!TextUtils.isEmpty(ten)) names.add(ten);
                        else if (!TextUtils.isEmpty(mId)) names.add("Món #" + mId);
                    } else if (el.isJsonPrimitive()) {
                        String id = el.getAsString().trim();
                        String ten = tenMonTheoId.get(id);
                        names.add(!TextUtils.isEmpty(ten) ? ten : "Món #" + id);
                    }
                }
                if (!names.isEmpty()) return TextUtils.join(", ", names);
            }
        }
        return "";
    }

    private String trichXuatMonIdsText(JsonObject data) {
        List<String> ids = new ArrayList<>();
        if (data.has("mon_an_ids") && data.get("mon_an_ids").isJsonArray()) {
            for (JsonElement el : data.getAsJsonArray("mon_an_ids")) {
                if (el.isJsonPrimitive()) ids.add(el.getAsString().trim());
            }
        }
        if (ids.isEmpty()) {
            String monId = layChuoiNhieuKhoa(data, "mon_an_id", "ma_mon").trim();
            if (!TextUtils.isEmpty(monId)) ids.add(monId);
        }
        return TextUtils.join(",", ids);
    }

    private void moChonNgay(EditText target) {
        Calendar cal = Calendar.getInstance();
        String cur = target.getText().toString().trim();
        try {
            if (cur.matches("\\d{4}-\\d{2}-\\d{2}")) {
                String[] p = cur.split("-");
                cal.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
            }
        } catch (Exception ignored) {
        }

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    String formatted = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                    target.setText(formatted);
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        );
        dialog.show();
    }

    private Spinner taoSpinnerNhaMay(String selectedId) {
        List<String> ids = new ArrayList<>();
        List<String> labels = new ArrayList<>();

        if (giaoDienApi != null) {
            String auth = layAuthHeader();
            if (!TextUtils.isEmpty(auth)) {
                giaoDienApi.layDanhSachNhaMay(auth).enqueue(new Callback<JsonElement>() {
                    @Override
                    public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                        if (!response.isSuccessful() || response.body() == null) return;
                        JsonArray arr = tachMang(response.body());
                        List<String> newIds = new ArrayList<>();
                        List<String> newLabels = new ArrayList<>();
                        for (JsonElement el : arr) {
                            if (!el.isJsonObject()) continue;
                            JsonObject o = el.getAsJsonObject();
                            String id = layChuoiNhieuKhoa(o, "id", "nha_may_id", "ma_nha_may_id").trim();
                            if (TextUtils.isEmpty(id)) continue;
                            String ten = layChuoiNhieuKhoa(o, "ten_nha_may", "ten", "ma_nha_may").trim();
                            newIds.add(id);
                            newLabels.add(TextUtils.isEmpty(ten) ? "Nhà máy #" + id : id + " - " + ten);
                        }
                        if (!newIds.isEmpty()) {
                            ids.clear();
                            labels.clear();
                            ids.addAll(newIds);
                            labels.addAll(newLabels);
                            Spinner sp = targetSpinnerRef[0];
                            if (sp != null) {
                                sp.setTag(ids);
                                ArrayAdapter<String> ad = new ArrayAdapter<>(
                                        QuanLyThucDonActivity.this,
                                        android.R.layout.simple_spinner_dropdown_item,
                                        labels
                                );
                                sp.setAdapter(ad);
                                int idx = ids.indexOf(selectedId);
                                if (idx >= 0) sp.setSelection(idx);
                            }
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                    }
                });
            }
        }

        for (int i = 1; i <= 4; i++) {
            ids.add(String.valueOf(i));
            labels.add(i + " - Nhà máy #" + i);
        }

        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapterSp = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                labels
        );
        spinner.setAdapter(adapterSp);
        int initIdx = ids.indexOf(selectedId);
        if (initIdx >= 0) spinner.setSelection(initIdx);
        spinner.setTag(ids);
        targetSpinnerRef[0] = spinner;
        return spinner;
    }

    private void ganXemTruocMon(EditText edtMonIds, TextView tvPreview) {
        Runnable update = () -> {
            List<Integer> ids = parseIntList(edtMonIds.getText().toString());
            if (ids.isEmpty()) {
                tvPreview.setText("Xem trước món: —");
                return;
            }
            List<String> parts = new ArrayList<>();
            for (Integer id : ids) {
                String key = String.valueOf(id);
                String ten = tenMonTheoId.get(key);
                parts.add(!TextUtils.isEmpty(ten) ? key + " - " + ten : key + " - (chưa có tên)");
            }
            tvPreview.setText("Xem trước món: " + TextUtils.join(", ", parts));
        };
        update.run();
        edtMonIds.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                update.run();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void hienHopThoaiTaoThucDon() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        String homNay = new SimpleDateFormat("yyyy-MM-dd", Locale.US)
                .format(Calendar.getInstance().getTime());

        EditText edtNgay = new EditText(this);
        edtNgay.setHint("Ngày tạo (mặc định hôm nay)");
        edtNgay.setText(homNay);
        edtNgay.setEnabled(false);
        edtNgay.setFocusable(false);
        edtNgay.setClickable(false);
        box.addView(edtNgay);

        Spinner spNhaMay = taoSpinnerNhaMay(locNhaMayId);
        box.addView(spNhaMay);

        EditText edtMonIds = new EditText(this);
        edtMonIds.setHint("ID món ăn (VD: 1 hoặc 1,2,3)");
        box.addView(edtMonIds);

        TextView tvPreviewMon = new TextView(this);
        tvPreviewMon.setPadding(0, 6, 0, 8);
        tvPreviewMon.setTextColor(Color.parseColor("#374151"));
        box.addView(tvPreviewMon);
        ganXemTruocMon(edtMonIds, tvPreviewMon);

        EditText edtGioiHan = new EditText(this);
        edtGioiHan.setHint("Giới hạn suất (VD: 120)");
        edtGioiHan.setInputType(InputType.TYPE_CLASS_NUMBER);
        box.addView(edtGioiHan);

        CheckBox cbKhoa = new CheckBox(this);
        cbKhoa.setText("Khóa thực đơn ngay (da_khoa)");
        box.addView(cbKhoa);

        new AlertDialog.Builder(this)
                .setTitle("Tạo thực đơn")
                .setView(box)
                .setPositiveButton("Lưu", (d, w) -> {
                    String auth = layAuthHeader();
                    if (TextUtils.isEmpty(auth)) return;

                    String ngay = homNay;
                    @SuppressWarnings("unchecked")
                    List<String> nmIds = (List<String>) spNhaMay.getTag();
                    int spPos = spNhaMay.getSelectedItemPosition();
                    String nmStr = (nmIds != null && spPos >= 0 && spPos < nmIds.size()) ? nmIds.get(spPos) : "";

                    List<Integer> monIds = parseIntList(edtMonIds.getText().toString());
                    if (TextUtils.isEmpty(ngay) || TextUtils.isEmpty(nmStr) || monIds.isEmpty()) {
                        Toast.makeText(this, "Chọn nhà máy và nhập ít nhất 1 ID món ăn", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    int gioiHanVal = 120;
                    String ghStr = edtGioiHan.getText().toString().trim();
                    if (!TextUtils.isEmpty(ghStr)) {
                        try {
                            gioiHanVal = Integer.parseInt(ghStr);
                        } catch (NumberFormatException ignored) {
                        }
                    }

                    Object nhaMayVal;
                    try {
                        nhaMayVal = Integer.parseInt(nmStr);
                    } catch (NumberFormatException e) {
                        nhaMayVal = nmStr;
                    }

                    List thuongList = new ArrayList();
                    for (Integer mId : monIds) {
                        Map item = new HashMap();
                        item.put("mon_an_id", mId);
                        item.put("loai_suat", "THUONG");
                        item.put("gioi_han_suat", gioiHanVal);
                        item.put("da_khoa", cbKhoa.isChecked());
                        thuongList.add(item);
                    }

                    Map cacLoaiSuat = new HashMap();
                    cacLoaiSuat.put("THUONG", thuongList);

                    Map body = new HashMap();
                    body.put("nha_may_id", nhaMayVal);
                    body.put("ngay", ngay);
                    body.put("ngay_ap_dung", ngay);
                    body.put("loai_suat", "THUONG");
                    body.put("gioi_han_suat", gioiHanVal);
                    body.put("da_khoa", cbKhoa.isChecked());
                    body.put("cac_mon", thuongList);
                    body.put("mon_an_ids", monIds);
                    body.put("dishes", monIds);
                    body.put("mon_an", thuongList);
                    body.put("danh_sach_mon", thuongList);
                    body.put("cac_loai_suat", cacLoaiSuat);

                    Log.d(TAG, "POST /api/admin/menus payload=" + gson.toJson(body));
                    giaoDienApi.taoThucDon(auth, body).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                            if (response.isSuccessful()) {
                                Toast.makeText(QuanLyThucDonActivity.this, "Đã tạo thực đơn", Toast.LENGTH_SHORT).show();
                                taiDanhSachThucDon();
                            } else {
                                String err = docErrorBody(response);
                                Log.e(TAG, "POST /api/admin/menus " + response.code() + " " + err);
                                Toast.makeText(QuanLyThucDonActivity.this, "Lỗi " + response.code() + ": " + err, Toast.LENGTH_LONG).show();
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                            Log.e(TAG, "POST /api/admin/menus failure", t);
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void hienMenuThucDon(JsonObject item) {
        String id = layIdThucDon(item);
        if (TextUtils.isEmpty(id)) return;

        new AlertDialog.Builder(this)
                .setTitle("Thực đơn #" + id)
                .setItems(new String[]{"Xem chi tiết", "Cập nhật", "Xóa"}, (d, which) -> {
                    if (which == 0) taiChiTietVaHienThi(id, item);
                    else if (which == 1) taiChiTietVaMoSua(id, item);
                    else xacNhanXoaThucDon(id);
                })
                .show();
    }

    private void xacNhanXoaThucDon(String id) {
        new AlertDialog.Builder(this)
                .setTitle("Xóa thực đơn #" + id)
                .setMessage("Bạn có chắc muốn xóa thực đơn này?")
                .setPositiveButton("Xóa", (d, w) -> {
                    String auth = layAuthHeader();
                    if (TextUtils.isEmpty(auth)) return;
                    giaoDienApi.xoaThucDon(auth, id).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                            if (response.isSuccessful()) {
                                Toast.makeText(QuanLyThucDonActivity.this, "Đã xóa thực đơn", Toast.LENGTH_SHORT).show();
                                taiDanhSachThucDon();
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                            Log.e(TAG, "DELETE failure", t);
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void taiChiTietVaHienThi(String id, JsonObject fallback) {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) return;
        giaoDienApi.layChiTietThucDon(auth, id).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                JsonObject data = parseResponseBodyToObject(response, fallback, id);
                String msg = "Nhà máy: " + layChuoiNhieuKhoa(data, "ten_nha_may", "nha_may_id")
                        + "\nMón ăn: " + trichXuatDanhSachMon(data)
                        + "\nGiới hạn suất: " + layGioiHanSuat(data);
                new AlertDialog.Builder(QuanLyThucDonActivity.this)
                        .setTitle("Chi tiết #" + id)
                        .setMessage(msg)
                        .setPositiveButton("Đóng", null)
                        .show();
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                Log.e(TAG, "GET detail failure", t);
            }
        });
    }

    private void taiChiTietVaMoSua(String id, JsonObject fallback) {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) return;
        giaoDienApi.layChiTietThucDon(auth, id).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                hienHopThoaiSuaThucDon(id, parseResponseBodyToObject(response, fallback, id));
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                hienHopThoaiSuaThucDon(id, fallback);
            }
        });
    }

    private JsonObject parseResponseBodyToObject(Response<ResponseBody> response, JsonObject fallback, String id) {
        if (!response.isSuccessful() || response.body() == null) return fallback;
        try (ResponseBody body = response.body()) {
            String raw = body.string();
            if (TextUtils.isEmpty(raw)) return fallback;
            JsonObject parsed = tachObject(JsonParser.parseString(raw));
            return parsed != null ? parsed : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    private void hienHopThoaiSuaThucDon(String id, JsonObject data) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        EditText edtNgay = new EditText(this);
        edtNgay.setHint("Chọn ngày (YYYY-MM-DD)");
        edtNgay.setFocusable(false);
        edtNgay.setClickable(true);
        edtNgay.setText(layChuoiNhieuKhoa(data, "ngay", "ngay_ap_dung", "date"));
        edtNgay.setOnClickListener(v -> moChonNgay(edtNgay));
        box.addView(edtNgay);

        String curNm = layChuoiNhieuKhoa(data, "nha_may_id", "factory_id").trim();
        Spinner spNhaMay = taoSpinnerNhaMay(curNm);
        box.addView(spNhaMay);

        EditText edtMonIds = new EditText(this);
        edtMonIds.setHint("ID món ăn (VD: 1 hoặc 1,2,3)");
        edtMonIds.setText(trichXuatMonIdsText(data));
        box.addView(edtMonIds);

        TextView tvPreviewMon = new TextView(this);
        tvPreviewMon.setPadding(0, 6, 0, 8);
        tvPreviewMon.setTextColor(Color.parseColor("#374151"));
        box.addView(tvPreviewMon);
        ganXemTruocMon(edtMonIds, tvPreviewMon);

        EditText edtGioiHan = new EditText(this);
        edtGioiHan.setHint("Giới hạn suất");
        edtGioiHan.setInputType(InputType.TYPE_CLASS_NUMBER);
        edtGioiHan.setText(layGioiHanSuat(data));
        box.addView(edtGioiHan);

        CheckBox cbKhoa = new CheckBox(this);
        cbKhoa.setText("Khóa thực đơn (da_khoa)");
        cbKhoa.setChecked(layBoolean(data, "da_khoa", "locked", false));
        box.addView(cbKhoa);

        new AlertDialog.Builder(this)
                .setTitle("Cập nhật #" + id)
                .setView(box)
                .setPositiveButton("Lưu", (d, w) -> {
                    String auth = layAuthHeader();
                    if (TextUtils.isEmpty(auth)) return;

                    Map<String, Object> body = new HashMap<>();
                    body.put("ngay", edtNgay.getText().toString().trim());
                    @SuppressWarnings("unchecked")
                    List<String> nmIds = (List<String>) spNhaMay.getTag();
                    int spPos = spNhaMay.getSelectedItemPosition();
                    String nmStr = (nmIds != null && spPos >= 0 && spPos < nmIds.size()) ? nmIds.get(spPos) : curNm;
                    if (!TextUtils.isEmpty(nmStr)) {
                        try {
                            body.put("nha_may_id", Integer.parseInt(nmStr));
                        } catch (NumberFormatException e) {
                            body.put("nha_may_id", nmStr);
                        }
                    }
                    List<Integer> monIds = parseIntList(edtMonIds.getText().toString());
                    if (!monIds.isEmpty()) body.put("mon_an_ids", monIds);
                    String ghStr = edtGioiHan.getText().toString().trim();
                    if (!TextUtils.isEmpty(ghStr)) {
                        try {
                            body.put("gioi_han_suat", Integer.parseInt(ghStr));
                        } catch (NumberFormatException ignored) {
                        }
                    }
                    body.put("da_khoa", cbKhoa.isChecked());

                    giaoDienApi.capNhatThucDon(auth, id, body).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                            if (response.isSuccessful()) {
                                Toast.makeText(QuanLyThucDonActivity.this, "Đã cập nhật", Toast.LENGTH_SHORT).show();
                                taiDanhSachThucDon();
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                            Log.e(TAG, "PUT failure", t);
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private List<Integer> parseIntList(String raw) {
        List<Integer> res = new ArrayList<>();
        if (TextUtils.isEmpty(raw)) return res;
        for (String part : raw.split(",")) {
            String p = part.trim();
            if (p.isEmpty()) continue;
            try {
                res.add(Integer.parseInt(p));
            } catch (NumberFormatException ignored) {
            }
        }
        return res;
    }

    private JsonArray tachMang(JsonElement root) {
        if (root != null && root.isJsonArray()) return root.getAsJsonArray();
        if (root != null && root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            for (String k : new String[]{"data", "menus", "dishes", "items", "results"}) {
                if (obj.has(k) && obj.get(k).isJsonArray()) return obj.getAsJsonArray(k);
            }
        }
        return new JsonArray();
    }

    private JsonObject tachObject(JsonElement root) {
        if (root == null || !root.isJsonObject()) return null;
        JsonObject obj = root.getAsJsonObject();
        for (String k : new String[]{"data", "menu", "item"}) {
            if (obj.has(k) && obj.get(k).isJsonObject()) return obj.getAsJsonObject(k);
        }
        return obj;
    }

    private String layChuoiNhieuKhoa(JsonObject obj, String... keys) {
        if (obj == null) return "";
        for (String k : keys) {
            if (!obj.has(k) || obj.get(k).isJsonNull()) continue;
            JsonElement el = obj.get(k);
            if (el.isJsonPrimitive()) return el.getAsString();
            if (el.isJsonObject()) {
                JsonObject sub = el.getAsJsonObject();
                String ten = layChuoiNhieuKhoa(sub, "ten_mon", "ten", "name", "dish_name", "id");
                if (!TextUtils.isEmpty(ten)) return ten;
            }
        }
        return "";
    }

    private boolean layBoolean(JsonObject obj, String k1, String k2, boolean macDinh) {
        if (obj.has(k1) && !obj.get(k1).isJsonNull()) {
            try {
                return obj.get(k1).getAsBoolean();
            } catch (Exception ignored) {
            }
        }
        if (obj.has(k2) && !obj.get(k2).isJsonNull()) {
            try {
                return obj.get(k2).getAsBoolean();
            } catch (Exception ignored) {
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
}

package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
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

public class QuanLyCaAnActivity extends AppCompatActivity {
    private static final String TAG = "CA_AN_3_5";

    private GiaoDienApi giaoDienApi;
    private ListView lvCaAn;
    private Button btnChonNhaMay;
    private String nhaMayIdHienTai = "1";
    private final List<JsonObject> danhSachCaAn = new ArrayList<>();
    private final List<String> hienThiCaAn = new ArrayList<>();
    private final List<FactoryOption> danhSachNhaMay = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quan_ly_ca_an);

        String extraFactoryId = getIntent().getStringExtra("factory_id");
        if (!TextUtils.isEmpty(extraFactoryId)) {
            nhaMayIdHienTai = extraFactoryId.trim();
        }

        giaoDienApi = CauHinhApiClient.getClient(this).create(GiaoDienApi.class);
        lvCaAn = findViewById(R.id.lvCaAn);
        Button btnQuayLai = findViewById(R.id.btnQuayLaiCaAn);
        Button btnThem = findViewById(R.id.btnThemCaAn);
        TextView tvTrong = findViewById(R.id.tvTrongCaAn);

        khoiTaoDanhSachNhaMayMacDinh();

        btnChonNhaMay = findViewById(R.id.btnChonNhaMayCaAn);
        if (btnChonNhaMay != null) {
            capNhatNhanNhaMay();
            btnChonNhaMay.setOnClickListener(v -> hienHopThoaiChonNhaMay());
        }

        if (tvTrong != null) {
            lvCaAn.setEmptyView(tvTrong);
        }

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, hienThiCaAn);
        lvCaAn.setAdapter(adapter);

        if (btnQuayLai != null) btnQuayLai.setOnClickListener(v -> finish());
        if (btnThem != null) btnThem.setOnClickListener(v -> hienHopThoaiThemCaAn());

        lvCaAn.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < danhSachCaAn.size()) {
                hienMenuCaAn(danhSachCaAn.get(position));
            }
        });

        taiDanhSachNhaMay();
        taiDanhSachCaAn();
    }

    private void khoiTaoDanhSachNhaMayMacDinh() {
        danhSachNhaMay.clear();
        danhSachNhaMay.add(new FactoryOption("1", "NM01", "Nhà máy 1"));
        danhSachNhaMay.add(new FactoryOption("2", "NM02", "Nhà máy 2"));
        danhSachNhaMay.add(new FactoryOption("3", "NM03", "Nhà máy 3"));
        danhSachNhaMay.add(new FactoryOption("4", "NM04", "Nhà máy 4"));
    }

    private void taiDanhSachNhaMay() {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) return;

        giaoDienApi.layDanhSachNhaMay(auth).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (!response.isSuccessful() || response.body() == null) return;
                JsonArray arr = tachMang(response.body());
                if (arr.isEmpty()) return;

                List<FactoryOption> parsed = new ArrayList<>();
                for (JsonElement el : arr) {
                    if (!el.isJsonObject()) continue;
                    JsonObject o = el.getAsJsonObject();
                    String id = layChuoi(o, "id", "ma_nha_may_id", "").trim();
                    if (TextUtils.isEmpty(id)) continue;

                    String ma = layChuoi(o, "ma_nha_may", "code", "").trim();
                    if (TextUtils.isEmpty(ma)) {
                        ma = "NM #" + id;
                    }

                    String ten = layChuoi(o, "ten", "ten_nha_may", "").trim();
                    if (TextUtils.isEmpty(ten)) {
                        ten = "Nhà máy " + id;
                    }

                    parsed.add(new FactoryOption(id, ma, ten));
                }
                if (!parsed.isEmpty()) {
                    danhSachNhaMay.clear();
                    danhSachNhaMay.addAll(parsed);
                    capNhatNhanNhaMay();
                }
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                Log.w(TAG, "Không tải được danh sách nhà máy, giữ mặc định 1, 2, 3, 4");
            }
        });
    }

    private FactoryOption timNhaMay(String id) {
        for (FactoryOption opt : danhSachNhaMay) {
            if (opt.id.equals(id)) return opt;
        }
        return new FactoryOption(id, "NM #" + id, "Nhà máy " + id);
    }

    private String layTenNhaMay(String id) {
        return timNhaMay(id).label;
    }

    private void capNhatNhanNhaMay() {
        if (btnChonNhaMay != null) {
            FactoryOption opt = timNhaMay(nhaMayIdHienTai);
            btnChonNhaMay.setText(opt.ma + " • " + opt.ten);
        }
    }

    private void hienHopThoaiChonNhaMay() {
        List<String> labels = new ArrayList<>();
        int checkedIndex = -1;
        for (int i = 0; i < danhSachNhaMay.size(); i++) {
            FactoryOption opt = danhSachNhaMay.get(i);
            labels.add(opt.label);
            if (opt.id.equals(nhaMayIdHienTai)) {
                checkedIndex = i;
            }
        }

        new AlertDialog.Builder(this)
                .setTitle("Lọc ca ăn theo nhà máy")
                .setSingleChoiceItems(labels.toArray(new String[0]), checkedIndex, (dialog, which) -> {
                    FactoryOption chosen = danhSachNhaMay.get(which);
                    nhaMayIdHienTai = chosen.id;
                    capNhatNhanNhaMay();
                    dialog.dismiss();
                    taiDanhSachCaAn();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void hienHopThoaiChonNhaMayChoField(String[] idHolder, EditText targetField) {
        List<String> labels = new ArrayList<>();
        int checkedIndex = -1;
        for (int i = 0; i < danhSachNhaMay.size(); i++) {
            FactoryOption opt = danhSachNhaMay.get(i);
            labels.add(opt.label);
            if (opt.id.equals(idHolder[0])) {
                checkedIndex = i;
            }
        }

        new AlertDialog.Builder(this)
                .setTitle("Chọn nhà máy")
                .setSingleChoiceItems(labels.toArray(new String[0]), checkedIndex, (dialog, which) -> {
                    FactoryOption chosen = danhSachNhaMay.get(which);
                    idHolder[0] = chosen.id;
                    targetField.setText(chosen.label);
                    dialog.dismiss();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void moDongHoKeoSo(EditText targetField, int gioMacDinh, int phutMacDinh) {
        int hour = gioMacDinh;
        int minute = phutMacDinh;
        String current = targetField.getText().toString().trim();
        if (!TextUtils.isEmpty(current)) {
            String[] parts = current.split(":");
            if (parts.length >= 2) {
                try {
                    hour = Integer.parseInt(parts[0]);
                    minute = Integer.parseInt(parts[1]);
                } catch (NumberFormatException ignored) {
                }
            }
        }

        TimePickerDialog picker = new TimePickerDialog(
                this,
                AlertDialog.THEME_HOLO_LIGHT,
                (view, hourOfDay, minuteOfHour) -> {
                    String formatted = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minuteOfHour);
                    targetField.setText(formatted);
                },
                hour,
                minute,
                true
        );
        picker.show();
    }

    private String layAuthHeader() {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token)) return "";
        return token.startsWith("Bearer ") ? token : "Bearer " + token;
    }

    private void taiDanhSachCaAn() {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }
        giaoDienApi.layDanhSachCaAn(auth, nhaMayIdHienTai).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    Log.e(TAG, "GET /api/admin/shifts?nha_may_id=" + nhaMayIdHienTai + " "
                            + response.code() + " " + docErrorBody(response));
                    Toast.makeText(QuanLyCaAnActivity.this, "Lỗi tải ca ăn: " + response.code(), Toast.LENGTH_SHORT).show();
                    return;
                }
                danhSachCaAn.clear();
                hienThiCaAn.clear();
                JsonArray arr = tachMang(response.body());
                for (JsonElement el : arr) {
                    if (!el.isJsonObject()) continue;
                    JsonObject obj = el.getAsJsonObject();
                    danhSachCaAn.add(obj);

                    String nhaMayId = layChuoi(obj, "nha_may_id", "factory_id", nhaMayIdHienTai);
                    String soCa = layChuoi(obj, "so_ca", "shift_number", "");
                    String batDau = chuanHoaGio(layChuoi(obj, "gio_bat_dau", "start_time", ""), false);
                    String ketThuc = chuanHoaGio(layChuoi(obj, "gio_ket_thuc", "end_time", ""), false);
                    hienThiCaAn.add("NM #" + nhaMayId + " • Ca " + soCa + ": " + batDau + " - " + ketThuc);
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                Log.e(TAG, "GET /api/admin/shifts failure", t);
                Toast.makeText(QuanLyCaAnActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void hienHopThoaiThemCaAn() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        final String[] selectedNhaMayId = new String[]{nhaMayIdHienTai};
        EditText edtNhaMayId = new EditText(this);
        edtNhaMayId.setHint("Chọn nhà máy");
        edtNhaMayId.setFocusable(false);
        edtNhaMayId.setClickable(true);
        edtNhaMayId.setText(layTenNhaMay(selectedNhaMayId[0]));
        edtNhaMayId.setOnClickListener(v -> hienHopThoaiChonNhaMayChoField(selectedNhaMayId, edtNhaMayId));
        box.addView(edtNhaMayId);

        EditText edtSoCa = new EditText(this);
        edtSoCa.setHint("Số ca (so_ca, VD: 6)");
        edtSoCa.setInputType(InputType.TYPE_CLASS_NUMBER);
        box.addView(edtSoCa);

        EditText edtBatDau = new EditText(this);
        edtBatDau.setHint("Bấm để kéo giờ bắt đầu");
        edtBatDau.setFocusable(false);
        edtBatDau.setClickable(true);
        edtBatDau.setText("20:00");
        edtBatDau.setOnClickListener(v -> moDongHoKeoSo(edtBatDau, 20, 0));
        box.addView(edtBatDau);

        EditText edtKetThuc = new EditText(this);
        edtKetThuc.setHint("Bấm để kéo giờ kết thúc");
        edtKetThuc.setFocusable(false);
        edtKetThuc.setClickable(true);
        edtKetThuc.setText("20:45");
        edtKetThuc.setOnClickListener(v -> moDongHoKeoSo(edtKetThuc, 20, 45));
        box.addView(edtKetThuc);

        new AlertDialog.Builder(this)
                .setTitle("Thêm ca ăn nhà máy")
                .setView(box)
                .setPositiveButton("Lưu", (d, w) -> {
                    String auth = layAuthHeader();
                    if (TextUtils.isEmpty(auth)) {
                        Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String nmStr = selectedNhaMayId[0];
                    String caStr = edtSoCa.getText().toString().trim();
                    String bd = chuanHoaGio(edtBatDau.getText().toString().trim(), false);
                    String kt = chuanHoaGio(edtKetThuc.getText().toString().trim(), false);

                    if (nmStr.isEmpty() || caStr.isEmpty() || bd.isEmpty() || kt.isEmpty()) {
                        Toast.makeText(this, "Nhập đủ mã nhà máy, số ca và khung giờ", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    int nhaMayId;
                    int soCa;
                    try {
                        nhaMayId = Integer.parseInt(nmStr);
                        soCa = Integer.parseInt(caStr);
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Mã nhà máy hoặc số ca không hợp lệ", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Map<String, Object> body = new HashMap<>();
                    body.put("nha_may_id", nhaMayId);
                    body.put("so_ca", soCa);
                    body.put("gio_bat_dau", bd);
                    body.put("gio_ket_thuc", kt);

                    Log.d(TAG, "POST /api/admin/shifts body=" + body);
                    giaoDienApi.taoCaAn(auth, body).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                            if (response.isSuccessful()) {
                                nhaMayIdHienTai = String.valueOf(nhaMayId);
                                capNhatNhanNhaMay();
                                Toast.makeText(QuanLyCaAnActivity.this, "Đã thêm ca ăn", Toast.LENGTH_SHORT).show();
                                taiDanhSachCaAn();
                            } else {
                                String err = docErrorBody(response);
                                Log.e(TAG, "POST /api/admin/shifts " + response.code() + " " + err);
                                String msg = response.code() == 409
                                        ? "Ca ăn hoặc khung giờ đã bị trùng"
                                        : "Lỗi: " + response.code();
                                Toast.makeText(QuanLyCaAnActivity.this, msg, Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                            Log.e(TAG, "POST /api/admin/shifts failure", t);
                            Toast.makeText(QuanLyCaAnActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void hienMenuCaAn(JsonObject item) {
        String id = layChuoi(item, "id", "", "");
        String nhaMayId = layChuoi(item, "nha_may_id", "factory_id", nhaMayIdHienTai);
        String soCa = layChuoi(item, "so_ca", "shift_number", "");
        String batDau = chuanHoaGio(layChuoi(item, "gio_bat_dau", "start_time", ""), false);
        String ketThuc = chuanHoaGio(layChuoi(item, "gio_ket_thuc", "end_time", ""), false);

        new AlertDialog.Builder(this)
                .setTitle("NM #" + nhaMayId + " - Ca " + soCa)
                .setItems(new String[]{"Cập nhật ca ăn", "Xóa ca ăn"}, (d, which) -> {
                    if (which == 0) {
                        hienHopThoaiSuaCaAn(id, nhaMayId, soCa, batDau, ketThuc);
                    } else {
                        new AlertDialog.Builder(this)
                                .setTitle("Xác nhận xóa")
                                .setMessage("Xóa ca " + soCa + " của nhà máy #" + nhaMayId + "?")
                                .setPositiveButton("Xóa", (d2, w2) -> xoaCaAn(id))
                                .setNegativeButton("Hủy", null)
                                .show();
                    }
                })
                .show();
    }

    private void hienHopThoaiSuaCaAn(String id, String nhaMayIdCu, String soCaCu, String bdCu, String ktCu) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        final String[] selectedNhaMayId = new String[]{nhaMayIdCu};
        EditText edtNhaMayId = new EditText(this);
        edtNhaMayId.setHint("Chọn nhà máy");
        edtNhaMayId.setFocusable(false);
        edtNhaMayId.setClickable(true);
        edtNhaMayId.setText(layTenNhaMay(selectedNhaMayId[0]));
        edtNhaMayId.setOnClickListener(v -> hienHopThoaiChonNhaMayChoField(selectedNhaMayId, edtNhaMayId));
        box.addView(edtNhaMayId);

        EditText edtSoCa = new EditText(this);
        edtSoCa.setHint("Số ca");
        edtSoCa.setInputType(InputType.TYPE_CLASS_NUMBER);
        edtSoCa.setText(soCaCu);
        box.addView(edtSoCa);

        EditText edtBatDau = new EditText(this);
        edtBatDau.setHint("Bấm để kéo giờ bắt đầu");
        edtBatDau.setFocusable(false);
        edtBatDau.setClickable(true);
        edtBatDau.setText(chuanHoaGio(bdCu, false));
        edtBatDau.setOnClickListener(v -> moDongHoKeoSo(edtBatDau, 20, 0));
        box.addView(edtBatDau);

        EditText edtKetThuc = new EditText(this);
        edtKetThuc.setHint("Bấm để kéo giờ kết thúc");
        edtKetThuc.setFocusable(false);
        edtKetThuc.setClickable(true);
        edtKetThuc.setText(chuanHoaGio(ktCu, false));
        edtKetThuc.setOnClickListener(v -> moDongHoKeoSo(edtKetThuc, 20, 45));
        box.addView(edtKetThuc);

        new AlertDialog.Builder(this)
                .setTitle("Cập nhật ca ăn #" + id)
                .setView(box)
                .setPositiveButton("Lưu", (d, w) -> {
                    String auth = layAuthHeader();
                    if (TextUtils.isEmpty(auth)) {
                        Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String nmStr = selectedNhaMayId[0];
                    String caStr = edtSoCa.getText().toString().trim();
                    String bd = chuanHoaGio(edtBatDau.getText().toString().trim(), false);
                    String kt = chuanHoaGio(edtKetThuc.getText().toString().trim(), false);

                    int nhaMayId;
                    int soCa;
                    try {
                        nhaMayId = Integer.parseInt(nmStr);
                        soCa = Integer.parseInt(caStr);
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Mã nhà máy hoặc số ca không hợp lệ", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Map<String, Object> body = new HashMap<>();
                    body.put("nha_may_id", nhaMayId);
                    body.put("so_ca", soCa);
                    body.put("gio_bat_dau", bd);
                    body.put("gio_ket_thuc", kt);

                    Log.d(TAG, "PUT /api/admin/shifts/" + id + " body=" + body);
                    giaoDienApi.capNhatCaAn(auth, id, body).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                            if (response.isSuccessful()) {
                                nhaMayIdHienTai = String.valueOf(nhaMayId);
                                capNhatNhanNhaMay();
                                Toast.makeText(QuanLyCaAnActivity.this, "Đã cập nhật ca ăn", Toast.LENGTH_SHORT).show();
                                taiDanhSachCaAn();
                            } else {
                                String err = docErrorBody(response);
                                Log.e(TAG, "PUT /api/admin/shifts " + response.code() + " " + err);
                                String msg = response.code() == 409
                                        ? "Ca ăn hoặc khung giờ đã bị trùng"
                                        : "Lỗi: " + response.code();
                                Toast.makeText(QuanLyCaAnActivity.this, msg, Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                            Log.e(TAG, "PUT /api/admin/shifts failure", t);
                            Toast.makeText(QuanLyCaAnActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void xoaCaAn(String id) {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }
        giaoDienApi.xoaCaAn(auth, id).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(QuanLyCaAnActivity.this, "Đã xóa ca ăn", Toast.LENGTH_SHORT).show();
                    taiDanhSachCaAn();
                } else {
                    Log.e(TAG, "DELETE /api/admin/shifts " + response.code() + " " + docErrorBody(response));
                    Toast.makeText(QuanLyCaAnActivity.this, "Lỗi xóa: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                Log.e(TAG, "DELETE /api/admin/shifts failure", t);
                Toast.makeText(QuanLyCaAnActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String chuanHoaGio(String raw, boolean coGiay) {
        if (TextUtils.isEmpty(raw)) return "";
        String s = raw.trim();
        if (s.matches("^\\d{2}:\\d{2}$")) {
            return coGiay ? s + ":00" : s;
        }
        if (s.matches("^\\d{2}:\\d{2}:\\d{2}$")) {
            return coGiay ? s : s.substring(0, 5);
        }
        return s;
    }

    private JsonArray tachMang(JsonElement root) {
        if (root == null || root.isJsonNull()) return new JsonArray();
        if (root.isJsonArray()) return root.getAsJsonArray();
        if (root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            for (String k : new String[]{"data", "shifts", "ca_an", "factories", "nha_may", "items", "results"}) {
                if (!obj.has(k) || obj.get(k).isJsonNull()) continue;
                JsonElement el = obj.get(k);
                if (el.isJsonArray()) return el.getAsJsonArray();
                if (el.isJsonObject()) {
                    JsonArray inner = tachMang(el);
                    if (!inner.isEmpty()) return inner;
                }
            }
        }
        return new JsonArray();
    }

    private String layChuoi(JsonObject obj, String k1, String k2, String macDinh) {
        if (obj.has(k1) && !obj.get(k1).isJsonNull()) return obj.get(k1).getAsString();
        if (obj.has(k2) && !obj.get(k2).isJsonNull()) return obj.get(k2).getAsString();
        return macDinh;
    }

    private String docErrorBody(Response<?> response) {
        try {
            if (response.errorBody() != null) return response.errorBody().string();
        } catch (Exception ignored) {
        }
        return "";
    }

    private static class FactoryOption {
        final String id;
        final String ma;
        final String ten;
        final String label;

        FactoryOption(String id, String ma, String ten) {
            this.id = id;
            this.ma = ma;
            this.ten = ten;
            this.label = ma + " - " + ten;
        }
    }
}

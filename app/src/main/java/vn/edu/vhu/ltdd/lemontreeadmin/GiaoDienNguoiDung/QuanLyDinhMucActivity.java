package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.app.AlertDialog;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.CauHinhApiClient;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.GiaoDienApi;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class QuanLyDinhMucActivity extends AppCompatActivity {
    private static final String TAG = "DINH_MUC_3_4";
    private static final int MIN_MON_ID = 1;
    private static final int MAX_MON_ID = 25;

    private static class DinhMucItem {
        final JsonObject raw;
        final String nguyenLieu;
        final String trongLuong;

        DinhMucItem(JsonObject raw, String nguyenLieu, String trongLuong) {
            this.raw = raw;
            this.nguyenLieu = nguyenLieu;
            this.trongLuong = trongLuong;
        }
    }

    private GiaoDienApi giaoDienApi;
    private RecyclerView rvDinhMuc;
    private TextView tvTrong;
    private final List<DinhMucItem> danhSachDinhMuc = new ArrayList<>();
    private DinhMucAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quan_ly_dinh_muc);

        giaoDienApi = CauHinhApiClient.getClient(this).create(GiaoDienApi.class);
        rvDinhMuc = findViewById(R.id.rvDinhMuc);
        Button btnQuayLai = findViewById(R.id.btnQuayLaiDinhMuc);
        Button btnThem = findViewById(R.id.btnThemDinhMuc);
        tvTrong = findViewById(R.id.tvTrongDinhMuc);

        rvDinhMuc.setLayoutManager(new GridLayoutManager(this, 2));
        adapter = new DinhMucAdapter(danhSachDinhMuc, item -> hienMenuDinhMuc(item.raw));
        rvDinhMuc.setAdapter(adapter);

        if (btnQuayLai != null) btnQuayLai.setOnClickListener(v -> finish());
        if (btnThem != null) btnThem.setOnClickListener(v -> hienHopThoaiThemDinhMuc());

        capNhatTrangThaiTrong();
        taiDanhSachDinhMuc();
    }

    private void capNhatTrangThaiTrong() {
        if (tvTrong == null) return;
        boolean empty = danhSachDinhMuc.isEmpty();
        tvTrong.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvDinhMuc.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private String layAuthHeader() {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token)) return "";
        return token.startsWith("Bearer ") ? token : "Bearer " + token;
    }

    private void taiDanhSachDinhMuc() {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }
        giaoDienApi.layDanhSachDinhMuc(auth).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    Log.e(TAG, "GET /api/admin/norms " + response.code() + " " + docErrorBody(response));
                    Toast.makeText(QuanLyDinhMucActivity.this, "Lỗi tải định mức: " + response.code(), Toast.LENGTH_SHORT).show();
                    return;
                }
                danhSachDinhMuc.clear();
                JsonArray arr = tachMang(response.body());
                for (JsonElement el : arr) {
                    if (!el.isJsonObject()) continue;
                    JsonObject obj = el.getAsJsonObject();
                    String nguyenLieu = layChuoi(obj, "nguyen_lieu", "ingredient", "");
                    String soGam = layChuoi(obj, "so_gam_moi_suat", "so_luong", "0");
                    String donVi = layChuoi(obj, "don_vi", "unit", "g");
                    danhSachDinhMuc.add(new DinhMucItem(obj, nguyenLieu, soGam + " " + donVi));
                }
                adapter.notifyDataSetChanged();
                capNhatTrangThaiTrong();
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                Log.e(TAG, "GET /api/admin/norms failure", t);
                Toast.makeText(QuanLyDinhMucActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private List<Integer> layDanhSachMonIdHopLe() {
        Set<Integer> ids = new LinkedHashSet<>();
        for (DinhMucItem item : danhSachDinhMuc) {
            String idStr = layChuoi(item.raw, "mon_an_id", "dish_id", "").trim();
            if (TextUtils.isEmpty(idStr)) continue;
            try {
                int id = Integer.parseInt(idStr);
                if (id >= MIN_MON_ID && id <= MAX_MON_ID) ids.add(id);
            } catch (NumberFormatException ignored) {
            }
        }
        if (ids.isEmpty()) {
            for (int i = MIN_MON_ID; i <= MAX_MON_ID; i++) ids.add(i);
        }
        return new ArrayList<>(ids);
    }

    private int goiYMonIdTiepTheo() {
        int maxId = 0;
        for (DinhMucItem item : danhSachDinhMuc) {
            String idStr = layChuoi(item.raw, "mon_an_id", "dish_id", "").trim();
            if (TextUtils.isEmpty(idStr)) continue;
            try {
                int id = Integer.parseInt(idStr);
                if (id >= MIN_MON_ID && id <= MAX_MON_ID && id > maxId) maxId = id;
            } catch (NumberFormatException ignored) {
            }
        }
        int next = maxId > 0 ? maxId + 1 : MIN_MON_ID;
        return Math.min(next, MAX_MON_ID);
    }

    private void hienHopThoaiThemDinhMuc() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        List<Integer> monIds = layDanhSachMonIdHopLe();
        final int[] selectedMonId = {goiYMonIdTiepTheo()};

        Button btnChonMon = new Button(this);
        btnChonMon.setText("Mã món: #" + selectedMonId[0] + " (chọn 1 - 25)");
        btnChonMon.setAllCaps(false);
        btnChonMon.setOnClickListener(v -> {
            String[] labels = new String[monIds.size()];
            for (int i = 0; i < monIds.size(); i++) labels[i] = "Món #" + monIds.get(i);
            new AlertDialog.Builder(this)
                    .setTitle("Chọn mã món ăn (1 - 25)")
                    .setItems(labels, (d, which) -> {
                        selectedMonId[0] = monIds.get(which);
                        btnChonMon.setText("Mã món: #" + selectedMonId[0] + " (chọn 1 - 25)");
                    })
                    .show();
        });
        box.addView(btnChonMon);

        EditText edtNguyenLieu = new EditText(this);
        edtNguyenLieu.setHint("Tên nguyên liệu (VD: Thịt ba rọi)");
        box.addView(edtNguyenLieu);

        EditText edtSoGam = new EditText(this);
        edtSoGam.setHint("Số gam mỗi suất (VD: 150)");
        edtSoGam.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        box.addView(edtSoGam);

        EditText edtDonVi = new EditText(this);
        edtDonVi.setHint("Đơn vị (mặc định: g)");
        edtDonVi.setText("g");
        box.addView(edtDonVi);

        new AlertDialog.Builder(this)
                .setTitle("Thêm định mức nguyên liệu")
                .setView(box)
                .setPositiveButton("Lưu", (d, w) -> {
                    String auth = layAuthHeader();
                    if (TextUtils.isEmpty(auth)) {
                        Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String nl = edtNguyenLieu.getText().toString().trim();
                    String gamStr = edtSoGam.getText().toString().trim();
                    String dv = edtDonVi.getText().toString().trim();
                    if (TextUtils.isEmpty(dv)) dv = "g";

                    if (nl.isEmpty() || gamStr.isEmpty()) {
                        Toast.makeText(this, "Nhập đủ nguyên liệu và số gam", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    int monId = selectedMonId[0];
                    if (monId < MIN_MON_ID || monId > MAX_MON_ID) {
                        Toast.makeText(this, "Mã món ăn chỉ được từ 1 đến 25", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    double soGam;
                    try {
                        soGam = Double.parseDouble(gamStr.replace(",", "."));
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Số gam không hợp lệ", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Map<String, Object> body = new HashMap<>();
                    body.put("mon_an_id", monId);
                    body.put("nguyen_lieu", nl);
                    body.put("so_gam_moi_suat", soGam);
                    body.put("so_luong", soGam);
                    body.put("don_vi", dv);

                    giaoDienApi.taoDinhMuc(auth, body).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                            if (response.isSuccessful()) {
                                Toast.makeText(QuanLyDinhMucActivity.this, "Đã thêm định mức", Toast.LENGTH_SHORT).show();
                                taiDanhSachDinhMuc();
                            } else {
                                Log.e(TAG, "POST /api/admin/norms " + response.code() + " " + docErrorBody(response));
                                Toast.makeText(QuanLyDinhMucActivity.this, "Lỗi: " + response.code(), Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                            Log.e(TAG, "POST /api/admin/norms failure", t);
                            Toast.makeText(QuanLyDinhMucActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void hienMenuDinhMuc(JsonObject item) {
        String monId = layChuoi(item, "mon_an_id", "dish_id", "");
        String nl = layChuoi(item, "nguyen_lieu", "ingredient", "");
        String gamCu = layChuoi(item, "so_gam_moi_suat", "so_luong", "");
        String dvCu = layChuoi(item, "don_vi", "unit", "g");

        new AlertDialog.Builder(this)
                .setTitle(nl)
                .setItems(new String[]{"Cập nhật định mức", "Xóa định mức"}, (d, which) -> {
                    if (which == 0) {
                        hienHopThoaiSuaDinhMuc(monId, nl, gamCu, dvCu);
                    } else {
                        new AlertDialog.Builder(this)
                                .setTitle("Xác nhận xóa")
                                .setMessage("Xóa định mức " + nl + "?")
                                .setPositiveButton("Xóa", (d2, w2) -> xoaDinhMuc(monId, nl))
                                .setNegativeButton("Hủy", null)
                                .show();
                    }
                })
                .show();
    }

    private void xoaDinhMuc(String monId, String nl) {
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }
        giaoDienApi.xoaDinhMuc(auth, monId, encodePath(nl)).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(QuanLyDinhMucActivity.this, "Đã xóa định mức", Toast.LENGTH_SHORT).show();
                    taiDanhSachDinhMuc();
                } else {
                    Log.e(TAG, "DELETE /api/admin/norms " + response.code() + " " + docErrorBody(response));
                    Toast.makeText(QuanLyDinhMucActivity.this, "Lỗi xóa: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                Log.e(TAG, "DELETE /api/admin/norms failure", t);
                Toast.makeText(QuanLyDinhMucActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void hienHopThoaiSuaDinhMuc(String monId, String nl, String gamCu, String dvCu) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        EditText edtGam = new EditText(this);
        edtGam.setHint("Số gam mỗi suất");
        edtGam.setText(gamCu);
        edtGam.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        box.addView(edtGam);

        EditText edtDv = new EditText(this);
        edtDv.setHint("Đơn vị (g)");
        edtDv.setText(TextUtils.isEmpty(dvCu) ? "g" : dvCu);
        box.addView(edtDv);

        new AlertDialog.Builder(this)
                .setTitle("Cập nhật định mức: " + nl)
                .setView(box)
                .setPositiveButton("Lưu", (d, w) -> {
                    String auth = layAuthHeader();
                    if (TextUtils.isEmpty(auth)) {
                        Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    double soGam;
                    try {
                        soGam = Double.parseDouble(edtGam.getText().toString().trim().replace(",", "."));
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Số gam không hợp lệ", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String dv = edtDv.getText().toString().trim();
                    if (TextUtils.isEmpty(dv)) dv = "g";

                    Map<String, Object> body = new HashMap<>();
                    body.put("so_gam_moi_suat", soGam);
                    body.put("so_luong", soGam);
                    body.put("don_vi", dv);

                    giaoDienApi.capNhatDinhMuc(auth, monId, encodePath(nl), body).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                            if (response.isSuccessful()) {
                                Toast.makeText(QuanLyDinhMucActivity.this, "Đã cập nhật định mức", Toast.LENGTH_SHORT).show();
                                taiDanhSachDinhMuc();
                            } else {
                                Log.e(TAG, "PUT /api/admin/norms " + response.code() + " " + docErrorBody(response));
                                Toast.makeText(QuanLyDinhMucActivity.this, "Lỗi: " + response.code(), Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                            Log.e(TAG, "PUT /api/admin/norms failure", t);
                            Toast.makeText(QuanLyDinhMucActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private static class DinhMucAdapter extends RecyclerView.Adapter<DinhMucAdapter.ViewHolder> {
        interface OnItemClick {
            void onClick(DinhMucItem item);
        }

        private final List<DinhMucItem> items;
        private final OnItemClick onItemClick;

        DinhMucAdapter(List<DinhMucItem> items, OnItemClick onItemClick) {
            this.items = items;
            this.onItemClick = onItemClick;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_dinh_muc, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            DinhMucItem item = items.get(position);
            holder.tvTenNguyenLieu.setText(item.nguyenLieu);
            holder.tvTrongLuong.setText(item.trongLuong);
            holder.itemView.setOnClickListener(v -> onItemClick.onClick(item));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            final TextView tvTenNguyenLieu;
            final TextView tvTrongLuong;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvTenNguyenLieu = itemView.findViewById(R.id.tvTenNguyenLieu);
                tvTrongLuong = itemView.findViewById(R.id.tvTrongLuong);
            }
        }
    }

    private String encodePath(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8").replace("+", "%20");
        } catch (Exception e) {
            return Uri.encode(value);
        }
    }

    private JsonArray tachMang(JsonElement root) {
        if (root != null && root.isJsonArray()) return root.getAsJsonArray();
        if (root != null && root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            for (String k : new String[]{"data", "norms", "dinh_muc", "items", "results"}) {
                if (obj.has(k) && obj.get(k).isJsonArray()) return obj.getAsJsonArray(k);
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
}

package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.CauHinhApiClient;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.GiaoDienApi;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MAIN_THONG_BAO";
    private static final String PREF_NAME = "LoginPrefs";
    private static final String PREF_TOKEN = "lemontree_prefs";

    private DrawerLayout drawerLayout;
    private GiaoDienApi giaoDienApi;

    private TextView tvTieuDeThongBao;
    private TextView tvTrongThongBao;
    private Button btnLamMoiThongBao;

    private final List<ThongBaoItem> dsThongBao = new ArrayList<>();
    private ThongBaoAdapter thongBaoAdapter;

    private static class ThongBaoItem {
        final String loai;
        final String noiDung;
        final String thoiGian;
        final int mau;
        final Class<?> manHinhDich;

        ThongBaoItem(String loai, String noiDung, String thoiGian, int mau, Class<?> manHinhDich) {
            this.loai = loai;
            this.noiDung = noiDung;
            this.thoiGian = thoiGian;
            this.mau = mau;
            this.manHinhDich = manHinhDich;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        giaoDienApi = CauHinhApiClient.getClient(this).create(GiaoDienApi.class);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        drawerLayout = findViewById(R.id.drawerLayout);
        View mainContent = findViewById(R.id.mainContent);
        NavigationView navigationView = findViewById(R.id.navigationView);

        if (drawerLayout != null) {
            drawerLayout.setScrimColor(Color.TRANSPARENT);

            ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                    this,
                    drawerLayout,
                    toolbar,
                    android.R.string.ok,
                    android.R.string.cancel
            );
            drawerLayout.addDrawerListener(toggle);
            toggle.syncState();

            if (mainContent != null) {
                drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
                    @Override
                    public void onDrawerSlide(View drawerView, float slideOffset) {
                        mainContent.setTranslationX(drawerView.getWidth() * slideOffset);
                    }
                });
            }
        }

        if (navigationView != null) {
            navigationView.setNavigationItemSelectedListener(item -> {
                int id = item.getItemId();

                if (id == R.id.nav_nha_may) {
                    startActivity(new Intent(MainActivity.this, QuanLyNhaMayActivity.class));
                } else if (id == R.id.nav_tai_khoan) {
                    startActivity(new Intent(MainActivity.this, QuanLyTaiKhoanActivity.class));
                } else if (id == R.id.nav_mon_an) {
                    startActivity(new Intent(MainActivity.this, QuanLyMonAnActivity.class));
                } else if (id == R.id.nav_dinh_muc) {
                    startActivity(new Intent(MainActivity.this, QuanLyDinhMucActivity.class));
                } else if (id == R.id.nav_ca_an) {
                    startActivity(new Intent(MainActivity.this, QuanLyCaAnActivity.class));
                } else if (id == R.id.nav_thuc_don) {
                    startActivity(new Intent(MainActivity.this, QuanLyThucDonActivity.class));
                } else if (id == R.id.nav_tra_cuu_suat_an) {
                    startActivity(new Intent(MainActivity.this, TraCuuSuatAnActivity.class));
                } else if (id == R.id.nav_bao_cao_thong_ke) {
                    startActivity(new Intent(MainActivity.this, BaoCaoThongKeActivity.class));
                } else if (id == R.id.nav_danh_gia) {
                    startActivity(new Intent(MainActivity.this, QuanLyDanhGiaActivity.class));
                } else if (id == R.id.nav_phan_anh) {
                    startActivity(new Intent(MainActivity.this, QuanLyPhanAnhActivity.class));
                } else if (id == R.id.nav_dang_xuat) {
                    logout();
                }

                if (drawerLayout != null) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                }
                return true;
            });
        }

        khoiTaoBangThongBao();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout != null && drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        taiThongBaoMoi();
    }

    private void khoiTaoBangThongBao() {
        tvTieuDeThongBao = findViewById(R.id.tvTieuDeThongBao);
        tvTrongThongBao = findViewById(R.id.tvTrongThongBao);
        btnLamMoiThongBao = findViewById(R.id.btnLamMoiThongBao);
        ListView lvThongBaoMoi = findViewById(R.id.lvThongBaoMoi);

        if (lvThongBaoMoi != null && tvTrongThongBao != null) {
            lvThongBaoMoi.setEmptyView(tvTrongThongBao);
        }

        thongBaoAdapter = new ThongBaoAdapter();
        if (lvThongBaoMoi != null) {
            lvThongBaoMoi.setAdapter(thongBaoAdapter);
            lvThongBaoMoi.setOnItemClickListener((parent, view, position, id) -> {
                if (position >= 0 && position < dsThongBao.size()) {
                    Class<?> dich = dsThongBao.get(position).manHinhDich;
                    if (dich != null) {
                        startActivity(new Intent(MainActivity.this, dich));
                    }
                }
            });
        }

        if (btnLamMoiThongBao != null) {
            btnLamMoiThongBao.setOnClickListener(v -> taiThongBaoMoi());
        }

        taiThongBaoMoi();
    }

    private String layAuthHeader() {
        String token = getSharedPreferences(PREF_TOKEN, MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token)) return "";
        return token.startsWith("Bearer ") ? token : "Bearer " + token;
    }

    private void taiThongBaoMoi() {
        dsThongBao.clear();
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            capNhatTieuDeThongBao();
            thongBaoAdapter.notifyDataSetChanged();
            return;
        }

        if (btnLamMoiThongBao != null) btnLamMoiThongBao.setEnabled(false);

        giaoDienApi.layDanhSachPhanAnh(auth).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call, @NonNull Response<JsonElement> response) {
                if (btnLamMoiThongBao != null) btnLamMoiThongBao.setEnabled(true);
                if (response.isSuccessful() && response.body() != null) {
                    JsonArray arr = tachMang(response.body());
                    for (JsonElement el : arr) {
                        if (!el.isJsonObject()) continue;
                        JsonObject obj = el.getAsJsonObject();

                        String status = layChuoi(obj, "status", "trang_thai", "state").toUpperCase(Locale.ROOT);
                        if (status.contains("DA_GIAI_QUYET") || status.contains("RESOLV") || status.contains("DONE")) {
                            continue;
                        }

                        String nhaMay = layChuoi(obj, "ma_nha_may", "ten_nha_may", "factory_name");
                        String lyDo = layChuoi(obj, "ly_do", "reason", "content", "noi_dung", "mo_ta");
                        String tg = rutGonThoiGian(layChuoi(obj, "created_at", "ngay_tao", "thoi_gian"));

                        StringBuilder nd = new StringBuilder();
                        if (!TextUtils.isEmpty(nhaMay)) nd.append(nhaMay).append(" • ");
                        nd.append(TextUtils.isEmpty(lyDo) ? "Có phản ánh cần kiểm tra" : lyDo);

                        int mau = status.contains("DANG_XU_LY") || status.contains("PROCESS")
                                ? 0xFF0277BD
                                : 0xFFC62828;

                        dsThongBao.add(new ThongBaoItem(
                                "Phản ánh mới",
                                nd.toString(),
                                tg,
                                mau,
                                QuanLyPhanAnhActivity.class
                        ));
                    }
                }
                capNhatTieuDeThongBao();
                thongBaoAdapter.notifyDataSetChanged();
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                if (btnLamMoiThongBao != null) btnLamMoiThongBao.setEnabled(true);
                Log.e(TAG, "Lỗi tải thông báo mới", t);
                capNhatTieuDeThongBao();
                thongBaoAdapter.notifyDataSetChanged();
            }
        });
    }

    private void capNhatTieuDeThongBao() {
        if (tvTieuDeThongBao != null) {
            tvTieuDeThongBao.setText(String.format(Locale.getDefault(), "Thông báo mới (%d)", dsThongBao.size()));
        }
    }

    private String rutGonThoiGian(String raw) {
        if (TextUtils.isEmpty(raw)) return "Vừa xong";
        String s = raw.replace("T", " ").replace("Z", "").trim();
        int dot = s.indexOf('.');
        if (dot > 0) s = s.substring(0, dot);
        return s.length() >= 16 ? s.substring(0, 16) : s;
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

    private String layChuoi(JsonObject obj, String... keys) {
        for (String k : keys) {
            if (obj.has(k) && !obj.get(k).isJsonNull() && obj.get(k).isJsonPrimitive()) {
                return obj.get(k).getAsString();
            }
        }
        return "";
    }

    private void logout() {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        prefs.edit().clear().apply();

        SharedPreferences tokenPrefs = getSharedPreferences(PREF_TOKEN, MODE_PRIVATE);
        tokenPrefs.edit().clear().apply();

        Toast.makeText(this, "Đã đăng xuất", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private class ThongBaoAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return dsThongBao.size();
        }

        @Override
        public Object getItem(int position) {
            return dsThongBao.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View v = convertView;
            if (v == null) {
                v = getLayoutInflater().inflate(R.layout.item_thong_bao_moi, parent, false);
            }

            ThongBaoItem item = dsThongBao.get(position);
            View vVach = v.findViewById(R.id.vVachThongBao);
            TextView tvLoai = v.findViewById(R.id.tvLoaiThongBao);
            TextView tvThoiGian = v.findViewById(R.id.tvThoiGianThongBao);
            TextView tvNoiDung = v.findViewById(R.id.tvNoiDungThongBao);

            if (vVach != null) vVach.setBackgroundColor(item.mau);
            if (tvLoai != null) {
                tvLoai.setText(item.loai);
                tvLoai.setTextColor(item.mau);
            }
            if (tvThoiGian != null) tvThoiGian.setText(item.thoiGian);
            if (tvNoiDung != null) tvNoiDung.setText(item.noiDung);

            return v;
        }
    }
}

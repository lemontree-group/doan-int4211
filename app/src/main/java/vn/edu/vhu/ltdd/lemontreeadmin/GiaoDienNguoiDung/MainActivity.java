package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;

import vn.edu.vhu.ltdd.lemontreeadmin.Adapter.QuanLyThucDonActivity;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class MainActivity extends AppCompatActivity {

    private static final String PREF_NAME = "LoginPrefs";
    private static final String PREF_TOKEN = "lemontree_prefs";
    private DrawerLayout drawerLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        drawerLayout = findViewById(R.id.drawerLayout);
        View mainContent = findViewById(R.id.mainContent);
        NavigationView navigationView = findViewById(R.id.navigationView);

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
                } else if (id == R.id.nav_chot_suat) {
                    startActivity(new Intent(MainActivity.this, ChotSuatActivity.class));
                } else if (id == R.id.nav_thuc_don_tuan) {
                    startActivity(new Intent(MainActivity.this, SoanThucDonTuanActivity.class));
                } else if (id == R.id.nav_phieu_di_cho) {
                    startActivity(new Intent(MainActivity.this, PhieuDiChoActivity.class));
                } else if (id == R.id.nav_bao_cao_cong_no) {
                    startActivity(new Intent(MainActivity.this, BaoCaoCongNoActivity.class));
                } else if (id == R.id.nav_cai_dat_dong_bo) {
                    startActivity(new Intent(MainActivity.this, CaiDatDongBoActivity.class));
                } else if (id == R.id.nav_dang_xuat) {
                    logout();
                }

                drawerLayout.closeDrawer(GravityCompat.START);
                return true;
            });
        }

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
}

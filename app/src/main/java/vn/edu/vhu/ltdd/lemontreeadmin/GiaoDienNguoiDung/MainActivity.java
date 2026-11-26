package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import vn.edu.vhu.ltdd.lemontreeadmin.R;
import androidx.appcompat.app.AppCompatActivity;

import vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung.ChotSuatActivity;
import vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung.LoginActivity;
import vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung.QuanLyMonAnActivity;
import vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung.QuanLyNhaMayActivity;

public class MainActivity extends AppCompatActivity {

    private static final String PREF_NAME = "LoginPrefs";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bindNavigation(R.id.btnChotSuat, ChotSuatActivity.class);
        bindNavigation(R.id.btnQuanLyMonAn, QuanLyMonAnActivity.class);
        bindNavigation(R.id.btnQuanLyNhaMay, QuanLyNhaMayActivity.class);

        View btnLogout = findViewById(R.id.btnLogout);
        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> logout());
        }
    }

    private void bindNavigation(int viewId, Class<?> targetActivity) {
        View view = findViewById(viewId);
        if (view != null) {
            view.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, targetActivity);
                startActivity(intent);
            });
        }
    }

    private void logout() {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        prefs.edit().clear().apply();

        Toast.makeText(this, "Đã đăng xuất", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
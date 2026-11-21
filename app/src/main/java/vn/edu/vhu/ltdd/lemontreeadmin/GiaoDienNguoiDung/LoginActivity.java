package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import vn.edu.vhu.ltdd.lemontreeadmin.MainActivity;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class LoginActivity extends AppCompatActivity {

    private EditText edtUsername, edtPassword;
    private CheckBox chkRemember;
    private Button btnLogin;

    private SharedPreferences sharedPreferences;
    private static final String PREF_NAME = "LoginPrefs";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // 1. Ánh xạ View từ file XML
        edtUsername = findViewById(R.id.edtUsername);
        edtPassword = findViewById(R.id.edtPassword);
        chkRemember = findViewById(R.id.chkRemember);
        btnLogin = findViewById(R.id.btnLogin);

        // 2. Khởi tạo SharedPreferences
        sharedPreferences = getSharedPreferences(PREF_NAME, MODE_PRIVATE);

        // 3. Tải lại thông tin đã lưu trước đó (nếu có check Remember)
        loadSavedCredentials();

        // 4. Xử lý sự kiện bấm nút Đăng nhập
        btnLogin.setOnClickListener(v -> {
            String username = edtUsername.getText().toString().trim();
            String password = edtPassword.getText().toString().trim();

            // Kiểm tra rỗng
            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(LoginActivity.this, "Vui lòng nhập đầy đủ tài khoản và mật khẩu", Toast.LENGTH_SHORT).show();
                return;
            }

            // KIỂM TRA TÀI KHOẢN MẬT KHẨU TẠM THỜI TRONG CODE
            // Bạn có thể đổi lại "admin" và "123456" thành ý muốn của bạn
            if (username.equals("admin") && password.equals("123456")) {
                // Lưu hoặc xóa thông tin tùy thuộc vào CheckBox Ghi nhớ
                saveCredentials(username, password, chkRemember.isChecked());

                Toast.makeText(LoginActivity.this, "Đăng nhập thành công!", Toast.LENGTH_SHORT).show();

                // Chuyển sang màn hình chính (MainActivity)
                Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                startActivity(intent);
                finish(); // Đóng màn hình đăng nhập để không quay lại được khi bấm nút Back
            } else {
                Toast.makeText(LoginActivity.this, "Sai tài khoản hoặc mật khẩu!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveCredentials(String username, String password, boolean isRemember) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        if (isRemember) {
            editor.putString("username", username);
            editor.putString("password", password);
            editor.putBoolean("remember", true);
        } else {
            editor.clear(); // Xóa nếu không chọn ghi nhớ
        }
        editor.apply();
    }

    private void loadSavedCredentials() {
        boolean isRemember = sharedPreferences.getBoolean("remember", false);
        if (isRemember) {
            String savedUser = sharedPreferences.getString("username", "");
            String savedPass = sharedPreferences.getString("password", "");

            edtUsername.setText(savedUser);
            edtPassword.setText(savedPass);
            chkRemember.setChecked(true);
        }
    }
}
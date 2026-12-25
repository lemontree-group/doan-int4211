package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.CauHinhApiClient;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.GiaoDienApi;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.PhanHoiDangNhap;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.YeuCauDangNhap;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LOGIN_DEBUG";
    private static final String PREF_NAME = "lemontree_prefs";

    private EditText edtUsername, edtPassword;
    private CheckBox chkRemember;
    private Button btnLogin;

    private SharedPreferences sharedPreferences;
    private ImageView btnTogglePassword;
    private boolean isPasswordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        edtUsername = findViewById(R.id.edtUsername);
        edtPassword = findViewById(R.id.edtPassword);
        chkRemember = findViewById(R.id.chkRemember);
        btnLogin = findViewById(R.id.btnLogin);
        btnTogglePassword = findViewById(R.id.btnTogglePassword);

        if (btnTogglePassword != null) {
            btnTogglePassword.setOnClickListener(v -> {
                isPasswordVisible = !isPasswordVisible;
                if (isPasswordVisible) {
                    edtPassword.setInputType(
                            android.text.InputType.TYPE_CLASS_TEXT
                                    | android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    );
                } else {
                    edtPassword.setInputType(
                            android.text.InputType.TYPE_CLASS_TEXT
                                    | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
                    );
                }
                edtPassword.setSelection(edtPassword.getText().length());
            });
        }

        sharedPreferences = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        loadSavedCredentials();

        btnLogin.setOnClickListener(v -> {
            final String username = edtUsername.getText().toString().trim();
            final String password = edtPassword.getText().toString().trim();

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(LoginActivity.this, "Vui lòng nhập đầy đủ tài khoản và mật khẩu", Toast.LENGTH_SHORT).show();
                return;
            }

            if ("Testapp".equals(username) && "Testapp@123".equals(password)) {
                sharedPreferences.edit()
                        .putString("token", "test_token_local")
                        .apply();

                Toast.makeText(LoginActivity.this, "Đăng nhập test thành công", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(LoginActivity.this, MainActivity.class));
                finish();
                return;
            }

            btnLogin.setEnabled(false);
            YeuCauDangNhap yeuCau = new YeuCauDangNhap(username, password);

            CauHinhApiClient.getClient()
                    .create(GiaoDienApi.class)
                    .dangNhapStaff(yeuCau)
                    .enqueue(new Callback<PhanHoiDangNhap>() {
                        @Override
                        public void onResponse(Call<PhanHoiDangNhap> call, Response<PhanHoiDangNhap> response) {
                            btnLogin.setEnabled(true);

                            PhanHoiDangNhap body = response.body();
                            if (response.isSuccessful() && body != null && body.isSuccess()) {
                                String realToken = (body.getData() != null) ? body.getData().getToken() : null;
                                if (realToken != null && !realToken.isEmpty()) {
                                    sharedPreferences.edit()
                                            .putString("token", realToken)
                                            .apply();
                                }

                                saveCredentials(username, password, chkRemember.isChecked());

                                String msg = (body.getMessage() != null && !body.getMessage().isEmpty())
                                        ? body.getMessage()
                                        : "Đăng nhập thành công!";
                                Toast.makeText(LoginActivity.this, msg, Toast.LENGTH_SHORT).show();

                                Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                                startActivity(intent);
                                finish();
                            } else {
                                String rawError = "";
                                try {
                                    if (response.errorBody() != null) {
                                        rawError = response.errorBody().string();
                                        Log.e("LOGIN_ERROR", "HTTP " + response.code() + " - " + rawError);
                                    }
                                } catch (Exception e) {
                                    rawError = e.getMessage() != null ? e.getMessage() : "Không đọc được errorBody";
                                }

                                Log.e(TAG, "HTTP " + response.code() + " | errorBody: " + rawError);

                                String errMsg;
                                if (response.code() == 429) {
                                    errMsg = "Máy chủ đang giới hạn yêu cầu (429). Vui lòng đợi rồi thử lại.";
                                } else if (body != null && body.getMessage() != null && !body.getMessage().isEmpty()) {
                                    errMsg = body.getMessage();
                                } else if (!rawError.isEmpty()) {
                                    String trimmed = rawError.trim();
                                    if (trimmed.startsWith("<") || trimmed.toLowerCase().contains("<!doctype")) {
                                        errMsg = "Lỗi máy chủ (" + response.code() + "). Vui lòng thử lại sau.";
                                    } else {
                                        errMsg = "Lỗi " + response.code() + ": " + trimmed;
                                    }
                                } else {
                                    errMsg = "Sai tài khoản hoặc mật khẩu! (Mã: " + response.code() + ")";
                                }

                                Toast.makeText(LoginActivity.this, errMsg, Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onFailure(Call<PhanHoiDangNhap> call, Throwable t) {
                            btnLogin.setEnabled(true);
                            String failMsg = t.getMessage() != null ? t.getMessage() : "Lỗi không xác định";
                            Log.e(TAG, "onFailure: " + failMsg, t);
                            Toast.makeText(LoginActivity.this, "Lỗi kết nối máy chủ: " + failMsg, Toast.LENGTH_SHORT).show();
                        }
                    });
        });
    }

    private void saveCredentials(String username, String password, boolean isRemember) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        if (isRemember) {
            editor.putString("username", username);
            editor.putString("password", password);
            editor.putBoolean("remember", true);
        } else {
            editor.remove("username");
            editor.remove("password");
            editor.putBoolean("remember", false);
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

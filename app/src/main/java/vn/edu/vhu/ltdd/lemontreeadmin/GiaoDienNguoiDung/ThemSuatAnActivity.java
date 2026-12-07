package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.CauHinhApiClient;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.GiaoDienApi;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.PhanHoiSuatAn;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.YeuCauTaoSuatAn;
import vn.edu.vhu.ltdd.lemontreeadmin.R;
import vn.edu.vhu.ltdd.lemontreeadmin.TienIch.QuanLyToken;

public class ThemSuatAnActivity extends AppCompatActivity {

    private static final String TAG = "LemonTree_THEM_SUAT_AN";
    private static final String KEY_TEN = "key_ten_suat";
    private static final String KEY_GIA = "key_gia_tien";
    private static final String KEY_MO_TA = "key_mo_ta";
    private static final String KEY_ANH = "key_anh_url";
    private static final String KEY_PHUC_VU = "key_dang_phuc_vu";

    private TextInputLayout tilTenSuat, tilGiaTien, tilMoTa;
    private TextInputEditText edtTenSuat, edtGiaTien, edtMoTa, edtAnhUrl;
    private MaterialSwitch swDangPhucVu;
    private TextView tvTrangThaiLoi;
    private ProgressBar progressBar;
    private Button btnLuuSuatAn, btnThuLai;

    private GiaoDienApi giaoDienApi;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_them_suat_an);

        tilTenSuat = findViewById(R.id.tilTenSuat);
        tilGiaTien = findViewById(R.id.tilGiaTien);
        tilMoTa = findViewById(R.id.tilMoTa);
        edtTenSuat = findViewById(R.id.edtTenSuat);
        edtGiaTien = findViewById(R.id.edtGiaTien);
        edtMoTa = findViewById(R.id.edtMoTa);
        edtAnhUrl = findViewById(R.id.edtAnhUrl);
        swDangPhucVu = findViewById(R.id.swDangPhucVu);
        tvTrangThaiLoi = findViewById(R.id.tvTrangThaiLoi);
        progressBar = findViewById(R.id.progressBar);
        btnLuuSuatAn = findViewById(R.id.btnLuuSuatAn);
        btnThuLai = findViewById(R.id.btnThuLai);

        giaoDienApi = CauHinhApiClient.getClient().create(GiaoDienApi.class);

        if (savedInstanceState != null) {
            edtTenSuat.setText(savedInstanceState.getString(KEY_TEN, ""));
            edtGiaTien.setText(savedInstanceState.getString(KEY_GIA, ""));
            edtMoTa.setText(savedInstanceState.getString(KEY_MO_TA, ""));
            edtAnhUrl.setText(savedInstanceState.getString(KEY_ANH, ""));
            swDangPhucVu.setChecked(savedInstanceState.getBoolean(KEY_PHUC_VU, true));
        }

        btnLuuSuatAn.setOnClickListener(v -> validateVaGui());
        btnThuLai.setOnClickListener(v -> validateVaGui());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_TEN, layText(edtTenSuat));
        outState.putString(KEY_GIA, layText(edtGiaTien));
        outState.putString(KEY_MO_TA, layText(edtMoTa));
        outState.putString(KEY_ANH, layText(edtAnhUrl));
        outState.putBoolean(KEY_PHUC_VU, swDangPhucVu.isChecked());
    }

    private void validateVaGui() {
        tilTenSuat.setError(null);
        tilGiaTien.setError(null);
        tilMoTa.setError(null);

        String ten = layText(edtTenSuat);
        String giaStr = layText(edtGiaTien);
        String moTa = layText(edtMoTa);
        String anhUrl = layText(edtAnhUrl);
        boolean dangPhucVu = swDangPhucVu.isChecked();

        boolean hopLe = true;
        if (TextUtils.isEmpty(ten)) {
            tilTenSuat.setError("Vui lòng nhập tên suất ăn");
            hopLe = false;
        }

        int giaTien = 0;
        if (TextUtils.isEmpty(giaStr)) {
            tilGiaTien.setError("Vui lòng nhập giá tiền");
            hopLe = false;
        } else {
            try {
                giaTien = Integer.parseInt(giaStr);
                if (giaTien <= 0) {
                    tilGiaTien.setError("Giá tiền phải lớn hơn 0");
                    hopLe = false;
                }
            } catch (NumberFormatException e) {
                tilGiaTien.setError("Giá tiền không hợp lệ");
                hopLe = false;
            }
        }

        if (TextUtils.isEmpty(moTa)) {
            tilMoTa.setError("Vui lòng nhập mô tả / món ăn");
            hopLe = false;
        }

        if (!hopLe) return;

        // Dùng QuanLyToken có sẵn trong package TienIch (đổi tên hàm nếu class của bạn đặt tên khác)
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "");
        if (TextUtils.isEmpty(token)) {
            hienThiLoi("Chưa có token đăng nhập, vui lòng đăng nhập lại.");
            return;
        }

        String authHeader = token.startsWith("Bearer ") ? token : "Bearer " + token;
        setDangTai(true);
        YeuCauTaoSuatAn yeuCau = new YeuCauTaoSuatAn(ten, giaTien, moTa, anhUrl, dangPhucVu);

        giaoDienApi.taoSuatAn(authHeader, yeuCau).enqueue(new Callback<PhanHoiSuatAn>() {
            @Override
            public void onResponse(@NonNull Call<PhanHoiSuatAn> call, @NonNull Response<PhanHoiSuatAn> response) {
                setDangTai(false);
                if (response.isSuccessful() && response.body() != null) {
                    Log.d(TAG, "Tao thanh cong, ma=" + response.body().getId());
                    Toast.makeText(ThemSuatAnActivity.this, "Đã thêm suất ăn mới", Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK, new Intent());
                    finish();
                } else {
                    Log.e(TAG, "Loi HTTP: " + response.code());
                    hienThiLoi("Không thể thêm suất ăn (Mã lỗi: " + response.code() + ").");
                }
            }

            @Override
            public void onFailure(@NonNull Call<PhanHoiSuatAn> call, @NonNull Throwable t) {
                setDangTai(false);
                Log.e(TAG, "Loi ket noi API", t);
                hienThiLoi("Lỗi kết nối tới máy chủ. Vui lòng thử lại.");
            }
        });
    }

    private void setDangTai(boolean dangTai) {
        progressBar.setVisibility(dangTai ? View.VISIBLE : View.GONE);
        btnLuuSuatAn.setEnabled(!dangTai);
        if (dangTai) {
            tvTrangThaiLoi.setVisibility(View.GONE);
            btnThuLai.setVisibility(View.GONE);
        }
    }

    private void hienThiLoi(String thongBao) {
        tvTrangThaiLoi.setText(thongBao);
        tvTrangThaiLoi.setVisibility(View.VISIBLE);
        btnThuLai.setVisibility(View.VISIBLE);
    }

    private String layText(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }
}
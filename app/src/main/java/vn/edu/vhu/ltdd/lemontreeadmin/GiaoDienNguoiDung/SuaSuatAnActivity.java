package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.CauHinhApiClient;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.GiaoDienApi;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.PhanHoiSuatAn;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.YeuCauCapNhatSuatAn;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class SuaSuatAnActivity extends AppCompatActivity {

    public static final String EXTRA_MA_SUAT_AN = "extra_ma_suat_an";
    public static final String EXTRA_TEN_SUAT_AN = "extra_ten_suat_an";
    public static final String EXTRA_GIA_TIEN = "extra_gia_tien";

    private static final String TAG = "LemonTree_SUA_SUAT_AN";
    private static final String KEY_TEN_MOI = "key_ten_moi";
    private static final String KEY_GIA_MOI = "key_gia_moi";

    private TextInputLayout tilTenSuatMoi, tilGiaTienMoi;
    private TextInputEditText edtTenSuatMoi, edtGiaTienMoi;
    private TextView tvLoiCapNhat;
    private ProgressBar progressCapNhat;
    private Button btnCapNhatSuatAn, btnThuLaiCapNhat;

    private GiaoDienApi giaoDienApi;
    private int maSuatAn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sua_suat_an);

        tilTenSuatMoi = findViewById(R.id.tilTenSuatMoi);
        tilGiaTienMoi = findViewById(R.id.tilGiaTienMoi);
        edtTenSuatMoi = findViewById(R.id.edtTenSuatMoi);
        edtGiaTienMoi = findViewById(R.id.edtGiaTienMoi);
        tvLoiCapNhat = findViewById(R.id.tvLoiCapNhat);
        progressCapNhat = findViewById(R.id.progressCapNhat);
        btnCapNhatSuatAn = findViewById(R.id.btnCapNhatSuatAn);
        btnThuLaiCapNhat = findViewById(R.id.btnThuLaiCapNhat);

        giaoDienApi = CauHinhApiClient.getClient().create(GiaoDienApi.class);

        Intent intent = getIntent();
        maSuatAn = intent.getIntExtra(EXTRA_MA_SUAT_AN, -1);
        String tenHienTai = intent.getStringExtra(EXTRA_TEN_SUAT_AN);
        int giaHienTai = intent.getIntExtra(EXTRA_GIA_TIEN, 0);

        if (savedInstanceState != null) {
            edtTenSuatMoi.setText(savedInstanceState.getString(KEY_TEN_MOI, ""));
            edtGiaTienMoi.setText(savedInstanceState.getString(KEY_GIA_MOI, ""));
        } else {
            if (tenHienTai != null) {
                edtTenSuatMoi.setText(tenHienTai);
            }
            if (giaHienTai > 0) {
                edtGiaTienMoi.setText(String.valueOf(giaHienTai));
            }
        }

        btnCapNhatSuatAn.setOnClickListener(v -> xacNhanTruocKhiLuu());
        btnThuLaiCapNhat.setOnClickListener(v -> xacNhanTruocKhiLuu());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_TEN_MOI, layChuoi(edtTenSuatMoi));
        outState.putString(KEY_GIA_MOI, layChuoi(edtGiaTienMoi));
    }

    private void xacNhanTruocKhiLuu() {
        tilTenSuatMoi.setError(null);
        tilGiaTienMoi.setError(null);

        if (maSuatAn <= 0) {
            hienThiLoi("Không tìm thấy mã suất ăn cần cập nhật.");
            return;
        }

        String tenMoi = layChuoi(edtTenSuatMoi);
        String giaStr = layChuoi(edtGiaTienMoi);

        boolean hopLe = true;
        if (TextUtils.isEmpty(tenMoi)) {
            tilTenSuatMoi.setError("Vui lòng nhập tên suất ăn mới");
            hopLe = false;
        }

        int giaMoi = 0;
        if (TextUtils.isEmpty(giaStr)) {
            tilGiaTienMoi.setError("Vui lòng nhập giá tiền mới");
            hopLe = false;
        } else {
            try {
                giaMoi = Integer.parseInt(giaStr);
                if (giaMoi <= 0) {
                    tilGiaTienMoi.setError("Giá tiền phải lớn hơn 0");
                    hopLe = false;
                }
            } catch (NumberFormatException e) {
                tilGiaTienMoi.setError("Giá tiền không hợp lệ");
                hopLe = false;
            }
        }

        if (!hopLe) return;

        final int giaChot = giaMoi;
        new AlertDialog.Builder(this)
                .setTitle("Xác nhận cập nhật")
                .setMessage("Cập nhật suất ăn thành \"" + tenMoi + "\" với giá " + giaChot + " VNĐ?")
                .setPositiveButton("Đồng ý", (dialog, which) -> guiCapNhatLenServer(tenMoi, giaChot))
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void guiCapNhatLenServer(String tenMoi, int giaMoi) {
        SharedPreferences prefs = getSharedPreferences("lemontree_prefs", MODE_PRIVATE);
        String token = prefs.getString("token", "");
        if (TextUtils.isEmpty(token)) {
            hienThiLoi("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại.");
            return;
        }

        setDangTai(true);
        YeuCauCapNhatSuatAn body = new YeuCauCapNhatSuatAn(tenMoi, giaMoi);

        giaoDienApi.capNhatSuatAn("Bearer " + token, maSuatAn, body).enqueue(new Callback<PhanHoiSuatAn>() {
            @Override
            public void onResponse(@NonNull Call<PhanHoiSuatAn> call, @NonNull Response<PhanHoiSuatAn> response) {
                setDangTai(false);
                if (response.isSuccessful() && response.body() != null) {
                    Log.d(TAG, "Cap nhat suat an thanh cong id=" + maSuatAn);
                    Toast.makeText(SuaSuatAnActivity.this, "Đã cập nhật suất ăn", Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK, new Intent());
                    finish();
                } else {
                    Log.e(TAG, "HTTP " + response.code());
                    hienThiLoi("Cập nhật thất bại (Mã lỗi: " + response.code() + ").");
                }
            }

            @Override
            public void onFailure(@NonNull Call<PhanHoiSuatAn> call, @NonNull Throwable t) {
                setDangTai(false);
                Log.e(TAG, "Loi mang khi cap nhat suat an", t);
                hienThiLoi("Lỗi kết nối mạng. Vui lòng thử lại.");
            }
        });
    }

    private void setDangTai(boolean dangTai) {
        progressCapNhat.setVisibility(dangTai ? View.VISIBLE : View.GONE);
        btnCapNhatSuatAn.setEnabled(!dangTai);
        if (dangTai) {
            tvLoiCapNhat.setVisibility(View.GONE);
            btnThuLaiCapNhat.setVisibility(View.GONE);
        }
    }

    private void hienThiLoi(String loi) {
        tvLoiCapNhat.setText(loi);
        tvLoiCapNhat.setVisibility(View.VISIBLE);
        btnThuLaiCapNhat.setVisibility(View.VISIBLE);
    }

    private String layChuoi(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }
}
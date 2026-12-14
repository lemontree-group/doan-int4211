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

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.CauHinhApiClient;
import vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang.GiaoDienApi;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.PhanHoiSuatAn;
import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.YeuCauTaoSuatAn;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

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

        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token)) {
            hienThiLoi("Chưa có token đăng nhập, vui lòng đăng nhập lại.");
            return;
        }

        if ("test_token_local".equals(token)) {
            Toast.makeText(this, "Đã thêm suất ăn mới (chế độ test)", Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK, new Intent());
            finish();
            return;
        }

        YeuCauTaoSuatAn yeuCau = taoYeuCauAnToan(ten, giaTien, moTa, anhUrl, dangPhucVu);
        if (yeuCau == null) {
            hienThiLoi("Không khởi tạo được dữ liệu gửi lên máy chủ.");
            return;
        }

        String authHeader = token.startsWith("Bearer ") ? token : "Bearer " + token;
        setDangTai(true);

        giaoDienApi.taoSuatAn(authHeader, yeuCau).enqueue(new Callback<PhanHoiSuatAn>() {
            @Override
            public void onResponse(@NonNull Call<PhanHoiSuatAn> call, @NonNull Response<PhanHoiSuatAn> response) {
                setDangTai(false);
                if (response.isSuccessful() && response.body() != null) {
                    Log.d(TAG, "Tao thanh cong");
                    Toast.makeText(ThemSuatAnActivity.this, "Đã thêm suất ăn mới", Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK, new Intent());
                    finish();
                } else {
                    String errBody = "";
                    try {
                        if (response.errorBody() != null) {
                            errBody = response.errorBody().string();
                        }
                    } catch (Exception ignored) {
                    }
                    Log.e(TAG, "Loi HTTP: " + response.code() + " | " + errBody);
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

    private YeuCauTaoSuatAn taoYeuCauAnToan(String ten, int giaTien, String moTa, String anhUrl, boolean dangPhucVu) {
        try {
            Constructor<?>[] ctors = YeuCauTaoSuatAn.class.getDeclaredConstructors();
            for (Constructor<?> ctor : ctors) {
                ctor.setAccessible(true);
                if (ctor.getParameterTypes().length == 0) {
                    Object obj = ctor.newInstance();
                    ganGiaTriChoDoiTuong(obj, ten, giaTien, moTa, anhUrl, dangPhucVu);
                    return (YeuCauTaoSuatAn) obj;
                }
            }

            for (Constructor<?> ctor : ctors) {
                ctor.setAccessible(true);
                Class<?>[] types = ctor.getParameterTypes();
                Object[] args = new Object[types.length];
                int strIdx = 0;
                String[] strVals = {ten, moTa, anhUrl, ten};
                for (int i = 0; i < types.length; i++) {
                    Class<?> t = types[i];
                    if (t == String.class) {
                        args[i] = strIdx < strVals.length ? strVals[strIdx++] : "";
                    } else if (t == int.class || t == Integer.class) {
                        args[i] = giaTien;
                    } else if (t == long.class || t == Long.class) {
                        args[i] = (long) giaTien;
                    } else if (t == double.class || t == Double.class) {
                        args[i] = (double) giaTien;
                    } else if (t == boolean.class || t == Boolean.class) {
                        args[i] = dangPhucVu;
                    } else {
                        args[i] = null;
                    }
                }
                Object obj = ctor.newInstance(args);
                ganGiaTriChoDoiTuong(obj, ten, giaTien, moTa, anhUrl, dangPhucVu);
                return (YeuCauTaoSuatAn) obj;
            }
        } catch (Exception e) {
            Log.e(TAG, "Loi tao YeuCauTaoSuatAn", e);
        }
        return null;
    }

    private void ganGiaTriChoDoiTuong(Object obj, String ten, int giaTien, String moTa, String anhUrl, boolean dangPhucVu) {
        for (Field f : obj.getClass().getDeclaredFields()) {
            f.setAccessible(true);
            String name = f.getName().toLowerCase();
            Class<?> t = f.getType();
            try {
                if (t == String.class) {
                    if (name.contains("ten") || name.contains("name") || name.contains("title")) {
                        f.set(obj, ten);
                    } else if (name.contains("mota") || name.contains("desc") || name.contains("mon")) {
                        f.set(obj, moTa);
                    } else if (name.contains("anh") || name.contains("img") || name.contains("url") || name.contains("image")) {
                        f.set(obj, anhUrl);
                    }
                } else if (t == int.class || t == Integer.class) {
                    if (name.contains("gia") || name.contains("price")) {
                        f.set(obj, giaTien);
                    }
                } else if (t == long.class || t == Long.class) {
                    if (name.contains("gia") || name.contains("price")) {
                        f.set(obj, (long) giaTien);
                    }
                } else if (t == double.class || t == Double.class) {
                    if (name.contains("gia") || name.contains("price")) {
                        f.set(obj, (double) giaTien);
                    }
                } else if (t == boolean.class || t == Boolean.class) {
                    if (name.contains("phucvu") || name.contains("available") || name.contains("active") || name.contains("trangthai")) {
                        f.set(obj, dangPhucVu);
                    }
                }
            } catch (Exception ignored) {
            }
        }

        for (Method m : obj.getClass().getDeclaredMethods()) {
            if (!m.getName().startsWith("set") || m.getParameterCount() != 1) continue;
            m.setAccessible(true);
            String name = m.getName().toLowerCase();
            Class<?> t = m.getParameterTypes()[0];
            try {
                if (t == String.class) {
                    if (name.contains("ten") || name.contains("name") || name.contains("title")) {
                        m.invoke(obj, ten);
                    } else if (name.contains("mota") || name.contains("desc") || name.contains("mon")) {
                        m.invoke(obj, moTa);
                    } else if (name.contains("anh") || name.contains("img") || name.contains("url") || name.contains("image")) {
                        m.invoke(obj, anhUrl);
                    }
                } else if (t == int.class || t == Integer.class) {
                    if (name.contains("gia") || name.contains("price")) {
                        m.invoke(obj, giaTien);
                    }
                } else if (t == double.class || t == Double.class) {
                    if (name.contains("gia") || name.contains("price")) {
                        m.invoke(obj, (double) giaTien);
                    }
                } else if (t == boolean.class || t == Boolean.class) {
                    if (name.contains("phucvu") || name.contains("available") || name.contains("active") || name.contains("trangthai")) {
                        m.invoke(obj, dangPhucVu);
                    }
                }
            } catch (Exception ignored) {
            }
        }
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
package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.Manifest;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.EnumMap;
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

public class TraCuuSuatAnActivity extends AppCompatActivity {
    private static final String TAG = "RECEIPT_3_7";
    private static final String PREF_LICH_SU_PHIEU = "receipt_lookup_history";
    private static final int MAX_LICH_SU = 25;

    private GiaoDienApi giaoDienApi;
    private EditText edtMaPhieu;
    private TextView tvKetQuaPhieu;
    private LinearLayout layoutLichSuPhieu;
    private Button btnQuetQr;
    private Button btnTaiAnhQr;
    private Button btnTraCuu;
    private Button btnXacNhan;
    private Button btnDieuChinh;

    private String phieuIdHienTai = "";
    private String maPhieuHienTai = "";
    private boolean moBangSauKhiTraCuu = false;
    private AlertDialog bangThongTinDialog;

    private final List<JsonObject> danhSachLichSu = new ArrayList<>();

    private final ActivityResultLauncher<ScanOptions> qrScanLauncher =
            registerForActivityResult(new ScanContract(), result -> {
                if (result == null || result.getContents() == null) {
                    Toast.makeText(this, "Đã hủy quét QR", Toast.LENGTH_SHORT).show();
                    return;
                }
                String noiDung = result.getContents().trim();
                if (TextUtils.isEmpty(noiDung)) return;
                if (edtMaPhieu != null) {
                    edtMaPhieu.setText(noiDung);
                }
                moBangSauKhiTraCuu = true;
                traCuuPhieu();
            });

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    moCameraQuetQr();
                } else {
                    Toast.makeText(this, "Cần cấp quyền Camera để quét QR", Toast.LENGTH_LONG).show();
                }
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> pickVisualMediaLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::xuLyAnhQrChon);

    private final ActivityResultLauncher<String> getContentImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::xuLyAnhQrChon);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tra_cuu_suat_an);

        giaoDienApi = CauHinhApiClient.getClient(this).create(GiaoDienApi.class);
        edtMaPhieu = findViewById(R.id.edtMaPhieu);
        tvKetQuaPhieu = findViewById(R.id.tvKetQuaPhieu);
        layoutLichSuPhieu = findViewById(R.id.layoutLichSuPhieu);

        Button btnQuayLai = findViewById(R.id.btnQuayLaiPhieu);
        btnQuetQr = findViewById(R.id.btnQuetQrPhieu);
        btnTaiAnhQr = findViewById(R.id.btnTaiAnhQrPhieu);
        btnTraCuu = findViewById(R.id.btnTraCuuPhieu);
        btnXacNhan = findViewById(R.id.btnXacNhanNhanSuat);
        btnDieuChinh = findViewById(R.id.btnDieuChinhNhanNham);

        if (btnQuayLai != null) btnQuayLai.setOnClickListener(v -> finish());
        if (btnQuetQr != null) btnQuetQr.setOnClickListener(v -> kiemTraQuyenVaQuetQr());
        if (btnTaiAnhQr != null) btnTaiAnhQr.setOnClickListener(v -> moKhoAnhQr());
        if (btnTraCuu != null) btnTraCuu.setOnClickListener(v -> {
            moBangSauKhiTraCuu = false;
            traCuuPhieu();
        });
        if (btnXacNhan != null) btnXacNhan.setOnClickListener(v -> xacNhanNhanSuat());
        if (btnDieuChinh != null) btnDieuChinh.setOnClickListener(v -> hienHopThoaiDieuChinh());

        capNhatTrangThaiNutTheoQuyen(false);
        taiLichSuPhieu();
        renderLichSuPhieu();
    }

    private void kiemTraQuyenVaQuetQr() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            moCameraQuetQr();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void moCameraQuetQr() {
        ScanOptions options = new ScanOptions();
        options.setCaptureActivity(QrScannerActivity.class);
        options.setDesiredBarcodeFormats(ScanOptions.QR_CODE);
        options.setPrompt("Đưa mã QR phiếu suất ăn vào khung");
        options.setBeepEnabled(true);
        options.setOrientationLocked(false);
        qrScanLauncher.launch(options);
    }

    private void moKhoAnhQr() {
        try {
            pickVisualMediaLauncher.launch(
                    new PickVisualMediaRequest.Builder()
                            .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                            .build()
            );
        } catch (Exception e) {
            getContentImageLauncher.launch("image/*");
        }
    }

    private void xuLyAnhQrChon(Uri uri) {
        if (uri == null) return;
        try {
            Bitmap bitmap = decodeBitmapAnToan(uri, 1280);
            if (bitmap == null) {
                Toast.makeText(this, "Không đọc được ảnh", Toast.LENGTH_SHORT).show();
                return;
            }

            int w = bitmap.getWidth();
            int h = bitmap.getHeight();
            int[] pixels = new int[w * h];
            bitmap.getPixels(pixels, 0, w, 0, 0, w, h);

            LuminanceSource source = new RGBLuminanceSource(w, h, pixels);
            Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
            hints.put(DecodeHintType.POSSIBLE_FORMATS, Collections.singletonList(BarcodeFormat.QR_CODE));
            hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);

            Result res = null;
            try {
                res = new QRCodeReader().decode(
                        new BinaryBitmap(new HybridBinarizer(source)), hints);
            } catch (Exception ignored) {
                try {
                    res = new QRCodeReader().decode(
                            new BinaryBitmap(new GlobalHistogramBinarizer(source)), hints);
                } catch (Exception ignoredToo) {
                    res = null;
                }
            }

            String noiDung = res != null ? res.getText() : null;
            if (TextUtils.isEmpty(noiDung)) {
                Toast.makeText(this, "Không tìm thấy mã QR trong ảnh", Toast.LENGTH_SHORT).show();
                return;
            }

            if (edtMaPhieu != null) {
                edtMaPhieu.setText(noiDung.trim());
            }
            moBangSauKhiTraCuu = true;
            traCuuPhieu();
        } catch (Exception e) {
            Log.e(TAG, "Lỗi đọc QR từ ảnh", e);
            Toast.makeText(this, "Không tìm thấy mã QR trong ảnh", Toast.LENGTH_SHORT).show();
        }
    }

    private Bitmap decodeBitmapAnToan(Uri uri, int maxSide) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream is = getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(is, null, bounds);
        }
        int sample = 1;
        while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = Math.max(1, sample);
        try (InputStream is = getContentResolver().openInputStream(uri)) {
            return BitmapFactory.decodeStream(is, null, opts);
        }
    }

    private String layAuthHeader() {
        String token = getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("token", "").trim();
        if (TextUtils.isEmpty(token)) return "";
        return token.startsWith("Bearer ") ? token : "Bearer " + token;
    }

    private String layVaiTro() {
        return getSharedPreferences("lemontree_prefs", MODE_PRIVATE).getString("role", "").trim().toUpperCase();
    }

    private boolean isNhanVienCanTin() {
        String role = layVaiTro();
        return "STAFF".equals(role)
                || "NHAN_VIEN_CAN_TIN".equals(role)
                || "CANTEEN_STAFF".equals(role);
    }

    private boolean isQuanLyNhaMay() {
        String role = layVaiTro();
        return "MANAGER".equals(role)
                || "QUAN_LY_NHA_MAY".equals(role)
                || "FACTORY_MANAGER".equals(role)
                || "ADMIN".equals(role);
    }

    private void capNhatTrangThaiNutTheoQuyen(boolean coPhieu) {
        boolean coToken = !TextUtils.isEmpty(layAuthHeader());
        if (btnXacNhan != null) {
            btnXacNhan.setEnabled(coPhieu && coToken && isNhanVienCanTin());
        }
        if (btnDieuChinh != null) {
            btnDieuChinh.setEnabled(coPhieu && coToken && isQuanLyNhaMay());
        }
    }

    private void setLoading(boolean loading) {
        if (btnTraCuu != null) btnTraCuu.setEnabled(!loading);
        if (btnQuetQr != null) btnQuetQr.setEnabled(!loading);
        if (btnTaiAnhQr != null) btnTaiAnhQr.setEnabled(!loading);
        if (loading) {
            if (btnXacNhan != null) btnXacNhan.setEnabled(false);
            if (btnDieuChinh != null) btnDieuChinh.setEnabled(false);
        } else {
            capNhatTrangThaiNutTheoQuyen(!TextUtils.isEmpty(phieuIdHienTai));
        }
    }

    private void traCuuPhieu() {
        String ma = edtMaPhieu != null ? edtMaPhieu.getText().toString().trim() : "";
        if (ma.isEmpty()) {
            moBangSauKhiTraCuu = false;
            Toast.makeText(this, "Nhập mã phiếu hoặc mã QR", Toast.LENGTH_SHORT).show();
            return;
        }
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            moBangSauKhiTraCuu = false;
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            capNhatTrangThaiNutTheoQuyen(false);
            return;
        }

        setLoading(true);
        giaoDienApi.traCuuPhieuSuatAn(auth, ma).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                setLoading(false);
                if (!response.isSuccessful() || response.body() == null) {
                    moBangSauKhiTraCuu = false;
                    String err = docErrorBody(response);
                    Log.e(TAG, "GET /api/receipts/lookup " + response.code() + " " + err);
                    phieuIdHienTai = "";
                    capNhatTrangThaiNutTheoQuyen(false);
                    hienThiLoi("Không tìm thấy phiếu (" + response.code() + ")", err);
                    return;
                }

                String raw = docBody(response.body());
                Log.d(TAG, "Lookup response: " + raw);
                JsonObject obj = tachObject(raw);

                maPhieuHienTai = ma;
                String id = layChuoiNhieuKhoa(obj, "id", "receipt_id", "phieu_id", "ma_phieu_id").trim();
                phieuIdHienTai = !TextUtils.isEmpty(id) ? id : ma;

                hienThiThongTinPhieu(obj, raw);
                luuVaHienThiLichSu(ma, obj, raw);
                capNhatTrangThaiNutTheoQuyen(true);

                if (moBangSauKhiTraCuu) {
                    moBangSauKhiTraCuu = false;
                    hienBangThongTinVaXacNhan(obj, raw);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                setLoading(false);
                moBangSauKhiTraCuu = false;
                Log.e(TAG, "GET /api/receipts/lookup failure", t);
                phieuIdHienTai = "";
                capNhatTrangThaiNutTheoQuyen(false);
                hienThiLoi("Lỗi kết nối mạng", t.getMessage());
            }
        });
    }

    private void luuVaHienThiLichSu(String maTraCuu, JsonObject obj, String raw) {
        JsonObject banGhi = obj != null ? obj.deepCopy() : new JsonObject();
        String id = layChuoiNhieuKhoa(banGhi, "id", "receipt_id", "phieu_id", "ma_phieu_id").trim();
        String keyId = !TextUtils.isEmpty(id) ? id : phieuIdHienTai;
        banGhi.addProperty("_lookup_code", maTraCuu);
        banGhi.addProperty("_receipt_id", keyId);
        banGhi.addProperty("_scanned_at",
                new SimpleDateFormat("dd/MM HH:mm:ss", Locale.getDefault()).format(new Date()));
        if (obj == null && !TextUtils.isEmpty(raw)) {
            banGhi.addProperty("_raw", raw);
        }

        for (int i = danhSachLichSu.size() - 1; i >= 0; i--) {
            JsonObject item = danhSachLichSu.get(i);
            String oldId = layChuoiNhieuKhoa(item, "_receipt_id", "id");
            String oldCode = layChuoiNhieuKhoa(item, "_lookup_code", "ma_qr", "code", "ma_phieu");
            if ((!TextUtils.isEmpty(keyId) && keyId.equals(oldId))
                    || (!TextUtils.isEmpty(maTraCuu) && maTraCuu.equalsIgnoreCase(oldCode))) {
                danhSachLichSu.remove(i);
            }
        }

        danhSachLichSu.add(0, banGhi);
        while (danhSachLichSu.size() > MAX_LICH_SU) {
            danhSachLichSu.remove(danhSachLichSu.size() - 1);
        }

        luuLichSuPhieu();
        renderLichSuPhieu();
    }

    private void renderLichSuPhieu() {
        if (layoutLichSuPhieu == null) return;
        layoutLichSuPhieu.removeAllViews();

        if (danhSachLichSu.isEmpty()) {
            TextView tvTrong = new TextView(this);
            tvTrong.setText("Chưa có phiếu nào được quét hoặc tra cứu");
            layoutLichSuPhieu.addView(tvTrong);
            return;
        }

        int pad = (int) (10 * getResources().getDisplayMetrics().density);
        for (JsonObject item : danhSachLichSu) {
            String lookupCode = layChuoiNhieuKhoa(item, "_lookup_code", "ma_qr", "code", "ma_phieu");
            String congNhan = layChuoiNhieuKhoa(item, "ten_cong_nhan", "ho_ten", "worker_name", "cong_nhan_id");
            String monAn = layChuoiNhieuKhoa(item, "ten_mon", "mon_an_ten", "thuc_don_ngay_id", "mon_an_id");
            String trangThai = layChuoiNhieuKhoa(item, "trang_thai", "status", "da_nhan");
            String thoiGian = layChuoiNhieuKhoa(item, "da_nhan_luc", "_scanned_at");
            String raw = layChuoiNhieuKhoa(item, "_raw");

            StringBuilder line = new StringBuilder();
            line.append(TextUtils.isEmpty(lookupCode) ? "Phiếu" : lookupCode);
            if (!TextUtils.isEmpty(trangThai)) line.append(" • ").append(trangThai);
            if (!TextUtils.isEmpty(thoiGian)) line.append(" • ").append(thoiGian);
            if (!TextUtils.isEmpty(congNhan) || !TextUtils.isEmpty(monAn)) {
                line.append("\n");
                if (!TextUtils.isEmpty(congNhan)) line.append(congNhan);
                if (!TextUtils.isEmpty(congNhan) && !TextUtils.isEmpty(monAn)) line.append(" - ");
                if (!TextUtils.isEmpty(monAn)) line.append(monAn);
            }

            TextView card = new TextView(this);
            card.setText(line.toString());
            card.setPadding(pad, pad, pad, pad);
            card.setBackgroundColor(0x14000000);
            card.setClickable(true);
            card.setFocusable(true);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.topMargin = (int) (6 * getResources().getDisplayMetrics().density);
            card.setLayoutParams(lp);

            card.setOnClickListener(v -> {
                String id = layChuoiNhieuKhoa(item, "_receipt_id", "id");
                if (!TextUtils.isEmpty(id)) phieuIdHienTai = id;
                if (!TextUtils.isEmpty(lookupCode)) {
                    maPhieuHienTai = lookupCode;
                    if (edtMaPhieu != null) edtMaPhieu.setText(lookupCode);
                }
                hienThiThongTinPhieu(item, raw);
                capNhatTrangThaiNutTheoQuyen(true);
                hienBangThongTinVaXacNhan(item, raw);
            });

            layoutLichSuPhieu.addView(card);
        }
    }

    private void luuLichSuPhieu() {
        JsonArray arr = new JsonArray();
        for (JsonObject obj : danhSachLichSu) {
            arr.add(obj);
        }
        getSharedPreferences("lemontree_prefs", MODE_PRIVATE)
                .edit()
                .putString(PREF_LICH_SU_PHIEU, arr.toString())
                .apply();
    }

    private void taiLichSuPhieu() {
        danhSachLichSu.clear();
        String json = getSharedPreferences("lemontree_prefs", MODE_PRIVATE)
                .getString(PREF_LICH_SU_PHIEU, "");
        if (TextUtils.isEmpty(json)) return;
        try {
            JsonElement el = JsonParser.parseString(json);
            if (!el.isJsonArray()) return;
            for (JsonElement item : el.getAsJsonArray()) {
                if (item.isJsonObject()) {
                    danhSachLichSu.add(item.getAsJsonObject());
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void hienBangThongTinVaXacNhan(JsonObject obj, String raw) {
        if (isFinishing() || isDestroyed()) return;
        if (bangThongTinDialog != null && bangThongTinDialog.isShowing()) {
            bangThongTinDialog.dismiss();
        }

        TableLayout table = new TableLayout(this);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        table.setPadding(pad, pad, pad, pad / 2);
        table.setColumnStretchable(1, true);

        String ma = layChuoiNhieuKhoa(obj, "ma_qr", "code", "ma_phieu", "receipt_code");
        String congNhan = layChuoiNhieuKhoa(obj, "ten_cong_nhan", "ho_ten", "worker_name", "cong_nhan_id");
        String nhaMay = layChuoiNhieuKhoa(obj, "ten_nha_may", "ma_nha_may", "nha_may_id");
        String ngay = layChuoiNhieuKhoa(obj, "ngay", "ngay_ap_dung", "date");
        String loaiSuat = layChuoiNhieuKhoa(obj, "loai_suat", "meal_type");
        String monAn = layChuoiNhieuKhoa(obj, "ten_mon", "mon_an_ten", "thuc_don_ngay_id", "mon_an_id");
        String trangThai = layChuoiNhieuKhoa(obj, "trang_thai", "status", "da_nhan");
        String thoiDiemNhan = layChuoiNhieuKhoa(obj, "da_nhan_luc", "thoi_diem_nhan", "confirmed_at", "picked_up_at");
        String lichSu = layChuoiNhieuKhoa(obj, "lich_su_dieu_chinh", "adjustment_history", "ly_do_dieu_chinh");

        themDongBang(table, "ID phiếu", phieuIdHienTai);
        if (!TextUtils.isEmpty(ma)) themDongBang(table, "Mã phiếu / QR", ma);
        if (!TextUtils.isEmpty(congNhan)) themDongBang(table, "Công nhân", congNhan);
        if (!TextUtils.isEmpty(nhaMay)) themDongBang(table, "Nhà máy", nhaMay);
        if (!TextUtils.isEmpty(ngay)) themDongBang(table, "Ngày", ngay);
        if (!TextUtils.isEmpty(loaiSuat)) themDongBang(table, "Loại suất", loaiSuat);
        if (!TextUtils.isEmpty(monAn)) themDongBang(table, "Món ăn", monAn);
        if (!TextUtils.isEmpty(trangThai)) themDongBang(table, "Trạng thái", trangThai);
        if (!TextUtils.isEmpty(thoiDiemNhan)) themDongBang(table, "Thời điểm nhận", thoiDiemNhan);
        if (!TextUtils.isEmpty(lichSu)) themDongBang(table, "Điều chỉnh", lichSu);
        if (table.getChildCount() <= 1 && !TextUtils.isEmpty(raw)) {
            themDongBang(table, "Dữ liệu", raw);
        }

        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(table);

        boolean daNhan = "DA_NHAN".equalsIgnoreCase(trangThai)
                || "CONFIRMED".equalsIgnoreCase(trangThai)
                || "TRUE".equalsIgnoreCase(trangThai);
        boolean coQuyenXacNhan = !TextUtils.isEmpty(layAuthHeader()) && isNhanVienCanTin() && !daNhan;

        bangThongTinDialog = new AlertDialog.Builder(this)
                .setTitle("Thông tin phiếu suất ăn")
                .setView(scrollView)
                .setPositiveButton("Xác nhận", (d, w) -> xacNhanNhanSuat())
                .setNegativeButton("Đóng", null)
                .create();

        bangThongTinDialog.setOnShowListener(dlg -> {
            Button btnPos = bangThongTinDialog.getButton(AlertDialog.BUTTON_POSITIVE);
            if (btnPos != null) {
                btnPos.setEnabled(coQuyenXacNhan);
                if (!isNhanVienCanTin()) {
                    btnPos.setText("Xác nhận (Chỉ NV căn tin)");
                } else if (daNhan) {
                    btnPos.setText("Đã xác nhận");
                }
            }
        });

        bangThongTinDialog.show();
    }

    private void themDongBang(TableLayout table, String nhan, String giaTri) {
        TableRow row = new TableRow(this);
        int cellPadV = (int) (6 * getResources().getDisplayMetrics().density);
        int cellPadH = (int) (8 * getResources().getDisplayMetrics().density);

        TextView tvLabel = new TextView(this);
        tvLabel.setText(nhan);
        tvLabel.setTypeface(tvLabel.getTypeface(), Typeface.BOLD);
        tvLabel.setPadding(0, cellPadV, cellPadH, cellPadV);

        TextView tvValue = new TextView(this);
        tvValue.setText(giaTri);
        tvValue.setPadding(cellPadH, cellPadV, 0, cellPadV);
        tvValue.setTextIsSelectable(true);

        row.addView(tvLabel);
        row.addView(tvValue);
        table.addView(row);
    }

    private void xacNhanNhanSuat() {
        if (!isNhanVienCanTin()) {
            Toast.makeText(this, "Chỉ nhân viên căn tin mới được xác nhận nhận suất ăn", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(phieuIdHienTai)) {
            Toast.makeText(this, "Hãy tra cứu phiếu trước", Toast.LENGTH_SHORT).show();
            return;
        }
        String auth = layAuthHeader();
        if (TextUtils.isEmpty(auth)) {
            Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);
        giaoDienApi.xacNhanNhanSuatAn(auth, phieuIdHienTai).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                setLoading(false);
                if (!response.isSuccessful()) {
                    String err = docErrorBody(response);
                    Log.e(TAG, "POST /api/receipts/" + phieuIdHienTai + "/confirm " + response.code() + " " + err);
                    hienThiLoi("Lỗi xác nhận (" + response.code() + ")", err);
                    return;
                }
                Toast.makeText(TraCuuSuatAnActivity.this, "Đã xác nhận nhận suất ăn", Toast.LENGTH_SHORT).show();
                if (!TextUtils.isEmpty(maPhieuHienTai)) {
                    traCuuPhieu();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                setLoading(false);
                Log.e(TAG, "POST confirm failure", t);
                hienThiLoi("Lỗi kết nối mạng", t.getMessage());
            }
        });
    }

    private void hienHopThoaiDieuChinh() {
        if (!isQuanLyNhaMay()) {
            Toast.makeText(this, "Nhân viên căn tin không được tự điều chỉnh xác nhận nhầm", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(phieuIdHienTai)) {
            Toast.makeText(this, "Hãy tra cứu phiếu trước", Toast.LENGTH_SHORT).show();
            return;
        }

        EditText edtLyDo = new EditText(this);
        edtLyDo.setHint("Nhập lý do điều chỉnh (bắt buộc)");
        new AlertDialog.Builder(this)
                .setTitle("Điều chỉnh xác nhận nhầm")
                .setView(edtLyDo)
                .setPositiveButton("Gửi điều chỉnh", (d, w) -> {
                    String lyDo = edtLyDo.getText().toString().trim();
                    if (lyDo.isEmpty()) {
                        Toast.makeText(this, "Bắt buộc nhập lý do", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String auth = layAuthHeader();
                    if (TextUtils.isEmpty(auth)) {
                        Toast.makeText(this, "Chưa có token đăng nhập", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Map<String, Object> body = new HashMap<>();
                    body.put("reason", lyDo);
                    body.put("ly_do", lyDo);

                    setLoading(true);
                    giaoDienApi.dieuChinhNhanNham(auth, phieuIdHienTai, body).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                            setLoading(false);
                            if (!response.isSuccessful()) {
                                String err = docErrorBody(response);
                                Log.e(TAG, "POST /api/receipts/" + phieuIdHienTai + "/adjustment " + response.code() + " " + err);
                                hienThiLoi("Lỗi điều chỉnh (" + response.code() + ")", err);
                                return;
                            }
                            Toast.makeText(TraCuuSuatAnActivity.this, "Đã đưa phiếu về DANG_KY", Toast.LENGTH_SHORT).show();
                            if (!TextUtils.isEmpty(maPhieuHienTai)) {
                                traCuuPhieu();
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                            setLoading(false);
                            Log.e(TAG, "POST adjustment failure", t);
                            hienThiLoi("Lỗi kết nối mạng", t.getMessage());
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void hienThiThongTinPhieu(JsonObject obj, String raw) {
        if (tvKetQuaPhieu == null) return;
        if (obj == null) {
            tvKetQuaPhieu.setText(raw);
            return;
        }
        String ma = layChuoiNhieuKhoa(obj, "ma_qr", "code", "ma_phieu", "receipt_code");
        String congNhan = layChuoiNhieuKhoa(obj, "ten_cong_nhan", "ho_ten", "worker_name", "cong_nhan_id");
        String nhaMay = layChuoiNhieuKhoa(obj, "ten_nha_may", "ma_nha_may", "nha_may_id");
        String ngay = layChuoiNhieuKhoa(obj, "ngay", "ngay_ap_dung", "date");
        String loaiSuat = layChuoiNhieuKhoa(obj, "loai_suat", "meal_type");
        String monAn = layChuoiNhieuKhoa(obj, "ten_mon", "mon_an_ten", "thuc_don_ngay_id", "mon_an_id");
        String trangThai = layChuoiNhieuKhoa(obj, "trang_thai", "status", "da_nhan");
        String thoiDiemNhan = layChuoiNhieuKhoa(obj, "da_nhan_luc", "thoi_diem_nhan", "confirmed_at", "picked_up_at");
        String lichSu = layChuoiNhieuKhoa(obj, "lich_su_dieu_chinh", "adjustment_history", "ly_do_dieu_chinh");

        StringBuilder sb = new StringBuilder();
        sb.append("ID phiếu: ").append(phieuIdHienTai);
        if (!TextUtils.isEmpty(ma)) sb.append("\nMã phiếu / QR: ").append(ma);
        if (!TextUtils.isEmpty(congNhan)) sb.append("\nCông nhân: ").append(congNhan);
        if (!TextUtils.isEmpty(nhaMay)) sb.append("\nNhà máy: ").append(nhaMay);
        if (!TextUtils.isEmpty(ngay)) sb.append("\nNgày: ").append(ngay);
        if (!TextUtils.isEmpty(loaiSuat)) sb.append("\nLoại suất: ").append(loaiSuat);
        if (!TextUtils.isEmpty(monAn)) sb.append("\nMón ăn: ").append(monAn);
        if (!TextUtils.isEmpty(trangThai)) sb.append("\nTrạng thái: ").append(trangThai);
        if (!TextUtils.isEmpty(thoiDiemNhan)) sb.append("\nThời điểm nhận: ").append(thoiDiemNhan);
        if (!TextUtils.isEmpty(lichSu)) sb.append("\nĐiều chỉnh: ").append(lichSu);
        if (sb.length() <= ("ID phiếu: " + phieuIdHienTai).length()) {
            sb.append("\n").append(raw);
        }
        tvKetQuaPhieu.setText(sb.toString());
    }

    private void hienThiLoi(String tieuDe, String chiTiet) {
        String msg = TextUtils.isEmpty(chiTiet) ? tieuDe : tieuDe + "\n" + chiTiet;
        if (tvKetQuaPhieu != null) tvKetQuaPhieu.setText(msg);
        Toast.makeText(this, tieuDe, Toast.LENGTH_LONG).show();
    }

    private JsonObject tachObject(String raw) {
        try {
            JsonElement el = JsonParser.parseString(raw);
            if (!el.isJsonObject()) return null;
            JsonObject obj = el.getAsJsonObject();
            for (String k : new String[]{"data", "receipt", "phieu", "item"}) {
                if (obj.has(k) && obj.get(k).isJsonObject()) {
                    return obj.getAsJsonObject(k);
                }
            }
            return obj;
        } catch (Exception e) {
            return null;
        }
    }

    private String layChuoiNhieuKhoa(JsonObject obj, String... keys) {
        if (obj == null) return "";
        for (String k : keys) {
            if (!obj.has(k) || obj.get(k).isJsonNull()) continue;
            JsonElement el = obj.get(k);
            if (el.isJsonPrimitive()) return el.getAsString();
            if (el.isJsonObject()) {
                JsonObject sub = el.getAsJsonObject();
                String v = layChuoiNhieuKhoa(sub, "ten", "ten_mon", "ten_nha_may", "ho_ten", "id");
                if (!TextUtils.isEmpty(v)) return v;
            }
        }
        return "";
    }

    private String docBody(ResponseBody body) {
        try (ResponseBody b = body) {
            return b != null ? b.string() : "";
        } catch (Exception e) {
            return "";
        }
    }

    private String docErrorBody(Response<?> response) {
        try {
            if (response.errorBody() != null) return response.errorBody().string();
        } catch (Exception ignored) {
        }
        return "";
    }

    @Override
    protected void onDestroy() {
        if (bangThongTinDialog != null && bangThongTinDialog.isShowing()) {
            bangThongTinDialog.dismiss();
        }
        super.onDestroy();
    }
}

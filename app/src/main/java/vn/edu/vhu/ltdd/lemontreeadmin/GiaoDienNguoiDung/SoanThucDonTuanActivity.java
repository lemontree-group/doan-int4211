package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.LinkedHashMap;
import java.util.Map;

import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class SoanThucDonTuanActivity extends AppCompatActivity {

    private static final String[] NGAY_TRONG_TUAN = {
            "Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7"
    };

    private ChipGroup chipGroupNgay;
    private EditText edtMonChon1, edtMonChon2, edtMonChon3, edtMonChay;
    private String ngayDangChon = NGAY_TRONG_TUAN[0];

    // [mon1, mon2, mon3, monChay]
    private final Map<String, String[]> thucDonTuan = new LinkedHashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_soan_thuc_don_tuan);

        Button btnQuayLai = findViewById(R.id.btnQuayLaiThucDon);
        Button btnLuu = findViewById(R.id.btnLuuThucDon);
        chipGroupNgay = findViewById(R.id.chipGroupNgay);
        edtMonChon1 = findViewById(R.id.edtMonChon1);
        edtMonChon2 = findViewById(R.id.edtMonChon2);
        edtMonChon3 = findViewById(R.id.edtMonChon3);
        edtMonChay = findViewById(R.id.edtMonChay);

        btnQuayLai.setOnClickListener(v -> finish());

        khoiTaoDuLieuMau();
        taoChipNgay();
        napDuLieuNgay(ngayDangChon);

        btnLuu.setOnClickListener(v -> {
            String m1 = edtMonChon1.getText().toString().trim();
            String m2 = edtMonChon2.getText().toString().trim();
            String m3 = edtMonChon3.getText().toString().trim();
            String chay = edtMonChay.getText().toString().trim();

            if (TextUtils.isEmpty(m1) || TextUtils.isEmpty(m2) || TextUtils.isEmpty(chay)) {
                Toast.makeText(this, "Cần ít nhất 2 lựa chọn mặn và 1 món chay", Toast.LENGTH_SHORT).show();
                return;
            }

            thucDonTuan.put(ngayDangChon, new String[]{m1, m2, m3, chay});
            Toast.makeText(this, "Đã lưu thực đơn " + ngayDangChon, Toast.LENGTH_SHORT).show();
        });
    }

    private void khoiTaoDuLieuMau() {
        thucDonTuan.put("Thứ 2", new String[]{"Cơm sườn rim", "Cá basa kho tộ", "Gà xào sả ớt", "Đậu hũ nấm kho chay"});
        thucDonTuan.put("Thứ 3", new String[]{"Thịt kho tiêu", "Bò xào lúc lắc", "", "Nấm đùi gà xào sả"});
        thucDonTuan.put("Thứ 4", new String[]{"Sườn cốt lết nướng", "Cá thu sốt cà", "Chả trứng hấp", "Rau củ luộc kho quẹt chay"});
        thucDonTuan.put("Thứ 5", new String[]{"Gà kho gừng", "Heo quay rim", "", "Cari rau củ chay"});
        thucDonTuan.put("Thứ 6", new String[]{"Cá lóc kho tộ", "Bò né sốt tiêu", "Trứng chiên thịt", "Đậu hũ chiên sả chay"});
        thucDonTuan.put("Thứ 7", new String[]{"Cơm tấm sườn bì", "Mì xào giòn hải sản", "", "Bún xào chay"});
    }

    private void taoChipNgay() {
        chipGroupNgay.removeAllViews();
        for (int i = 0; i < NGAY_TRONG_TUAN.length; i++) {
            String ngay = NGAY_TRONG_TUAN[i];
            Chip chip = new Chip(this);
            chip.setText(ngay);
            chip.setCheckable(true);
            if (i == 0) {
                chip.setChecked(true);
            }
            chip.setOnClickListener(v -> {
                ngayDangChon = ngay;
                napDuLieuNgay(ngay);
            });
            chipGroupNgay.addView(chip);
        }
    }

    private void napDuLieuNgay(String ngay) {
        String[] data = thucDonTuan.get(ngay);
        if (data == null) {
            edtMonChon1.setText("");
            edtMonChon2.setText("");
            edtMonChon3.setText("");
            edtMonChay.setText("");
            return;
        }
        edtMonChon1.setText(data[0]);
        edtMonChon2.setText(data[1]);
        edtMonChon3.setText(data[2]);
        edtMonChay.setText(data[3]);
    }
}

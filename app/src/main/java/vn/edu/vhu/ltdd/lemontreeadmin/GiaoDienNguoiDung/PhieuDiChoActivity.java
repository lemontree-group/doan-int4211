package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class PhieuDiChoActivity extends AppCompatActivity {

    private static class DinhMucItem {
        final String ten;
        double gramMoiSuat;

        DinhMucItem(String ten, double gramMoiSuat) {
            this.ten = ten;
            this.gramMoiSuat = gramMoiSuat;
        }
    }

    private EditText edtTongSuat;
    private TextView tvTongKhoiLuong;
    private RecyclerView rvPhieuDiCho;

    private final List<DinhMucItem> danhSach = new ArrayList<>();
    private PhieuAdapter adapter;
    private int tongSuat = 500;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_phieu_di_cho);

        Button btnQuayLai = findViewById(R.id.btnQuayLaiDiCho);
        Button btnTinhLai = findViewById(R.id.btnTinhLaiDiCho);
        Button btnXuatPhieu = findViewById(R.id.btnXuatPhieu);
        edtTongSuat = findViewById(R.id.edtTongSuatDiCho);
        tvTongKhoiLuong = findViewById(R.id.tvTongKhoiLuong);
        rvPhieuDiCho = findViewById(R.id.rvPhieuDiCho);

        btnQuayLai.setOnClickListener(v -> finish());

        int passedSuat = getIntent().getIntExtra("tong_suat", -1);
        if (passedSuat > 0) {
            tongSuat = passedSuat;
            edtTongSuat.setText(String.valueOf(tongSuat));
        }

        khoiTaoDinhMuc();

        rvPhieuDiCho.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PhieuAdapter();
        rvPhieuDiCho.setAdapter(adapter);

        btnTinhLai.setOnClickListener(v -> capNhatTongSuatVaTinh());
        btnXuatPhieu.setOnClickListener(v -> {
            capNhatTongSuatVaTinh();
            StringBuilder sb = new StringBuilder();
            sb.append("Tổng suất: ").append(tongSuat).append("\n\n");
            for (DinhMucItem item : danhSach) {
                double kg = (item.gramMoiSuat * tongSuat) / 1000.0;
                sb.append("- ").append(item.ten).append(": ")
                        .append(String.format(Locale.US, "%.1f kg", kg)).append("\n");
            }
            new AlertDialog.Builder(this)
                    .setTitle("Phiếu đi chợ đã xuất")
                    .setMessage(sb.toString().trim())
                    .setPositiveButton("Đóng", null)
                    .show();
        });

        capNhatTongSuatVaTinh();
    }

    private void khoiTaoDinhMuc() {
        danhSach.add(new DinhMucItem("Gạo", 150));
        danhSach.add(new DinhMucItem("Thịt / Cá (mặn)", 120));
        danhSach.add(new DinhMucItem("Rau xanh", 140));
        danhSach.add(new DinhMucItem("Đậu hũ / Nấm (chay)", 80));
        danhSach.add(new DinhMucItem("Dầu ăn & gia vị", 25));
    }

    private void capNhatTongSuatVaTinh() {
        String raw = edtTongSuat.getText().toString().trim();
        if (!TextUtils.isEmpty(raw)) {
            try {
                tongSuat = Math.max(0, Integer.parseInt(raw));
            } catch (NumberFormatException ignored) {
                Toast.makeText(this, "Số suất không hợp lệ", Toast.LENGTH_SHORT).show();
            }
        }

        double tongGram = 0;
        for (DinhMucItem item : danhSach) {
            tongGram += item.gramMoiSuat * tongSuat;
        }

        tvTongKhoiLuong.setText(String.format(Locale.US, "Tổng ước tính: %.1f kg", tongGram / 1000.0));
        adapter.notifyDataSetChanged();
    }

    private void moDialogSuaDinhMuc(DinhMucItem item) {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setText(String.valueOf(item.gramMoiSuat));

        new AlertDialog.Builder(this)
                .setTitle("Định mức " + item.ten + " (g/suất)")
                .setView(input)
                .setPositiveButton("Lưu", (d, w) -> {
                    String val = input.getText().toString().trim();
                    if (TextUtils.isEmpty(val)) return;
                    try {
                        item.gramMoiSuat = Math.max(0, Double.parseDouble(val));
                        capNhatTongSuatVaTinh();
                    } catch (NumberFormatException ignored) {
                        Toast.makeText(this, "Giá trị không hợp lệ", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private class PhieuAdapter extends RecyclerView.Adapter<PhieuAdapter.VH> {

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_dinh_muc_di_cho, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            DinhMucItem item = danhSach.get(position);
            double kg = (item.gramMoiSuat * tongSuat) / 1000.0;

            holder.tvTen.setText(item.ten);
            holder.tvDinhMuc.setText(String.format(Locale.US, "Định mức: %.0f g/suất (chạm để sửa)", item.gramMoiSuat));
            holder.tvTongCanMua.setText(String.format(Locale.US, "%.1f kg", kg));

            holder.itemView.setOnClickListener(v -> moDialogSuaDinhMuc(item));
        }

        @Override
        public int getItemCount() {
            return danhSach.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final TextView tvTen, tvDinhMuc, tvTongCanMua;

            VH(@NonNull View itemView) {
                super(itemView);
                tvTen = itemView.findViewById(R.id.tvTenNguyenLieu);
                tvDinhMuc = itemView.findViewById(R.id.tvDinhMucSuat);
                tvTongCanMua = itemView.findViewById(R.id.tvTongCanMua);
            }
        }
    }
}

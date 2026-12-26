package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class BaoCaoCongNoActivity extends AppCompatActivity {

    private static class CongNoItem {
        final String thang;
        final String tenNhaMay;
        final int soSuat;
        final long donGia;
        long daThanhToan;

        CongNoItem(String thang, String tenNhaMay, int soSuat, long donGia, long daThanhToan) {
            this.thang = thang;
            this.tenNhaMay = tenNhaMay;
            this.soSuat = soSuat;
            this.donGia = donGia;
            this.daThanhToan = daThanhToan;
        }

        long getTongTien() {
            return soSuat * donGia;
        }

        long getConNo() {
            return Math.max(0, getTongTien() - daThanhToan);
        }
    }

    private Spinner spnThang;
    private TextView tvTongSuatThang, tvTongConNo;
    private RecyclerView rvCongNo;

    private final List<CongNoItem> duLieuGoc = new ArrayList<>();
    private final List<CongNoItem> duLieuHienThi = new ArrayList<>();
    private CongNoAdapter adapter;
    private String thangDangChon = "12/2026";
    private final NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bao_cao_cong_no);

        Button btnQuayLai = findViewById(R.id.btnQuayLaiCongNo);
        spnThang = findViewById(R.id.spnThangCongNo);
        tvTongSuatThang = findViewById(R.id.tvTongSuatThang);
        tvTongConNo = findViewById(R.id.tvTongConNo);
        rvCongNo = findViewById(R.id.rvCongNo);

        btnQuayLai.setOnClickListener(v -> finish());

        khoiTaoDuLieuMau();

        rvCongNo.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CongNoAdapter();
        rvCongNo.setAdapter(adapter);

        String[] dsThang = {"12/2026", "11/2026"};
        spnThang.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, dsThang));
        spnThang.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                thangDangChon = dsThang[position];
                locTheoThang();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        locTheoThang();
    }

    private void khoiTaoDuLieuMau() {
        duLieuGoc.add(new CongNoItem("12/2026", "NM01 - Dệt Thuận An", 8500, 28000, 150000000));
        duLieuGoc.add(new CongNoItem("12/2026", "NM02 - VSIP 1", 6200, 28000, 173600000));
        duLieuGoc.add(new CongNoItem("12/2026", "NM03 - Hiệp Phước", 4100, 30000, 80000000));

        duLieuGoc.add(new CongNoItem("11/2026", "NM01 - Dệt Thuận An", 8200, 28000, 229600000));
        duLieuGoc.add(new CongNoItem("11/2026", "NM02 - VSIP 1", 6000, 28000, 140000000));
    }

    private void locTheoThang() {
        duLieuHienThi.clear();
        int tongSuat = 0;
        long tongConNo = 0;

        for (CongNoItem item : duLieuGoc) {
            if (item.thang.equals(thangDangChon)) {
                duLieuHienThi.add(item);
                tongSuat += item.soSuat;
                tongConNo += item.getConNo();
            }
        }

        tvTongSuatThang.setText(nf.format(tongSuat) + " suất");
        tvTongConNo.setText(nf.format(tongConNo) + " đ");
        adapter.notifyDataSetChanged();
    }

    private void moDialogThuTien(CongNoItem item) {
        if (item.getConNo() == 0) {
            Toast.makeText(this, "Nhà máy này đã thanh toán đủ", Toast.LENGTH_SHORT).show();
            return;
        }

        EditText edt = new EditText(this);
        edt.setInputType(InputType.TYPE_CLASS_NUMBER);
        edt.setHint("Nhập số tiền thu thêm (VNĐ)");
        edt.setText(String.valueOf(item.getConNo()));

        new AlertDialog.Builder(this)
                .setTitle("Ghi nhận thanh toán - " + item.tenNhaMay)
                .setView(edt)
                .setPositiveButton("Xác nhận", (d, w) -> {
                    String raw = edt.getText().toString().trim();
                    if (TextUtils.isEmpty(raw)) return;
                    try {
                        long thuThem = Long.parseLong(raw);
                        item.daThanhToan = Math.min(item.getTongTien(), item.daThanhToan + Math.max(0, thuThem));
                        locTheoThang();
                        Toast.makeText(this, "Đã cập nhật công nợ", Toast.LENGTH_SHORT).show();
                    } catch (NumberFormatException ignored) {
                        Toast.makeText(this, "Số tiền không hợp lệ", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private class CongNoAdapter extends RecyclerView.Adapter<CongNoAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cong_no, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            CongNoItem item = duLieuHienThi.get(position);
            long conNo = item.getConNo();

            holder.tvTen.setText(item.tenNhaMay);
            holder.tvChiTiet.setText(nf.format(item.soSuat) + " suất • Đơn giá: " + nf.format(item.donGia) + " đ");
            holder.tvTien.setText("Tổng: " + nf.format(item.getTongTien()) + " đ  |  Đã thu: "
                    + nf.format(item.daThanhToan) + " đ  |  Còn lại: " + nf.format(conNo) + " đ");

            if (conNo == 0) {
                holder.tvTrangThai.setText("Đã đủ");
                holder.tvTrangThai.setTextColor(Color.parseColor("#2E7D32"));
            } else {
                holder.tvTrangThai.setText("Còn nợ");
                holder.tvTrangThai.setTextColor(Color.parseColor("#C62828"));
            }

            holder.itemView.setOnClickListener(v -> moDialogThuTien(item));
        }

        @Override
        public int getItemCount() {
            return duLieuHienThi.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final TextView tvTen, tvTrangThai, tvChiTiet, tvTien;

            VH(@NonNull View itemView) {
                super(itemView);
                tvTen = itemView.findViewById(R.id.tvTenNhaMayCongNo);
                tvTrangThai = itemView.findViewById(R.id.tvTrangThaiCongNo);
                tvChiTiet = itemView.findViewById(R.id.tvChiTietSuatGia);
                tvTien = itemView.findViewById(R.id.tvTienCongNo);
            }
        }
    }
}

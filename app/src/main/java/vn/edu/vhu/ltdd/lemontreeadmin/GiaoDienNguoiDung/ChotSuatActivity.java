package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class ChotSuatActivity extends AppCompatActivity {

    private static class DongSuat {
        final String nhaMay;
        final String ca;
        final String tenMon;
        int soSuat;

        DongSuat(String nhaMay, String ca, String tenMon, int soSuat) {
            this.nhaMay = nhaMay;
            this.ca = ca;
            this.tenMon = tenMon;
            this.soSuat = soSuat;
        }
    }

    private Spinner spnNhaMay, spnCa;
    private TextView tvTrangThai, tvTongSuat;
    private Button btnKhoaSo;
    private RecyclerView rvChiTiet;

    private final List<DongSuat> duLieuGoc = new ArrayList<>();
    private final List<DongSuat> duLieuHienThi = new ArrayList<>();
    private ChotAdapter adapter;

    private boolean daKhoaSo = false;
    private String nhaMayDangChon = "Tất cả";
    private String caDangChon = "Tất cả";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chot_suat);

        Button btnQuayLai = findViewById(R.id.btnQuayLaiChotSo);
        btnKhoaSo = findViewById(R.id.btnKhoaSo);
        spnNhaMay = findViewById(R.id.spnNhaMayChot);
        spnCa = findViewById(R.id.spnCaChot);
        tvTrangThai = findViewById(R.id.tvTrangThaiChot);
        tvTongSuat = findViewById(R.id.tvTongSuatChot);
        rvChiTiet = findViewById(R.id.rvChiTietChotSo);

        btnQuayLai.setOnClickListener(v -> finish());

        khoiTaoDuLieu();
        setupSpinners();

        rvChiTiet.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ChotAdapter();
        rvChiTiet.setAdapter(adapter);

        btnKhoaSo.setOnClickListener(v -> {
            if (!daKhoaSo) {
                new AlertDialog.Builder(this)
                        .setTitle("Khóa sổ chốt suất")
                        .setMessage("Sau khi khóa sổ sẽ không thể chỉnh sửa số suất. Xác nhận?")
                        .setPositiveButton("Khóa sổ", (d, w) -> {
                            daKhoaSo = true;
                            capNhatTrangThaiKhoa();
                            Toast.makeText(this, "Đã khóa sổ chốt suất", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Hủy", null)
                        .show();
            } else {
                daKhoaSo = false;
                capNhatTrangThaiKhoa();
                Toast.makeText(this, "Đã mở lại sổ chốt suất", Toast.LENGTH_SHORT).show();
            }
        });

        capNhatTrangThaiKhoa();
        locDuLieu();
    }

    private void khoiTaoDuLieu() {
        duLieuGoc.add(new DongSuat("NM01 - Dệt Thuận An", "Ca 1", "Cơm sườn rim", 180));
        duLieuGoc.add(new DongSuat("NM01 - Dệt Thuận An", "Ca 1", "Đậu hũ nấm kho chay", 35));
        duLieuGoc.add(new DongSuat("NM01 - Dệt Thuận An", "Ca 2", "Cá basa kho tộ", 140));
        duLieuGoc.add(new DongSuat("NM02 - VSIP 1", "Ca 1", "Gà xào sả ớt", 120));
        duLieuGoc.add(new DongSuat("NM02 - VSIP 1", "Ca 1", "Đậu hũ nấm kho chay", 25));
    }

    private void setupSpinners() {
        String[] dsNhaMay = {"Tất cả", "NM01 - Dệt Thuận An", "NM02 - VSIP 1"};
        String[] dsCa = {"Tất cả", "Ca 1", "Ca 2"};

        spnNhaMay.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, dsNhaMay));
        spnCa.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, dsCa));

        AdapterView.OnItemSelectedListener listener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                nhaMayDangChon = spnNhaMay.getSelectedItem().toString();
                caDangChon = spnCa.getSelectedItem().toString();
                locDuLieu();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };

        spnNhaMay.setOnItemSelectedListener(listener);
        spnCa.setOnItemSelectedListener(listener);
    }

    private void locDuLieu() {
        duLieuHienThi.clear();
        int tong = 0;

        for (DongSuat item : duLieuGoc) {
            boolean hopNm = "Tất cả".equals(nhaMayDangChon) || item.nhaMay.equals(nhaMayDangChon);
            boolean hopCa = "Tất cả".equals(caDangChon) || item.ca.equals(caDangChon);
            if (hopNm && hopCa) {
                duLieuHienThi.add(item);
                tong += item.soSuat;
            }
        }

        adapter.notifyDataSetChanged();
        tvTongSuat.setText("Tổng suất (" + nhaMayDangChon + " • " + caDangChon + "): " + tong);
    }

    private void capNhatTrangThaiKhoa() {
        if (daKhoaSo) {
            tvTrangThai.setText("Trạng thái: ĐÃ KHÓA SỔ • Không thể điều chỉnh");
            tvTrangThai.setBackgroundColor(Color.parseColor("#FFEBEE"));
            tvTrangThai.setTextColor(Color.parseColor("#B71C1C"));
            btnKhoaSo.setText("Mở sổ");
        } else {
            tvTrangThai.setText("Trạng thái: Đang mở • Hạn chốt: 16:00 hôm trước");
            tvTrangThai.setBackgroundColor(Color.parseColor("#E8F5E9"));
            tvTrangThai.setTextColor(Color.parseColor("#1B5E20"));
            btnKhoaSo.setText("Khóa sổ");
        }
        adapter.notifyDataSetChanged();
    }

    private class ChotAdapter extends RecyclerView.Adapter<ChotAdapter.VH> {

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chot_so_suat, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            DongSuat item = duLieuHienThi.get(position);
            holder.tvTenMon.setText(item.tenMon);
            holder.tvMeta.setText(item.nhaMay + " • " + item.ca);
            holder.tvSoSuat.setText(String.valueOf(item.soSuat));

            holder.btnGiam.setEnabled(!daKhoaSo);
            holder.btnTang.setEnabled(!daKhoaSo);

            holder.btnGiam.setOnClickListener(v -> {
                if (!daKhoaSo && item.soSuat > 0) {
                    item.soSuat--;
                    locDuLieu();
                }
            });

            holder.btnTang.setOnClickListener(v -> {
                if (!daKhoaSo) {
                    item.soSuat++;
                    locDuLieu();
                }
            });
        }

        @Override
        public int getItemCount() {
            return duLieuHienThi.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final TextView tvTenMon, tvMeta, tvSoSuat;
            final Button btnGiam, btnTang;

            VH(@NonNull View itemView) {
                super(itemView);
                tvTenMon = itemView.findViewById(R.id.tvTenMonChot);
                tvMeta = itemView.findViewById(R.id.tvMetaChot);
                tvSoSuat = itemView.findViewById(R.id.tvSoSuatMon);
                btnGiam = itemView.findViewById(R.id.btnGiamSuat);
                btnTang = itemView.findViewById(R.id.btnTangSuat);
            }
        }
    }
}

package vn.edu.vhu.ltdd.lemontreeadmin.GiaoDienNguoiDung;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.ArrayList;
import java.util.List;

import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class CaiDatDongBoActivity extends AppCompatActivity {

    private static final String PREF_NAME = "lemontree_prefs";

    private static class LogItem {
        final String module;
        final String chiTiet;

        LogItem(String module, String chiTiet) {
            this.module = module;
            this.chiTiet = chiTiet;
        }
    }

    private EditText edtBaseUrl;
    private SwitchMaterial swCheDoMau;
    private final List<LogItem> danhSachLog = new ArrayList<>();
    private LogAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cai_dat_dong_bo);

        Button btnQuayLai = findViewById(R.id.btnQuayLaiCaiDat);
        Button btnLuu = findViewById(R.id.btnLuuCauHinh);
        Button btnXoaCache = findViewById(R.id.btnXoaCache);
        edtBaseUrl = findViewById(R.id.edtBaseUrl);
        swCheDoMau = findViewById(R.id.swCheDoDuLieuMau);
        RecyclerView rvLog = findViewById(R.id.rvLogDongBo);

        btnQuayLai.setOnClickListener(v -> finish());

        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        edtBaseUrl.setText(prefs.getString("base_url_override", "https://api.lemontree.vn/"));
        swCheDoMau.setChecked(prefs.getBoolean("use_mock_data", true));

        khoiTaoLogMau();

        rvLog.setLayoutManager(new LinearLayoutManager(this));
        adapter = new LogAdapter();
        rvLog.setAdapter(adapter);

        btnLuu.setOnClickListener(v -> {
            String url = edtBaseUrl.getText().toString().trim();
            if (TextUtils.isEmpty(url)) {
                Toast.makeText(this, "Nhập Base URL", Toast.LENGTH_SHORT).show();
                return;
            }
            prefs.edit()
                    .putString("base_url_override", url)
                    .putBoolean("use_mock_data", swCheDoMau.isChecked())
                    .apply();

            danhSachLog.add(0, new LogItem("Cấu hình", "Đã lưu URL: " + url));
            adapter.notifyDataSetChanged();
            Toast.makeText(this, "Đã lưu cấu hình", Toast.LENGTH_SHORT).show();
        });

        btnXoaCache.setOnClickListener(v -> {
            danhSachLog.clear();
            danhSachLog.add(new LogItem("Cache", "Đã làm sạch nhật ký mẫu cục bộ"));
            adapter.notifyDataSetChanged();
            Toast.makeText(this, "Đã xóa cache mẫu", Toast.LENGTH_SHORT).show();
        });
    }

    private void khoiTaoLogMau() {
        danhSachLog.add(new LogItem("Nhà máy • Dữ liệu mẫu", "27/12/2026 • 2 nhà máy sẵn sàng"));
        danhSachLog.add(new LogItem("Thực đơn tuần • Dữ liệu mẫu", "27/12/2026 • 6 ngày (Thứ 2 - Thứ 7)"));
        danhSachLog.add(new LogItem("Chốt suất • Dữ liệu mẫu", "27/12/2026 • 5 dòng đăng ký"));
        danhSachLog.add(new LogItem("Phiếu đi chợ • Dữ liệu mẫu", "27/12/2026 • 5 nhóm định mức"));
        danhSachLog.add(new LogItem("Phản ánh & Công nợ • Dữ liệu mẫu", "27/12/2026 • Đã nạp dữ liệu demo"));
    }

    private class LogAdapter extends RecyclerView.Adapter<LogAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_log_dong_bo, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            LogItem item = danhSachLog.get(position);
            holder.tvModule.setText(item.module);
            holder.tvChiTiet.setText(item.chiTiet);
        }

        @Override
        public int getItemCount() {
            return danhSachLog.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final TextView tvModule, tvChiTiet;

            VH(@NonNull View itemView) {
                super(itemView);
                tvModule = itemView.findViewById(R.id.tvModuleDongBo);
                tvChiTiet = itemView.findViewById(R.id.tvChiTietDongBo);
            }
        }
    }
}

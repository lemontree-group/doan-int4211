package vn.edu.vhu.ltdd.lemontreeadmin.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.NhaMay;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class NhaMayAdapter extends RecyclerView.Adapter<NhaMayAdapter.NhaMayViewHolder> {

    private final List<NhaMay> danhSach = new ArrayList<>();

    public NhaMayAdapter(List<NhaMay> danhSach) {
        if (danhSach != null) {
            this.danhSach.addAll(danhSach);
        }
    }

    public void capNhatDanhSach(List<NhaMay> dsMoi) {
        List<NhaMay> banSao = dsMoi != null ? new ArrayList<>(dsMoi) : new ArrayList<>();
        this.danhSach.clear();
        this.danhSach.addAll(banSao);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NhaMayViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_nha_may, parent, false);
        return new NhaMayViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NhaMayViewHolder holder, int position) {
        NhaMay nm = danhSach.get(position);
        if (nm == null) {
            return;
        }

        ganText(holder.tvTenNhaMay, nm.tenNhaMay, "Chưa có tên nhà máy");
        ganText(holder.tvMaNhaMay, "Mã: " + (khongRong(nm.maNhaMayCode) ? nm.maNhaMayCode : "---"), null);
        ganText(holder.tvDiaChi, "Địa chỉ: " + (khongRong(nm.diaChi) ? nm.diaChi : "Chưa cập nhật"), null);
        ganText(holder.tvSoDienThoai, "SĐT: " + (khongRong(nm.soDienThoai) ? nm.soDienThoai : "Chưa cập nhật"), null);
    }

    private void ganText(TextView tv, String giaTri, String macDinh) {
        if (tv == null) return;
        if (macDinh != null) {
            tv.setText(khongRong(giaTri) ? giaTri : macDinh);
        } else {
            tv.setText(giaTri);
        }
    }

    private boolean khongRong(String s) {
        return s != null && !s.trim().isEmpty();
    }

    @Override
    public int getItemCount() {
        return danhSach.size();
    }

    static class NhaMayViewHolder extends RecyclerView.ViewHolder {
        TextView tvTenNhaMay, tvMaNhaMay, tvDiaChi, tvSoDienThoai;

        public NhaMayViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTenNhaMay = itemView.findViewById(R.id.tvTenNhaMay);
            tvMaNhaMay = itemView.findViewById(R.id.tvMaNhaMay);
            tvDiaChi = itemView.findViewById(R.id.tvDiaChi);
            tvSoDienThoai = itemView.findViewById(R.id.tvSoDienThoai);
        }
    }
}

package vn.edu.vhu.ltdd.lemontreeadmin.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.NhaMay;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class NhaMayAdapter extends RecyclerView.Adapter<NhaMayAdapter.NhaMayViewHolder> {

    public interface OnNhaMayClickListener {
        void onClick(NhaMay nhaMay, int position);
        void onDeleteClick(NhaMay nhaMay, int position);
    }

    private final List<NhaMay> danhSach = new ArrayList<>();
    private OnNhaMayClickListener clickListener;

    public NhaMayAdapter(List<NhaMay> danhSach) {
        if (danhSach != null) {
            this.danhSach.addAll(danhSach);
        }
    }

    public void setOnNhaMayClickListener(OnNhaMayClickListener listener) {
        this.clickListener = listener;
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

        if (holder.tvTenNhaMay != null) {
            holder.tvTenNhaMay.setTextColor(holder.itemView.getContext().getColor(R.color.chu_chinh));
        }
        if (holder.tvMaNhaMay != null) {
            holder.tvMaNhaMay.setBackgroundResource(R.drawable.nhan_xanh_duong);
            holder.tvMaNhaMay.setTextColor(holder.itemView.getContext().getColor(R.color.xanh_dam));
        }

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (clickListener != null && pos != RecyclerView.NO_POSITION) {
                clickListener.onClick(danhSach.get(pos), pos);
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (clickListener != null && pos != RecyclerView.NO_POSITION) {
                clickListener.onDeleteClick(danhSach.get(pos), pos);
                return true;
            }
            return false;
        });

        if (holder.btnXoaNhaMay != null) {
            holder.btnXoaNhaMay.setOnClickListener(v -> {
                int pos = holder.getBindingAdapterPosition();
                if (clickListener != null && pos != RecyclerView.NO_POSITION) {
                    clickListener.onDeleteClick(danhSach.get(pos), pos);
                }
            });
        }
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
        ImageButton btnXoaNhaMay;

        public NhaMayViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTenNhaMay = itemView.findViewById(R.id.tvTenNhaMay);
            tvMaNhaMay = itemView.findViewById(R.id.tvMaNhaMay);
            tvDiaChi = itemView.findViewById(R.id.tvDiaChi);
            tvSoDienThoai = itemView.findViewById(R.id.tvSoDienThoai);
            btnXoaNhaMay = itemView.findViewById(R.id.btnXoaNhaMay);
        }
    }
}

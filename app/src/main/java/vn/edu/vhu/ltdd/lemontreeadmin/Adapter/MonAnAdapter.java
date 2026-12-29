package vn.edu.vhu.ltdd.lemontreeadmin.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import vn.edu.vhu.ltdd.lemontreeadmin.MoHinhDuLieu.MonAn;
import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class MonAnAdapter extends RecyclerView.Adapter<MonAnAdapter.MonAnViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(MonAn monAn, int position);
    }

    public interface OnDoiTrangThaiListener {
        void onDoiTrangThai(MonAn monAn, boolean trangThaiMoi);
    }

    public interface OnXoaMonListener {
        void onXoaMon(MonAn monAn, int position);
    }

    private final List<MonAn> danhSach = new ArrayList<>();
    private OnItemClickListener itemClickListener;
    private OnDoiTrangThaiListener listener;
    private OnXoaMonListener xoaListener;

    public MonAnAdapter(List<MonAn> danhSach) {
        capNhatDanhSach(danhSach);
    }

    public void capNhatDanhSach(List<MonAn> dsMoi) {
        danhSach.clear();
        if (dsMoi != null) {
            for (MonAn m : dsMoi) {
                if (m != null) {
                    danhSach.add(m);
                }
            }
        }
        notifyDataSetChanged();
    }

    public void setOnItemClickListener(OnItemClickListener itemClickListener) {
        this.itemClickListener = itemClickListener;
    }

    public void setOnDoiTrangThaiListener(OnDoiTrangThaiListener listener) {
        this.listener = listener;
    }

    public void setOnXoaMonListener(OnXoaMonListener xoaListener) {
        this.xoaListener = xoaListener;
    }

    @NonNull
    @Override
    public MonAnViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_mon_an, parent, false);
        return new MonAnViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MonAnViewHolder holder, int position) {
        if (position < 0 || position >= danhSach.size()) {
            return;
        }
        MonAn mon = danhSach.get(position);
        if (mon == null) {
            return;
        }

        String ten = (mon.tenMon != null && !mon.tenMon.trim().isEmpty())
                ? mon.tenMon.trim()
                : "Chưa có tên món";
        String loai = (mon.loai != null && !mon.loai.trim().isEmpty())
                ? mon.loai.trim()
                : "THUONG";
        String caloText = mon.calo > 0 ? (mon.calo + " kcal") : "Chưa rõ calo";
        String moTaText = (mon.moTa != null && !mon.moTa.trim().isEmpty())
                ? mon.moTa.trim()
                : "Không có";
        String nguyenLieuText = (mon.nguyenLieu != null && !mon.nguyenLieu.trim().isEmpty())
                ? mon.nguyenLieu.trim()
                : "Chưa cập nhật";
        String diUngText = (mon.canhBaoDiUng != null && !mon.canhBaoDiUng.trim().isEmpty())
                ? mon.canhBaoDiUng.trim()
                : "Không có";

        holder.tvTenMon.setText(ten);
        if (holder.tvGiaMon != null) {
            holder.tvGiaMon.setText("Loại: " + loai + " • " + caloText);
        }
        holder.tvMoTaMon.setText("Mô tả: " + moTaText);
        holder.tvNguyenLieuMon.setText("Nguyên liệu: " + nguyenLieuText);
        holder.tvDiUngMon.setText("Cảnh báo dị ứng: " + diUngText);

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION || pos >= danhSach.size()) {
                return;
            }
            MonAn item = danhSach.get(pos);
            if (item == null) {
                return;
            }
            if (itemClickListener != null) {
                itemClickListener.onItemClick(item, pos);
            } else if (listener != null) {
                listener.onDoiTrangThai(item, true);
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (xoaListener != null) {
                int pos = holder.getBindingAdapterPosition();
                if (pos == RecyclerView.NO_POSITION || pos >= danhSach.size()) {
                    return false;
                }
                MonAn item = danhSach.get(pos);
                if (item != null) {
                    xoaListener.onXoaMon(item, pos);
                    return true;
                }
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return danhSach.size();
    }

    static class MonAnViewHolder extends RecyclerView.ViewHolder {
        TextView tvTenMon, tvGiaMon, tvMoTaMon, tvNguyenLieuMon, tvDiUngMon;

        public MonAnViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTenMon = itemView.findViewById(R.id.tvTenMon);
            tvGiaMon = itemView.findViewById(R.id.tvGiaMon);
            tvMoTaMon = itemView.findViewById(R.id.tvMoTaMon);
            tvNguyenLieuMon = itemView.findViewById(R.id.tvNguyenLieuMon);
            tvDiUngMon = itemView.findViewById(R.id.tvDiUngMon);
        }
    }
}

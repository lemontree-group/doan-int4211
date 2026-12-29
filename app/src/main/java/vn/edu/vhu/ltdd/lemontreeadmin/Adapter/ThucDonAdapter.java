package vn.edu.vhu.ltdd.lemontreeadmin.Adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

import vn.edu.vhu.ltdd.lemontreeadmin.R;

public class ThucDonAdapter extends ArrayAdapter<ThucDonAdapter.ThucDonRow> {

    public static class ThucDonRow {
        public final String dong1;
        public final String dong2;

        public ThucDonRow(String dong1, String dong2) {
            this.dong1 = dong1;
            this.dong2 = dong2;
        }
    }

    private final LayoutInflater inflater;

    public ThucDonAdapter(@NonNull Context context, @NonNull List<ThucDonRow> items) {
        super(context, 0, items);
        this.inflater = LayoutInflater.from(context);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        View row = convertView != null
                ? convertView
                : inflater.inflate(R.layout.item_thuc_don, parent, false);

        TextView tv1 = row.findViewById(R.id.tvDong1ThucDon);
        TextView tv2 = row.findViewById(R.id.tvDong2ThucDon);

        ThucDonRow item = getItem(position);
        if (item != null) {
            tv1.setText(item.dong1);
            tv2.setText(item.dong2);
            tv1.setTextColor(Color.parseColor("#111827"));
            tv2.setTextColor(Color.parseColor("#374151"));
            tv1.setSingleLine(false);
            tv2.setSingleLine(false);
        }
        return row;
    }
}

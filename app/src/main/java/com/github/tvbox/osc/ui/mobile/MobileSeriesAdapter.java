package com.github.tvbox.osc.ui.mobile;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.github.tvbox.osc.R;
import com.github.tvbox.osc.bean.VodInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * 选集网格。
 */
public class MobileSeriesAdapter extends RecyclerView.Adapter<MobileSeriesAdapter.Holder> {

    public interface OnSeriesClickListener {
        void onSeriesClick(int position);
    }

    private final List<VodInfo.VodSeries> data = new ArrayList<>();
    private final OnSeriesClickListener listener;

    public MobileSeriesAdapter(OnSeriesClickListener listener) {
        this.listener = listener;
    }

    public void setData(List<VodInfo.VodSeries> list) {
        data.clear();
        if (list != null) {
            data.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.m_item_series, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        final int index = position;
        VodInfo.VodSeries series = data.get(position);
        holder.text.setText(series.name == null ? "" : series.name);
        boolean selected = series.selected;
        holder.text.setBackgroundResource(selected ? R.drawable.m_bg_chip_selected : R.drawable.m_bg_chip);
        holder.text.setTextColor(ContextCompat.getColor(holder.itemView.getContext(),
                selected ? R.color.m_text_on_primary : R.color.sun_text));
        holder.text.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSeriesClick(index);
            }
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView text;

        Holder(@NonNull View itemView) {
            super(itemView);
            text = itemView.findViewById(R.id.m_tv_series);
        }
    }
}

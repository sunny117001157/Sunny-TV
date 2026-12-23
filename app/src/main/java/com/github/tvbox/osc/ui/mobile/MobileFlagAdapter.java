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
 * 详情页的线路（播放来源）横向标签。
 */
public class MobileFlagAdapter extends RecyclerView.Adapter<MobileFlagAdapter.Holder> {

    public interface OnFlagClickListener {
        void onFlagClick(int position);
    }

    private final List<VodInfo.VodSeriesFlag> data = new ArrayList<>();
    private final OnFlagClickListener listener;

    public MobileFlagAdapter(OnFlagClickListener listener) {
        this.listener = listener;
    }

    public void setData(List<VodInfo.VodSeriesFlag> list) {
        data.clear();
        if (list != null) {
            data.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.m_item_flag, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        final int index = position;
        VodInfo.VodSeriesFlag flag = data.get(position);
        holder.text.setText(flag.name == null ? "" : flag.name);
        boolean selected = flag.selected;
        holder.text.setBackgroundResource(selected ? R.drawable.m_bg_chip_selected : R.drawable.m_bg_chip);
        holder.text.setTextColor(ContextCompat.getColor(holder.itemView.getContext(),
                selected ? R.color.m_text_on_primary : R.color.sun_text));
        holder.text.setOnClickListener(v -> {
            if (listener != null) {
                listener.onFlagClick(index);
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
            text = itemView.findViewById(R.id.m_tv_flag);
        }
    }
}

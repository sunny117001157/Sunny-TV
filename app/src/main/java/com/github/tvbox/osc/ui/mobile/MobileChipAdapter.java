package com.github.tvbox.osc.ui.mobile;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.github.tvbox.osc.R;

import java.util.ArrayList;
import java.util.List;

/**
 * 横向小标签：搜索历史、筛选取值。
 */
public class MobileChipAdapter extends RecyclerView.Adapter<MobileChipAdapter.Holder> {

    public interface OnChipClickListener {
        void onChipClick(int position);
    }

    private final List<String> labels = new ArrayList<>();
    private final OnChipClickListener listener;
    private int selected = -1;

    public MobileChipAdapter(OnChipClickListener listener) {
        this.listener = listener;
    }

    public void setData(List<String> list) {
        labels.clear();
        if (list != null) {
            labels.addAll(list);
        }
        notifyDataSetChanged();
    }

    public String getItemText(int position) {
        return position >= 0 && position < labels.size() ? labels.get(position) : "";
    }

    public void setSelected(int position) {
        if (position == selected) {
            return;
        }
        int old = selected;
        selected = position;
        if (old >= 0 && old < labels.size()) {
            notifyItemChanged(old);
        }
        if (position >= 0 && position < labels.size()) {
            notifyItemChanged(position);
        }
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.m_item_chip, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        final int index = position;
        holder.text.setText(labels.get(position));
        boolean isSelected = position == selected;
        holder.text.setBackgroundResource(isSelected ? R.drawable.m_bg_chip_selected : R.drawable.m_bg_chip);
        holder.text.setTextColor(ContextCompat.getColor(holder.itemView.getContext(),
                isSelected ? R.color.m_text_on_primary : R.color.sun_text));
        holder.text.setOnClickListener(v -> {
            if (listener != null) {
                listener.onChipClick(index);
            }
        });
    }

    @Override
    public int getItemCount() {
        return labels.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView text;

        Holder(@NonNull View itemView) {
            super(itemView);
            text = itemView.findViewById(R.id.m_tv_chip);
        }
    }
}

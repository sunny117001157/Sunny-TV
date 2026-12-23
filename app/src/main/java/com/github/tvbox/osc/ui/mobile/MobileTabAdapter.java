package com.github.tvbox.osc.ui.mobile;

import android.graphics.Typeface;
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
 * 横向分类标签。
 */
public class MobileTabAdapter extends RecyclerView.Adapter<MobileTabAdapter.Holder> {

    public interface OnTabClickListener {
        void onTabClick(int position);
    }

    private final List<String> labels = new ArrayList<>();
    private final OnTabClickListener listener;
    private int selected;

    public MobileTabAdapter(OnTabClickListener listener) {
        this.listener = listener;
    }

    public void setData(List<String> list) {
        labels.clear();
        if (list != null) {
            labels.addAll(list);
        }
        if (selected >= labels.size()) {
            selected = 0;
        }
        notifyDataSetChanged();
    }

    public void setSelected(int position) {
        if (position < 0 || position >= labels.size() || position == selected) {
            return;
        }
        int old = selected;
        selected = position;
        if (old >= 0 && old < labels.size()) {
            notifyItemChanged(old);
        }
        notifyItemChanged(position);
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.m_item_tab, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        final int index = position;
        holder.text.setText(labels.get(position));
        boolean isSelected = position == selected;
        holder.text.setTextColor(ContextCompat.getColor(holder.itemView.getContext(),
                isSelected ? R.color.sun_primary : R.color.sun_text_secondary));
        holder.text.setTypeface(null, isSelected ? Typeface.BOLD : Typeface.NORMAL);
        holder.text.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTabClick(index);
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
            text = itemView.findViewById(R.id.m_tv_tab);
        }
    }
}

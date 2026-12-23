package com.github.tvbox.osc.ui.mobile;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.github.tvbox.osc.R;

import java.util.ArrayList;
import java.util.List;

/**
 * 底部弹窗里的单选列表。
 */
public class MobileSheetAdapter extends RecyclerView.Adapter<MobileSheetAdapter.Holder> {

    public static class Option {
        public final String id;
        public final String label;
        public final boolean selected;

        public Option(String id, String label, boolean selected) {
            this.id = id;
            this.label = label;
            this.selected = selected;
        }
    }

    public interface OnOptionClickListener {
        void onOptionClick(Option option);
    }

    private final List<Option> data = new ArrayList<>();
    private final OnOptionClickListener listener;

    public MobileSheetAdapter(List<Option> list, OnOptionClickListener listener) {
        if (list != null) {
            data.addAll(list);
        }
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.m_item_sheet_option, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        final Option option = data.get(position);
        holder.text.setText(option.label == null ? "" : option.label);
        holder.check.setVisibility(option.selected ? View.VISIBLE : View.GONE);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onOptionClick(option);
            }
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView text;
        final ImageView check;

        Holder(@NonNull View itemView) {
            super(itemView);
            text = itemView.findViewById(R.id.m_tv_option);
            check = itemView.findViewById(R.id.m_iv_option_check);
        }
    }
}

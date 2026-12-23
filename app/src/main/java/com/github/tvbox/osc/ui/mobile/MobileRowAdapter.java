package com.github.tvbox.osc.ui.mobile;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.github.tvbox.osc.R;

import java.util.ArrayList;
import java.util.List;

/**
 * 设置页 / 我的页的通用行：分组标题、普通行（标题 + 当前值）、输入行（输入框 + 保存）。
 */
public class MobileRowAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public static final int TYPE_HEADER = 0;
    public static final int TYPE_ROW = 1;
    public static final int TYPE_INPUT = 2;

    public interface OnSaveListener {
        void onSave(String text);
    }

    public static class Item {
        public int type;
        public String title;
        public String value;
        public String text;
        public String hint;
        public String action;
        public int icon;
        public View.OnClickListener onClick;
        public OnSaveListener onSave;

        public static Item header(String title) {
            Item item = new Item();
            item.type = TYPE_HEADER;
            item.title = title;
            return item;
        }

        public static Item row(String title, String value, int icon, View.OnClickListener onClick) {
            Item item = new Item();
            item.type = TYPE_ROW;
            item.title = title;
            item.value = value;
            item.icon = icon;
            item.onClick = onClick;
            return item;
        }

        public static Item input(String title, String text, String hint, String action, OnSaveListener onSave) {
            Item item = new Item();
            item.type = TYPE_INPUT;
            item.title = title;
            item.text = text;
            item.hint = hint;
            item.action = action;
            item.onSave = onSave;
            return item;
        }
    }

    private final List<Item> items = new ArrayList<>();

    public void setItems(List<Item> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    public List<Item> getItems() {
        return items;
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).type;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_HEADER) {
            return new HeaderHolder(inflater.inflate(R.layout.m_item_row_header, parent, false));
        }
        if (viewType == TYPE_INPUT) {
            return new InputHolder(inflater.inflate(R.layout.m_item_row_input, parent, false));
        }
        return new RowHolder(inflater.inflate(R.layout.m_item_row, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        final Item item = items.get(position);
        if (holder instanceof HeaderHolder) {
            ((HeaderHolder) holder).title.setText(item.title == null ? "" : item.title);
            return;
        }
        if (holder instanceof InputHolder) {
            InputHolder inputHolder = (InputHolder) holder;
            inputHolder.label.setText(item.title == null ? "" : item.title);
            inputHolder.input.setHint(item.hint == null ? "" : item.hint);
            if (!TextUtils.equals(inputHolder.input.getText(), item.text)) {
                inputHolder.input.setText(item.text == null ? "" : item.text);
            }
            inputHolder.save.setText(item.action == null ? "" : item.action);
            inputHolder.save.setOnClickListener(v -> {
                item.text = inputHolder.input.getText().toString().trim();
                if (item.onSave != null) {
                    item.onSave.onSave(item.text);
                }
            });
            return;
        }
        RowHolder rowHolder = (RowHolder) holder;
        rowHolder.title.setText(item.title == null ? "" : item.title);
        if (item.icon != 0) {
            rowHolder.icon.setVisibility(View.VISIBLE);
            rowHolder.icon.setImageResource(item.icon);
        } else {
            rowHolder.icon.setVisibility(View.GONE);
        }
        if (TextUtils.isEmpty(item.value)) {
            rowHolder.value.setVisibility(View.GONE);
        } else {
            rowHolder.value.setVisibility(View.VISIBLE);
            rowHolder.value.setText(item.value);
        }
        rowHolder.arrow.setVisibility(item.onClick == null ? View.GONE : View.VISIBLE);
        rowHolder.itemView.setOnClickListener(item.onClick);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class HeaderHolder extends RecyclerView.ViewHolder {
        final TextView title;

        HeaderHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.m_tv_row_header);
        }
    }

    static class RowHolder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView title;
        final TextView value;
        final ImageView arrow;

        RowHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.m_iv_row_icon);
            title = itemView.findViewById(R.id.m_tv_row_title);
            value = itemView.findViewById(R.id.m_tv_row_value);
            arrow = itemView.findViewById(R.id.m_iv_row_arrow);
        }
    }

    static class InputHolder extends RecyclerView.ViewHolder {
        final TextView label;
        final EditText input;
        final TextView save;

        InputHolder(@NonNull View itemView) {
            super(itemView);
            label = itemView.findViewById(R.id.m_tv_input_label);
            input = itemView.findViewById(R.id.m_et_input);
            save = itemView.findViewById(R.id.m_btn_input_save);
        }
    }
}

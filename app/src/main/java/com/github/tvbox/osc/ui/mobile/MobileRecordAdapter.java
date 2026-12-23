package com.github.tvbox.osc.ui.mobile;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.github.tvbox.osc.R;
import com.github.tvbox.osc.api.ApiConfig;
import com.github.tvbox.osc.bean.SourceBean;
import com.github.tvbox.osc.bean.VodInfo;
import com.github.tvbox.osc.cache.VodCollect;

import java.util.ArrayList;
import java.util.List;

/**
 * 观看历史（VodInfo）/ 我的收藏（VodCollect）列表。
 */
public class MobileRecordAdapter extends RecyclerView.Adapter<MobileRecordAdapter.Holder> {

    public interface OnItemClickListener {
        void onItemClick(Object item, int position);
    }

    private final List<Object> data = new ArrayList<>();
    private final boolean collect;
    private final OnItemClickListener listener;
    private boolean deleteMode;

    public MobileRecordAdapter(boolean collect, OnItemClickListener listener) {
        this.collect = collect;
        this.listener = listener;
    }

    public void setData(List<?> list) {
        data.clear();
        if (list != null) {
            data.addAll(list);
        }
        notifyDataSetChanged();
    }

    public Object getItem(int position) {
        return position >= 0 && position < data.size() ? data.get(position) : null;
    }

    public void remove(int position) {
        if (position < 0 || position >= data.size()) {
            return;
        }
        data.remove(position);
        notifyItemRemoved(position);
    }

    public void setDeleteMode(boolean deleteMode) {
        this.deleteMode = deleteMode;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.m_item_record, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        final int index = position;
        Object item = data.get(position);
        String name;
        String pic;
        String sourceKey;
        String sub;
        if (collect) {
            VodCollect record = (VodCollect) item;
            name = record.name;
            pic = record.pic;
            sourceKey = record.sourceKey;
            sub = null;
        } else {
            VodInfo info = (VodInfo) item;
            name = info.name;
            pic = info.pic;
            sourceKey = info.sourceKey;
            sub = info.note;
        }

        holder.name.setText(name == null ? "" : name);
        if (TextUtils.isEmpty(sub)) {
            holder.sub.setVisibility(View.GONE);
        } else {
            holder.sub.setVisibility(View.VISIBLE);
            holder.sub.setText(sub);
        }

        String siteName = getSiteName(sourceKey);
        if (TextUtils.isEmpty(siteName)) {
            holder.source.setVisibility(View.GONE);
        } else {
            holder.source.setVisibility(View.VISIBLE);
            holder.source.setText(holder.itemView.getContext().getString(R.string.m_source_label, siteName));
        }

        holder.delete.setVisibility(deleteMode ? View.VISIBLE : View.GONE);
        MobileUtils.loadPoster(holder.itemView.getContext(), holder.poster, pic);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(item, index);
            }
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    private String getSiteName(String sourceKey) {
        if (TextUtils.isEmpty(sourceKey)) {
            return "";
        }
        try {
            SourceBean bean = ApiConfig.get().getSource(sourceKey);
            return bean == null ? "" : bean.getName();
        } catch (Throwable th) {
            return "";
        }
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView poster;
        final TextView name;
        final TextView sub;
        final TextView source;
        final ImageView delete;

        Holder(@NonNull View itemView) {
            super(itemView);
            poster = itemView.findViewById(R.id.m_iv_record);
            name = itemView.findViewById(R.id.m_tv_record_name);
            sub = itemView.findViewById(R.id.m_tv_record_sub);
            source = itemView.findViewById(R.id.m_tv_record_source);
            delete = itemView.findViewById(R.id.m_iv_record_delete);
        }
    }
}

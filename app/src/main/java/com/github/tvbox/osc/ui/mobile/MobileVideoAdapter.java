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
import com.github.tvbox.osc.bean.Movie;
import com.github.tvbox.osc.bean.SourceBean;

import java.util.ArrayList;
import java.util.List;

/**
 * 视频网格（首页推荐 / 分类 / 搜索结果）。搜索结果会多显示一个站点名角标。
 */
public class MobileVideoAdapter extends RecyclerView.Adapter<MobileVideoAdapter.Holder> {

    public interface OnItemClickListener {
        void onItemClick(Movie.Video video, int position);
    }

    private final List<Movie.Video> data = new ArrayList<>();
    private final OnItemClickListener listener;
    private final boolean showSite;
    private int spanCount = 3;
    private int itemWidth;

    public MobileVideoAdapter(OnItemClickListener listener, boolean showSite) {
        this.listener = listener;
        this.showSite = showSite;
    }

    public void setSpanCount(int spanCount) {
        this.spanCount = Math.max(1, spanCount);
    }

    public void setData(List<Movie.Video> list) {
        data.clear();
        if (list != null) {
            data.addAll(list);
        }
        notifyDataSetChanged();
    }

    public void addData(List<Movie.Video> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        int start = data.size();
        data.addAll(list);
        notifyItemRangeInserted(start, list.size());
    }

    public List<Movie.Video> getData() {
        return data;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.m_item_video, parent, false);
        int width = parent.getWidth();
        if (width > 0) {
            int available = width - parent.getPaddingLeft() - parent.getPaddingRight();
            itemWidth = available / spanCount;
        }
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        final Movie.Video video = data.get(position);
        holder.name.setText(video.name == null ? "" : video.name);

        String note = video.note;
        if (TextUtils.isEmpty(note)) {
            note = video.state;
        }
        if (TextUtils.isEmpty(note)) {
            holder.note.setVisibility(View.GONE);
        } else {
            holder.note.setVisibility(View.VISIBLE);
            holder.note.setText(note);
        }

        if (showSite) {
            String siteName = getSiteName(video.sourceKey);
            if (TextUtils.isEmpty(siteName)) {
                holder.badge.setVisibility(View.GONE);
            } else {
                holder.badge.setVisibility(View.VISIBLE);
                holder.badge.setText(siteName);
            }
        } else {
            holder.badge.setVisibility(View.GONE);
        }

        MobileUtils.loadPoster(holder.itemView.getContext(), holder.poster, video.pic);

        // 海报按 2:3 的比例撑满一列
        if (itemWidth > 0) {
            ViewGroup.LayoutParams params = holder.poster.getLayoutParams();
            int height = (int) (itemWidth * 1.5f);
            if (params.height != height) {
                params.height = height;
                holder.poster.setLayoutParams(params);
            }
        }

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos == RecyclerView.NO_POSITION || listener == null) {
                return;
            }
            listener.onItemClick(data.get(pos), pos);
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
        final TextView note;
        final TextView badge;

        Holder(@NonNull View itemView) {
            super(itemView);
            poster = itemView.findViewById(R.id.m_iv_poster);
            name = itemView.findViewById(R.id.m_tv_name);
            note = itemView.findViewById(R.id.m_tv_note);
            badge = itemView.findViewById(R.id.m_tv_badge);
        }
    }
}

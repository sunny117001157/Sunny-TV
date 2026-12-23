package com.github.tvbox.osc.ui.mobile;

import android.content.Intent;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.tvbox.osc.R;
import com.github.tvbox.osc.api.ApiConfig;
import com.github.tvbox.osc.bean.AbsXml;
import com.github.tvbox.osc.bean.Movie;
import com.github.tvbox.osc.bean.SourceBean;
import com.github.tvbox.osc.bean.VodInfo;
import com.github.tvbox.osc.cache.RoomDataManger;
import com.github.tvbox.osc.event.RefreshEvent;
import com.github.tvbox.osc.viewmodel.SourceViewModel;
import com.lzy.okgo.OkGo;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * 手机端详情页：海报 / 标题 / 简介 / 线路 / 选集，播放与收藏的写法和电视端 DetailActivity 一致。
 */
public class MobileDetailActivity extends MobileBaseActivity {

    private String vodId;
    private String sourceKey;
    private String firstSourceKey;
    private String vodName = "";
    private String vodPicture = "";

    private SourceViewModel sourceViewModel;
    private Movie.Video video;
    private VodInfo vodInfo;
    private boolean detailLoaded;
    private boolean descExpanded;

    private View scroll;
    private ImageView ivPoster;
    private TextView tvTitle;
    private TextView tvMeta;
    private TextView tvPeople;
    private TextView tvSource;
    private TextView tvDesc;
    private TextView btnPlay;
    private TextView btnCollect;
    private TextView btnReverse;
    private TextView tvEmptySeries;
    private TextView tvLinesLabel;
    private View episodesHeader;
    private RecyclerView rvFlags;
    private RecyclerView rvSeries;
    private MobileFlagAdapter flagAdapter;
    private MobileSeriesAdapter seriesAdapter;

    @Override
    protected int getLayoutResID() {
        return R.layout.m_activity_detail;
    }

    @Override
    protected void initView() {
        setupStateView();
        setupBack(findViewById(R.id.m_btn_back));
        scroll = findViewById(R.id.m_scroll);
        ivPoster = findViewById(R.id.m_iv_poster);
        tvTitle = findViewById(R.id.m_tv_title);
        tvMeta = findViewById(R.id.m_tv_meta);
        tvPeople = findViewById(R.id.m_tv_people);
        tvSource = findViewById(R.id.m_tv_source);
        tvDesc = findViewById(R.id.m_tv_desc);
        btnPlay = findViewById(R.id.m_btn_play);
        btnCollect = findViewById(R.id.m_btn_collect);
        btnReverse = findViewById(R.id.m_btn_reverse);
        tvEmptySeries = findViewById(R.id.m_tv_empty_series);
        tvLinesLabel = findViewById(R.id.m_tv_lines_label);
        episodesHeader = findViewById(R.id.m_ll_episodes_header);
        rvFlags = findViewById(R.id.m_rv_flags);
        rvSeries = findViewById(R.id.m_rv_series);

        flagAdapter = new MobileFlagAdapter(this::onFlagClick);
        rvFlags.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvFlags.setAdapter(flagAdapter);

        seriesAdapter = new MobileSeriesAdapter(this::onSeriesClick);
        rvSeries.setLayoutManager(new GridLayoutManager(this, MobileUtils.getSpanCount(this)));
        rvSeries.setAdapter(seriesAdapter);

        btnPlay.setOnClickListener(v -> playCurrent());
        btnCollect.setOnClickListener(v -> toggleCollect());
        btnReverse.setOnClickListener(v -> toggleReverse());
        tvDesc.setOnClickListener(v -> toggleDesc());
    }

    @Override
    protected void initData() {
        Intent intent = getIntent();
        vodId = intent == null ? null : intent.getStringExtra("id");
        sourceKey = intent == null ? null : intent.getStringExtra("sourceKey");
        firstSourceKey = sourceKey;
        if (intent != null) {
            String title = intent.getStringExtra("title");
            String picture = intent.getStringExtra("picture");
            vodName = title == null ? "" : title;
            vodPicture = picture == null ? "" : picture;
        }

        sourceViewModel = new ViewModelProvider(this).get(SourceViewModel.class);
        sourceViewModel.detailResult.observe(this, this::onDetailResult);
        EventBus.getDefault().register(this);
        loadDetail();
    }

    private void loadDetail() {
        updateCollectState();
        if (TextUtils.isEmpty(vodId) || TextUtils.isEmpty(sourceKey) || ApiConfig.get().getSource(sourceKey) == null) {
            showEmpty(getString(R.string.m_empty_detail), null, getString(R.string.m_action_search_other),
                    v -> openSearch(), null, null);
            return;
        }
        detailLoaded = false;
        scroll.setVisibility(View.GONE);
        showLoading();
        sourceViewModel.getDetail(sourceKey, vodId);
    }

    private void onDetailResult(AbsXml absXml) {
        if (absXml != null && !TextUtils.isEmpty(absXml.sourceKey) && !TextUtils.equals(absXml.sourceKey, sourceKey)
                && !("push_fallback".equals(absXml.sourceKey) && "push_agent".equals(sourceKey))) {
            return;
        }
        if (absXml == null || absXml.movie == null || absXml.movie.videoList == null || absXml.movie.videoList.isEmpty()) {
            showDetailEmpty();
            return;
        }
        if (!TextUtils.isEmpty(absXml.msg) && !"数据列表".equals(absXml.msg)) {
            toast(absXml.msg);
            showDetailEmpty();
            return;
        }

        // 与 DetailActivity 一致：详情数据 -> VodInfo
        video = absXml.movie.videoList.get(0);
        video.id = vodId;
        if (TextUtils.isEmpty(video.name)) {
            video.name = vodName;
        }
        if (TextUtils.isEmpty(video.name)) {
            video.name = "TVBox";
        }
        if ((video.pic == null || video.pic.isEmpty()) && !vodPicture.isEmpty()) {
            video.pic = vodPicture;
        }
        vodInfo = new VodInfo();
        vodInfo.setVideo(video);
        vodInfo.sourceKey = TextUtils.isEmpty(video.sourceKey) ? sourceKey : video.sourceKey;
        sourceKey = vodInfo.sourceKey;

        bindInfo();
        if (vodInfo.seriesMap == null || vodInfo.seriesMap.isEmpty()) {
            showNoEpisodes();
            return;
        }

        restoreRecord();
        rvFlags.setVisibility(View.VISIBLE);
        tvLinesLabel.setVisibility(View.VISIBLE);
        episodesHeader.setVisibility(View.VISIBLE);
        rvSeries.setVisibility(View.VISIBLE);
        tvEmptySeries.setVisibility(View.GONE);
        btnPlay.setEnabled(true);
        btnPlay.setAlpha(1f);
        refreshLines();
        refreshSeries();

        detailLoaded = true;
        scroll.setVisibility(View.VISIBLE);
        showContent();
        updatePlayButton();
    }

    private void bindInfo() {
        tvTitle.setText(video.name);

        List<String> meta = new ArrayList<>();
        if (video.year > 0) {
            meta.add(String.valueOf(video.year));
        }
        if (!TextUtils.isEmpty(video.area)) {
            meta.add(video.area);
        }
        if (!TextUtils.isEmpty(video.type)) {
            meta.add(MobileUtils.stripHtml(video.type));
        }
        if (!TextUtils.isEmpty(video.note)) {
            meta.add(video.note);
        } else if (!TextUtils.isEmpty(video.state)) {
            meta.add(video.state);
        }
        if (meta.isEmpty()) {
            tvMeta.setVisibility(View.GONE);
        } else {
            tvMeta.setVisibility(View.VISIBLE);
            tvMeta.setText(TextUtils.join(" · ", meta));
        }

        String director = MobileUtils.stripHtml(video.director);
        String actor = MobileUtils.stripHtml(video.actor);
        if (director.isEmpty() && actor.isEmpty()) {
            tvPeople.setVisibility(View.GONE);
        } else {
            tvPeople.setVisibility(View.VISIBLE);
            StringBuilder people = new StringBuilder();
            if (!director.isEmpty()) {
                people.append("导演：").append(director);
            }
            if (!actor.isEmpty()) {
                if (people.length() > 0) {
                    people.append("\n");
                }
                people.append("演员：").append(actor);
            }
            tvPeople.setText(people.toString());
        }

        SourceBean displaySource = ApiConfig.get().getSource(firstSourceKey);
        if (displaySource == null) {
            displaySource = ApiConfig.get().getSource(sourceKey);
        }
        if (displaySource == null) {
            tvSource.setVisibility(View.GONE);
        } else {
            tvSource.setVisibility(View.VISIBLE);
            tvSource.setText(getString(R.string.m_source_label, displaySource.getName()));
        }

        String des = MobileUtils.stripHtml(video.des);
        if (des.isEmpty()) {
            tvDesc.setVisibility(View.GONE);
        } else {
            descExpanded = false;
            tvDesc.setVisibility(View.VISIBLE);
            tvDesc.setText(des);
            tvDesc.setMaxLines(3);
        }

        MobileUtils.loadPoster(this, ivPoster, video.pic);
    }

    /** 读取观看记录，恢复上次的线路 / 集数 / 播放器配置 / 正倒序 */
    private void restoreRecord() {
        VodInfo record = RoomDataManger.getVodInfo(sourceKey, vodId);
        if (record != null) {
            vodInfo.playIndex = Math.max(record.playIndex, 0);
            vodInfo.playFlag = record.playFlag;
            vodInfo.playerCfg = record.playerCfg;
            vodInfo.reverseSort = record.reverseSort;
        } else {
            vodInfo.playIndex = 0;
            vodInfo.playFlag = null;
            vodInfo.playerCfg = "";
            vodInfo.reverseSort = false;
        }
        if (vodInfo.reverseSort) {
            vodInfo.reverse();
        }
        if (vodInfo.playFlag == null || !vodInfo.seriesMap.containsKey(vodInfo.playFlag)) {
            vodInfo.playFlag = (String) vodInfo.seriesMap.keySet().toArray()[0];
        }
        List<VodInfo.VodSeries> list = vodInfo.seriesMap.get(vodInfo.playFlag);
        vodInfo.playIndex = Math.max(0, Math.min(vodInfo.playIndex, list.size() - 1));
        if (vodInfo.seriesFlags != null) {
            for (VodInfo.VodSeriesFlag flag : vodInfo.seriesFlags) {
                flag.selected = flag.name != null && flag.name.equals(vodInfo.playFlag);
            }
        }
        for (List<VodInfo.VodSeries> seriesList : vodInfo.seriesMap.values()) {
            if (seriesList == null) {
                continue;
            }
            for (VodInfo.VodSeries series : seriesList) {
                series.selected = false;
            }
        }
        list.get(vodInfo.playIndex).selected = true;
        btnReverse.setText(vodInfo.reverseSort ? R.string.m_sort_reverse : R.string.m_sort_forward);
    }

    private void refreshLines() {
        flagAdapter.setData(vodInfo.seriesFlags);
    }

    private void refreshSeries() {
        List<VodInfo.VodSeries> list = vodInfo.seriesMap.get(vodInfo.playFlag);
        seriesAdapter.setData(list);
        boolean multiple = list != null && list.size() > 1;
        btnReverse.setVisibility(multiple ? View.VISIBLE : View.GONE);
        final int index = vodInfo.playIndex;
        rvSeries.post(() -> rvSeries.scrollToPosition(Math.max(0, index)));
    }

    private void onFlagClick(int position) {
        if (vodInfo == null || vodInfo.seriesFlags == null || position < 0 || position >= vodInfo.seriesFlags.size()) {
            return;
        }
        VodInfo.VodSeriesFlag flag = vodInfo.seriesFlags.get(position);
        if (flag == null || TextUtils.equals(flag.name, vodInfo.playFlag)) {
            return;
        }
        List<VodInfo.VodSeries> oldList = vodInfo.seriesMap.get(vodInfo.playFlag);
        String currentName = null;
        if (oldList != null && vodInfo.playIndex >= 0 && vodInfo.playIndex < oldList.size()) {
            currentName = oldList.get(vodInfo.playIndex).name;
        }
        List<VodInfo.VodSeries> newList = vodInfo.seriesMap.get(flag.name);
        if (newList == null || newList.isEmpty()) {
            return;
        }
        int newIndex = 0;
        if (currentName != null) {
            for (int i = 0; i < newList.size(); i++) {
                if (currentName.equals(newList.get(i).name)) {
                    newIndex = i;
                    break;
                }
            }
        }
        vodInfo.playFlag = flag.name;
        for (VodInfo.VodSeriesFlag item : vodInfo.seriesFlags) {
            item.selected = item.name != null && item.name.equals(vodInfo.playFlag);
        }
        for (List<VodInfo.VodSeries> seriesList : vodInfo.seriesMap.values()) {
            if (seriesList == null) {
                continue;
            }
            for (VodInfo.VodSeries series : seriesList) {
                series.selected = false;
            }
        }
        vodInfo.playIndex = newIndex;
        newList.get(newIndex).selected = true;
        refreshLines();
        refreshSeries();
    }

    private void onSeriesClick(int position) {
        if (vodInfo == null) {
            return;
        }
        List<VodInfo.VodSeries> list = vodInfo.seriesMap.get(vodInfo.playFlag);
        if (list == null || position < 0 || position >= list.size()) {
            return;
        }
        for (VodInfo.VodSeries series : list) {
            series.selected = false;
        }
        list.get(position).selected = true;
        vodInfo.playIndex = position;
        seriesAdapter.notifyDataSetChanged();
        playCurrent();
    }

    private void toggleReverse() {
        if (vodInfo == null || vodInfo.seriesMap == null || vodInfo.seriesMap.isEmpty()) {
            return;
        }
        List<VodInfo.VodSeries> list = vodInfo.seriesMap.get(vodInfo.playFlag);
        if (list == null || list.size() <= 1) {
            return;
        }
        vodInfo.reverseSort = !vodInfo.reverseSort;
        vodInfo.reverse();
        vodInfo.playIndex = (list.size() - 1) - Math.max(0, Math.min(vodInfo.playIndex, list.size() - 1));
        for (VodInfo.VodSeries series : list) {
            series.selected = false;
        }
        list.get(vodInfo.playIndex).selected = true;
        btnReverse.setText(vodInfo.reverseSort ? R.string.m_sort_reverse : R.string.m_sort_forward);
        refreshSeries();
    }

    private void toggleDesc() {
        descExpanded = !descExpanded;
        tvDesc.setMaxLines(descExpanded ? Integer.MAX_VALUE : 3);
    }

    // ---------------- 播放 / 收藏 ----------------

    private void playCurrent() {
        if (vodInfo == null) {
            return;
        }
        MobilePlayerLauncher.play(this, vodInfo, sourceKey, firstSourceKey);
        updatePlayButton();
    }

    private void updatePlayButton() {
        if (vodInfo == null) {
            return;
        }
        String note = "";
        try {
            VodInfo record = RoomDataManger.getVodInfo(sourceKey, vodId);
            if (record != null && record.playNote != null) {
                note = record.playNote;
            }
        } catch (Throwable ignored) {
        }
        if (TextUtils.isEmpty(note)) {
            btnPlay.setText(R.string.m_action_play);
        } else {
            btnPlay.setText(getString(R.string.m_action_continue, note));
        }
    }

    private void toggleCollect() {
        if (vodInfo == null || TextUtils.isEmpty(sourceKey) || TextUtils.isEmpty(vodId)) {
            return;
        }
        if (RoomDataManger.isVodCollect(sourceKey, vodId)) {
            RoomDataManger.deleteVodCollect(sourceKey, vodInfo);
            toast(getString(R.string.m_collect_removed));
        } else {
            RoomDataManger.insertVodCollect(sourceKey, vodInfo);
            toast(getString(R.string.m_collect_added));
        }
        updateCollectState();
    }

    private void updateCollectState() {
        boolean collected = false;
        try {
            collected = !TextUtils.isEmpty(sourceKey) && !TextUtils.isEmpty(vodId)
                    && RoomDataManger.isVodCollect(sourceKey, vodId);
        } catch (Throwable ignored) {
        }
        btnCollect.setText(collected ? R.string.m_action_uncollect : R.string.m_action_collect);
    }

    // ---------------- 播放器回传 ----------------

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onRefresh(RefreshEvent event) {
        if (event.type != RefreshEvent.TYPE_REFRESH || vodInfo == null || event.obj == null) {
            return;
        }
        if (event.obj instanceof VodInfo) {
            syncPlaying((VodInfo) event.obj);
        } else if (event.obj instanceof Integer) {
            int index = (Integer) event.obj;
            List<VodInfo.VodSeries> list = vodInfo.seriesMap == null ? null : vodInfo.seriesMap.get(vodInfo.playFlag);
            if (list != null && index >= 0 && index < list.size()) {
                for (VodInfo.VodSeries series : list) {
                    series.selected = false;
                }
                list.get(index).selected = true;
                vodInfo.playIndex = index;
                seriesAdapter.notifyDataSetChanged();
                MobilePlayerLauncher.saveHistory(vodInfo, firstSourceKey);
            }
        } else if (event.obj instanceof JSONObject) {
            vodInfo.playerCfg = event.obj.toString();
            MobilePlayerLauncher.saveHistory(vodInfo, firstSourceKey);
        }
    }

    private void syncPlaying(VodInfo playing) {
        if (playing == null || vodInfo.seriesMap == null || TextUtils.isEmpty(playing.playFlag)
                || !vodInfo.seriesMap.containsKey(playing.playFlag)) {
            return;
        }
        List<VodInfo.VodSeries> list = vodInfo.seriesMap.get(playing.playFlag);
        if (list == null || list.isEmpty()) {
            return;
        }
        vodInfo.playFlag = playing.playFlag;
        vodInfo.playIndex = Math.max(0, Math.min(playing.playIndex, list.size() - 1));
        if (playing.playerCfg != null) {
            vodInfo.playerCfg = playing.playerCfg;
        }
        if (vodInfo.seriesFlags != null) {
            for (VodInfo.VodSeriesFlag flag : vodInfo.seriesFlags) {
                flag.selected = flag.name != null && flag.name.equals(vodInfo.playFlag);
            }
        }
        for (List<VodInfo.VodSeries> seriesList : vodInfo.seriesMap.values()) {
            if (seriesList == null) {
                continue;
            }
            for (VodInfo.VodSeries series : seriesList) {
                series.selected = false;
            }
        }
        list.get(vodInfo.playIndex).selected = true;
        refreshLines();
        refreshSeries();
        MobilePlayerLauncher.saveHistory(vodInfo, firstSourceKey);
    }

    // ---------------- 状态 ----------------

    private void showDetailEmpty() {
        detailLoaded = false;
        scroll.setVisibility(View.GONE);
        showEmpty(getString(R.string.m_empty_detail), null, getString(R.string.m_action_retry),
                v -> loadDetail(), getString(R.string.m_action_search_other), v -> openSearch());
    }

    private void showNoEpisodes() {
        detailLoaded = true;
        scroll.setVisibility(View.VISIBLE);
        showContent();
        rvFlags.setVisibility(View.GONE);
        tvLinesLabel.setVisibility(View.GONE);
        episodesHeader.setVisibility(View.GONE);
        rvSeries.setVisibility(View.GONE);
        tvEmptySeries.setVisibility(View.VISIBLE);
        btnPlay.setEnabled(false);
        btnPlay.setAlpha(0.4f);
        btnPlay.setText(R.string.m_action_play);
    }

    private void openSearch() {
        String name = video != null && !TextUtils.isEmpty(video.name) ? video.name : vodName;
        if (TextUtils.isEmpty(name)) {
            return;
        }
        Intent intent = new Intent(this, MobileSearchActivity.class);
        intent.putExtra("title", name);
        startActivity(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (detailLoaded) {
            updatePlayButton();
        }
    }

    @Override
    protected void onDestroy() {
        try {
            OkGo.getInstance().cancelTag("detail");
        } catch (Throwable ignored) {
        }
        EventBus.getDefault().unregister(this);
        super.onDestroy();
    }
}

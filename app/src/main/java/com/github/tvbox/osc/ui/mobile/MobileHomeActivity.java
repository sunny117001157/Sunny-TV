package com.github.tvbox.osc.ui.mobile;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.github.tvbox.osc.R;
import com.github.tvbox.osc.api.ApiConfig;
import com.github.tvbox.osc.api.ConfigLoader;
import com.github.tvbox.osc.bean.AbsSortXml;
import com.github.tvbox.osc.bean.AbsXml;
import com.github.tvbox.osc.bean.Movie;
import com.github.tvbox.osc.bean.MovieSort;
import com.github.tvbox.osc.bean.SourceBean;
import com.github.tvbox.osc.ui.activity.LivePlayActivity;
import com.github.tvbox.osc.util.DefaultConfig;
import com.github.tvbox.osc.viewmodel.SourceViewModel;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * 手机端首页：顶栏（站点切换 / 搜索）、分类标签、视频网格（滚动分页）、底部导航。
 */
public class MobileHomeActivity extends MobileBaseActivity {

    private TextView tvSite;
    private RecyclerView rvTabs;
    private RecyclerView rvContent;
    private SwipeRefreshLayout swipeRefresh;
    private View filterBar;
    private TextView tvFilterSummary;
    private TextView btnFilter;
    private LinearLayout bottomNav;

    private SourceViewModel sourceViewModel;
    private MobileTabAdapter tabAdapter;
    private MobileVideoAdapter videoAdapter;

    private final List<MovieSort.SortData> sortList = new ArrayList<>();
    private List<Movie.Video> recommendVideos = new ArrayList<>();
    private int currentTab;
    private MovieSort.SortData currentSort;
    private int page = 1;
    private int maxPage;
    private boolean noMore;
    private boolean loading;
    private boolean pendingReload;
    private boolean folderMode;
    private boolean configReady;
    private String loadingSourceKey;

    @Override
    protected int getLayoutResID() {
        return R.layout.m_activity_home;
    }

    @Override
    protected void initView() {
        setupStateView();
        tvSite = findViewById(R.id.m_tv_site);
        rvTabs = findViewById(R.id.m_rv_tabs);
        rvContent = findViewById(R.id.m_rv_content);
        swipeRefresh = findViewById(R.id.m_swipe);
        filterBar = findViewById(R.id.m_filter_bar);
        tvFilterSummary = findViewById(R.id.m_tv_filter_summary);
        btnFilter = findViewById(R.id.m_btn_filter);
        bottomNav = findViewById(R.id.m_bottom_nav);

        tabAdapter = new MobileTabAdapter(this::onTabClick);
        rvTabs.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvTabs.setAdapter(tabAdapter);

        int spanCount = MobileUtils.getSpanCount(this);
        videoAdapter = new MobileVideoAdapter(this::onVideoClick, false);
        videoAdapter.setSpanCount(spanCount);
        rvContent.setLayoutManager(new GridLayoutManager(this, spanCount));
        rvContent.setAdapter(videoAdapter);
        rvContent.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy > 0 && !recyclerView.canScrollVertically(1)) {
                    loadNextPage();
                }
            }
        });

        swipeRefresh.setColorSchemeResources(R.color.sun_primary);
        swipeRefresh.setOnRefreshListener(this::refreshCurrent);

        findViewById(R.id.m_btn_search).setOnClickListener(v -> openSearch(""));
        findViewById(R.id.m_btn_site).setOnClickListener(v -> showSiteSwitchSheet());
        btnFilter.setOnClickListener(v -> showFilterSheet());
        setupBottomNav();
    }

    @Override
    protected void initData() {
        sourceViewModel = new ViewModelProvider(this).get(SourceViewModel.class);
        sourceViewModel.sortResult.observe(this, this::onSortResult);
        sourceViewModel.listResult.observe(this, this::onListResult);
        sourceViewModel.actionResult.observe(this, this::onActionResult);
        loadConfig();
    }

    // ---------------- 启动与配置 ----------------

    private void loadConfig() {
        configReady = false;
        showLoading();
        new ConfigLoader().load(false, this, new ConfigLoader.Callback() {
            @Override
            public void onReady() {
                configReady = true;
                loadHomeSort();
            }

            @Override
            public void onNoConfig() {
                configReady = false;
                showNoConfig();
            }

            @Override
            public void onError(String msg) {
                configReady = false;
                showError(msg, v -> loadConfig());
            }

            @Override
            public void onNotice(String msg) {
                toast(msg);
            }
        });
    }

    private void showNoConfig() {
        videoAdapter.setData(null);
        tabAdapter.setData(null);
        showEmpty(getString(R.string.m_empty_no_config), getString(R.string.m_empty_no_config_sub),
                getString(R.string.m_action_add_api),
                v -> startActivity(new Intent(this, MobileSettingsActivity.class)), null, null);
    }

    private void loadHomeSort() {
        SourceBean home = ApiConfig.get().getHomeSourceBean();
        tvSite.setText(home.getName());
        loadingSourceKey = home.getKey();
        showLoading();
        sourceViewModel.getSort(loadingSourceKey);
    }

    private void onSortResult(AbsSortXml absXml) {
        if (loadingSourceKey == null) {
            return;
        }
        if (absXml != null && !TextUtils.isEmpty(absXml.sourceKey) && !loadingSourceKey.equals(absXml.sourceKey)) {
            return;
        }
        loadingSourceKey = null;
        sortList.clear();
        if (absXml != null && absXml.classes != null && absXml.classes.sortList != null) {
            List<MovieSort.SortData> adjusted = DefaultConfig.adjustSort(
                    ApiConfig.get().getHomeSourceBean().getKey(), absXml.classes.sortList, false);
            if (adjusted != null) {
                sortList.addAll(adjusted);
            }
        }
        recommendVideos = absXml != null && absXml.videoList != null
                ? new ArrayList<>(absXml.videoList) : new ArrayList<>();

        List<String> labels = new ArrayList<>();
        labels.add(getString(R.string.m_tab_recommend));
        for (MovieSort.SortData data : sortList) {
            labels.add(data.name == null ? "" : data.name);
        }
        tabAdapter.setData(labels);

        if (sortList.isEmpty() && recommendVideos.isEmpty()) {
            videoAdapter.setData(null);
            showEmpty(getString(R.string.m_empty_site), null, getString(R.string.m_action_retry),
                    v -> loadHomeSort(), null, null);
            return;
        }
        selectTab(0, true);
    }

    // ---------------- 分类与列表 ----------------

    private void onTabClick(int position) {
        if (position == currentTab && !folderMode) {
            rvContent.smoothScrollToPosition(0);
            return;
        }
        selectTab(position, false);
    }

    private void selectTab(int position, boolean force) {
        if (position < 0 || position > sortList.size()) {
            return;
        }
        if (!force && position == currentTab && !folderMode) {
            return;
        }
        currentTab = position;
        folderMode = false;
        tabAdapter.setSelected(position);
        rvTabs.smoothScrollToPosition(position);
        filterBar.setVisibility(View.GONE);
        swipeRefresh.setRefreshing(false);
        if (position == 0) {
            showRecommend();
            return;
        }
        currentSort = sortList.get(position - 1);
        loadCategory(true);
    }

    private void showRecommend() {
        if (loading) {
            // 上一个分类的结果还在路上：标记为过期，回来后直接丢弃
            pendingReload = true;
        }
        noMore = true;
        if (recommendVideos.isEmpty()) {
            videoAdapter.setData(null);
            showEmpty(getString(R.string.m_empty_recommend), null, getString(R.string.m_action_retry),
                    v -> loadHomeSort(), null, null);
            return;
        }
        videoAdapter.setData(recommendVideos);
        rvContent.scrollToPosition(0);
        showContent();
    }

    private void loadCategory(boolean reset) {
        if (currentSort == null) {
            return;
        }
        if (reset) {
            page = 1;
            maxPage = 0;
            noMore = false;
            videoAdapter.setData(null);
            rvContent.scrollToPosition(0);
            showLoading();
            updateFilterBar();
        }
        if (loading) {
            // 同一时间只允许一个列表请求在途，等上一个回来后再发新的
            pendingReload = true;
            return;
        }
        loading = true;
        sourceViewModel.getList(currentSort, page);
    }

    private void loadNextPage() {
        if (loading || noMore || folderMode || currentTab == 0 || currentSort == null) {
            return;
        }
        loading = true;
        sourceViewModel.getList(currentSort, page);
    }

    private void onListResult(AbsXml absXml) {
        loading = false;
        swipeRefresh.setRefreshing(false);
        if (pendingReload) {
            pendingReload = false;
            if (currentTab > 0 && !folderMode) {
                loadCategory(true);
            }
            return;
        }
        List<Movie.Video> videos = absXml != null && absXml.movie != null ? absXml.movie.videoList : null;
        if (videos == null || videos.isEmpty()) {
            if (page <= 1) {
                videoAdapter.setData(null);
                showEmpty(getString(R.string.m_empty_category), null, getString(R.string.m_action_retry),
                        v -> refreshCurrent(), null, null);
            } else {
                noMore = true;
                toast(getString(R.string.m_no_more));
            }
            return;
        }
        if (page == 1) {
            videoAdapter.setData(videos);
        } else {
            videoAdapter.addData(videos);
        }
        maxPage = absXml.movie.pagecount;
        page++;
        if (folderMode || (maxPage > 0 && page > maxPage)) {
            noMore = true;
        }
        showContent();
    }

    private void refreshCurrent() {
        if (!configReady) {
            loadConfig();
            return;
        }
        if (folderMode) {
            folderMode = false;
            if (currentTab == 0) {
                showRecommend();
            } else {
                loadCategory(true);
            }
            return;
        }
        if (currentTab == 0) {
            SourceViewModel.clearSortCache(ApiConfig.get().getHomeSourceBean().getKey());
            loadHomeSort();
        } else {
            loadCategory(true);
        }
    }

    // ---------------- 点击 ----------------

    private void onVideoClick(Movie.Video video, int position) {
        if (video == null) {
            return;
        }
        if (!TextUtils.isEmpty(video.action)) {
            sourceViewModel.action(video.sourceKey, video.action);
            return;
        }
        if (video.id != null && video.id.startsWith("msearch:")) {
            openSearch(video.name);
            return;
        }
        if ("folder".equals(video.tag) || "cover".equals(video.tag)) {
            openFolder(video);
            return;
        }
        if (TextUtils.isEmpty(video.id)) {
            toast(getString(R.string.m_no_play_url));
            return;
        }
        Intent intent = new Intent(this, MobileDetailActivity.class);
        intent.putExtra("id", video.id);
        intent.putExtra("sourceKey", resolveSourceKey(video));
        intent.putExtra("title", video.name);
        intent.putExtra("picture", video.pic);
        startActivity(intent);
    }

    private String resolveSourceKey(Movie.Video video) {
        if (!TextUtils.isEmpty(video.sourceKey)) {
            return video.sourceKey;
        }
        return ApiConfig.get().getHomeSourceBean().getKey();
    }

    private void openFolder(Movie.Video video) {
        if (loading || TextUtils.isEmpty(video.id)) {
            return;
        }
        folderMode = true;
        page = 1;
        noMore = true;
        videoAdapter.setData(null);
        showLoading();
        loading = true;
        sourceViewModel.getList(resolveSourceKey(video), video.id);
    }

    private void openSearch(String title) {
        Intent intent = new Intent(this, MobileSearchActivity.class);
        if (!TextUtils.isEmpty(title)) {
            intent.putExtra("title", title);
        }
        startActivity(intent);
    }

    private void onActionResult(JSONObject json) {
        if (json == null) {
            return;
        }
        String msg = json.optString("msg");
        if (!TextUtils.isEmpty(msg)) {
            toast(msg);
            refreshCurrent();
        }
    }

    @Override
    public void onBackPressed() {
        if (folderMode) {
            folderMode = false;
            selectTab(currentTab, true);
            return;
        }
        super.onBackPressed();
    }

    // ---------------- 底部导航 ----------------

    private void setupBottomNav() {
        int[] icons = {R.drawable.m_ic_home, R.drawable.m_ic_search, R.drawable.m_ic_live, R.drawable.m_ic_mine};
        String[] titles = {getString(R.string.m_nav_home), getString(R.string.m_nav_search),
                getString(R.string.m_nav_live), getString(R.string.m_nav_mine)};
        int activeColor = ContextCompat.getColor(this, R.color.sun_primary);
        int normalColor = ContextCompat.getColor(this, R.color.sun_text_secondary);
        for (int i = 0; i < icons.length; i++) {
            View item = LayoutInflater.from(this).inflate(R.layout.m_item_nav, bottomNav, false);
            ImageView icon = item.findViewById(R.id.m_iv_nav);
            TextView title = item.findViewById(R.id.m_tv_nav);
            icon.setImageResource(icons[i]);
            title.setText(titles[i]);
            if (i == 0) {
                ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(activeColor));
                title.setTextColor(activeColor);
            } else {
                ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(normalColor));
            }
            final int index = i;
            item.setOnClickListener(v -> onNavClick(index));
            bottomNav.addView(item);
        }
    }

    private void onNavClick(int index) {
        switch (index) {
            case 0:
                rvContent.smoothScrollToPosition(0);
                break;
            case 1:
                openSearch("");
                break;
            case 2:
                startActivity(new Intent(this, LivePlayActivity.class));
                break;
            case 3:
                startActivity(new Intent(this, MobileMineActivity.class));
                break;
            default:
                break;
        }
    }

    // ---------------- 站点切换 / 筛选 ----------------

    private void showSiteSwitchSheet() {
        if (!configReady) {
            toast(getString(R.string.m_site_not_ready));
            return;
        }
        List<SourceBean> sites = ApiConfig.get().getSwitchSourceBeanList();
        if (sites == null || sites.isEmpty()) {
            toast(getString(R.string.m_site_none));
            return;
        }
        String currentKey = ApiConfig.get().getHomeSourceBean().getKey();
        List<MobileSheetAdapter.Option> options = new ArrayList<>();
        for (SourceBean bean : sites) {
            if (bean == null) {
                continue;
            }
            options.add(new MobileSheetAdapter.Option(bean.getKey(), bean.getName(), bean.getKey().equals(currentKey)));
        }
        MobileBottomSheet.showOptions(this, getString(R.string.m_switch_site), options, option -> {
            SourceBean bean = ApiConfig.get().getSource(option.id);
            if (bean == null || bean.getKey().equals(ApiConfig.get().getHomeSourceBean().getKey())) {
                return;
            }
            ApiConfig.get().setSourceBean(bean);
            SourceViewModel.clearSortCache(bean.getKey());
            loadHomeSort();
        });
    }

    private void updateFilterBar() {
        if (currentSort == null || currentSort.filters == null || currentSort.filters.isEmpty()) {
            filterBar.setVisibility(View.GONE);
            return;
        }
        if (currentSort.filterSelect == null) {
            currentSort.filterSelect = new java.util.HashMap<>();
        }
        filterBar.setVisibility(View.VISIBLE);
        int count = currentSort.filterSelectCount();
        tvFilterSummary.setText(count > 0 ? getString(R.string.m_filter_selected, count)
                : getString(R.string.m_filter_none));
        btnFilter.setText(count > 0 ? getString(R.string.m_filter) + " (" + count + ")" : getString(R.string.m_filter));
    }

    private void showFilterSheet() {
        if (currentSort == null || currentSort.filters == null || currentSort.filters.isEmpty()) {
            return;
        }
        if (currentSort.filterSelect == null) {
            currentSort.filterSelect = new java.util.HashMap<>();
        }
        final BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.m_sheet_filter, null);
        LinearLayout container = view.findViewById(R.id.m_ll_filters);
        for (final MovieSort.SortFilter filter : currentSort.filters) {
            if (filter == null || filter.values == null || filter.values.isEmpty()) {
                continue;
            }
            TextView title = new TextView(this);
            title.setText(filter.name);
            title.setTextColor(ContextCompat.getColor(this, R.color.sun_text_secondary));
            title.setTextSize(13);
            title.setPadding(0, MobileUtils.dp2px(this, 12), 0, MobileUtils.dp2px(this, 4));
            container.addView(title);

            final List<String> labels = new ArrayList<>();
            labels.add(getString(R.string.m_filter_all));
            labels.addAll(filter.values.keySet());
            final List<String> values = new ArrayList<>(filter.values.values());
            final String key = filter.key;

            RecyclerView recyclerView = new RecyclerView(this);
            recyclerView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
            final MobileChipAdapter[] adapterHolder = new MobileChipAdapter[1];
            MobileChipAdapter adapter = new MobileChipAdapter(pos -> {
                if (pos == 0) {
                    currentSort.filterSelect.remove(key);
                } else if (pos - 1 < values.size()) {
                    currentSort.filterSelect.put(key, values.get(pos - 1));
                }
                adapterHolder[0].setSelected(pos);
                updateFilterBar();
                loadCategory(true);
            });
            adapterHolder[0] = adapter;
            adapter.setData(labels);
            int selected = 0;
            String current = currentSort.filterSelect.get(key);
            if (current != null) {
                int index = values.indexOf(current);
                if (index >= 0) {
                    selected = index + 1;
                }
            }
            adapter.setSelected(selected);
            recyclerView.setAdapter(adapter);
            container.addView(recyclerView);
        }
        view.findViewById(R.id.m_btn_filter_reset).setOnClickListener(v -> {
            currentSort.filterSelect.clear();
            dialog.dismiss();
            updateFilterBar();
            loadCategory(true);
        });
        view.findViewById(R.id.m_btn_filter_done).setOnClickListener(v -> dialog.dismiss());
        dialog.setContentView(view);
        dialog.show();
    }
}

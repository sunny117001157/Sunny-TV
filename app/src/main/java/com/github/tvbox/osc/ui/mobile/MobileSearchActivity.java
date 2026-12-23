package com.github.tvbox.osc.ui.mobile;

import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.catvod.crawler.JsLoader;
import com.github.tvbox.osc.R;
import com.github.tvbox.osc.api.ApiConfig;
import com.github.tvbox.osc.bean.AbsXml;
import com.github.tvbox.osc.bean.Movie;
import com.github.tvbox.osc.bean.SourceBean;
import com.github.tvbox.osc.event.RefreshEvent;
import com.github.tvbox.osc.util.HawkConfig;
import com.github.tvbox.osc.util.HistoryHelper;
import com.github.tvbox.osc.util.SearchHelper;
import com.github.tvbox.osc.viewmodel.SourceViewModel;
import com.lzy.okgo.OkGo;
import com.orhanobut.hawk.Hawk;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 手机端搜索：搜索框 + 搜索历史 + 多站点聚合搜索（结果逐个站点追加，带站点名角标）。
 */
public class MobileSearchActivity extends MobileBaseActivity {

    private static final int SEARCH_THREAD_COUNT = 6;
    private static final long SEARCH_TIMEOUT_MS = 25000L;

    private EditText etSearch;
    private RecyclerView rvHistory;
    private RecyclerView rvResult;
    private TextView tvStatus;
    private TextView btnClearHistory;

    private SourceViewModel sourceViewModel;
    private MobileChipAdapter historyAdapter;
    private MobileVideoAdapter resultAdapter;

    private String searchTitle = "";
    private String currentToken = "";
    private final AtomicInteger tokenSeq = new AtomicInteger(0);
    private final Set<String> pendingKeys = Collections.synchronizedSet(new HashSet<String>());
    private final List<String> siteKeys = new ArrayList<>();
    private ExecutorService searchExecutor;
    private int totalSites;
    private int finishedSites;

    private final List<List<Movie.Video>> folderHistory = new ArrayList<>();
    private boolean folderLoading;

    private final Runnable timeoutRunnable = new Runnable() {
        @Override
        public void run() {
            if (TextUtils.isEmpty(currentToken) || pendingKeys.isEmpty()) {
                return;
            }
            pendingKeys.clear();
            finishedSites = totalSites;
            finishSearch();
        }
    };

    @Override
    protected int getLayoutResID() {
        return R.layout.m_activity_search;
    }

    @Override
    protected void initView() {
        setupStateView();
        etSearch = findViewById(R.id.m_et_search);
        rvHistory = findViewById(R.id.m_rv_history);
        rvResult = findViewById(R.id.m_rv_result);
        tvStatus = findViewById(R.id.m_tv_status);
        btnClearHistory = findViewById(R.id.m_btn_clear_history);

        setupBack(findViewById(R.id.m_btn_back));

        historyAdapter = new MobileChipAdapter(position -> {
            if (position >= 0 && position < historyAdapter.getItemCount()) {
                search(historyAdapter.getItemText(position));
            }
        });
        rvHistory.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvHistory.setAdapter(historyAdapter);

        int spanCount = MobileUtils.getSpanCount(this);
        resultAdapter = new MobileVideoAdapter(this::onResultClick, true);
        resultAdapter.setSpanCount(spanCount);
        rvResult.setLayoutManager(new GridLayoutManager(this, spanCount));
        rvResult.setAdapter(resultAdapter);

        findViewById(R.id.m_btn_search).setOnClickListener(v -> search(etSearch.getText().toString().trim()));
        btnClearHistory.setOnClickListener(v -> {
            HistoryHelper.clearSearchHistory();
            loadHistory();
            toast(getString(R.string.m_search_history_cleared));
        });

        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                search(etSearch.getText().toString().trim());
                return true;
            }
            return false;
        });
    }

    @Override
    protected void initData() {
        sourceViewModel = new ViewModelProvider(this).get(SourceViewModel.class);
        sourceViewModel.listResult.observe(this, this::onFolderResult);
        EventBus.getDefault().register(this);
        loadHistory();

        String title = getIntent() == null ? null : getIntent().getStringExtra("title");
        if (!TextUtils.isEmpty(title)) {
            search(title);
        } else {
            showEmpty(getString(R.string.m_search_hint), getString(R.string.m_search_history), null, null, null, null);
        }
    }

    private void loadHistory() {
        ArrayList<String> history = Hawk.get(HawkConfig.SEARCH_HISTORY, new ArrayList<String>());
        historyAdapter.setData(history);
        btnClearHistory.setVisibility(history == null || history.isEmpty() ? View.GONE : View.VISIBLE);
    }

    // ---------------- 搜索 ----------------

    private void search(String wd) {
        if (TextUtils.isEmpty(wd)) {
            toast(getString(R.string.m_search_empty_input));
            return;
        }
        hideKeyboard();
        cancelSearch();

        HistoryHelper.setSearchHistory(wd);
        loadHistory();

        searchTitle = wd;
        etSearch.setText(wd);
        currentToken = String.valueOf(tokenSeq.incrementAndGet());
        resultAdapter.setData(null);
        folderHistory.clear();
        folderLoading = false;

        siteKeys.clear();
        pendingKeys.clear();
        List<SourceBean> sources;
        try {
            sources = new ArrayList<>(ApiConfig.get().getSearchSourceBeanList());
        } catch (Throwable th) {
            sources = new ArrayList<>(ApiConfig.get().getSourceBeanList());
        }
        SourceBean home = ApiConfig.get().getHomeSourceBean();
        if (home != null) {
            sources.remove(home);
            sources.add(0, home);
        }
        HashMap<String, String> checked = SearchHelper.getSourcesForSearch();
        for (SourceBean bean : sources) {
            if (bean == null || !bean.isSearchable()) {
                continue;
            }
            if (checked != null && !checked.containsKey(bean.getKey())) {
                continue;
            }
            siteKeys.add(bean.getKey());
            pendingKeys.add(bean.getKey());
        }
        totalSites = siteKeys.size();
        finishedSites = 0;
        if (totalSites == 0) {
            tvStatus.setVisibility(View.GONE);
            showEmpty(getString(R.string.m_empty_search), getString(R.string.m_search_no_site), null, null, null, null);
            return;
        }

        showLoading();
        updateStatus();
        final String token = currentToken;
        final String keyword = wd;
        searchExecutor = Executors.newFixedThreadPool(SEARCH_THREAD_COUNT);
        for (final String key : siteKeys) {
            searchExecutor.execute(() -> {
                try {
                    // type=3 的爬虫搜索是同步调用，必须放在工作线程
                    sourceViewModel.getSearch(key, keyword, token);
                } catch (Throwable th) {
                    th.printStackTrace();
                    onSiteFailed(key, token);
                }
            });
        }
        rvResult.postDelayed(timeoutRunnable, SEARCH_TIMEOUT_MS);
    }

    private void onSiteFailed(String key, String token) {
        runOnUiThread(() -> {
            if (!TextUtils.equals(currentToken, token)) {
                return;
            }
            if (pendingKeys.remove(key)) {
                finishedSites++;
                updateStatus();
                if (pendingKeys.isEmpty()) {
                    finishSearch();
                }
            }
        });
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onRefresh(RefreshEvent event) {
        if (event.type != RefreshEvent.TYPE_SEARCH_RESULT) {
            return;
        }
        AbsXml data = event.obj instanceof AbsXml ? (AbsXml) event.obj : null;
        onSearchResult(data);
    }

    private void onSearchResult(AbsXml data) {
        if (data == null || TextUtils.isEmpty(currentToken) || !TextUtils.equals(currentToken, data.searchToken)) {
            return;
        }
        String key = data.sourceKey;
        if (TextUtils.isEmpty(key) || !pendingKeys.remove(key)) {
            return;
        }
        finishedSites++;
        if (data.movie != null && data.movie.videoList != null && !data.movie.videoList.isEmpty()) {
            List<Movie.Video> videos = SearchHelper.sortSearchResults(data.movie.videoList, searchTitle);
            resultAdapter.addData(videos);
        }
        updateStatus();
        if (pendingKeys.isEmpty()) {
            finishSearch();
        } else if (resultAdapter.getItemCount() > 0) {
            showContent();
        }
    }

    private void finishSearch() {
        rvResult.removeCallbacks(timeoutRunnable);
        if (searchExecutor != null) {
            try {
                searchExecutor.shutdownNow();
            } catch (Throwable ignored) {
            }
            searchExecutor = null;
        }
        if (resultAdapter.getItemCount() == 0) {
            showEmpty(getString(R.string.m_empty_search), null, null, null, null, null);
        } else {
            showContent();
        }
        updateStatus();
    }

    private void updateStatus() {
        if (totalSites <= 0) {
            tvStatus.setVisibility(View.GONE);
            return;
        }
        tvStatus.setVisibility(View.VISIBLE);
        if (finishedSites >= totalSites) {
            tvStatus.setText(getString(R.string.m_search_done, resultAdapter.getItemCount()));
        } else {
            tvStatus.setText(getString(R.string.m_searching, finishedSites, totalSites));
        }
    }

    private void cancelSearch() {
        rvResult.removeCallbacks(timeoutRunnable);
        if (searchExecutor != null) {
            try {
                searchExecutor.shutdownNow();
            } catch (Throwable ignored) {
            }
            searchExecutor = null;
            try {
                JsLoader.stopAll();
            } catch (Throwable ignored) {
            }
        }
        try {
            OkGo.getInstance().cancelTag("search");
        } catch (Throwable ignored) {
        }
        pendingKeys.clear();
        currentToken = "";
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(etSearch.getWindowToken(), 0);
            }
        } catch (Throwable ignored) {
        }
        etSearch.clearFocus();
    }

    // ---------------- 结果点击 / 目录 ----------------

    private void onResultClick(Movie.Video video, int position) {
        if (video == null) {
            return;
        }
        if ("folder".equals(video.tag)) {
            openFolder(video);
            return;
        }
        if (TextUtils.isEmpty(video.id)) {
            toast(getString(R.string.m_no_play_url));
            return;
        }
        Intent intent = new Intent(this, MobileDetailActivity.class);
        intent.putExtra("id", video.id);
        intent.putExtra("sourceKey", video.sourceKey);
        intent.putExtra("title", video.name);
        intent.putExtra("picture", video.pic);
        startActivity(intent);
    }

    private void openFolder(Movie.Video video) {
        if (folderLoading || TextUtils.isEmpty(video.id)) {
            return;
        }
        folderHistory.add(new ArrayList<>(resultAdapter.getData()));
        folderLoading = true;
        showLoading();
        sourceViewModel.getList(video.sourceKey, video.id);
    }

    private void onFolderResult(AbsXml data) {
        if (!folderLoading) {
            return;
        }
        folderLoading = false;
        List<Movie.Video> videos = data != null && data.movie != null ? data.movie.videoList : null;
        if (videos == null || videos.isEmpty()) {
            toast(getString(R.string.m_search_folder_empty));
            restoreFolder();
            return;
        }
        resultAdapter.setData(videos);
        rvResult.scrollToPosition(0);
        showContent();
    }

    private void restoreFolder() {
        if (folderHistory.isEmpty()) {
            return;
        }
        List<Movie.Video> previous = folderHistory.remove(folderHistory.size() - 1);
        resultAdapter.setData(previous);
        showContent();
    }

    @Override
    public void onBackPressed() {
        if (!folderHistory.isEmpty()) {
            restoreFolder();
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        cancelSearch();
        EventBus.getDefault().unregister(this);
        super.onDestroy();
    }
}

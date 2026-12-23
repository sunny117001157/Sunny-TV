package com.github.tvbox.osc.ui.mobile;

import android.content.Intent;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.tvbox.osc.R;
import com.github.tvbox.osc.api.ApiConfig;
import com.github.tvbox.osc.bean.VodInfo;
import com.github.tvbox.osc.cache.RoomDataManger;
import com.github.tvbox.osc.cache.VodCollect;
import com.github.tvbox.osc.event.RefreshEvent;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.util.ArrayList;
import java.util.List;

/**
 * 观看历史 / 我的收藏的公共实现：列表、点击进详情、删除 / 清空。
 */
public abstract class MobileRecordActivity extends MobileBaseActivity {

    private TextView btnMode;
    private TextView btnClear;
    private TextView tvTip;
    private RecyclerView rvRecord;
    private MobileRecordAdapter adapter;
    private boolean deleteMode;

    /** true = 我的收藏；false = 观看历史 */
    protected abstract boolean isCollect();

    @Override
    protected int getLayoutResID() {
        return R.layout.m_activity_record;
    }

    @Override
    protected void initView() {
        setupStateView();
        setupBack(findViewById(R.id.m_btn_back));
        TextView tvTitle = findViewById(R.id.m_tv_title);
        tvTitle.setText(isCollect() ? R.string.m_collect_title : R.string.m_history_title);
        btnMode = findViewById(R.id.m_btn_mode);
        btnClear = findViewById(R.id.m_btn_clear);
        tvTip = findViewById(R.id.m_tv_tip);
        rvRecord = findViewById(R.id.m_rv_record);

        rvRecord.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MobileRecordAdapter(isCollect(), this::onItemClick);
        rvRecord.setAdapter(adapter);

        btnMode.setOnClickListener(v -> toggleDeleteMode());
        btnClear.setOnClickListener(v -> confirmClear());
        EventBus.getDefault().register(this);
    }

    @Override
    protected void initData() {
        loadData();
    }

    private void loadData() {
        boolean empty = true;
        try {
            if (isCollect()) {
                List<VodCollect> list = RoomDataManger.getAllVodCollect();
                adapter.setData(list);
                empty = list == null || list.isEmpty();
            } else {
                List<VodInfo> records = RoomDataManger.getAllVodRecord(100);
                List<VodInfo> list = new ArrayList<>();
                if (records != null) {
                    for (VodInfo info : records) {
                        if (info == null) {
                            continue;
                        }
                        if (info.playNote != null && !info.playNote.isEmpty()) {
                            info.note = getString(R.string.m_last_watched, info.playNote);
                        }
                        list.add(info);
                    }
                }
                adapter.setData(list);
                empty = list.isEmpty();
            }
        } catch (Throwable th) {
            adapter.setData(null);
        }
        btnMode.setVisibility(empty ? View.GONE : View.VISIBLE);
        btnClear.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (empty) {
            showEmpty(getString(isCollect() ? R.string.m_record_empty_collect : R.string.m_record_empty_history),
                    null, null, null, null, null);
        } else {
            showContent();
        }
    }

    private void toggleDeleteMode() {
        deleteMode = !deleteMode;
        adapter.setDeleteMode(deleteMode);
        btnMode.setText(deleteMode ? R.string.m_action_done : R.string.m_action_delete);
        tvTip.setVisibility(deleteMode ? View.VISIBLE : View.GONE);
    }

    private void onItemClick(Object item, int position) {
        if (item == null) {
            return;
        }
        if (deleteMode) {
            deleteItem(item);
            adapter.remove(position);
            if (adapter.getItemCount() == 0) {
                toggleDeleteMode();
                loadData();
            }
            return;
        }
        openItem(item);
    }

    private void deleteItem(Object item) {
        try {
            if (isCollect()) {
                RoomDataManger.deleteVodCollect(((VodCollect) item).getId());
            } else {
                VodInfo info = (VodInfo) item;
                RoomDataManger.deleteVodRecord(info.sourceKey, info);
            }
        } catch (Throwable ignored) {
        }
    }

    private void openItem(Object item) {
        String id;
        String sourceKey;
        String name;
        String pic;
        if (isCollect()) {
            VodCollect record = (VodCollect) item;
            id = record.vodId;
            sourceKey = record.sourceKey;
            name = record.name;
            pic = record.pic;
        } else {
            VodInfo info = (VodInfo) item;
            id = info.id;
            sourceKey = info.sourceKey;
            name = info.name;
            pic = info.pic;
        }
        if (!TextUtils.isEmpty(sourceKey) && ApiConfig.get().getSource(sourceKey) != null) {
            Intent intent = new Intent(this, MobileDetailActivity.class);
            intent.putExtra("id", id);
            intent.putExtra("sourceKey", sourceKey);
            intent.putExtra("title", name);
            intent.putExtra("picture", pic);
            if (isCollect()) {
                intent.putExtra("collect", true);
            }
            startActivity(intent);
        } else if (!TextUtils.isEmpty(name)) {
            // 原来的站点已经不在了，退而求其次用片名去搜索
            Intent intent = new Intent(this, MobileSearchActivity.class);
            intent.putExtra("title", name);
            startActivity(intent);
        }
    }

    private void confirmClear() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.m_confirm_clear)
                .setPositiveButton(R.string.m_action_confirm, (dialog, which) -> {
                    try {
                        if (isCollect()) {
                            RoomDataManger.deleteVodCollectAll();
                        } else {
                            RoomDataManger.deleteVodRecordAll();
                        }
                    } catch (Throwable ignored) {
                    }
                    if (deleteMode) {
                        toggleDeleteMode();
                    }
                    loadData();
                })
                .setNegativeButton(R.string.m_action_cancel, null)
                .show();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onRefresh(RefreshEvent event) {
        if (event.type == RefreshEvent.TYPE_HISTORY_REFRESH) {
            loadData();
        }
    }

    @Override
    public void onBackPressed() {
        if (deleteMode) {
            toggleDeleteMode();
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        EventBus.getDefault().unregister(this);
        super.onDestroy();
    }
}

package com.github.tvbox.osc.ui.mobile;

import android.text.TextUtils;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.tvbox.osc.R;
import com.github.tvbox.osc.api.ApiConfig;
import com.github.tvbox.osc.util.DefaultConfig;
import com.github.tvbox.osc.util.DeviceMode;
import com.github.tvbox.osc.util.FileUtils;
import com.github.tvbox.osc.util.HawkConfig;
import com.github.tvbox.osc.util.HistoryHelper;
import com.github.tvbox.osc.util.PlayerHelper;
import com.github.tvbox.osc.viewmodel.SourceViewModel;
import com.orhanobut.hawk.Hawk;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * 手机端设置：接口地址（点播 / 直播）、接口历史、线路、画面比例、界面模式、清除缓存、关于。
 */
public class MobileSettingsActivity extends MobileBaseActivity {

    private static final int API_INPUT_INDEX = 1;

    private RecyclerView rvSettings;
    private MobileRowAdapter adapter;

    @Override
    protected int getLayoutResID() {
        return R.layout.m_activity_settings;
    }

    @Override
    protected void initView() {
        setupBack(findViewById(R.id.m_btn_back));
        rvSettings = findViewById(R.id.m_rv_settings);
        rvSettings.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MobileRowAdapter();
        rvSettings.setAdapter(adapter);
    }

    @Override
    protected void initData() {
        buildItems();
    }

    private void buildItems() {
        List<MobileRowAdapter.Item> items = new ArrayList<>();

        items.add(MobileRowAdapter.Item.header(getString(R.string.m_settings_api_header)));
        items.add(MobileRowAdapter.Item.input(getString(R.string.m_settings_api_label),
                Hawk.get(HawkConfig.API_URL, ""), getString(R.string.m_settings_api_hint),
                getString(R.string.m_settings_api_save), this::saveApi));
        items.add(MobileRowAdapter.Item.row(getString(R.string.m_settings_api_history), null, 0,
                v -> showApiHistory()));
        ArrayList<String> apiLines = Hawk.get(HawkConfig.API_LINE_LIST, new ArrayList<String>());
        if (apiLines != null && !apiLines.isEmpty()) {
            items.add(MobileRowAdapter.Item.row(getString(R.string.m_settings_api_line),
                    getCurrentLineName(apiLines), 0, v -> showApiLines(apiLines)));
        }

        items.add(MobileRowAdapter.Item.header(getString(R.string.m_settings_live_header)));
        items.add(MobileRowAdapter.Item.input(getString(R.string.m_settings_live_label),
                Hawk.get(HawkConfig.LIVE_API_URL, ""), getString(R.string.m_settings_live_hint),
                getString(R.string.m_settings_live_save), this::saveLiveApi));

        items.add(MobileRowAdapter.Item.header(getString(R.string.m_settings_play_header)));
        items.add(MobileRowAdapter.Item.row(getString(R.string.m_settings_scale),
                PlayerHelper.getScaleName(Hawk.get(HawkConfig.PLAY_SCALE, 0)), 0, v -> showScaleSheet()));

        items.add(MobileRowAdapter.Item.header(getString(R.string.m_settings_ui_header)));
        items.add(MobileRowAdapter.Item.row(getString(R.string.m_settings_ui_mode),
                getModeName(DeviceMode.getMode()), 0, v -> showModeSheet()));

        items.add(MobileRowAdapter.Item.header(getString(R.string.m_settings_other_header)));
        items.add(MobileRowAdapter.Item.row(getString(R.string.m_settings_clear_cache), null, 0,
                v -> confirmClearCache()));
        items.add(MobileRowAdapter.Item.row(getString(R.string.m_settings_about), null, 0, v -> showAbout()));

        adapter.setItems(items);
    }

    // ---------------- 接口 ----------------

    /** 与 ApiDialog.saveAndDismiss() + ModelSettingFragment 的 onchange() 一致 */
    private void saveApi(String api) {
        if (TextUtils.isEmpty(api)) {
            toast(getString(R.string.m_api_empty));
            return;
        }
        String oldApi = Hawk.get(HawkConfig.API_URL, "");
        if (api.equals(oldApi)) {
            toast(getString(R.string.m_api_unchanged));
            return;
        }
        HistoryHelper.setApiHistory(api);
        Hawk.put(HawkConfig.API_URL, api);
        if (!HistoryHelper.isApiLineHistory(api)) {
            HistoryHelper.clearApiLineList();
        }
        String liveApi = Hawk.get(HawkConfig.LIVE_API_URL, "");
        if (TextUtils.isEmpty(liveApi) || liveApi.equals(oldApi)) {
            Hawk.put(HawkConfig.LIVE_API_URL, api);
            HistoryHelper.setLiveApiHistory(api);
        }
        clearRuntimeCache();
        toast(getString(R.string.m_api_saved));
        restartToSplash();
    }

    private void saveLiveApi(String api) {
        Hawk.put(HawkConfig.LIVE_API_URL, api);
        if (!TextUtils.isEmpty(api)) {
            HistoryHelper.setLiveApiHistory(api);
        }
        toast(getString(R.string.m_live_saved));
    }

    private void showApiHistory() {
        ArrayList<String> history = Hawk.get(HawkConfig.API_HISTORY, new ArrayList<String>());
        if (history == null || history.isEmpty()) {
            toast(getString(R.string.m_settings_api_history_empty));
            return;
        }
        String current = Hawk.get(HawkConfig.API_URL, "");
        List<MobileSheetAdapter.Option> options = new ArrayList<>();
        for (String value : history) {
            if (TextUtils.isEmpty(value)) {
                continue;
            }
            options.add(new MobileSheetAdapter.Option(value, value, value.equals(current)));
        }
        MobileBottomSheet.showOptions(this, getString(R.string.m_settings_api_history), options, option -> {
            // 点击历史记录只是填入输入框，由用户点“保存”生效
            List<MobileRowAdapter.Item> items = adapter.getItems();
            if (API_INPUT_INDEX < items.size() && items.get(API_INPUT_INDEX).type == MobileRowAdapter.TYPE_INPUT) {
                items.get(API_INPUT_INDEX).text = option.id;
                adapter.notifyItemChanged(API_INPUT_INDEX);
            }
        });
    }

    private String getCurrentLineName(ArrayList<String> apiLines) {
        String current = Hawk.get(HawkConfig.API_URL, "");
        for (String line : apiLines) {
            if (current.equals(HistoryHelper.getApiLineUrl(line))) {
                return HistoryHelper.getApiLineName(line);
            }
        }
        return "";
    }

    private void showApiLines(ArrayList<String> apiLines) {
        if (apiLines.isEmpty()) {
            toast(getString(R.string.m_settings_api_line_empty));
            return;
        }
        String current = Hawk.get(HawkConfig.API_URL, "");
        List<MobileSheetAdapter.Option> options = new ArrayList<>();
        for (String line : apiLines) {
            options.add(new MobileSheetAdapter.Option(line, HistoryHelper.getApiLineName(line),
                    current.equals(HistoryHelper.getApiLineUrl(line))));
        }
        MobileBottomSheet.showOptions(this, getString(R.string.m_settings_api_line), options, option -> {
            String newApi = HistoryHelper.getApiLineUrl(option.id);
            if (TextUtils.isEmpty(newApi)) {
                return;
            }
            String oldApi = Hawk.get(HawkConfig.API_URL, "");
            if (newApi.equals(oldApi)) {
                return;
            }
            Hawk.put(HawkConfig.API_URL, newApi);
            Hawk.put(HawkConfig.LIVE_API_URL, newApi);
            HistoryHelper.setLiveApiHistory(newApi);
            clearRuntimeCache();
            toast(getString(R.string.m_api_saved));
            restartToSplash();
        });
    }

    // ---------------- 播放 / 界面 ----------------

    private void showScaleSheet() {
        int current = Hawk.get(HawkConfig.PLAY_SCALE, 0);
        List<MobileSheetAdapter.Option> options = new ArrayList<>();
        for (int i = 0; i <= 5; i++) {
            options.add(new MobileSheetAdapter.Option(String.valueOf(i), PlayerHelper.getScaleName(i), i == current));
        }
        MobileBottomSheet.showOptions(this, getString(R.string.m_settings_scale), options, option -> {
            try {
                Hawk.put(HawkConfig.PLAY_SCALE, Integer.parseInt(option.id));
            } catch (NumberFormatException ignored) {
                return;
            }
            buildItems();
        });
    }

    private void showModeSheet() {
        int current = DeviceMode.getMode();
        List<MobileSheetAdapter.Option> options = new ArrayList<>();
        options.add(new MobileSheetAdapter.Option(String.valueOf(DeviceMode.AUTO),
                getString(R.string.m_mode_auto), current == DeviceMode.AUTO));
        options.add(new MobileSheetAdapter.Option(String.valueOf(DeviceMode.TV),
                getString(R.string.m_mode_tv), current == DeviceMode.TV));
        options.add(new MobileSheetAdapter.Option(String.valueOf(DeviceMode.MOBILE),
                getString(R.string.m_mode_mobile), current == DeviceMode.MOBILE));
        MobileBottomSheet.showOptions(this, getString(R.string.m_settings_ui_mode), options, option -> {
            int mode;
            try {
                mode = Integer.parseInt(option.id);
            } catch (NumberFormatException ignored) {
                return;
            }
            if (mode == DeviceMode.getMode()) {
                return;
            }
            DeviceMode.setMode(mode);
            toast(getString(R.string.m_mode_changed));
            restartToSplash();
        });
    }

    private String getModeName(int mode) {
        if (mode == DeviceMode.TV) {
            return getString(R.string.m_mode_tv);
        }
        if (mode == DeviceMode.MOBILE) {
            return getString(R.string.m_mode_mobile);
        }
        return getString(R.string.m_mode_auto);
    }

    // ---------------- 其他 ----------------

    private void confirmClearCache() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.m_confirm_clear_cache)
                .setPositiveButton(R.string.m_action_confirm, (dialog, which) -> clearCache())
                .setNegativeButton(R.string.m_action_cancel, null)
                .show();
    }

    /** 与 ModelSettingFragment.onClickClearCache() 一致 */
    private void clearCache() {
        toast(getString(R.string.m_cache_clearing));
        new Thread(() -> {
            try {
                ApiConfig.get().clearSpiderCache();
                File cacheDir = new File(FileUtils.getCachePath());
                if (cacheDir.exists()) {
                    FileUtils.cleanDirectory(cacheDir);
                }
                FileUtils.clearSpiderCacheFiles();
            } catch (Throwable th) {
                th.printStackTrace();
            } finally {
                runOnUiThread(() -> {
                    if (isFinishing()) {
                        return;
                    }
                    toast(getString(R.string.m_cache_cleared));
                    restartToSplash();
                });
            }
        }).start();
    }

    private void showAbout() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.m_about_title)
                .setMessage(getString(R.string.m_about_message, DefaultConfig.getAppVersionName(this)))
                .setPositiveButton(R.string.m_action_ok, null)
                .show();
    }

    private void clearRuntimeCache() {
        try {
            SourceViewModel.clearRuntimeCache();
        } catch (Throwable ignored) {
        }
    }
}

package com.github.tvbox.osc.ui.mobile;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.widget.Toast;

import com.github.tvbox.osc.R;
import com.github.tvbox.osc.api.ApiConfig;
import com.github.tvbox.osc.base.App;
import com.github.tvbox.osc.base.BaseActivity;
import com.github.tvbox.osc.bean.VodInfo;
import com.github.tvbox.osc.ui.fragment.PlayFragment;

/**
 * 手机端全屏播放器容器：只托管电视端已有的 PlayFragment，不写任何播放逻辑。
 *
 * 宿主必须是 CustomAdapt（BaseActivity 已实现）：PlayFragment 的控件按 1280 设计稿布局，
 * BaseLazyFragment 会按宿主的 CustomAdapt 配置做 AutoSize 换算。
 */
public class MobilePlayActivity extends BaseActivity {

    private PlayFragment playFragment;
    private boolean dataSet;

    @Override
    protected int getLayoutResID() {
        return R.layout.m_activity_play;
    }

    @Override
    protected void init() {
        playFragment = new PlayFragment();
        getSupportFragmentManager().beginTransaction()
                .add(R.id.m_play_container, playFragment)
                .commitNowAllowingStateLoss();
        playFragment.setPreviewMode(false);
    }

    @Override
    protected void onPostResume() {
        super.onPostResume();
        if (dataSet || playFragment == null) {
            return;
        }
        dataSet = true;

        Bundle bundle = getIntent() == null ? null : getIntent().getExtras();
        if (bundle == null) {
            bundle = new Bundle();
        }
        String sourceKey = bundle.getString("sourceKey");
        VodInfo vodInfo = App.getInstance().getVodInfo();
        if (TextUtils.isEmpty(sourceKey) && vodInfo != null) {
            sourceKey = vodInfo.sourceKey;
            bundle.putString("sourceKey", sourceKey);
        }
        if (vodInfo == null || TextUtils.isEmpty(sourceKey) || ApiConfig.get().getSource(sourceKey) == null) {
            Toast.makeText(this, R.string.m_empty_detail, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        // 与 DetailActivity 全屏（非预览）状态一致
        playFragment.setPreviewMode(false);
        playFragment.setAutoSwitchLineEnabled(false);
        playFragment.setData(bundle);
    }

    @Override
    public void onBackPressed() {
        if (playFragment != null && playFragment.onBackPressed()) {
            return;
        }
        if (playFragment != null) {
            try {
                playFragment.setPlayTitle(false);
                playFragment.setExitingPreview(true);
            } catch (Throwable ignored) {
            }
        }
        super.onBackPressed();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event != null && playFragment != null && playFragment.dispatchKeyEvent(event)) {
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (event != null && playFragment != null && playFragment.onKeyDown(keyCode, event)) {
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (event != null && playFragment != null && playFragment.onKeyUp(keyCode, event)) {
            return true;
        }
        return super.onKeyUp(keyCode, event);
    }
}

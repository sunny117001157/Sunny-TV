package com.github.tvbox.osc.ui.mobile;

import android.content.Intent;
import android.content.res.Resources;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.github.tvbox.osc.R;
import com.github.tvbox.osc.ui.activity.SplashActivity;
import com.github.tvbox.osc.util.AppManager;

/**
 * 手机端公共基类：深色主题、真实 dp 尺寸、统一的状态视图 / 返回 / 提示。
 * 不实现 AutoSize 的 CustomAdapt。
 */
public abstract class MobileBaseActivity extends AppCompatActivity {

    private float realDensity = -1f;

    private View stateRoot;
    private View stateLoading;
    private View stateEmpty;
    private View stateError;
    private TextView tvEmpty;
    private TextView tvEmptySub;
    private TextView btnEmptyAction;
    private TextView btnEmptyAction2;
    private TextView tvError;
    private TextView btnRetry;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppManager.getInstance().addActivity(this);
        setContentView(getLayoutResID());
        initView();
        initData();
    }

    protected abstract int getLayoutResID();

    protected abstract void initView();

    protected abstract void initData();

    @Override
    protected void onStart() {
        super.onStart();
        applyRealDensity(super.getResources());
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyRealDensity(super.getResources());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        AppManager.getInstance().finishActivity(this);
    }

    /**
     * 工程全局启用了 AutoSize（设计稿 1280x720、mm 单位），它会给所有非 CustomAdapt 的 Activity
     * 自动套用全局缩放，手机竖屏下 dp 会被放大近一倍。这里在每次取 Resources 时把密度还原成
     * 设备真实密度，保证手机端布局按真实 dp 渲染。
     */
    @Override
    public Resources getResources() {
        Resources resources = super.getResources();
        applyRealDensity(resources);
        return resources;
    }

    private void applyRealDensity(Resources resources) {
        if (resources == null) {
            return;
        }
        DisplayMetrics metrics = resources.getDisplayMetrics();
        if (metrics == null) {
            return;
        }
        float density = getRealDensity();
        if (density <= 0 || Math.abs(metrics.density - density) < 0.0001f) {
            return;
        }
        float fontScale = resources.getConfiguration().fontScale;
        metrics.density = density;
        metrics.scaledDensity = density * fontScale;
        metrics.densityDpi = (int) (density * DisplayMetrics.DENSITY_DEFAULT + 0.5f);
    }

    private float getRealDensity() {
        if (realDensity <= 0) {
            DisplayMetrics dm = new DisplayMetrics();
            try {
                getWindowManager().getDefaultDisplay().getRealMetrics(dm);
            } catch (Throwable ignored) {
            }
            if (dm.density <= 0) {
                // 兜底：系统资源不受 AutoSize 影响
                dm = Resources.getSystem().getDisplayMetrics();
            }
            realDensity = dm.density > 0 ? dm.density : 1f;
        }
        return realDensity;
    }

    protected void toast(String message) {
        if (message == null || message.isEmpty()) {
            return;
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    protected void setupBack(View backView) {
        if (backView != null) {
            backView.setOnClickListener(v -> onBackPressed());
        }
    }

    /** 回到启动页重新走一遍加载流程 */
    protected void restartToSplash() {
        Intent intent = new Intent(this, SplashActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    // ---------------- 状态视图（加载中 / 空 / 出错） ----------------

    protected void setupStateView() {
        stateRoot = findViewById(R.id.m_state_root);
        if (stateRoot == null) {
            return;
        }
        stateLoading = stateRoot.findViewById(R.id.m_state_loading);
        stateEmpty = stateRoot.findViewById(R.id.m_state_empty);
        stateError = stateRoot.findViewById(R.id.m_state_error);
        tvEmpty = stateRoot.findViewById(R.id.m_tv_empty);
        tvEmptySub = stateRoot.findViewById(R.id.m_tv_empty_sub);
        btnEmptyAction = stateRoot.findViewById(R.id.m_btn_empty_action);
        btnEmptyAction2 = stateRoot.findViewById(R.id.m_btn_empty_action2);
        tvError = stateRoot.findViewById(R.id.m_tv_error);
        btnRetry = stateRoot.findViewById(R.id.m_btn_retry);
    }

    protected void showLoading() {
        showState(stateLoading);
    }

    protected void showContent() {
        showState(null);
    }

    protected void showEmpty(String message, String sub, String actionText, View.OnClickListener action,
                            String action2Text, View.OnClickListener action2) {
        if (stateRoot == null) {
            return;
        }
        tvEmpty.setText(message == null ? "" : message);
        if (sub == null || sub.isEmpty()) {
            tvEmptySub.setVisibility(View.GONE);
        } else {
            tvEmptySub.setVisibility(View.VISIBLE);
            tvEmptySub.setText(sub);
        }
        bindAction(btnEmptyAction, actionText, action);
        bindAction(btnEmptyAction2, action2Text, action2);
        showState(stateEmpty);
    }

    protected void showError(String message, View.OnClickListener retry) {
        if (stateRoot == null) {
            return;
        }
        tvError.setText(message == null || message.isEmpty() ? getString(R.string.m_error_title) : message);
        btnRetry.setOnClickListener(retry);
        showState(stateError);
    }

    private void bindAction(TextView view, String text, View.OnClickListener listener) {
        if (text == null || text.isEmpty() || listener == null) {
            view.setVisibility(View.GONE);
            view.setOnClickListener(null);
            return;
        }
        view.setVisibility(View.VISIBLE);
        view.setText(text);
        view.setOnClickListener(listener);
    }

    private void showState(View target) {
        if (stateRoot == null) {
            return;
        }
        stateRoot.setVisibility(target == null ? View.GONE : View.VISIBLE);
        stateLoading.setVisibility(target == stateLoading ? View.VISIBLE : View.GONE);
        stateEmpty.setVisibility(target == stateEmpty ? View.VISIBLE : View.GONE);
        stateError.setVisibility(target == stateError ? View.VISIBLE : View.GONE);
    }
}

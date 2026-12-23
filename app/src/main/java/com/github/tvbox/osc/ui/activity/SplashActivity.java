package com.github.tvbox.osc.ui.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.WindowManager;

import com.github.tvbox.osc.R;
import com.github.tvbox.osc.ui.mobile.MobileHomeActivity;
import com.github.tvbox.osc.util.DeviceMode;

/**
 * 启动页：展示阳光TV 标识，然后按设备类型进入电视端或手机端首页。
 */
public class SplashActivity extends Activity {

    private static final long SPLASH_DELAY = 500L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean routed;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(R.layout.activity_splash);
        handler.postDelayed(this::route, SPLASH_DELAY);
    }

    private void route() {
        if (routed || isFinishing()) {
            return;
        }
        routed = true;
        boolean tv = DeviceMode.isTv(this);
        Intent intent = new Intent(this, tv ? HomeActivity.class : MobileHomeActivity.class);
        startActivity(intent);
        finish();
        overridePendingTransition(0, 0);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}

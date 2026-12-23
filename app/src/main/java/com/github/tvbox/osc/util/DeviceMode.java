package com.github.tvbox.osc.util;

import android.app.UiModeManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Configuration;

import com.orhanobut.hawk.Hawk;

/**
 * 界面模式：自动识别 / 强制电视 / 强制手机。
 * 电视与手机使用两套完全不同的界面，统一在这里判断。
 */
public final class DeviceMode {

    public static final int AUTO = 0;
    public static final int TV = 1;
    public static final int MOBILE = 2;

    public static final String KEY = "ui_mode";

    private DeviceMode() {
    }

    /** 用户设置：自动 / 电视 / 手机 */
    public static int getMode() {
        return Hawk.get(KEY, AUTO);
    }

    public static void setMode(int mode) {
        Hawk.put(KEY, mode);
    }

    /** 当前应当使用电视界面吗 */
    public static boolean isTv(Context context) {
        int mode = getMode();
        if (mode == TV) {
            return true;
        }
        if (mode == MOBILE) {
            return false;
        }
        return isTvDevice(context);
    }

    public static boolean isMobile(Context context) {
        return !isTv(context);
    }

    /** 设备本身是不是电视/盒子（不看用户设置） */
    public static boolean isTvDevice(Context context) {
        UiModeManager uiModeManager = (UiModeManager) context.getSystemService(Context.UI_MODE_SERVICE);
        if (uiModeManager != null && uiModeManager.getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION) {
            return true;
        }
        if (context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_LEANBACK)) {
            return true;
        }
        return ScreenUtils.isTvHeuristic(context);
    }
}

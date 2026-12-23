package com.github.tvbox.osc.ui.mobile;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;

import com.github.tvbox.osc.base.App;
import com.github.tvbox.osc.bean.VodInfo;
import com.github.tvbox.osc.cache.RoomDataManger;
import com.github.tvbox.osc.event.RefreshEvent;

import org.greenrobot.eventbus.EventBus;

/**
 * 手机端播放入口：手机端只通过这里启动播放器，数据准备方式与电视端
 * DetailActivity.insertVod() + jumpToPlay() 完全一致。
 */
public final class MobilePlayerLauncher {

    private MobilePlayerLauncher() {
    }

    public static void play(Activity activity, VodInfo vodInfo, String sourceKey) {
        play(activity, vodInfo, sourceKey, sourceKey);
    }

    /**
     * @param playSourceKey   传给播放器的站点 key（bundle 里的 "sourceKey"）
     * @param recordSourceKey 写观看历史用的站点 key（电视端用的是 firstsourceKey）
     */
    public static void play(Activity activity, VodInfo vodInfo, String playSourceKey, String recordSourceKey) {
        if (activity == null || vodInfo == null || vodInfo.seriesMap == null || TextUtils.isEmpty(vodInfo.playFlag)) {
            return;
        }
        if (vodInfo.seriesMap.get(vodInfo.playFlag) == null || vodInfo.seriesMap.get(vodInfo.playFlag).isEmpty()) {
            return;
        }
        // 先写历史（与 DetailActivity.insertVod 一致）
        saveHistory(vodInfo, recordSourceKey);
        // 再把 VodInfo 交给播放器（与 DetailActivity.jumpToPlay 一致）
        App.getInstance().setVodInfo(vodInfo);
        Bundle bundle = new Bundle();
        bundle.putString("sourceKey", playSourceKey);
        Intent intent = new Intent(activity, MobilePlayActivity.class);
        intent.putExtras(bundle);
        activity.startActivity(intent);
    }

    public static void saveHistory(VodInfo vodInfo, String recordSourceKey) {
        if (vodInfo == null) {
            return;
        }
        try {
            vodInfo.playNote = vodInfo.seriesMap.get(vodInfo.playFlag).get(vodInfo.playIndex).name;
        } catch (Throwable th) {
            vodInfo.playNote = "";
        }
        RoomDataManger.insertVodRecord(recordSourceKey, vodInfo);
        EventBus.getDefault().post(new RefreshEvent(RefreshEvent.TYPE_HISTORY_REFRESH));
    }
}

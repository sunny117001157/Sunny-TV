package com.github.tvbox.osc.api;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;

import com.github.tvbox.osc.util.HawkConfig;
import com.orhanobut.hawk.Hawk;

/**
 * 启动时的加载流程：先拉取接口配置，再按需下载/加载爬虫 JAR。
 * 电视端首页与手机端首页共用这一套流程。
 */
public class ConfigLoader {

    public interface Callback {
        /** 配置和爬虫都已就绪 */
        void onReady();

        /** 还没有配置接口 */
        void onNoConfig();

        /** 配置拉取失败 */
        void onError(String msg);

        /** 非致命提示 */
        void onNotice(String msg);
    }

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean configOk;
    private boolean jarOk;

    public void load(boolean useCache, Activity activity, Callback callback) {
        if (Hawk.get(HawkConfig.API_URL, "").isEmpty()) {
            callback.onNoConfig();
            return;
        }
        step(useCache, activity, callback);
    }

    private void step(boolean useCache, Activity activity, Callback callback) {
        if (configOk && jarOk) {
            post(() -> callback.onReady());
            return;
        }
        if (configOk) {
            String spider = ApiConfig.get().getSpider();
            if (spider == null || spider.isEmpty()) {
                jarOk = true;
                step(useCache, activity, callback);
                return;
            }
            ApiConfig.get().loadJar(useCache, spider, new ApiConfig.LoadConfigCallback() {
                @Override
                public void success() {
                    jarOk = true;
                    step(useCache, activity, callback);
                }

                @Override
                public void error(String msg) {
                    jarOk = true;
                    post(() -> callback.onNotice("爬虫加载失败，仅可使用不需要爬虫的站点"));
                    step(useCache, activity, callback);
                }

                @Override
                public void notice(String msg) {
                    post(() -> callback.onNotice(msg));
                }
            });
            return;
        }
        ApiConfig.get().loadConfig(useCache, new ApiConfig.LoadConfigCallback() {
            @Override
            public void success() {
                configOk = true;
                step(useCache, activity, callback);
            }

            @Override
            public void error(String msg) {
                if ("-1".equalsIgnoreCase(msg)) {
                    post(() -> callback.onNoConfig());
                } else {
                    post(() -> callback.onError(msg));
                }
            }

            @Override
            public void notice(String msg) {
                post(() -> callback.onNotice(msg));
            }
        }, activity);
    }

    private void post(Runnable runnable) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runnable.run();
        } else {
            mainHandler.post(runnable);
        }
    }
}

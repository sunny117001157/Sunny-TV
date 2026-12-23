package com.github.tvbox.osc.ui.mobile;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Build;
import android.text.Html;
import android.text.TextUtils;
import android.util.TypedValue;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.request.RequestOptions;
import com.github.tvbox.osc.R;
import com.github.tvbox.osc.util.DefaultConfig;
import com.github.tvbox.osc.util.ImgUtil;

/**
 * 手机端界面的小工具：尺寸换算、网格列数、文案清洗、图片加载。
 * 这里不使用 AutoSize，尺寸一律按真实 dp 计算。
 */
public final class MobileUtils {

    private MobileUtils() {
    }

    public static int dp2px(Context context, float dp) {
        return (int) (TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp,
                context.getResources().getDisplayMetrics()) + 0.5f);
    }

    /** 竖屏手机 3 列；平板 / 横屏 4~5 列 */
    public static int getSpanCount(Context context) {
        int widthDp = context.getResources().getConfiguration().screenWidthDp;
        if (widthDp >= 840) {
            return 5;
        }
        if (widthDp >= 600) {
            return 4;
        }
        return 3;
    }

    /** 去掉接口返回文案里的 HTML 标签和多余空白 */
    public static String stripHtml(String text) {
        if (TextUtils.isEmpty(text)) {
            return "";
        }
        String value = text.replaceAll("\\[a=cr:(?:\\{.*?\\}|\\[.*?\\])\\/](.*?)\\[\\/a]", "$1");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            value = Html.fromHtml(value, Html.FROM_HTML_MODE_LEGACY).toString();
        } else {
            value = Html.fromHtml(value).toString();
        }
        value = value.replace('\u3000', ' ');
        value = value.replaceAll("[ \\t]+", " ");
        value = value.replaceAll("(\\r?\\n\\s*){2,}", "\n");
        return value.trim();
    }

    /** 加载封面：空封面用占位图，base64 封面直接解码，其余交给 Glide */
    public static void loadPoster(Context context, ImageView imageView, String url) {
        if (imageView == null) {
            return;
        }
        imageView.setImageResource(R.drawable.icon_img_placeholder);
        if (TextUtils.isEmpty(url)) {
            return;
        }
        String pic = url.trim();
        if (ImgUtil.isBase64Image(pic)) {
            try {
                Bitmap bitmap = ImgUtil.decodeBase64ToBitmap(pic);
                if (bitmap != null) {
                    imageView.setImageBitmap(bitmap);
                }
            } catch (Throwable ignored) {
            }
            return;
        }
        try {
            String fixed = DefaultConfig.checkReplaceProxy(pic);
            Object model = ImgUtil.getImageModel(fixed);
            if (model == null) {
                return;
            }
            RequestOptions options = new RequestOptions()
                    .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                    .dontAnimate()
                    .transform(new CenterCrop(), new RoundedCorners(dp2px(context, 6)));
            Glide.with(context)
                    .asBitmap()
                    .load(model)
                    .placeholder(R.drawable.icon_img_placeholder)
                    .error(R.drawable.icon_img_placeholder)
                    .apply(options)
                    .into(imageView);
        } catch (Throwable ignored) {
        }
    }
}

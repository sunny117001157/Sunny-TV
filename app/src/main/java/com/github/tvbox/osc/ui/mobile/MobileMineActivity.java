package com.github.tvbox.osc.ui.mobile;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.github.tvbox.osc.R;
import com.github.tvbox.osc.util.DefaultConfig;

/**
 * 手机端“我的”：观看历史、我的收藏、接口设置、关于。
 */
public class MobileMineActivity extends MobileBaseActivity {

    @Override
    protected int getLayoutResID() {
        return R.layout.m_activity_mine;
    }

    @Override
    protected void initView() {
        setupBack(findViewById(R.id.m_btn_back));
        TextView tvVersion = findViewById(R.id.m_tv_version);
        tvVersion.setText("v" + DefaultConfig.getAppVersionName(this));

        LinearLayout container = findViewById(R.id.m_ll_mine_items);
        addRow(container, R.drawable.m_ic_history, getString(R.string.m_mine_history),
                v -> startActivity(new Intent(this, MobileHistoryActivity.class)));
        addRow(container, R.drawable.m_ic_star, getString(R.string.m_mine_collect),
                v -> startActivity(new Intent(this, MobileCollectActivity.class)));
        addRow(container, R.drawable.m_ic_settings, getString(R.string.m_mine_settings),
                v -> startActivity(new Intent(this, MobileSettingsActivity.class)));
        addRow(container, R.drawable.m_ic_info, getString(R.string.m_mine_about), v -> showAbout());
    }

    @Override
    protected void initData() {
    }

    private void addRow(LinearLayout container, int icon, String title, View.OnClickListener listener) {
        View row = LayoutInflater.from(this).inflate(R.layout.m_item_row, container, false);
        ImageView iconView = row.findViewById(R.id.m_iv_row_icon);
        iconView.setVisibility(View.VISIBLE);
        iconView.setImageResource(icon);
        TextView titleView = row.findViewById(R.id.m_tv_row_title);
        titleView.setText(title);
        row.setOnClickListener(listener);
        container.addView(row);
    }

    private void showAbout() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.m_about_title)
                .setMessage(getString(R.string.m_about_message, DefaultConfig.getAppVersionName(this)))
                .setPositiveButton(R.string.m_action_ok, null)
                .show();
    }
}

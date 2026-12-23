package com.github.tvbox.osc.ui.mobile;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.tvbox.osc.R;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.List;

/**
 * 底部弹窗：单选列表。
 */
public final class MobileBottomSheet {

    private MobileBottomSheet() {
    }

    public static BottomSheetDialog showOptions(Activity activity, String title,
                                                List<MobileSheetAdapter.Option> options,
                                                MobileSheetAdapter.OnOptionClickListener listener) {
        final BottomSheetDialog dialog = new BottomSheetDialog(activity);
        View view = LayoutInflater.from(activity).inflate(R.layout.m_sheet_list, null);
        TextView tvTitle = view.findViewById(R.id.m_tv_sheet_title);
        tvTitle.setText(title);
        RecyclerView recyclerView = view.findViewById(R.id.m_rv_sheet);
        recyclerView.setLayoutManager(new LinearLayoutManager(activity));
        recyclerView.setAdapter(new MobileSheetAdapter(options, option -> {
            dialog.dismiss();
            if (listener != null) {
                listener.onOptionClick(option);
            }
        }));
        dialog.setContentView(view);
        dialog.show();
        return dialog;
    }
}

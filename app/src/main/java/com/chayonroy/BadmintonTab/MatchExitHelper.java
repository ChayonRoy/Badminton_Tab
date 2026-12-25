package com.chayonroy.BadmintonTab;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

final class MatchExitHelper {
    private final AppCompatActivity activity;
    private Dialog exitDialog;

    MatchExitHelper(AppCompatActivity activity) {
        this.activity = activity;
        activity.getOnBackPressedDispatcher().addCallback(activity, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                showExitConfirmation();
            }
        });
    }

    private void showExitConfirmation() {
        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        dismiss();

        View content = LayoutInflater.from(activity).inflate(
                R.layout.dialog_exit_match,
                activity.findViewById(android.R.id.content),
                false
        );
        Button btnStay = content.findViewById(R.id.btnExitStay);
        Button btnLeave = content.findViewById(R.id.btnExitLeave);

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(content);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            DisplayMetrics dm = activity.getResources().getDisplayMetrics();
            int maxWidthPx = (int) (360 * dm.density);
            int width = Math.min((int) (dm.widthPixels * 0.85f), maxWidthPx);
            window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
        }

        btnStay.setOnClickListener(v -> {
            dialog.dismiss();
            exitDialog = null;
        });
        btnLeave.setOnClickListener(v -> {
            dialog.dismiss();
            exitDialog = null;
            activity.finish();
        });

        exitDialog = dialog;
        dialog.show();
    }

    void onDestroy() {
        dismiss();
    }

    private void dismiss() {
        if (exitDialog != null) {
            if (exitDialog.isShowing()) {
                exitDialog.dismiss();
            }
            exitDialog = null;
        }
    }
}

package com.fittodaycare.kiosk.utils;

import android.app.Dialog;
import android.content.Context;
import android.os.Build;
import android.os.CountDownTimer;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.TextView;

import androidx.annotation.LayoutRes;

import com.fittodaycare.kiosk.R;

public class Utils {

	public static void hideSystemBar(Window window) {
		if (window == null) return;

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
			WindowInsetsController controller =
				window.getInsetsController();
			if (controller != null) {
				controller.hide(
					WindowInsets.Type.statusBars()
						| WindowInsets.Type.navigationBars()
				);
			}
		} else {
			window.getDecorView().setSystemUiVisibility(
				View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
					| View.SYSTEM_UI_FLAG_FULLSCREEN
					| View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
			);
		}
	}

	public static void showTimedOkDialog(Context context, @LayoutRes int layoutResId, long timeoutSeconds, View.OnClickListener okListener) {
		final Dialog dialog = new Dialog(context);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
		dialog.setContentView(layoutResId);

		dialog.setCanceledOnTouchOutside(false);
		dialog.setCancelable(false);

		TextView timerView = dialog.findViewById(R.id.timer);

		CountDownTimer timer = new CountDownTimer(timeoutSeconds * 1000, 1000) {

			@Override
			public void onTick(long millisUntilFinished) {
				if (timerView != null) {
					long sec = millisUntilFinished / 1000;
					timerView.setText(String.valueOf(sec));
				}
			}

			@Override
			public void onFinish() {
				if (dialog.isShowing()) {
					dialog.dismiss();

					if (okListener != null) okListener.onClick(null);
				}
			}
		};

		dialog.findViewById(R.id.ok).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				dialog.dismiss();

				timer.cancel();

				if (okListener != null) okListener.onClick(view);
			}
		});

		Window window = dialog.getWindow();
		window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		window.setBackgroundDrawableResource(android.R.color.transparent);

		hideSystemBar(window);

		dialog.setOnShowListener(d -> timer.start());
		dialog.show();
	}

}
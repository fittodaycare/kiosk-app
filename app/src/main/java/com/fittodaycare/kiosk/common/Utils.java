package com.fittodaycare.kiosk.common;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Build;
import android.os.CountDownTimer;
import android.provider.Settings;
import android.text.SpannableStringBuilder;
import android.text.style.RelativeSizeSpan;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.fittodaycare.kiosk.R;
import com.fittodaycare.kiosk.network.model.ErrorResponse;
import com.squareup.moshi.JsonAdapter;
import com.squareup.moshi.Moshi;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.Date;

import okhttp3.ResponseBody;
import retrofit2.Response;

public class Utils {

	public static int dpToPx(Context context, int dp) {
		return Math.round(dp * context.getResources().getDisplayMetrics().density);
	}

	@NonNull
	public static String maskName(String name) {
		if (name == null) return "";

		if (name.length() == 2) {
			return name.replaceAll(".$", "*");
		}

		if (name.length() > 2) {
			return name.replaceAll("(?<=.).(?=.)", "*");
		}

		return name;
	}

	@NonNull
	public static String maskPhoneNumber(String phone) {
		if (phone == null || phone.isEmpty()) return "";

		// 숫자만 추출
		String digits = phone.replaceAll("\\D", "");

		// 최소 길이 체크
		if (digits.length() < 7) return phone;

		String formatted;

		if (digits.startsWith("02")) {
			// 서울 지역번호
			if (digits.length() == 9) {
				formatted = digits.replaceAll("(\\d{2})(\\d{3})(\\d{4})", "$1-$2-$3");
			} else {
				formatted = digits.replaceAll("(\\d{2})(\\d{4})(\\d{4})", "$1-$2-$3");
			}
		} else {
			// 휴대폰 / 기타 지역번호
			if (digits.length() == 10) {
				formatted = digits.replaceAll("(\\d{3})(\\d{3})(\\d{4})", "$1-$2-$3");
			} else {
				formatted = digits.replaceAll("(\\d{3})(\\d{4})(\\d{4})", "$1-$2-$3");
			}
		}

		// 가운데 번호 마스킹
		return formatted.replaceAll("-(\\d+)-", "-****-");
	}

	@NonNull
	public static String formatDate(Date date, String pattern) {
		if (date == null) return "";

		SimpleDateFormat sdf = new SimpleDateFormat(pattern);
		return sdf.format(date);
	}

	public static String getDeviceId(@NonNull Context context) {
		return Settings.Secure.getString(context.getContentResolver(), Settings.Secure.ANDROID_ID);
	}

	public static void hideSystemBar(Window window) {
		if (window == null) return;

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
			WindowInsetsController controller = window.getInsetsController();
			if (controller != null) {
				controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
			}
		} else {
			window.getDecorView().setSystemUiVisibility(
				View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
					| View.SYSTEM_UI_FLAG_FULLSCREEN
					| View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
			);
		}
	}

	public static void showToast(Context context, String message) {
		SpannableStringBuilder biggerText = new SpannableStringBuilder(message);
		biggerText.setSpan(new RelativeSizeSpan(4f), 0, message.length(), 0);

		Toast.makeText(context, biggerText, Toast.LENGTH_LONG).show();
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

	public static void showTermsDialog(Context context, String title, String content, DialogInterface.OnClickListener okListener) {
		final Dialog dialog = new Dialog(context);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
		dialog.setContentView(R.layout.dialog_terms);

		((TextView) dialog.findViewById(R.id.title)).setText(title);
		((TextView) dialog.findViewById(R.id.content)).setText(content);

		dialog.findViewById(R.id.close).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				dialog.dismiss();

				if (okListener != null) okListener.onClick(dialog, DialogInterface.BUTTON_NEGATIVE);
			}
		});

		dialog.findViewById(R.id.ok).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				dialog.dismiss();

				if (okListener != null) okListener.onClick(dialog, DialogInterface.BUTTON_POSITIVE);
			}
		});

		Window window = dialog.getWindow();
		window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		window.setBackgroundDrawableResource(android.R.color.transparent);

		hideSystemBar(window);

		dialog.show();
	}

	@Nullable
	public static ErrorResponse getError(@NonNull Response response) {
		try (ResponseBody errorBody = response.errorBody()) {
			JsonAdapter<ErrorResponse> adapter = new Moshi.Builder()
				.build()
				.adapter(ErrorResponse.class);

			if (errorBody != null) {
				return adapter.fromJson(errorBody.source());
			}
		} catch (IOException e) {
		}

		return null;
	}

	@NonNull
	public static String readTextFileResource(@NonNull Context context, int fileResId) {
		try {
			InputStream is = context.getResources().openRawResource(fileResId);
			BufferedReader reader = new BufferedReader(new InputStreamReader(is));
			StringBuilder sb = new StringBuilder();
			String line;
			while ((line = reader.readLine()) != null) {
				sb.append(line).append("\n");
			}
			reader.close();

			return sb.toString();
		} catch (Exception e) {
		}

		return "";
	}
}
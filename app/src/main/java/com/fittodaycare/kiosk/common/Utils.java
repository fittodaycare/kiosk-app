package com.fittodaycare.kiosk.common;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.provider.Settings;
import android.text.TextPaint;
import android.util.Base64;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.fittodaycare.kiosk.R;
import com.fittodaycare.kiosk.network.model.ErrorResponse;
import com.squareup.moshi.JsonAdapter;
import com.squareup.moshi.Moshi;

import org.json.JSONObject;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

import okhttp3.ResponseBody;
import retrofit2.Response;

public class Utils {

	public static int dpToPx(@NonNull Context context, int dp) {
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

	@Nullable
	public static Date parseDate(String dateString, String pattern) {
		try {
			SimpleDateFormat sdf = new SimpleDateFormat(pattern);
			return sdf.parse(dateString);
		} catch (Exception e) {
			return null;
		}
	}

	@NonNull
	public static String formatPhone(String phone){

		phone = phone.replaceAll("[^0-9]", "");

		if(phone.length() == 11)
			return phone.replaceFirst("(\\d{3})(\\d{4})(\\d{4})", "$1-$2-$3");

		if(phone.length() == 10)
			return phone.replaceFirst("(\\d{3})(\\d{3})(\\d{4})", "$1-$2-$3");

		return phone;
	}

	@NonNull
	public static String formatBizNumber(String bizNo) {

		bizNo = bizNo.replaceAll("[^0-9]", "");

		if(bizNo.length() == 10) {
			return bizNo.replaceFirst("(\\d{3})(\\d{2})(\\d{5})", "$1-$2-$3");
		}

		return bizNo;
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
				controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
			}
		} else {
			window.getDecorView().setSystemUiVisibility(
				View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
					| View.SYSTEM_UI_FLAG_FULLSCREEN
					| View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
			);
		}
	}

	public static void showAlertTimed(Context context, @DrawableRes int iconResId, String headline, String message, long timeoutSeconds, View.OnClickListener okListener) {
		final Dialog dialog = new Dialog(context);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
		dialog.setContentView(R.layout.dialog_timer_alert);

		dialog.setCanceledOnTouchOutside(false);
		dialog.setCancelable(false);

		((ImageView) dialog.findViewById(R.id.icon)).setImageResource(iconResId);
		((TextView) dialog.findViewById(R.id.headline)).setText(headline);
		((TextView) dialog.findViewById(R.id.message)).setText(message);

		TextView timerView = dialog.findViewById(R.id.timer);

		CountDownTimer timer = new CountDownTimer(timeoutSeconds * 1000, 1000) {

			@Override
			public void onTick(long millisUntilFinished) {
				if (timerView != null) {
					long sec = millisUntilFinished / 1000;
					timerView.setText(sec + "초");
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

//		hideSystemBar(window);

		dialog.setOnShowListener(d -> timer.start());
		dialog.show();
	}

	@NonNull
	public static Dialog showTermsDialog(Context context, String title, String content, DialogInterface.OnClickListener okListener) {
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

//		hideSystemBar(window);

		dialog.show();

		return dialog;
	}

	@Nullable
	public static ErrorResponse getError(@NonNull Response response) {
		try (ResponseBody errorBody = response.errorBody()) {
			JsonAdapter<ErrorResponse> adapter = new Moshi.Builder().build()
				.adapter(ErrorResponse.class);

			if (errorBody != null) {
				return adapter.fromJson(errorBody.source());
			}
		} catch (IOException e) {
		}

		return null;
	}

	@Nullable
	public static JSONObject decodeJWT(String jwt) {
		try {
			String[] parts = jwt.split("\\.");
			if (parts.length != 3) return null;

			String payload = new String(Base64.decode(parts[1], Base64.URL_SAFE));
			return new JSONObject(payload);
		} catch (Exception e) {
			return null;
		}
	}

	@NonNull
	public static JSONObject intentToJson(Intent intent) {
		JSONObject json = new JSONObject();

		try {
			Bundle extras = intent.getExtras();
			if (extras != null) {
				for (String key : extras.keySet()) {
					Object value = extras.get(key);
					json.put(key, value);
				}
			}
		} catch (Exception e) {
		}

		return json;
	}

	/**
	 * POS 프린터에 필드 형식의 텍스트 출력을 위한 비트맵 생성
	 * @param texts
	 * @param lineWidth
	 * @param fontSize
	 * @return
	 */
	@Nullable
	public static Bitmap DrawTexts(@NonNull String[] texts, int lineWidth, int fontSize) {
		if (texts.length == 0) return null;

		TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
		textPaint.setColor(Color.BLACK);
		textPaint.setTextSize(fontSize);

		Paint.FontMetrics fm = textPaint.getFontMetrics();
		int height = (int)(Math.abs(fm.top) + Math.abs(fm.bottom));

		Bitmap b = Bitmap.createBitmap(lineWidth, height, Bitmap.Config.RGB_565);

		Canvas c = new Canvas(b);

		Paint bg = new Paint();
		bg.setColor(Color.WHITE);
		c.drawRect(0, 0, lineWidth, height, bg);

		float baseline = Math.abs(fm.top);

		// 좌측
		textPaint.setTextAlign(Paint.Align.LEFT);
		c.drawText(texts[0], 0, baseline, textPaint);

		// 중앙
		if (texts.length > 2) {
			textPaint.setTextAlign(Paint.Align.CENTER);
			c.drawText(texts[1], lineWidth/2f, baseline, textPaint);
		}

		// 우측
		if (texts.length > 1) {
			textPaint.setTextAlign(Paint.Align.RIGHT);
			c.drawText(texts[texts.length-1], lineWidth, baseline, textPaint);
		}

		return b;
	}
}
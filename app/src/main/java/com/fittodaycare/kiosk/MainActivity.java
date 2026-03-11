package com.fittodaycare.kiosk;

import android.content.Context;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.FragmentManager;

import com.epson.epos2.Epos2Exception;
import com.epson.epos2.printer.Printer;
import com.epson.epos2.printer.PrinterStatusInfo;
import com.epson.epos2.printer.ReceiveListener;
import com.fittodaycare.kiosk.fragment.HomeFragment;
import com.fittodaycare.kiosk.common.Utils;
import com.fittodaycare.kiosk.network.ApiClient;
import com.fittodaycare.kiosk.network.ApiInterface;
import com.fittodaycare.kiosk.network.model.AuthResponse;
import com.fittodaycare.kiosk.network.model.Center;
import com.fittodaycare.kiosk.network.model.ErrorResponse;
import com.fittodaycare.kiosk.storage.PreferencesManager;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity implements ReceiveListener {

	public static final String TAG = MainActivity.class.getSimpleName();

	private static final int PRINTER_SERIES = Printer.EU_M30;
	private static final int PRINTER_DISCONNECT_INTERVAL = 500;	// milliseconds

	private static final int INACTIVE_CHECK_INTERVAL = 15000;	// milliseconds
	private static final int INACTIVE_TIMEOUT = 60000;	// milliseconds

	TextView titleView;

	ApiInterface apiInterface;
	PreferencesManager prefsManager;

	boolean inactiveTimerRunning = false;
	long lastActionAt;

	public Printer printer;

	Handler handler = new Handler(Looper.getMainLooper());

	Runnable inactiveTimerRunnable = new Runnable() {
		@Override
		public void run() {
			final long now = (new Date()).getTime();

			if (now - lastActionAt >= INACTIVE_TIMEOUT) {
				goToHome();
				return;
			}

			handler.postDelayed(this, INACTIVE_CHECK_INTERVAL);
		}
	};

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		EdgeToEdge.enable(this);
		setContentView(R.layout.activity_main);
		ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
			Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
			v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
			return insets;
		});

		getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
			@Override
			public void handleOnBackPressed() {
				getSupportFragmentManager().popBackStack();
			}
		});

		apiInterface = ApiClient.getClient(this).create(ApiInterface.class);
		prefsManager = PreferencesManager.getInstance(this);

		authenticate();

		initView();

		initPrinter();
	}

	@Override
	public void onUserInteraction() {
		super.onUserInteraction();

		lastActionAt = (new Date()).getTime();
	}

	@Override
	protected void onDestroy() {
		super.onDestroy();

		releasePrinter();
	}

	@Override
	public boolean dispatchTouchEvent(MotionEvent ev) {
		if (getCurrentFocus() != null) {
			View v = getCurrentFocus();

			if (v instanceof EditText) {
				Rect outRect = new Rect();
				v.getGlobalVisibleRect(outRect);

				if (!outRect.contains((int) ev.getRawX(), (int) ev.getRawY())) {
					v.clearFocus();

					InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);

					imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
				}
			}
		}

		return super.dispatchTouchEvent(ev);
	}

	@Override
	public void onPtrReceive(final Printer printerObj, final int code, @NonNull final PrinterStatusInfo status, final String printJobId) {
		Log.d(TAG, String.format("Printer code: %d, error: %d", code, status.getErrorStatus()));

		new Thread(new Runnable() {
			@Override
			public void run() {
				disconnectPrinter();
			}
		}).start();
	}

	private void initView() {
		Utils.hideSystemBar(getWindow());

		titleView = findViewById(R.id.title);

		showTitle();

		getSupportFragmentManager()
			.beginTransaction()
			.replace(R.id.container, HomeFragment.newInstance())
			.commit();

		// 이전 화면
		findViewById(R.id.back).setOnClickListener(view -> {
			getSupportFragmentManager().popBackStack();
		});

		// 처음으로
		findViewById(R.id.home).setOnClickListener(view -> {
			goToHome();
		});

		// 직원호출
		findViewById(R.id.call).setOnClickListener(view -> {
			requestStaff();
		});
	}

	private boolean initPrinter() {
		try {
			printer = new Printer(PRINTER_SERIES, Printer.MODEL_KOREAN, this);

			printer.setReceiveEventListener(this);

			return true;
		} catch (Exception e) {
			Log.e(TAG, "Printer Exception", e);
		}

		return false;
	}

	private void releasePrinter() {
		if (printer != null) {
			printer.setReceiveEventListener(null);
		}

		printer = null;
	}

	private boolean connectPrinter() {
		if (printer == null) return false;

		try {
			printer.connect("USB:", Printer.PARAM_DEFAULT);

			return true;
		} catch (Epos2Exception e) {
			Toast.makeText(this, String.format("프린터 연결시 오류 발생. (status: %d)", e.getErrorStatus()), Toast.LENGTH_LONG).show();
		}

		return false;
	}

	private void disconnectPrinter() {
		if (printer == null) return;

		while (true) {
			try {
				printer.disconnect();
				break;
			} catch (final Exception e) {
				if (e instanceof Epos2Exception) {
					// Note: If printer is processing such as printing and so on, the disconnect API returns ERR_PROCESSING.
					if (((Epos2Exception) e).getErrorStatus() == Epos2Exception.ERR_PROCESSING) {
						try {
							Thread.sleep(PRINTER_DISCONNECT_INTERVAL);
						} catch (Exception ex) {
						}
					} else {
						Log.e(TAG, "Printer disconnect", e);
						break;
					}
				} else {
					Log.e(TAG, "Printer disconnect", e);
					break;
				}
			}
		}

		printer.clearCommandBuffer();
	}

	public boolean printData() {
		if (!connectPrinter()) {
			printer.clearCommandBuffer();
			return false;
		}

		try {
			printer.sendData(Printer.PARAM_DEFAULT);

			return true;
		} catch (Exception e) {
			Log.e(TAG, "Printer Exception", e);

			Toast.makeText(this, String.format("영수증 데이터 전송시 오류가 발생하였습니다. (%s)", e.getMessage()), Toast.LENGTH_LONG).show();

			printer.clearCommandBuffer();
			try {
				printer.disconnect();
			} catch (Exception ignored) {
			}
		}

		return false;
	}

	private void showTitle() {
		titleView.setText(prefsManager.getCenterName());
	}

	private void promptSecret() {
		AlertDialog.Builder builder = new AlertDialog.Builder(this)
			.setTitle(Utils.getDeviceId(this))
			.setCancelable(false);

		final EditText input = new EditText(this);
		input.setInputType(InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
		input.setHint("비밀키를 입력하세요");
		input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);

		builder.setView(input);

		builder.setPositiveButton("확인", (dialog, which) -> {
			String text = input.getText().toString();

			prefsManager.setDeviceSecret(text);

			authenticate();
		});

		builder.show();
	}

	public void startInactiveTimer() {
		if (!inactiveTimerRunning) {
			handler.postDelayed(inactiveTimerRunnable, INACTIVE_CHECK_INTERVAL);
			inactiveTimerRunning = true;
		}
	}

	public void stopInactiveTimer() {
		if (inactiveTimerRunning) {
			handler.removeCallbacks(inactiveTimerRunnable);
			inactiveTimerRunning = false;
		}
	}

	private void goToHome() {
		getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
	}

	private void authenticate() {
		String deviceSecret = prefsManager.getDeviceSecret();
		if (TextUtils.isEmpty(deviceSecret)) {
			promptSecret();
			return;
		}

		Map<String, Object> body = new HashMap<>() {{
			put("username", Utils.getDeviceId(MainActivity.this));
			put("password", deviceSecret);
			put("type", "K");
		}};

		apiInterface.authenticate(body)
			.enqueue(new Callback<>() {
				@Override
				public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
					if (response.isSuccessful()) {
						AuthResponse authResponse = response.body();

						prefsManager.saveToken(authResponse.accessToken, authResponse.refreshToken);

						getCenter();
					} else {
						if (response.code() != 401) {
							ErrorResponse errorResponse = Utils.getError(response);
							if (errorResponse != null) {
								Toast.makeText(MainActivity.this, errorResponse.message, Toast.LENGTH_LONG).show();
							}
						}

						prefsManager.setDeviceSecret(null);
						promptSecret();
					}
				}

				@Override
				public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
					Toast.makeText(MainActivity.this, t.getMessage(), Toast.LENGTH_LONG).show();
				}
			});
	}

	private void getCenter() {
		apiInterface.getCenter(prefsManager.getCenterId())
			.enqueue(new Callback<>() {
				@Override
				public void onResponse(@NonNull Call<Center> call, @NonNull Response<Center> response) {
					if (response.isSuccessful()) {
						Center center = response.body();

						prefsManager.setCenter(center);

						showTitle();
					}
				}

				@Override
				public void onFailure(@NonNull Call<Center> call, @NonNull Throwable t) {
					Toast.makeText(MainActivity.this, t.getMessage(), Toast.LENGTH_LONG).show();
				}
			});
	}

	/**
	 * 직원호출
	 */
	private void requestStaff() {
		JSONObject body = new JSONObject();
		try {
			body.put("centerId", String.valueOf(prefsManager.getCenterId()));
		} catch (JSONException e) {
			Log.e(TAG, "Exception", e);
			return;
		}

		Request request = new Request.Builder()
			.url(getResources().getString(R.string.alert_employee_url))
			.header("Authorization", "Bearer " + prefsManager.getAccessToken())
			.post(RequestBody.create(
				body.toString(),
				MediaType.get("application/json; charset=utf-8")
			))
			.build();

		OkHttpClient client = new OkHttpClient();

		client.newCall(request).enqueue(new okhttp3.Callback() {
			@Override
			public void onFailure(@NonNull okhttp3.Call call, @NonNull IOException e) {
				Toast.makeText(MainActivity.this, "직원호출에 실패했습니다.", Toast.LENGTH_LONG).show();
			}

			@Override
			public void onResponse(@NonNull okhttp3.Call call, @NonNull okhttp3.Response response) {
				if (!response.isSuccessful()) {
					Toast.makeText(MainActivity.this, "직원호출에 실패했습니다.", Toast.LENGTH_LONG).show();
				}
			}
		});
	}

}
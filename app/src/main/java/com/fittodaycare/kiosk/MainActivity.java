package com.fittodaycare.kiosk;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbManager;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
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

import com.fittodaycare.kiosk.fragment.HomeFragment;
import com.fittodaycare.kiosk.common.Utils;
import com.fittodaycare.kiosk.network.ApiClient;
import com.fittodaycare.kiosk.network.ApiInterface;
import com.fittodaycare.kiosk.network.model.AuthResponse;
import com.fittodaycare.kiosk.network.model.Center;
import com.fittodaycare.kiosk.network.model.ErrorResponse;
import com.fittodaycare.kiosk.storage.PreferencesManager;
import com.sewoo.jpos.printer.ESCPOSPrinter;
import com.sewoo.port.android.USBPort;
import com.sewoo.port.android.USBPortConnection;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

	public static final String TAG = MainActivity.class.getSimpleName();

	private static final String ACTION_USB_PERMISSION = "com.example.USB_PERMISSION";

	USBPortConnection usbPortConnection;
	public ESCPOSPrinter escposPrinter;

	TextView titleView;

	ApiInterface apiInterface;
	PreferencesManager prefsManager;

	BroadcastReceiver usbReceiver = new BroadcastReceiver() {
		@Override
		public void onReceive(Context context, @NonNull Intent intent) {
			if (ACTION_USB_PERMISSION.equals(intent.getAction())) {
				UsbDevice device = intent.getParcelableExtra(UsbManager.EXTRA_DEVICE);
				boolean granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED,false);
				if (granted && device != null) {
					initPrinter();
				}
			}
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

		IntentFilter filter = new IntentFilter(ACTION_USB_PERMISSION);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
			registerReceiver(
				usbReceiver,
				filter,
				Context.RECEIVER_NOT_EXPORTED
			);
		} else {
			registerReceiver(usbReceiver, filter);
		}

		apiInterface = ApiClient.getClient(this).create(ApiInterface.class);
		prefsManager = PreferencesManager.getInstance(this);

		authenticate();

		initView();

		initPrinter();
	}

	@Override
	protected void onDestroy() {
		super.onDestroy();

		unregisterReceiver(usbReceiver);

		if (usbPortConnection != null) {
			try {
				usbPortConnection.close();
			} catch (InterruptedException e) {
			}
		}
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
			getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
		});

		// 직원호출
		findViewById(R.id.call).setOnClickListener(view -> {
			requestStaff();
		});
	}

	private void initPrinter() {
		try {
			UsbManager usbManager = (UsbManager) getSystemService(Context.USB_SERVICE);
			USBPort usbPort = new USBPort(usbManager, this);

			usbPortConnection = usbPort.connect_device(USBPort.POS_PRINTER);
			if (usbPortConnection != null) {
				escposPrinter = new ESCPOSPrinter(usbPortConnection);
			}
		} catch (Exception e) {
			Toast.makeText(this, "프린터 초기화에 실패하였습니다.", Toast.LENGTH_LONG).show();
		}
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
			.url("https://sse-dev.fittodayplus.com/sse/touch/monitor/alert/employee")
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
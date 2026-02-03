package com.fittodaycare.kiosk;

import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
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
import com.fittodaycare.kiosk.network.model.ConfigResponse;
import com.fittodaycare.kiosk.network.model.ErrorResponse;
import com.fittodaycare.kiosk.storage.PreferencesManager;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

	TextView titleView;

	ApiInterface apiInterface;
	PreferencesManager prefsManager;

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
	}

	private void showTitle() {
		titleView.setText(prefsManager.getCenterName());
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
				public void onResponse(Call<AuthResponse> call, Response<AuthResponse> response) {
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
				public void onFailure(Call<AuthResponse> call, Throwable t) {
					Toast.makeText(MainActivity.this, t.getMessage(), Toast.LENGTH_LONG).show();
				}
			});
	}

	private void promptSecret() {
		AlertDialog.Builder builder = new AlertDialog.Builder(this)
			.setTitle(Utils.getDeviceId(this))
			.setCancelable(false);

		final EditText input = new EditText(this);
		input.setInputType(InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
		input.setHint("비밀키를 입력하세요");
		input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 32f);

		builder.setView(input);

		builder.setPositiveButton("확인", (dialog, which) -> {
			String text = input.getText().toString();

			prefsManager.setDeviceSecret(text);

			authenticate();
		});

		builder.show();
	}

	private void getCenter() {
		apiInterface.getCenter(prefsManager.getCenterId())
			.enqueue(new Callback<>() {
				@Override
				public void onResponse(Call<Center> call, Response<Center> response) {
					if (response.isSuccessful()) {
						Center center = response.body();

						prefsManager.setCenterName(center.name);

						showTitle();
					}
				}

				@Override
				public void onFailure(Call<Center> call, Throwable t) {
					Toast.makeText(MainActivity.this, t.getMessage(), Toast.LENGTH_LONG).show();
				}
			});
	}

}
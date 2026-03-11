package com.fittodaycare.kiosk.fragment;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.fittodaycare.kiosk.MainActivity;
import com.fittodaycare.kiosk.R;
import com.fittodaycare.kiosk.network.ApiClient;
import com.fittodaycare.kiosk.network.ApiInterface;
import com.fittodaycare.kiosk.network.model.ConfigResponse;
import com.fittodaycare.kiosk.storage.PreferencesManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link HomeFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class HomeFragment extends Fragment {

	ApiInterface apiInterface;
	PreferencesManager preferencesManager;

	ImageView coverView;
	TextView headlineView;
	TextView subtitleView;

	public HomeFragment() {
		// Required empty public constructor
	}

	/**
	 * Use this factory method to create a new instance of
	 * this fragment using the provided parameters.
	 *
	 * @return A new instance of fragment HomeFragment.
	 */
	@NonNull
	public static HomeFragment newInstance() {
		HomeFragment fragment = new HomeFragment();
		return fragment;
	}

	@Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		if (getArguments() != null) {
		}

		apiInterface = ApiClient.getClient(getContext()).create(ApiInterface.class);
		preferencesManager = PreferencesManager.getInstance(getContext());

		// Home이 보일때
		requireActivity().getSupportFragmentManager().addOnBackStackChangedListener(new FragmentManager.OnBackStackChangedListener() {
			public void onBackStackChanged() {
				Fragment current = requireActivity().getSupportFragmentManager()
					.findFragmentById(R.id.container);

				if (current instanceof HomeFragment) {
					getConfig();

					((MainActivity) getActivity()).stopInactiveTimer();
				} else {
					((MainActivity) getActivity()).startInactiveTimer();
				}
			}
		});
	}

	@Override
	public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
							 Bundle savedInstanceState) {
		View view = inflater.inflate(R.layout.fragment_home, container, false);

		initView(view);

		updateInfo();

		getConfig();

		return view;
	}

	private void initView(@NonNull View view) {
		coverView = view.findViewById(R.id.cover);
		headlineView = view.findViewById(R.id.headline);
		subtitleView = view.findViewById(R.id.subtitle);

		view.findViewById(R.id.join).setOnClickListener(v -> {
			goToPhoneVerification();
		});

		view.findViewById(R.id.login).setOnClickListener(v -> {
			goToLogin();
		});
	}

	private void updateInfo() {
		if (preferencesManager.getConfigUpdateAt() == 0) {
			return;
		}

		Glide.with(this)
			.load(preferencesManager.getCoverUrl())
			.transition(DrawableTransitionOptions.withCrossFade(300))
			.placeholder(coverView.getDrawable())   // 기존 이미지 유지
			.into(coverView);

		headlineView.setText(preferencesManager.getHeadline());
		subtitleView.setText(preferencesManager.getSubtitle());
	}

	private void getConfig() {
		apiInterface.getConfig()
			.enqueue(new Callback<>() {
				@Override
				public void onResponse(Call<ConfigResponse> call, Response<ConfigResponse> response) {
					if (response.isSuccessful()) {
						ConfigResponse configResponse = response.body();

						if (configResponse.updatedAt != null) {
							preferencesManager.setCategoryConfig(configResponse.categoryConfig);

							if (configResponse.updatedAt == null || preferencesManager.getConfigUpdateAt() != configResponse.updatedAt.getTime()) {
								preferencesManager.saveConfig(configResponse);

								updateInfo();
							}
						}
					}
				}

				@Override
				public void onFailure(Call<ConfigResponse> call, Throwable t) {
					Toast.makeText(getContext(), t.getMessage(), Toast.LENGTH_LONG).show();
				}
			});
	}

	private void goToLogin() {
		requireActivity()
			.getSupportFragmentManager()
			.beginTransaction()
			.add(R.id.container, PhoneNumberFragment.newInstance())
			.addToBackStack(null)
			.commit();
	}

	private void goToPhoneVerification() {
		requireActivity()
			.getSupportFragmentManager()
			.beginTransaction()
			.add(R.id.container, PhoneAuthFragment.newInstance())
			.addToBackStack(null)
			.commit();
	}
}
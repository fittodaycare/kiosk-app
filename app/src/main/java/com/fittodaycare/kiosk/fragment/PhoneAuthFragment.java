package com.fittodaycare.kiosk.fragment;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.fittodaycare.kiosk.R;
import com.fittodaycare.kiosk.common.Utils;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link PhoneAuthFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class PhoneAuthFragment extends Fragment {

	final long AUTH_CODE_TIMEOUT_SECONDS = 180;

	TextView nameView;
	TextView phoneNumberView;
	TextView authCodeView;
	TextView timerView;
	View authCodeLayout;

	boolean codeSent = false;

	CountDownTimer timer;

	public PhoneAuthFragment() {
		// Required empty public constructor
	}

	/**
	 * Use this factory method to create a new instance of
	 * this fragment using the provided parameters.
	 *
	 * @return A new instance of fragment PhoneAuthFragment.
	 */
	@NonNull
	public static PhoneAuthFragment newInstance() {
		PhoneAuthFragment fragment = new PhoneAuthFragment();
		return fragment;
	}

	@Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		if (getArguments() != null) {
		}
	}

	@Override
	public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
							 Bundle savedInstanceState) {
		View view = inflater.inflate(R.layout.fragment_phone_auth, container, false);
		initView(view);
		return view;
	}

	@Override
	public void onDestroy() {
		super.onDestroy();

		if (timer != null) {
			timer.cancel();
		}
	}

	private void initView(@NonNull View view) {
		nameView = view.findViewById(R.id.name);
		phoneNumberView = view.findViewById(R.id.phone_number);
		authCodeLayout = view.findViewById(R.id.auth_code_layout);
		authCodeView = view.findViewById(R.id.auth_code);
		timerView = view.findViewById(R.id.timer);

		// 재전송
		view.findViewById(R.id.send).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				startCountDown();
			}
		});

		// 다음
		view.findViewById(R.id.submit).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				if (!verifyInput()) return;

				if (!codeSent) {
					codeSent = true;

					authCodeLayout.setVisibility(View.VISIBLE);

					startCountDown();
				} else {
					showSignupSuccess();
				}
			}
		});
	}

	private boolean verifyInput() {
		if (!codeSent) {
			if (nameView.getText().toString().isBlank()) {
				return false;
			}

			if (phoneNumberView.getText().toString().isBlank()) {
				return false;
			}
		} else {
			if (authCodeView.getText().toString().isBlank()) {
				return false;
			}
		}

		return true;
	}

	private void startCountDown() {
		if (timer != null) {
			timer.cancel();
		}

		timerView.setVisibility(View.VISIBLE);

		timer = new CountDownTimer(AUTH_CODE_TIMEOUT_SECONDS * 1000, 1000) {

			@Override
			public void onTick(long millisUntilFinished) {
				if (timerView != null) {
					long sec = millisUntilFinished / 1000;
					long minutes = sec / 60;
					long seconds = sec % 60;

					timerView.setText(String.format("%02d:%02d", minutes, seconds));
				}
			}

			@Override
			public void onFinish() {
				timerView.setVisibility(View.GONE);
			}
		};

		timer.start();
	}

	private void showSignupSuccess() {
		Utils.showTimedOkDialog(requireContext(), R.layout.dialog_signup_success, 6, new View.OnClickListener() {
			@Override
			public void onClick(View view) {
			}
		});
	}
}
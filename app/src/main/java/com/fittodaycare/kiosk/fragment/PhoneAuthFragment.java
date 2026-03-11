package com.fittodaycare.kiosk.fragment;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import android.os.CountDownTimer;
import android.telephony.PhoneNumberFormattingTextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.fittodaycare.kiosk.R;
import com.fittodaycare.kiosk.common.Utils;
import com.fittodaycare.kiosk.network.ApiClient;
import com.fittodaycare.kiosk.network.ApiInterface;
import com.fittodaycare.kiosk.network.model.ErrorResponse;
import com.fittodaycare.kiosk.network.model.Member;
import com.fittodaycare.kiosk.network.model.PrivacyPolicy;
import com.fittodaycare.kiosk.network.model.SignupResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link PhoneAuthFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class PhoneAuthFragment extends Fragment {

	final long AUTH_CODE_TIMEOUT_SECONDS = 180;

	ApiInterface apiInterface;

	EditText nameView;
	EditText phoneNumberView;
	EditText authCodeView;
	TextView timerView;
	View authCodeLayout;
	View agreeLayout;
	CheckBox agreeView;

	String privacyPolicy = "";

	boolean phoneAvailable = false;
	boolean codeSent = false;

	CountDownTimer timer;

	private Member member;

	Dialog dialog;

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

		apiInterface = ApiClient.getClient(getContext()).create(ApiInterface.class);

		getPrivacyPolicy();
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

		if (dialog != null && dialog.isShowing()) {
			dialog.dismiss();
		}
	}

	private void initView(@NonNull View view) {
		nameView = view.findViewById(R.id.name);

		phoneNumberView = view.findViewById(R.id.phone_number);
		phoneNumberView.addTextChangedListener(new PhoneNumberFormattingTextWatcher(Locale.KOREA.getCountry()));

		authCodeLayout = view.findViewById(R.id.auth_code_layout);
		authCodeView = view.findViewById(R.id.auth_code);
		timerView = view.findViewById(R.id.timer);

		// 개인정보수집동의
		agreeLayout = view.findViewById(R.id.agree_layout);
		agreeView = view.findViewById(R.id.agree_privacy);
		view.findViewById(R.id.privacy_link).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				dialog = Utils.showTermsDialog(getContext(), "개인정보수집동의", privacyPolicy, (dialog, which) -> {
					if (which == DialogInterface.BUTTON_POSITIVE) {
						agreeView.setChecked(true);
					}
				});
			}
		});

		// 재전송
		view.findViewById(R.id.send).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				sendAuthCode();
			}
		});

		// 다음
		view.findViewById(R.id.submit).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				if (!verifyInput()) return;

				if (!phoneAvailable) {
					checkPhoneNumberExists();
					return;
				}

				if (!codeSent) {
					sendAuthCode();
				} else {
					verifyAuthCode();
				}
			}
		});
	}

	private boolean verifyInput() {
		if (!codeSent) {
			if (nameView.getText().toString().isBlank()) {
				Toast.makeText(getContext(), "이름을 입력해 주세요.", Toast.LENGTH_LONG).show();
				return false;
			}

			if (phoneNumberView.getText().toString().isBlank()) {
				Toast.makeText(getContext(), "휴대전화번호를 입력해 주세요.", Toast.LENGTH_LONG).show();
				return false;
			}
		} else {
			if (authCodeView.getText().toString().isBlank()) {
				Toast.makeText(getContext(), "인증번호를 입력해 주세요.", Toast.LENGTH_LONG).show();
				return false;
			}

			if (!agreeView.isChecked()) {
				Toast.makeText(getContext(), "개인정보수집동의가 필요합니다.", Toast.LENGTH_LONG).show();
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
		Utils.showAlertTimed(requireContext(), R.drawable.check_circle, getString(R.string.signup_success), getString(R.string.msg_signup_success), 6, new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				goToNext();
			}
		});
	}

	private void goToNext() {
		FragmentManager fm = requireActivity().getSupportFragmentManager();

		fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);

		fm.beginTransaction()
			.setReorderingAllowed(true)
			.add(R.id.container, TicketListFragment.newInstance(member))
			.addToBackStack(null)
			.commit();
	}

	private void getPrivacyPolicy() {
		apiInterface.getPrivacyPolicy()
			.enqueue(new Callback<>() {
				@Override
				public void onResponse(@NonNull Call<List<PrivacyPolicy>> call, @NonNull Response<List<PrivacyPolicy>> response) {
					if (response.isSuccessful()) {
						privacyPolicy = response.body().get(0).content;
					}
				}

				@Override
				public void onFailure(@NonNull Call<List<PrivacyPolicy>> call, @NonNull Throwable t) {
					Toast.makeText(getContext(), t.getMessage(), Toast.LENGTH_LONG).show();
				}
			});
	}

	private void checkPhoneNumberExists() {
		apiInterface.existsByPhoneNumber(phoneNumberView.getText().toString().replaceAll("-", ""), false)
			.enqueue(new Callback<>() {
				@Override
				public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
					if (response.isSuccessful()) {
						try (ResponseBody responseBody = response.body()) {
							phoneAvailable = !responseBody.string().equals("true");
							if (phoneAvailable) {
								sendAuthCode();
							} else {
								Utils.showAlertTimed(requireContext(), R.drawable.big_user_circle, getString(R.string.member_already_exists), getString(R.string.msg_member_already_exists), 6, new View.OnClickListener() {
									@Override
									public void onClick(View view) {
										requireActivity()
											.getSupportFragmentManager()
											.popBackStack();
									}
								});
							}
						} catch (IOException e) {
						}
					}
				}

				@Override
				public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
					Toast.makeText(getContext(), t.getMessage(), Toast.LENGTH_LONG).show();
				}
			});
	}

	private void sendAuthCode() {
		Map<String, Object> body = new HashMap<>() {{
			put("recvNo", phoneNumberView.getText().toString().replaceAll("-", ""));
			put("recvName", nameView.getText().toString());
		}};

		apiInterface.sendPhoneAuthCode(body)
			.enqueue(new Callback<>() {
				@Override
				public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
					if (response.isSuccessful()) {
						codeSent = true;

						nameView.setEnabled(false);
						phoneNumberView.setEnabled(false);

						authCodeLayout.setVisibility(View.VISIBLE);
						agreeLayout.setVisibility(View.VISIBLE);

						startCountDown();
					}
				}

				@Override
				public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
					Toast.makeText(getContext(), t.getMessage(), Toast.LENGTH_LONG).show();
				}
			});
	}

	private void verifyAuthCode() {
		Map<String, Object> body = new HashMap<>() {{
			put("recvNo", phoneNumberView.getText().toString().replaceAll("-", ""));
			put("recvName", nameView.getText().toString());
			put("authNumber", authCodeView.getText().toString());
		}};

		apiInterface.verifyPhoneCode(body)
			.enqueue(new Callback<>() {
				@Override
				public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
					if (response.isSuccessful()) {
						signUp();
					} else {
						ErrorResponse errorResponse = Utils.getError(response);
						if (errorResponse != null) {
							Toast.makeText(getContext(), errorResponse.message, Toast.LENGTH_LONG).show();
						}
					}
				}

				@Override
				public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
					Toast.makeText(getContext(), t.getMessage(), Toast.LENGTH_LONG).show();
				}
			});
	}

	private void signUp() {
		String phoneNumber = phoneNumberView.getText().toString().replaceAll("-", "");
		String attendNo = phoneNumber.length() >= 4 ? phoneNumber.substring(phoneNumber.length() - 4) : phoneNumber;

		Map<String, Object> body = new HashMap<>() {{
			put("name", nameView.getText().toString());
			put("phone", phoneNumber);
			put("email", "@");
			put("birthday", "");
			put("sex", "W");
			put("joinTermAgreeId", 0);
			put("attendNo", attendNo);
		}};

		apiInterface.registerUser(body)
			.enqueue(new Callback<>() {
				@Override
				public void onResponse(@NonNull Call<SignupResponse> call, @NonNull Response<SignupResponse> response) {
					if (response.isSuccessful()) {
						SignupResponse signupResponse = response.body();

						member = new Member();
						member.id = signupResponse.memberId;
						member.name = signupResponse.name;
						member.phone = signupResponse.phone;

						showSignupSuccess();
					} else {
						ErrorResponse errorResponse = Utils.getError(response);
						if (errorResponse != null) {
							Toast.makeText(getContext(), errorResponse.message, Toast.LENGTH_LONG).show();
						}
					}
				}

				@Override
				public void onFailure(@NonNull Call<SignupResponse> call, @NonNull Throwable t) {
					Toast.makeText(getContext(), t.getMessage(), Toast.LENGTH_LONG).show();
				}
			});
	}
}
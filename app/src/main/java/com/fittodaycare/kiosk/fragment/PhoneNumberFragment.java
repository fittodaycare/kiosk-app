package com.fittodaycare.kiosk.fragment;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.fittodaycare.kiosk.R;
import com.fittodaycare.kiosk.common.Utils;
import com.fittodaycare.kiosk.network.ApiClient;
import com.fittodaycare.kiosk.network.ApiInterface;
import com.fittodaycare.kiosk.network.model.ErrorResponse;
import com.fittodaycare.kiosk.network.model.Member;
import com.fittodaycare.kiosk.network.model.MemberResponse;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link PhoneNumberFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class PhoneNumberFragment extends Fragment {

	final int PHONE_NUM_LENGTH = 13;

	ApiInterface apiInterface;

	String phoneNo = "010-";

	TextView numberView;
	TextView submitView;

	View.OnClickListener numClickListener = new View.OnClickListener() {
		@Override
		public void onClick(View view) {
			numClicked(((TextView) view).getText().toString());
		}
	};

	public PhoneNumberFragment() {
		// Required empty public constructor
	}

	/**
	 * Use this factory method to create a new instance of
	 * this fragment using the provided parameters.
	 *
	 * @return A new instance of fragment PhoneNumberFragment.
	 */
	@NonNull
	public static PhoneNumberFragment newInstance() {
		PhoneNumberFragment fragment = new PhoneNumberFragment();
		return fragment;
	}

	@Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);

		apiInterface = ApiClient.getClient(getContext()).create(ApiInterface.class);
	}

	@Override
	public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
							 Bundle savedInstanceState) {
		View view = inflater.inflate(R.layout.fragment_phone_number, container, false);
		initView(view);
		return view;
	}

	private void initView(@NonNull View view) {
		numberView = view.findViewById(R.id.phone_number);

		// 010-
		view.findViewById(R.id.prefix).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				phoneNo = "010-";

				numChanged();
			}
		});

		// 삭제
		view.findViewById(R.id.delete).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				deleteNum();
			}
		});

		ViewGroup padLayout  = view.findViewById(R.id.numpad);

		for(int i = 0; i < padLayout.getChildCount(); i++) {
			View childGroup = padLayout.getChildAt(i);

			if (!(childGroup instanceof ViewGroup)) continue;

			for(int j = 0; j < ((ViewGroup) childGroup).getChildCount(); j++) {
				View child = ((ViewGroup) childGroup).getChildAt(j);

				if (child instanceof TextView) {
					TextView tv = (TextView) child;

					if (tv.getText().toString().length() == 1) {
						tv.setOnClickListener(numClickListener);
					}
				}
			}
		}

		// 확인
		submitView = view.findViewById(R.id.submit);
		submitView.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				onSubmit();
			}
		});
	}

	private void deleteNum() {
		if (phoneNo.length() == 4) {
			return;
		}

		int charNum = 1;
		if (phoneNo.length() == 9) {
			charNum = 2;
		}

		phoneNo = phoneNo.substring(0, phoneNo.length() - charNum);

		numChanged();
	}

	private void numClicked(String num) {
		if (phoneNo.length() == PHONE_NUM_LENGTH) {
			return;
		}

		phoneNo += num;

		if (phoneNo.length() == 8) {
			phoneNo += "-";
		}

		numChanged();
	}

	private void numChanged() {
		numberView.setText(phoneNo);

		submitView.setEnabled(phoneNo.length() == PHONE_NUM_LENGTH);
	}

	private void setLoading(boolean loading) {
		if (loading) {
			submitView.setText("확인 중...");
		} else {
			submitView.setText("확인");
		}

		submitView.setEnabled(!loading);
	}

	private void showMemberNotFound() {
		Utils.showAlertTimed(requireContext(), R.drawable.big_user_circle, getString(R.string.member_not_found), getString(R.string.msg_member_not_found), 6, new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				requireActivity()
					.getSupportFragmentManager()
					.popBackStack();
			}
		});
	}

	private void goToNext(Member member) {
		requireActivity()
			.getSupportFragmentManager()
			.beginTransaction()
			.add(R.id.container, MemberConfirmFragment.newInstance(member))
			.addToBackStack(null)
			.commit();
	}

	private void onSubmit() {
		setLoading(true);

		Map<String, Object> params = new HashMap<>() {{
			put("searchStr", phoneNo.replaceAll("-", ""));
			put("status", "V");
			put("page", 1);
			put("limit", 1);
		}};

		apiInterface.searchMember(params)
			.enqueue(new Callback<>() {
				@Override
				public void onResponse(Call<MemberResponse> call, Response<MemberResponse> response) {
					setLoading(false);

					if (!response.isSuccessful()) {
						ErrorResponse errorResponse = Utils.getError(response);
						if (errorResponse != null) {
							Toast.makeText(getContext(), errorResponse.message, Toast.LENGTH_LONG).show();
						}
						return;
					}

					MemberResponse resultResponse = response.body();
					if (resultResponse.items.isEmpty()) {
						showMemberNotFound();
						return;
					}

					goToNext(resultResponse.items.get(0));
				}

				@Override
				public void onFailure(Call<MemberResponse> call, Throwable t) {
					setLoading(false);
					Toast.makeText(getContext(), t.getMessage(), Toast.LENGTH_LONG).show();
				}
			});
	}
}
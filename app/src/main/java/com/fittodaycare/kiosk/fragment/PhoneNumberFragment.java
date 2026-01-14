package com.fittodaycare.kiosk.fragment;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.fittodaycare.kiosk.R;
import com.fittodaycare.kiosk.utils.Utils;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link PhoneNumberFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class PhoneNumberFragment extends Fragment {

	final int PHONE_NUM_LENGTH = 13;

	String phoneNo = "010-";

	TextView numberView;
	View submitView;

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
	// TODO: Rename and change types and number of parameters
	@NonNull
	public static PhoneNumberFragment newInstance() {
		PhoneNumberFragment fragment = new PhoneNumberFragment();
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
		// Inflate the layout for this fragment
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
				goToNext();
//				showMemberNotFound();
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

	private void showMemberNotFound() {
		Utils.showTimedOkDialog(requireContext(), R.layout.dialog_member_not_found, 6, new View.OnClickListener() {
			@Override
			public void onClick(View view) {
			}
		});
	}

	private void goToNext() {
		requireActivity()
			.getSupportFragmentManager()
			.beginTransaction()
			.add(R.id.container, MemberConfirmFragment.newInstance())
			.addToBackStack(null)
			.commit();
	}
}
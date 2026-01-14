package com.fittodaycare.kiosk.fragment;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.fittodaycare.kiosk.R;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link HomeFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class HomeFragment extends Fragment {

	public HomeFragment() {
		// Required empty public constructor
	}

	/**
	 * Use this factory method to create a new instance of
	 * this fragment using the provided parameters.
	 *
	 * @return A new instance of fragment HomeFragment.
	 */
	// TODO: Rename and change types and number of parameters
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
	}

	@Override
	public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
							 Bundle savedInstanceState) {
		// Inflate the layout for this fragment
		View view = inflater.inflate(R.layout.fragment_home, container, false);
		initView(view);
		return view;
	}

	private void initView(@NonNull View view) {
		view.findViewById(R.id.join).setOnClickListener(v -> {
			goToPhoneVerification();
		});

		view.findViewById(R.id.login).setOnClickListener(v -> {
			goToLogin();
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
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
 * Use the {@link MemberConfirmFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class MemberConfirmFragment extends Fragment {

	public MemberConfirmFragment() {
		// Required empty public constructor
	}

	/**
	 * Use this factory method to create a new instance of
	 * this fragment using the provided parameters.
	 *
	 * @return A new instance of fragment MemberConfirmFragment.
	 */
	@NonNull
	public static MemberConfirmFragment newInstance() {
		MemberConfirmFragment fragment = new MemberConfirmFragment();
		return fragment;
	}

	@Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		if (getArguments() != null) {
		}
	}

	@Override
	public View onCreateView(LayoutInflater inflater, ViewGroup container,
							 Bundle savedInstanceState) {
		// Inflate the layout for this fragment
		return inflater.inflate(R.layout.fragment_member_confirm, container, false);
	}
}
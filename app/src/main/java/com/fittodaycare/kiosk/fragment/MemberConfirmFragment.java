package com.fittodaycare.kiosk.fragment;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import android.os.Parcelable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.fittodaycare.kiosk.R;
import com.fittodaycare.kiosk.common.Utils;
import com.fittodaycare.kiosk.network.model.Member;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link MemberConfirmFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class MemberConfirmFragment extends Fragment {

	private static final String ARG_MEMBER_ID = "member_id";
	private static final String ARG_MEMBER_NAME = "member_name";
	private static final String ARG_MEMBER_PHONE = "member_phone";

	Member member;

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
	public static MemberConfirmFragment newInstance(@NonNull Member member) {
		MemberConfirmFragment fragment = new MemberConfirmFragment();

		Bundle args = new Bundle();
		args.putInt(ARG_MEMBER_ID, member.id);
		args.putString(ARG_MEMBER_NAME, member.name);
		args.putString(ARG_MEMBER_PHONE, member.phone);
		fragment.setArguments(args);

		return fragment;
	}

	@Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);

		if (getArguments() != null) {
			member = new Member();
			member.id = getArguments().getInt(ARG_MEMBER_ID);
			member.name = getArguments().getString(ARG_MEMBER_NAME);
			member.phone = getArguments().getString(ARG_MEMBER_PHONE);
		}
	}

	@Override
	public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
							 Bundle savedInstanceState) {
		View view = inflater.inflate(R.layout.fragment_member_confirm, container, false);
		initView(view);
		return view;
	}

	private void initView(@NonNull View view) {
		TextView info = view.findViewById(R.id.info);
		info.setText(String.format("%s (%s)", Utils.maskName(member.name), Utils.maskPhoneNumber(member.phone)));

		// 다음
		view.findViewById(R.id.submit).setOnClickListener(new View.OnClickListener() {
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
			.add(R.id.container, TicketListFragment.newInstance(member.id))
			.addToBackStack(null)
			.commit();
	}
}
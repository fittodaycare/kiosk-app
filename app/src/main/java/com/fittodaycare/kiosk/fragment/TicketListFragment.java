package com.fittodaycare.kiosk.fragment;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.fittodaycare.kiosk.R;
import com.google.android.material.tabs.TabLayout;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link TicketListFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class TicketListFragment extends Fragment {

	private static final String ARG_MEMBER_ID = "member_id";

	private int memberId;

	public TicketListFragment() {
		// Required empty public constructor
	}

	/**
	 * Use this factory method to create a new instance of
	 * this fragment using the provided parameters.
	 *
	 * @param memberId .
	 * @return A new instance of fragment TicketListFragment.
	 */
	@NonNull
	public static TicketListFragment newInstance(int memberId) {
		TicketListFragment fragment = new TicketListFragment();
		Bundle args = new Bundle();
		args.putInt(ARG_MEMBER_ID, memberId);
		fragment.setArguments(args);
		return fragment;
	}

	@Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		if (getArguments() != null) {
			memberId = getArguments().getInt(ARG_MEMBER_ID);
		}
	}

	@Override
	public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
							 Bundle savedInstanceState) {
		View view = inflater.inflate(R.layout.fragment_ticket_list, container, false);
		initView(view);
		return view;
	}

	private void initView(View view) {
		TabLayout tabLayout = view.findViewById(R.id.tabLayout);

		tabLayout.addTab(tabLayout.newTab().setText("전체"));
		tabLayout.addTab(tabLayout.newTab().setText("개인"));
		tabLayout.addTab(tabLayout.newTab().setText("그룹"));
		tabLayout.addTab(tabLayout.newTab().setText("회원권"));
		tabLayout.addTab(tabLayout.newTab().setText("운동복"));
		tabLayout.addTab(tabLayout.newTab().setText("기타"));
	}
}
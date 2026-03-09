package com.fittodaycare.kiosk.fragment;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.fittodaycare.kiosk.R;
import com.fittodaycare.kiosk.common.Utils;
import com.fittodaycare.kiosk.network.model.Member;
import com.fittodaycare.kiosk.network.model.Ticket;
import com.squareup.moshi.Moshi;

import java.io.IOException;
import java.text.NumberFormat;
import java.util.Date;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link PurchaseResultFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class PurchaseResultFragment extends Fragment {

	// the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
	private static final String ARG_MEMBER = "member";
	private static final String ARG_TICKET = "ticket";
	private static final String ARG_START_DATE = "start_date";
	private static final String ARG_PAYMENT_METHOD = "payment_method";
	private static final String ARG_INSTALL_PERIOD = "install_period";

	private static final int TIMEOUT_SECONDS = 10;

	private Member member;
	private Ticket ticket;
	private Date startDate;
	private String paymentMethod;
	private int installPeriod;

	private TextView timerView;

	private CountDownTimer timer;

	public PurchaseResultFragment() {
		// Required empty public constructor
	}

	/**
	 * Use this factory method to create a new instance of
	 * this fragment using the provided parameters.
	 *
	 * @return A new instance of fragment PurchaseResultFragment.
	 */
	@NonNull
	public static PurchaseResultFragment newInstance(Member member, Ticket ticket, @NonNull Date startDate, String paymentMethod, int installPeriod) {
		PurchaseResultFragment fragment = new PurchaseResultFragment();

		Bundle args = new Bundle();
		Moshi moshi = new Moshi.Builder().build();
		args.putString(ARG_MEMBER, moshi.adapter(Member.class).toJson(member));
		args.putString(ARG_TICKET, moshi.adapter(Ticket.class).toJson(ticket));
		args.putLong(ARG_START_DATE, startDate.getTime());
		args.putString(ARG_PAYMENT_METHOD, paymentMethod);
		args.putInt(ARG_INSTALL_PERIOD, installPeriod);
		fragment.setArguments(args);

		return fragment;
	}

	@Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		if (getArguments() != null) {
			try {
				Moshi moshi = new Moshi.Builder().build();
				member = moshi.adapter(Member.class).fromJson(getArguments().getString(ARG_MEMBER));
				ticket = moshi.adapter(Ticket.class).fromJson(getArguments().getString(ARG_TICKET));
				startDate = new Date(getArguments().getLong(ARG_START_DATE));
				paymentMethod = getArguments().getString(ARG_PAYMENT_METHOD);
				installPeriod = getArguments().getInt(ARG_INSTALL_PERIOD);
			} catch (IOException e) {
			}
		}
	}

	@Override
	public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
							 Bundle savedInstanceState) {
		// Inflate the layout for this fragment
		View view = inflater.inflate(R.layout.fragment_purchase_result, container, false);
		initView(view);
		return view;
	}

	@Override
	public void onDestroy() {
		super.onDestroy();

		timer.cancel();
	}

	private void initView(@NonNull View view) {
		((TextView) view.findViewById(R.id.message)).setText(
			String.format(getString(R.string.purchase_complete), member.name, Utils.maskPhoneNumber(member.phone)));

		ImageView thumbnailView = view.findViewById(R.id.thumbnail);
		Glide.with(view)
			.load(ticket.coverImageUrl)
			.into(thumbnailView);

		((TextView) view.findViewById(R.id.name)).setText(ticket.name);
		((TextView) view.findViewById(R.id.desc)).setText(ticket.comment);

		// 이용권 시작일
		((TextView) view.findViewById(R.id.start_date)).setText(Utils.formatDate(startDate, "yy.MM.dd(E)"));

		// 결제방식
		((TextView) view.findViewById(R.id.payment_method)).setText(String.format("%s(%s)",
			paymentMethod, installPeriod == 0 ? "일시불" : installPeriod + "개월"));

		// 가격
		((TextView) view.findViewById(R.id.price)).setText(NumberFormat.getInstance().format(ticket.price) + "원");

		timerView = view.findViewById(R.id.timer);

		timer = new CountDownTimer((TIMEOUT_SECONDS + 1) * 1000, 1000) {

			@Override
			public void onTick(long millisUntilFinished) {
				if (timerView != null) {
					long sec = millisUntilFinished / 1000;
					timerView.setText(String.format("%d초", sec));
				}
			}

			@Override
			public void onFinish() {
				requireActivity().getSupportFragmentManager()
					.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
			}
		};
		timer.start();
	}
}
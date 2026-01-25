package com.fittodaycare.kiosk.fragment;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.fittodaycare.kiosk.R;
import com.fittodaycare.kiosk.common.Utils;
import com.fittodaycare.kiosk.network.model.Ticket;

import java.text.NumberFormat;
import java.util.Calendar;
import java.util.Date;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link TicketFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class TicketFragment extends Fragment {

	private static final String ARG_MEMBER_ID = "member_id";
	private static final String ARG_TICKET_ID = "ticket_id";
	private static final String ARG_TICKET_NAME = "ticket_name";
	private static final String ARG_TICKET_COMMENT = "ticket_comment";
	private static final String ARG_TICKET_PRICE = "ticket_price";
	private static final String ARG_TICKET_IMAGE_URL = "ticket_image_url";
	private static final String ARG_TICKET_PERIOD_TYPE = "ticket_period_type";
	private static final String ARG_TICKET_PERIOD_COUNT = "ticket_period_count";

	private int memberId;
	private int ticketId;
	private int price;
	private String ticketName;
	private String comment;
	private String coverImageUrl;
	private String periodType;
	private int periodCount;

	TextView descView;
	TextView startDateView;
	TextView endDateView;
	CheckBox agreeTermsView;

	public TicketFragment() {
		// Required empty public constructor
	}

	/**
	 * Use this factory method to create a new instance of
	 * this fragment using the provided parameters.
	 *
	 * @return A new instance of fragment TicketFragment.
	 */
	// TODO: Rename and change types and number of parameters
	@NonNull
	public static TicketFragment newInstance(int memberId, Ticket ticket) {
		TicketFragment fragment = new TicketFragment();

		Bundle args = new Bundle();
		args.putInt(ARG_MEMBER_ID, memberId);
		args.putInt(ARG_TICKET_ID, ticket.id);
		args.putString(ARG_TICKET_NAME, ticket.name);
		args.putString(ARG_TICKET_COMMENT, ticket.comment);
		args.putInt(ARG_TICKET_PRICE, ticket.price);
		args.putString(ARG_TICKET_IMAGE_URL, ticket.coverImageUrl);
		args.putString(ARG_TICKET_PERIOD_TYPE, ticket.periodType);
		args.putInt(ARG_TICKET_PERIOD_COUNT, ticket.periodCount);
		fragment.setArguments(args);

		return fragment;
	}

	@Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		if (getArguments() != null) {
			memberId = getArguments().getInt(ARG_MEMBER_ID);
			ticketId = getArguments().getInt(ARG_TICKET_ID);
			ticketName = getArguments().getString(ARG_TICKET_NAME);
			comment = getArguments().getString(ARG_TICKET_COMMENT);
			price = getArguments().getInt(ARG_TICKET_PRICE);
			coverImageUrl = getArguments().getString(ARG_TICKET_IMAGE_URL);
			periodType = getArguments().getString(ARG_TICKET_PERIOD_TYPE);
			periodCount = getArguments().getInt(ARG_TICKET_PERIOD_COUNT);
		}
	}

	@Override
	public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
							 Bundle savedInstanceState) {
		View view = inflater.inflate(R.layout.fragment_ticket, container, false);
		initView(view);
		return view;
	}

	private void initView(@NonNull View view) {
		ImageView thumbnailView = view.findViewById(R.id.thumbnail);
		Glide.with(view)
			.load(coverImageUrl)
			.into(thumbnailView);

		((TextView) view.findViewById(R.id.name)).setText(ticketName);
		((TextView) view.findViewById(R.id.desc)).setText(comment);

		startDateView = view.findViewById(R.id.start_date);
		endDateView = view.findViewById(R.id.end_date);

		showDate(new Date());

		agreeTermsView = view.findViewById(R.id.agree_terms);

		// 가격
		((TextView) view.findViewById(R.id.price)).setText(NumberFormat.getInstance().format(price) + "원");

		// 결제하기
		view.findViewById(R.id.submit).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				if (!verifyInput()) return;

			}
		});
	}

	private void showDate(Date startDate) {
		startDateView.setText(Utils.formatDate(startDate, "yy.MM.dd(E)"));

		Calendar cldr = Calendar.getInstance();
		cldr.setTime(startDate);
		cldr.add(periodType.equals("M") ? Calendar.MONTH : Calendar.DATE, periodCount);

		endDateView.setText(Utils.formatDate(cldr.getTime(), "yy.MM.dd(E)"));
	}

	private boolean verifyInput() {
		if (!agreeTermsView.isChecked()) {
			Toast.makeText(getContext(), "회원이용약관 동의가 필요합니다.", Toast.LENGTH_LONG).show();
			return false;
		}

		return true;
	}
}
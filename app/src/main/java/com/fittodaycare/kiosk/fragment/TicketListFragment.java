package com.fittodaycare.kiosk.fragment;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.fittodaycare.kiosk.R;
import com.fittodaycare.kiosk.adapter.TicketAdapter;
import com.fittodaycare.kiosk.common.Utils;
import com.fittodaycare.kiosk.decoration.GridSpacingItemDecoration;
import com.fittodaycare.kiosk.listener.ItemClickListener;
import com.fittodaycare.kiosk.network.ApiClient;
import com.fittodaycare.kiosk.network.ApiInterface;
import com.fittodaycare.kiosk.network.model.Member;
import com.fittodaycare.kiosk.network.model.Ticket;
import com.fittodaycare.kiosk.network.model.TicketType;
import com.fittodaycare.kiosk.network.model.TicketResponse;
import com.fittodaycare.kiosk.storage.PreferencesManager;
import com.google.android.material.tabs.TabLayout;
import com.squareup.moshi.Moshi;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link TicketListFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class TicketListFragment extends Fragment {

	private static final String ARG_MEMBER = "member";

	ApiInterface apiInterface;

	Call<TicketResponse> ticketCall;

	private TicketAdapter ticketAdapter;
	private TextView pageView;

	private Member member;

	private List<Ticket> ticketList = new ArrayList<>();

	private String ticketType;
	private int pageNo = 1;
	private int totalPage = 0;

	public TicketListFragment() {
		// Required empty public constructor
	}

	/**
	 * Use this factory method to create a new instance of
	 * this fragment using the provided parameters.
	 *
	 * @param member .
	 * @return A new instance of fragment TicketListFragment.
	 */
	@NonNull
	public static TicketListFragment newInstance(Member member) {
		TicketListFragment fragment = new TicketListFragment();

		Bundle args = new Bundle();
		args.putString(ARG_MEMBER, new Moshi.Builder().build().adapter(Member.class).toJson(member));
		fragment.setArguments(args);

		return fragment;
	}

	@Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		if (getArguments() != null) {
			try {
				member = new Moshi.Builder().build()
					.adapter(Member.class)
					.fromJson(getArguments().getString(ARG_MEMBER));
			} catch (IOException e) {
			}
		}

		apiInterface = ApiClient.getClient(getContext()).create(ApiInterface.class);
	}

	@Override
	public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
							 Bundle savedInstanceState) {
		View view = inflater.inflate(R.layout.fragment_ticket_list, container, false);

		initView(view);

		getTickets();

		return view;
	}

	private void initView(@NonNull View view) {
		TabLayout tabLayout = view.findViewById(R.id.tabLayout);

		List<TicketType> categoryConfig = PreferencesManager.getInstance(getContext()).getCategoryConfig();

		for (TicketType config : categoryConfig) {
			if (config.visible) {
				tabLayout.addTab(tabLayout.newTab().setText(config.label).setTag(config.code));

				if (ticketType == null) {
					ticketType = config.code;
				}
			}
		}

		tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
			@Override
			public void onTabSelected(TabLayout.Tab tab) {
				pageNo = 1;

				ticketType = tab.getTag().toString();

				getTickets();
			}

			@Override
			public void onTabUnselected(TabLayout.Tab tab) {
			}

			@Override
			public void onTabReselected(TabLayout.Tab tab) {
			}
		});

		RecyclerView recyclerView = view.findViewById(R.id.list);
		ticketAdapter = new TicketAdapter(ticketList);
		recyclerView.setAdapter(ticketAdapter);
		recyclerView.addItemDecoration(new GridSpacingItemDecoration(3, Utils.dpToPx(getContext(), 32), Utils.dpToPx(getContext(), 64), false));
		ticketAdapter.setOnItemClickListener(new ItemClickListener() {
			@Override
			public void onItemClick(int position, int id) {
				goToTicket(ticketList.get(position));
			}
		});

		pageView = view.findViewById(R.id.page);

		view.findViewById(R.id.prev).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				if (pageNo > 1) {
					--pageNo;

					getTickets();
				}
			}
		});

		view.findViewById(R.id.next).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				if (pageNo < totalPage) {
					++pageNo;

					getTickets();
				}
			}
		});
	}

	private void updatePageView() {
		pageView.setText(String.format("%d/%d", pageNo, totalPage));
	}

	private void goToTicket(Ticket ticket) {
		requireActivity()
			.getSupportFragmentManager()
			.beginTransaction()
			.add(R.id.container, TicketFragment.newInstance(member, ticket))
			.addToBackStack(null)
			.commit();
	}

	private void getTickets() {
		if (ticketCall != null) ticketCall.cancel();

		if (ticketType == null) ticketType = "";

		Map<String, Object> body = new HashMap<>() {{
			put("ticketType", ticketType);
			put("stockUseYn", true);
			put("kioskUsable", true);
			put("sortColumn", "position");
			put("sortType", "ASC");
			put("page", pageNo);
			put("limit", 6);
		}};

		ticketCall = apiInterface.searchTicket(body);
		ticketCall.enqueue(new Callback<>() {
			@Override
			public void onResponse(@NonNull Call<TicketResponse> call, @NonNull Response<TicketResponse> response) {
				if (!body.get("ticketType").equals(ticketType)) return;

				ticketList.clear();

				if (response.isSuccessful()) {
					TicketResponse ticketResponse = response.body();

					if (ticketType.isEmpty()) {
						List<TicketType> categoryConfig = PreferencesManager.getInstance(getContext()).getCategoryConfig();

						for (TicketType category : categoryConfig) {
							ticketList.addAll(ticketResponse.items.stream()
								.filter(t -> t.ticketType.equals(category.code))
								.collect(Collectors.toList()));
						}
					} else {
						ticketList.addAll(ticketResponse.items);
					}

					totalPage = ticketResponse.pageMeta.totalPages;
				}

				ticketAdapter.notifyDataSetChanged();

				updatePageView();
			}

			@Override
			public void onFailure(@NonNull Call<TicketResponse> call, @NonNull Throwable t) {
				if (!"Canceled".equals(t.getMessage()) && !"Socket closed".equals(t.getMessage())) {
					Toast.makeText(getContext(), t.getMessage(), Toast.LENGTH_LONG).show();
				}
			}
		});
	}
}
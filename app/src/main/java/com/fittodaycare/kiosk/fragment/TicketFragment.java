package com.fittodaycare.kiosk.fragment;

import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.epson.epos2.printer.Printer;
import com.fittodaycare.kiosk.MainActivity;
import com.fittodaycare.kiosk.R;
import com.fittodaycare.kiosk.adapter.InstallmentPeriodAdapter;
import com.fittodaycare.kiosk.common.Utils;
import com.fittodaycare.kiosk.network.ApiClient;
import com.fittodaycare.kiosk.network.ApiInterface;
import com.fittodaycare.kiosk.network.model.Center;
import com.fittodaycare.kiosk.network.model.ContractResponse;
import com.fittodaycare.kiosk.network.model.DoorQrResponse;
import com.fittodaycare.kiosk.network.model.ErrorResponse;
import com.fittodaycare.kiosk.network.model.Member;
import com.fittodaycare.kiosk.network.model.Ticket;
import com.fittodaycare.kiosk.storage.PreferencesManager;
import com.kizitonwose.calendar.core.CalendarDay;
import com.kizitonwose.calendar.core.CalendarMonth;
import com.kizitonwose.calendar.core.DayPosition;
import com.kizitonwose.calendar.view.CalendarView;
import com.kizitonwose.calendar.view.MonthDayBinder;
import com.kizitonwose.calendar.view.MonthHeaderFooterBinder;
import com.kizitonwose.calendar.view.ViewContainer;
import com.squareup.moshi.Moshi;

import java.io.IOException;
import java.text.NumberFormat;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link TicketFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class TicketFragment extends Fragment {

	public static final String TAG = TicketFragment.class.getSimpleName();

	private static final String ARG_MEMBER = "member";
	private static final String ARG_TICKET = "ticket";

	ApiInterface apiInterface;
	PreferencesManager prefsManager;

	private Member member;
	private Ticket ticket;

	String transactionNo;	// 거래일련번호

	Date startDate;
	Date endDate;

	String purchaseName;
	int installPeriod;

	YearMonth currentYearMonth;
	LocalDate selectedDate;

	TextView startDateView;
	CheckBox agreeTermsView;

	Spinner installmentSpinner;

	Dialog dialog;

	ActivityResultLauncher<Intent> paymentLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
		Intent resultIntent = result.getData();
		if (resultIntent == null) return;

		String byActive = resultIntent.getStringExtra("rtn_byActive");
		String ledCode = resultIntent.getStringExtra("rtn_LEDCode");
		String serverMsg1 = resultIntent.getStringExtra("rtn_ServerMsg1");

		if (byActive.equals("OutSideAppr")) {
			if (result.getResultCode() == 1) {
				purchaseName = resultIntent.getStringExtra("rtn_PurchaseName");
				installPeriod = Integer.parseInt(resultIntent.getStringExtra("rtn_Install"));

				createContract(resultIntent);

				createQr(new Callback<DoorQrResponse>() {
					@Override
					public void onResponse(Call<DoorQrResponse> call, Response<DoorQrResponse> response) {
						if (response.isSuccessful()) {
							printReceipt(resultIntent, response.body().qrCode);
						} else {
							ErrorResponse errorResponse = Utils.getError(response);
							if (errorResponse != null) {
								Toast.makeText(getContext(), errorResponse.message, Toast.LENGTH_LONG).show();
							}
						}
					}

					@Override
					public void onFailure(Call<DoorQrResponse> call, Throwable t) {
						Toast.makeText(getContext(), t.getMessage(), Toast.LENGTH_LONG).show();
					}
				});
			} else {
				Toast.makeText(getContext(), serverMsg1, Toast.LENGTH_LONG).show();
			}
		}

	});

	public TicketFragment() {
		// Required empty public constructor
	}

	/**
	 * Use this factory method to create a new instance of
	 * this fragment using the provided parameters.
	 *
	 * @return A new instance of fragment TicketFragment.
	 */
	@NonNull
	public static TicketFragment newInstance(Member member, @NonNull Ticket ticket) {
		TicketFragment fragment = new TicketFragment();

		Bundle args = new Bundle();
		Moshi moshi = new Moshi.Builder().build();
		args.putString(ARG_MEMBER, moshi.adapter(Member.class).toJson(member));
		args.putString(ARG_TICKET, moshi.adapter(Ticket.class).toJson(ticket));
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
			} catch (IOException e) {
			}
		}

		apiInterface = ApiClient.getClient(getContext()).create(ApiInterface.class);
		prefsManager = PreferencesManager.getInstance(getContext());
	}

	@Override
	public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
							 Bundle savedInstanceState) {
		View view = inflater.inflate(R.layout.fragment_ticket, container, false);
		initView(view);
		return view;
	}

	@Override
	public void onDestroy() {
		super.onDestroy();

		if (dialog != null && dialog.isShowing()) {
			dialog.dismiss();
		}
	}

	private void initView(@NonNull View view) {
		ImageView thumbnailView = view.findViewById(R.id.thumbnail);
		Glide.with(view)
			.load(ticket.coverImageUrl)
			.into(thumbnailView);

		((TextView) view.findViewById(R.id.name)).setText(String.format("[%s]%s", prefsManager.getTicketTypeLabel(ticket.ticketType), ticket.name));

		((TextView) view.findViewById(R.id.duration)).setText(ticket.getDurationLabel());

		((TextView) view.findViewById(R.id.desc)).setText(ticket.comment);

		view.findViewById(R.id.calendar).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				showDatePicker();
			}
		});

		startDateView = view.findViewById(R.id.start_date);

		startDate = new Date();
		showDate();

		// 이용약관
		agreeTermsView = view.findViewById(R.id.agree_terms);
		view.findViewById(R.id.terms_link).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				dialog = Utils.showTermsDialog(getContext(), "회원이용약관", prefsManager.getTermsService(), (dialog, which) -> {
					if (which == DialogInterface.BUTTON_POSITIVE) {
						agreeTermsView.setChecked(true);
					}
				});
			}
		});

		// 가격
		((TextView) view.findViewById(R.id.price)).setText(NumberFormat.getInstance().format(ticket.price) + "원");

		// 할부
		List<String> installmentPeriods = Arrays.asList(getResources().getStringArray(R.array.installment));
		InstallmentPeriodAdapter adapter = new InstallmentPeriodAdapter(getContext(), installmentPeriods);

		adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

		installmentSpinner = view.findViewById(R.id.installment);
		installmentSpinner.setAdapter(adapter);
		if (ticket.price <= 50000) {
			installmentSpinner.setVisibility(View.GONE);
		}

		// 결제하기
		view.findViewById(R.id.submit).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				if (!verifyInput()) return;

				showPayType();
//				goToResult();
			}
		});
	}

	private void showDate() {
		startDateView.setText(Utils.formatDate(startDate, "yy.MM.dd(E)"));

		Calendar cldr = Calendar.getInstance();
		cldr.setTime(startDate);
		cldr.add(ticket.periodType.equals("M") ? Calendar.MONTH : Calendar.DATE, ticket.periodCount);
		cldr.add(Calendar.DATE, -1);

		endDate = cldr.getTime();
	}

	private void showDatePicker() {
		selectedDate = startDate.toInstant()
			.atZone(ZoneId.systemDefault())
			.toLocalDate();

		dialog = new Dialog(getContext());
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
		dialog.setContentView(R.layout.dialog_date_picker);

		TextView yearMonthView = dialog.findViewById(R.id.year_month);
		yearMonthView.setText(Utils.formatDate(startDate, "yyyy년 MM월"));

		dialog.findViewById(R.id.close).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				dialog.dismiss();
			}
		});

		// 확인
		dialog.findViewById(R.id.ok).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				startDate = Date.from(selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant());

				showDate();

				dialog.dismiss();
			}
		});

		CalendarView calendarView = dialog.findViewById(R.id.calendar);

		calendarView.setDayBinder(new MonthDayBinder<DayViewContainer>() {
			@NonNull
			@Override
			public DayViewContainer create(@NonNull View view) {
				return new DayViewContainer(view);
			}

			@Override
			public void bind(@NonNull DayViewContainer container, CalendarDay calendarDay) {
				container.dayView.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View view) {
						if (calendarDay.getPosition() != DayPosition.MonthDate
							|| calendarDay.getDate().isBefore(LocalDate.now())) return;

						LocalDate beforeDate = selectedDate;
						selectedDate = calendarDay.getDate();

						calendarView.notifyDateChanged(selectedDate);
						calendarView.notifyDateChanged(beforeDate);
					}
				});

				container.dayView.setText(String.valueOf(calendarDay.getDate().getDayOfMonth()));

				int colorResId;
				if (calendarDay.getPosition() == DayPosition.MonthDate && !calendarDay.getDate().isBefore(LocalDate.now())) {
					if (calendarDay.getDate().isEqual(selectedDate)) {
						colorResId = R.color.white;

						container.dayView.setBackgroundResource(R.drawable.bg_day_selected);
					} else {
						colorResId = calendarDay.getDate().getDayOfWeek() == DayOfWeek.SUNDAY
							? R.color.flamingo : R.color.ebony;

						container.dayView.setBackground(null);
					}
				} else {
					colorResId = R.color.gray_chateau;
				}
				container.dayView.setTextColor(getResources().getColor(colorResId));
			}
		});
		calendarView.setMonthHeaderBinder(new MonthHeaderFooterBinder<MonthViewContainer>() {
			@NonNull
			@Override
			public MonthViewContainer create(@NonNull View view) {
				return new MonthViewContainer(view);
			}

			@Override
			public void bind(@NonNull MonthViewContainer container, CalendarMonth calendarMonth) {
				if (container.weekDayContainer.getTag() == null) {
					container.weekDayContainer.setTag(calendarMonth.getYearMonth());

					DayOfWeek dayOfWeek = DayOfWeek.SUNDAY;
					for (int i = 0; i < container.weekDayContainer.getChildCount(); i++) {
						TextView weekDayView = (TextView) container.weekDayContainer.getChildAt(i);

						weekDayView.setText(dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.KOREAN));
						dayOfWeek = dayOfWeek.plus(1);
					}
				}
			}
		});

		calendarView.setMonthScrollListener(new Function1<CalendarMonth, Unit>() {
			@Override
			public Unit invoke(CalendarMonth calendarMonth) {
				currentYearMonth = calendarMonth.getYearMonth();

				yearMonthView.setText(currentYearMonth.getYear() + "년 " + currentYearMonth.getMonthValue() + "월");

				return null;
			}
		});

		calendarView.setup(YearMonth.now(), YearMonth.now().plusMonths(6), DayOfWeek.SUNDAY);

		currentYearMonth = YearMonth.from(selectedDate);
		calendarView.scrollToMonth(currentYearMonth);

		// 이전
		dialog.findViewById(R.id.prev).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				calendarView.scrollToMonth(currentYearMonth.minusMonths(1));
			}
		});
		// 다음
		dialog.findViewById(R.id.next).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				calendarView.scrollToMonth(currentYearMonth.plusMonths(1));
			}
		});

		Window window = dialog.getWindow();
		window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		window.setBackgroundDrawableResource(android.R.color.transparent);

//		Utils.hideSystemBar(window);

		dialog.show();
	}

	private boolean verifyInput() {
		if (!agreeTermsView.isChecked()) {
			Toast.makeText(getContext(), "회원이용약관 동의가 필요합니다.", Toast.LENGTH_LONG).show();
			return false;
		}

		return true;
	}

	private void showPayType() {
		dialog = new Dialog(getContext());
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
		dialog.setContentView(R.layout.dialog_transaction);

		dialog.findViewById(R.id.cancel).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				dialog.dismiss();
			}
		});

		dialog.findViewById(R.id.card).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				dialog.dismiss();

				startPayment("S0");
			}
		});

		dialog.findViewById(R.id.pay).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				dialog.dismiss();

				startPayment("Q0");
			}
		});

		Window window = dialog.getWindow();
		window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		window.setBackgroundDrawableResource(android.R.color.transparent);

//		hideSystemBar(window);

		dialog.show();
	}

	private void startPayment(String transType) {
		try {
			int installPeriod = installmentSpinner.getSelectedItemPosition();

			Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("newvpos_app://vpos_auth_activity"));
			intent.putExtra("byActive", "OutSideAppr");
			intent.putExtra("byTran", transType);			// 거래구분 - 신용승인
			intent.putExtra("byTID", prefsManager.getVanTid());	// 단말기번호
			intent.putExtra("byInstall", String.format("%02d", installPeriod));	// 할부개월
			intent.putExtra("byAmt", String.valueOf(ticket.price));	// 승인금액
			transactionNo = Utils.formatDate(new Date(), "HHmmss");
			intent.putExtra("byTranSerial", transactionNo);	// 거래일련번호
			intent.putExtra("byTaxAmt", "000000000");	// 세금
			intent.putExtra("bySfeeAmt", "000000000");	// 봉사료
			intent.putExtra("byFreeAmt", "000000000");	// 비과세
			intent.putExtra("bySeumGbun", "  ");		// 세움거래구분
			intent.putExtra("byPrintBill", "Y");		// 코밴향 영수증 출력여부

			paymentLauncher.launch(intent);
		} catch (Exception e) {
			Toast.makeText(getContext(), e.getMessage(), Toast.LENGTH_LONG).show();
		}
	}

	private void printReceipt(Intent paymentResult, String qrCode)	{
		Printer printer = ((MainActivity) getActivity()).printer;

		Center center = prefsManager.getCenter();

		int nLineWidth = 576;
		int contentTextSize = 26;

		Bitmap bitmap;

		try {
			bitmap = Utils.DrawTexts(new String[] {"", "영수증(회원용)", ""}, nLineWidth, 48);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);

			printer.addText("------------------------------------------------\n");

			bitmap = Utils.DrawTexts(new String[] {"매\u3000장\u3000명 : " + center.name}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);
			bitmap = Utils.DrawTexts(new String[] {"대\u3000\u3000\u3000표 : " + center.contactUserName}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);
			bitmap = Utils.DrawTexts(new String[] {"사업자번호 : " + Utils.formatBizNumber(center.bizNo)}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);
			bitmap = Utils.DrawTexts(new String[] {"연\u3000락\u3000처 : " + Utils.formatPhone(center.contactUserTel)}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);
			bitmap = Utils.DrawTexts(new String[] {"주\u3000\u3000\u3000소 : " + center.getFullAdreess()}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);

			printer.addText("------------------------------------------------\n");

			bitmap = Utils.DrawTexts(new String[] {"구매\u3000일시 : " + Utils.formatDate(Utils.parseDate(paymentResult.getStringExtra("rtn_SevDate") + " " + paymentResult.getStringExtra("rtn_SevTime"), "yyMMdd HHmmss"), "yyyy-MM-dd HH:mm:ss")}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);
			bitmap = Utils.DrawTexts(new String[] {"회\u3000원\u3000명 : " + Utils.maskName(member.name)}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);
			bitmap = Utils.DrawTexts(new String[] {"핸드폰번호 : " + Utils.maskPhoneNumber(member.phone)}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);

			printer.addText("------------------------------------------------\n");

			bitmap = Utils.DrawTexts(new String[] {"이용권명", "수량", "판매금액"}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);
			bitmap = Utils.DrawTexts(new String[] {ticket.name, "1", NumberFormat.getInstance().format(ticket.price)}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);

			printer.addText("------------------------------------------------\n");

			bitmap = Utils.DrawTexts(new String[] {"판매\u3000금액", NumberFormat.getInstance().format(ticket.price)}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);
			bitmap = Utils.DrawTexts(new String[] {"부\u3000가\u3000세", "0"}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);
			bitmap = Utils.DrawTexts(new String[] {"합계\u3000금액", NumberFormat.getInstance().format(ticket.price)}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);

			printer.addText("------------------------------------------------\n");

			bitmap = Utils.DrawTexts(new String[] {"카드결제", NumberFormat.getInstance().format(ticket.price)}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);

			printer.addText("------------------------------------------------\n");

			bitmap = Utils.DrawTexts(new String[] {"[카드번호] " + paymentResult.getStringExtra("rtn_CardBinNum")}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);
			bitmap = Utils.DrawTexts(new String[] {"[가  맹  점] " + prefsManager.getVanTid()}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);
			bitmap = Utils.DrawTexts(new String[] {"[할부개월] " + (installPeriod == 0 ? "일시불" : installPeriod + "월")}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);
			bitmap = Utils.DrawTexts(new String[] {"[승인번호] " + paymentResult.getStringExtra("rtn_Authno")}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);
			bitmap = Utils.DrawTexts(new String[] {"[매입사명] " + paymentResult.getStringExtra("rtn_PurchaseName")}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);
			bitmap = Utils.DrawTexts(new String[] {"[결제금액] " + NumberFormat.getInstance().format(ticket.price) + " 원"}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);

			printer.addText("------------------------------------------------\n");

			bitmap = Utils.DrawTexts(new String[] {"QR 코드를 출입기기에 스캔해 주세요."}, nLineWidth, contentTextSize);
			printer.addImage(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), Printer.COLOR_1, Printer.MODE_MONO, Printer.HALFTONE_DITHER, Printer.PARAM_DEFAULT, Printer.COMPRESS_AUTO);

			printer.addFeedLine(1);

			printer.addTextAlign(Printer.ALIGN_CENTER);

			printer.addSymbol(qrCode, Printer.SYMBOL_QRCODE_MODEL_2, Printer.PARAM_DEFAULT, 6, 1, 0);

			printer.addFeedLine(3);

			printer.addCut(Printer.CUT_FEED);

			if (!((MainActivity) getActivity()).printData()) {
				Toast.makeText(getContext(), "영수증 출력에 실패하였습니다.", Toast.LENGTH_LONG).show();
			}
		} catch (Exception e) {
			printer.clearCommandBuffer();

			Log.e(TAG, "Exception", e);

			Toast.makeText(getContext(), String.format("영수증 출력시 오류가 발생하였습니다. (%s)", e.getMessage()), Toast.LENGTH_LONG).show();
		}
	}

	private void goToResult() {
		FragmentManager fm = requireActivity().getSupportFragmentManager();

		fm.popBackStack();

		requireActivity().getSupportFragmentManager()
			.beginTransaction()
			.add(R.id.container, PurchaseResultFragment.newInstance(member, ticket, startDate, purchaseName, installPeriod))
			.addToBackStack(null)
			.commit();
	}

	private void createContract(@NonNull Intent paymentResult) {
		Map<String, Object> product = new HashMap<>() {{
			put("centerProductId", ticket.id);
			put("centerProductVersion", ticket.productVersion);
			put("productOrgPrice", ticket.price);
			put("productBuyPrice", ticket.price);
			put("saleStaffId", prefsManager.getKioskId());
			put("saleStaffContractType", "N");
			put("lessStaffContractType", "N");
			put("expireStartDt", Utils.formatDate(startDate, "yyyy-MM-dd"));
			put("expireEndDt", Utils.formatDate(endDate, "yyyy-MM-dd"));
			put("lessonCountType", ticket.lessonCountType);
			put("lessonCount", ticket.lessonCount);
			put("lessonResverStaffYn", "N");
		}};

		Map<String, Object> bill = new HashMap<>() {{
			put("debtYn", false);
			put("billSeq", 0);
			put("buyDate", Utils.formatDate(new Date(), "yyyy-MM-dd"));
			put("billPrice", ticket.price);
			put("payType", "K");	// 결제 수단
			put("npReqPrice", 0);
			put("mileage", 0);
			put("npTid", prefsManager.getVanTid());
			put("npCardType", paymentResult.getStringExtra("rtn_PurchaseCode").substring(0, 2));
			put("npCardNum", paymentResult.getStringExtra("rtn_CardBinNum"));
			put("npAppNum", paymentResult.getStringExtra("rtn_Authno"));
			put("transactionPayload", Utils.intentToJson(paymentResult).toString());
		}};

		Map<String, Object> body = new HashMap<>() {{
			put("contractType", "N");
			put("productType", ticket.productType);
			put("centerProductId", ticket.id);
			put("centerProductVersion", ticket.productVersion);
			put("totalProductCount", 1);
			put("totalOrgPrice", ticket.price);
			put("totalBuyPrice", ticket.price);
			put("mileageUsePrice", 0);
			put("totalEtcPrice", 0);
			put("retunYn", "N");
			put("totalDebtPrice", 0);
			put("regStaffId", prefsManager.getKioskId());
			put("products", new ArrayList() {{
				add(product);
			}});
			put("bills", new ArrayList() {{
				add(bill);
			}});
		}};

		apiInterface.createContract(prefsManager.getCenterId(), member.id, body).enqueue(new Callback<>() {
			@Override
			public void onResponse(Call<ContractResponse> call, Response<ContractResponse> response) {
				if (response.isSuccessful()) {
					goToResult();
				} else {
					ErrorResponse errorResponse = Utils.getError(response);
					if (errorResponse != null) {
						Toast.makeText(getContext(), errorResponse.message, Toast.LENGTH_LONG).show();
					}
				}
			}

			@Override
			public void onFailure(Call<ContractResponse> call, Throwable t) {
				Toast.makeText(getContext(), t.getMessage(), Toast.LENGTH_LONG).show();
			}
		});
	}

	private void createQr(Callback callback) {
		Map<String, Object> body = new HashMap<>() {{
			put("userId", member.id);
		}};

		apiInterface.createQr(prefsManager.getCenterId(), body).enqueue(callback);
	}

	class DayViewContainer extends ViewContainer {

		TextView dayView;

		public DayViewContainer(@NonNull View view) {
			super(view);

			dayView = (TextView) view;
		}
	}

	class MonthViewContainer extends ViewContainer {

		ViewGroup weekDayContainer;

		public MonthViewContainer(@NonNull View view) {
			super(view);

			weekDayContainer = (ViewGroup) view;
		}
	}


}
package com.fittodaycare.kiosk.adapter;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.fittodaycare.kiosk.listener.ItemClickListener;
import com.fittodaycare.kiosk.network.model.Ticket;

import java.text.NumberFormat;
import java.util.List;

import com.fittodaycare.kiosk.R;
import com.fittodaycare.kiosk.storage.PreferencesManager;

public class TicketAdapter extends RecyclerView.Adapter<TicketAdapter.TicketViewHolder> {

	private final List<Ticket> items;
	private ItemClickListener itemClickListener;

	public TicketAdapter(List<Ticket> items) {
		this.items = items;
	}

	@NonNull
	@Override
	public TicketViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

		View view = LayoutInflater.from(parent.getContext())
			.inflate(R.layout.item_ticket, parent, false);
		return new TicketViewHolder(view);
	}

	@Override
	public void onBindViewHolder(@NonNull TicketViewHolder holder, int position) {
		holder.bind(position, items.get(position));
	}

	@Override
	public int getItemCount() {
		return items.size();
	}

	public void setOnItemClickListener(ItemClickListener listener) {
		itemClickListener = listener;
	}

	class TicketViewHolder extends RecyclerView.ViewHolder {

		ImageView ivTicket;
		TextView tvName;
		TextView tvDuration;
		TextView tvPrice;

		TicketViewHolder(@NonNull View itemView) {
			super(itemView);

			ivTicket = itemView.findViewById(R.id.thumbnail);
			tvName   = itemView.findViewById(R.id.name);
			tvDuration = itemView.findViewById(R.id.duration);
			tvPrice  = itemView.findViewById(R.id.price);
		}

		void bind(int position, @NonNull Ticket ticket) {
			PreferencesManager prefsManager = PreferencesManager.getInstance(itemView.getContext());

			tvName.setText(String.format("[%s]%s", prefsManager.getTicketTypeLabel(ticket.ticketType), ticket.name));

			tvDuration.setText(ticket.getDurationLabel());

			tvPrice.setText(NumberFormat.getInstance().format(ticket.price) + "원");

			if (TextUtils.isEmpty(ticket.coverImageUrl)) {
				ivTicket.setImageDrawable(null);
			} else {
				Glide.with(itemView)
					.load(ticket.coverImageUrl)
					.transition(DrawableTransitionOptions.withCrossFade(300))
					.placeholder(ivTicket.getDrawable())   // 기존 이미지 유지
					.into(ivTicket);
			}

			itemView.setOnClickListener(v ->
				itemClickListener.onItemClick(position, ticket.id));
		}
	}

}
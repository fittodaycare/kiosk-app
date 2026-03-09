package com.fittodaycare.kiosk.adapter;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.fittodaycare.kiosk.R;
import com.fittodaycare.kiosk.listener.ItemClickListener;
import com.fittodaycare.kiosk.network.model.Ticket;
import com.fittodaycare.kiosk.storage.PreferencesManager;

import java.text.NumberFormat;
import java.util.List;

public class InstallmentPeriodAdapter extends ArrayAdapter<String> {

	Context context;
	List<String> items;

	public InstallmentPeriodAdapter(Context context, List<String> items) {
		super(context, 0, items);
		this.context = context;
		this.items = items;
	}

	@Override
	public View getView(int position, View convertView, ViewGroup parent) {
		if (convertView == null) {
			convertView = LayoutInflater.from(context)
				.inflate(R.layout.item_installment, parent, false);
		}

		((TextView) convertView).setText(items.get(position));

		return convertView;
	}

	@Override
	public View getDropDownView(int position, View convertView, ViewGroup parent) {
		if (convertView == null) {
			convertView = LayoutInflater.from(context)
				.inflate(R.layout.item_installment_dropdown, parent, false);
		}

		((TextView) convertView).setText(items.get(position));

		return convertView;
	}

}
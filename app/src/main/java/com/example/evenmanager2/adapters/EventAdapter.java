package com.example.evenmanager2.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.evenmanager2.R;
import com.example.evenmanager2.models.Event;

import java.util.ArrayList;
import java.util.List;

// EventAdapter class handling RecyclerView rendering for Event items
public class EventAdapter extends RecyclerView.Adapter<EventAdapter.EventViewHolder> {

    // Interface callback for event item click
    public interface OnEventClickListener {
        void onEventClick(Event event);
    }

    // Interface callback for favourite toggle button click
    public interface OnFavouriteClickListener {
        void onFavouriteClick(Event event, boolean isFav);
    }

    private List<Event> events = new ArrayList<>();
    private final OnEventClickListener listener;
    private OnFavouriteClickListener favouriteListener;
    private boolean showFavouriteButton = false;
    private List<Long> favouriteEventIds = new ArrayList<>();

    public EventAdapter(List<Event> events, OnEventClickListener listener) {
        if (events != null) this.events = events;
        this.listener = listener;
    }

    // Configure favourite button visibility and callbacks for User Mode (Feature h)
    public void setShowFavouriteButton(boolean show, OnFavouriteClickListener favListener, List<Long> favIds) {
        this.showFavouriteButton = show;
        this.favouriteListener = favListener;
        if (favIds != null) this.favouriteEventIds = favIds;
        notifyDataSetChanged();
    }

    public void setFavouriteEventIds(List<Long> favIds) {
        if (favIds != null) {
            this.favouriteEventIds = favIds;
            notifyDataSetChanged();
        }
    }

    // Update dataset and notify RecyclerView
    public void updateList(List<Event> newEvents) {
        this.events = newEvents != null ? newEvents : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_event, parent, false);
        return new EventViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        Event event = events.get(position);
        holder.tvEventName.setText(event.getName());
        holder.tvEventDate.setText("📅 " + event.getDate());
        holder.tvEventLocation.setText("📍 " + event.getLocation());
        holder.tvEventOrganiser.setText("Organiser: " + event.getOrganiser());
        
        if (event.getDescription() != null && !event.getDescription().trim().isEmpty()) {
            holder.tvEventDescription.setVisibility(View.VISIBLE);
            holder.tvEventDescription.setText(event.getDescription());
        } else {
            holder.tvEventDescription.setVisibility(View.GONE);
        }

        holder.tvSessionCount.setText(event.getSessionCount() + " Session" + (event.getSessionCount() == 1 ? "" : "s"));

        if (event.isSynced()) {
            holder.tvSyncBadge.setText("Synced");
            holder.tvSyncBadge.setTextColor(holder.itemView.getContext().getColor(R.color.status_green));
            holder.tvSyncBadge.setBackgroundColor(holder.itemView.getContext().getColor(R.color.status_green_bg));
        } else {
            holder.tvSyncBadge.setText("Pending Sync");
            holder.tvSyncBadge.setTextColor(holder.itemView.getContext().getColor(R.color.status_orange));
            holder.tvSyncBadge.setBackgroundColor(holder.itemView.getContext().getColor(R.color.status_orange_bg));
        }

        if (showFavouriteButton) {
            holder.btnFavourite.setVisibility(View.VISIBLE);
            boolean isFav = favouriteEventIds.contains(event.getId());
            holder.btnFavourite.setImageResource(isFav ? android.R.drawable.btn_star_big_on : android.R.drawable.btn_star_big_off);
            holder.btnFavourite.setOnClickListener(v -> {
                if (favouriteListener != null) {
                    favouriteListener.onFavouriteClick(event, !isFav);
                }
            });
        } else {
            holder.btnFavourite.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onEventClick(event);
        });
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    // ViewHolder class holding item view references
    public static class EventViewHolder extends RecyclerView.ViewHolder {
        TextView tvEventName, tvEventDate, tvEventLocation, tvEventOrganiser, tvEventDescription, tvSessionCount, tvSyncBadge;
        ImageButton btnFavourite;

        public EventViewHolder(@NonNull View itemView) {
            super(itemView);
            tvEventName = itemView.findViewById(R.id.tvEventName);
            tvEventDate = itemView.findViewById(R.id.tvEventDate);
            tvEventLocation = itemView.findViewById(R.id.tvEventLocation);
            tvEventOrganiser = itemView.findViewById(R.id.tvEventOrganiser);
            tvEventDescription = itemView.findViewById(R.id.tvEventDescription);
            tvSessionCount = itemView.findViewById(R.id.tvSessionCount);
            tvSyncBadge = itemView.findViewById(R.id.tvSyncBadge);
            btnFavourite = itemView.findViewById(R.id.btnFavourite);
        }
    }
}

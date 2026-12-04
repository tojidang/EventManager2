package com.example.evenmanager2.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.evenmanager2.R;
import com.example.evenmanager2.models.Session;

import java.util.ArrayList;
import java.util.List;

// SessionAdapter class handling RecyclerView rendering for Session items
public class SessionAdapter extends RecyclerView.Adapter<SessionAdapter.SessionViewHolder> {

    // Interface callback for Edit and Delete session actions
    public interface OnSessionActionListener {
        void onEdit(Session session);
        void onDelete(Session session);
    }

    private List<Session> sessions = new ArrayList<>();
    private final OnSessionActionListener listener;
    private boolean isReadOnly = false;

    public SessionAdapter(List<Session> sessions, OnSessionActionListener listener) {
        if (sessions != null) this.sessions = sessions;
        this.listener = listener;
    }

    // Configure read-only mode for search/display views
    public void setReadOnly(boolean readOnly) {
        this.isReadOnly = readOnly;
        notifyDataSetChanged();
    }

    // Update dataset and notify RecyclerView
    public void updateList(List<Session> newSessions) {
        this.sessions = newSessions != null ? newSessions : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SessionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_session, parent, false);
        return new SessionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SessionViewHolder holder, int position) {
        Session session = sessions.get(position);
        holder.tvSessionName.setText(session.getName());
        holder.tvSessionTime.setText("🕒 " + session.getTime());
        holder.tvSessionType.setText(session.getType());

        if (session.getSpeaker() != null && !session.getSpeaker().trim().isEmpty()) {
            holder.tvSessionSpeaker.setVisibility(View.VISIBLE);
            holder.tvSessionSpeaker.setText("Speaker: " + session.getSpeaker());
        } else {
            holder.tvSessionSpeaker.setVisibility(View.GONE);
        }

        if (session.getRoom() != null && !session.getRoom().trim().isEmpty()) {
            holder.tvSessionRoom.setVisibility(View.VISIBLE);
            holder.tvSessionRoom.setText("Room: " + session.getRoom());
        } else {
            holder.tvSessionRoom.setVisibility(View.GONE);
        }

        if (session.getDescription() != null && !session.getDescription().trim().isEmpty()) {
            holder.tvSessionDescription.setVisibility(View.VISIBLE);
            holder.tvSessionDescription.setText(session.getDescription());
        } else {
            holder.tvSessionDescription.setVisibility(View.GONE);
        }

        if (isReadOnly || listener == null) {
            holder.layoutActionButtons.setVisibility(View.GONE);
        } else {
            holder.layoutActionButtons.setVisibility(View.VISIBLE);
            holder.btnEditSession.setOnClickListener(v -> listener.onEdit(session));
            holder.btnDeleteSession.setOnClickListener(v -> listener.onDelete(session));
        }
    }

    @Override
    public int getItemCount() {
        return sessions.size();
    }

    // ViewHolder class holding Session item view references
    public static class SessionViewHolder extends RecyclerView.ViewHolder {
        TextView tvSessionType, tvSessionTime, tvSessionName, tvSessionSpeaker, tvSessionRoom, tvSessionDescription;
        LinearLayout layoutActionButtons;
        Button btnEditSession, btnDeleteSession;

        public SessionViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSessionType = itemView.findViewById(R.id.tvSessionType);
            tvSessionTime = itemView.findViewById(R.id.tvSessionTime);
            tvSessionName = itemView.findViewById(R.id.tvSessionName);
            tvSessionSpeaker = itemView.findViewById(R.id.tvSessionSpeaker);
            tvSessionRoom = itemView.findViewById(R.id.tvSessionRoom);
            tvSessionDescription = itemView.findViewById(R.id.tvSessionDescription);
            layoutActionButtons = itemView.findViewById(R.id.layoutActionButtons);
            btnEditSession = itemView.findViewById(R.id.btnEditSession);
            btnDeleteSession = itemView.findViewById(R.id.btnDeleteSession);
        }
    }
}

package com.example.evenmanager2;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.evenmanager2.adapters.SessionAdapter;
import com.example.evenmanager2.database.DatabaseHelper;
import com.example.evenmanager2.models.Event;
import com.example.evenmanager2.models.Session;

import java.util.List;

// EventDetailActivity displaying full details of an Event, linked sessions, total session count, and action options (Feature c & f)
public class EventDetailActivity extends AppCompatActivity {

    private TextView tvDetailEventName, tvDetailDate, tvDetailLocation, tvDetailOrganiser, tvDetailContact, tvDetailDescription, tvSessionsHeader, tvEmptySessions;
    private RecyclerView rvEventSessions;

    private DatabaseHelper dbHelper;
    private long eventId = -1;
    private Event currentEvent;
    private SessionAdapter sessionAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_detail);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.event_details);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = DatabaseHelper.getInstance(this);
        eventId = getIntent().getLongExtra("EVENT_ID", -1);

        if (eventId == -1) {
            Toast.makeText(this, "Event not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Bind Views
        tvDetailEventName = findViewById(R.id.tvDetailEventName);
        tvDetailDate = findViewById(R.id.tvDetailDate);
        tvDetailLocation = findViewById(R.id.tvDetailLocation);
        tvDetailOrganiser = findViewById(R.id.tvDetailOrganiser);
        tvDetailContact = findViewById(R.id.tvDetailContact);
        tvDetailDescription = findViewById(R.id.tvDetailDescription);
        tvSessionsHeader = findViewById(R.id.tvSessionsHeader);
        tvEmptySessions = findViewById(R.id.tvEmptySessions);

        Button btnEditEvent = findViewById(R.id.btnEditEvent);
        Button btnDeleteEvent = findViewById(R.id.btnDeleteEvent);
        Button btnShareSchedule = findViewById(R.id.btnShareSchedule);
        Button btnAddSession = findViewById(R.id.btnAddSession);
        rvEventSessions = findViewById(R.id.rvEventSessions);

        rvEventSessions.setLayoutManager(new LinearLayoutManager(this));

        // Initialize SessionAdapter for displaying linked sessions
        sessionAdapter = new SessionAdapter(null, new SessionAdapter.OnSessionActionListener() {
            @Override
            public void onEdit(Session session) {
                Intent intent = new Intent(EventDetailActivity.this, AddEditSessionActivity.class);
                intent.putExtra("SESSION_ID", session.getId());
                intent.putExtra("EVENT_ID", eventId);
                startActivity(intent);
            }

            @Override
            public void onDelete(Session session) {
                confirmDeleteSession(session);
            }
        });
        rvEventSessions.setAdapter(sessionAdapter);

        // Click Handlers for Edit, Delete, Add Session, Share Schedule
        btnEditEvent.setOnClickListener(v -> {
            Intent intent = new Intent(EventDetailActivity.this, AddEditEventActivity.class);
            intent.putExtra("EVENT_ID", eventId);
            startActivity(intent);
        });

        btnDeleteEvent.setOnClickListener(v -> confirmDeleteEvent());

        btnAddSession.setOnClickListener(v -> {
            Intent intent = new Intent(EventDetailActivity.this, AddEditSessionActivity.class);
            intent.putExtra("EVENT_ID", eventId);
            startActivity(intent);
        });

        btnShareSchedule.setOnClickListener(v -> shareEventSchedule());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadEventDetails();
    }

    // Load event details and attached sessions from SQLite database
    private void loadEventDetails() {
        currentEvent = dbHelper.getEvent(eventId);
        if (currentEvent == null) {
            finish();
            return;
        }

        tvDetailEventName.setText(currentEvent.getName());
        tvDetailDate.setText("📅 " + currentEvent.getDate());
        tvDetailLocation.setText("📍 " + currentEvent.getLocation());
        tvDetailOrganiser.setText("Organiser: " + currentEvent.getOrganiser());

        StringBuilder contactText = new StringBuilder();
        if (currentEvent.getEmail() != null && !currentEvent.getEmail().isEmpty()) {
            contactText.append("📧 ").append(currentEvent.getEmail());
        }
        if (currentEvent.getPhone() != null && !currentEvent.getPhone().isEmpty()) {
            if (contactText.length() > 0) contactText.append("  |  ");
            contactText.append("📞 ").append(currentEvent.getPhone());
        }

        if (contactText.length() > 0) {
            tvDetailContact.setVisibility(View.VISIBLE);
            tvDetailContact.setText(contactText.toString());
        } else {
            tvDetailContact.setVisibility(View.GONE);
        }

        if (currentEvent.getDescription() != null && !currentEvent.getDescription().isEmpty()) {
            tvDetailDescription.setVisibility(View.VISIBLE);
            tvDetailDescription.setText(currentEvent.getDescription());
        } else {
            tvDetailDescription.setVisibility(View.GONE);
        }

        // Fetch linked sessions and show total sessions count (Feature c)
        List<Session> sessions = dbHelper.getSessionsForEvent(eventId);
        tvSessionsHeader.setText("Event Sessions (" + sessions.size() + ")");

        if (sessions.isEmpty()) {
            tvEmptySessions.setVisibility(View.VISIBLE);
            rvEventSessions.setVisibility(View.GONE);
        } else {
            tvEmptySessions.setVisibility(View.GONE);
            rvEventSessions.setVisibility(View.VISIBLE);
            sessionAdapter.updateList(sessions);
        }
    }

    // Confirm deletion of Event (Cascades and deletes all attached Sessions) (Feature c)
    private void confirmDeleteEvent() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Event")
                .setMessage("Are you sure you want to delete \"" + currentEvent.getName() + "\"? All attached sessions will also be deleted permanently.")
                .setPositiveButton("Delete", (dialog, which) -> {
                    dbHelper.deleteEvent(eventId);
                    Toast.makeText(this, "Event and its sessions deleted.", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // Confirm deletion of a Session
    private void confirmDeleteSession(Session session) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Session")
                .setMessage("Are you sure you want to delete session \"" + session.getName() + "\"?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    dbHelper.deleteSession(session.getId());
                    Toast.makeText(this, "Session deleted.", Toast.LENGTH_SHORT).show();
                    loadEventDetails();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // Export and share event schedule via Android Intent (Feature f)
    private void shareEventSchedule() {
        if (currentEvent == null) return;
        List<Session> sessions = dbHelper.getSessionsForEvent(eventId);

        StringBuilder sb = new StringBuilder();
        sb.append("📅 EVENT SCHEDULE: ").append(currentEvent.getName()).append("\n");
        sb.append("Date: ").append(currentEvent.getDate()).append("\n");
        sb.append("Location: ").append(currentEvent.getLocation()).append("\n");
        sb.append("Organiser: ").append(currentEvent.getOrganiser()).append("\n\n");
        sb.append("--- SESSIONS (Total: ").append(sessions.size()).append(") ---\n");

        if (sessions.isEmpty()) {
            sb.append("No sessions scheduled yet.\n");
        } else {
            for (Session s : sessions) {
                sb.append("• [").append(s.getTime()).append("] ").append(s.getName());
                sb.append(" (").append(s.getType()).append(")\n");
                if (s.getSpeaker() != null && !s.getSpeaker().isEmpty()) sb.append("   Speaker: ").append(s.getSpeaker()).append("\n");
                if (s.getRoom() != null && !s.getRoom().isEmpty()) sb.append("   Room: ").append(s.getRoom()).append("\n");
                sb.append("\n");
            }
        }

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Schedule: " + currentEvent.getName());
        shareIntent.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(shareIntent, "Share Event Schedule"));
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}

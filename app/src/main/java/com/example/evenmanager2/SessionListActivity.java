package com.example.evenmanager2;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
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
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

// SessionListActivity displaying sessions across all events with an event filter dropdown (Feature b)
public class SessionListActivity extends AppCompatActivity {

    private Spinner spinnerEventFilter;
    private RecyclerView rvSessions;
    private TextView tvEmptySessions;

    private DatabaseHelper dbHelper;
    private SessionAdapter adapter;
    private List<Event> eventList = new ArrayList<>();
    private long selectedEventId = 0; // 0 represents All Events

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_session_list);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.sessions_title);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = DatabaseHelper.getInstance(this);

        spinnerEventFilter = findViewById(R.id.spinnerEventFilter);
        rvSessions = findViewById(R.id.rvSessions);
        tvEmptySessions = findViewById(R.id.tvEmptySessions);
        FloatingActionButton fabAddSession = findViewById(R.id.fabAddSession);

        rvSessions.setLayoutManager(new LinearLayoutManager(this));

        // Initialize SessionAdapter with Edit/Delete action listeners
        adapter = new SessionAdapter(null, new SessionAdapter.OnSessionActionListener() {
            @Override
            public void onEdit(Session session) {
                Intent intent = new Intent(SessionListActivity.this, AddEditSessionActivity.class);
                intent.putExtra("SESSION_ID", session.getId());
                intent.putExtra("EVENT_ID", session.getEventId());
                startActivity(intent);
            }

            @Override
            public void onDelete(Session session) {
                confirmDeleteSession(session);
            }
        });
        rvSessions.setAdapter(adapter);

        fabAddSession.setOnClickListener(v -> {
            Intent intent = new Intent(SessionListActivity.this, AddEditSessionActivity.class);
            if (selectedEventId > 0) {
                intent.putExtra("EVENT_ID", selectedEventId);
            }
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadEventFilterSpinner();
        loadSessions();
    }

    // Populate event filter spinner dropdown
    private void loadEventFilterSpinner() {
        eventList = dbHelper.getAllEvents();
        List<String> eventNames = new ArrayList<>();
        eventNames.add("All Events");

        for (Event e : eventList) {
            eventNames.add(e.getName() + " (" + e.getDate() + ")");
        }

        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, eventNames);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerEventFilter.setAdapter(spinnerAdapter);

        spinnerEventFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == 0) {
                    selectedEventId = 0;
                } else {
                    selectedEventId = eventList.get(position - 1).getId();
                }
                loadSessions();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    // Load sessions filtered by selected event or all sessions
    private void loadSessions() {
        List<Session> sessions;
        if (selectedEventId == 0) {
            sessions = dbHelper.getAllSessions();
        } else {
            sessions = dbHelper.getSessionsForEvent(selectedEventId);
        }

        if (sessions.isEmpty()) {
            tvEmptySessions.setVisibility(View.VISIBLE);
            rvSessions.setVisibility(View.GONE);
        } else {
            tvEmptySessions.setVisibility(View.GONE);
            rvSessions.setVisibility(View.VISIBLE);
            adapter.updateList(sessions);
        }
    }

    // Confirm session deletion
    private void confirmDeleteSession(Session session) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Session")
                .setMessage("Are you sure you want to delete session \"" + session.getName() + "\"?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    dbHelper.deleteSession(session.getId());
                    Toast.makeText(this, "Session deleted.", Toast.LENGTH_SHORT).show();
                    loadSessions();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}

package com.example.evenmanager2;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.evenmanager2.adapters.EventAdapter;
import com.example.evenmanager2.database.DatabaseHelper;
import com.example.evenmanager2.models.Event;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

// EventListActivity displaying all created events in RecyclerView and offering FAB to add new events (Feature a)
public class EventListActivity extends AppCompatActivity {

    private RecyclerView rvEvents;
    private TextView tvEmptyEvents;

    private DatabaseHelper dbHelper;
    private EventAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_list);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.events_title);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = DatabaseHelper.getInstance(this);

        rvEvents = findViewById(R.id.rvEvents);
        tvEmptyEvents = findViewById(R.id.tvEmptyEvents);
        FloatingActionButton fabAddEvent = findViewById(R.id.fabAddEvent);

        rvEvents.setLayoutManager(new LinearLayoutManager(this));

        // Initialize RecyclerView adapter with item click listener
        adapter = new EventAdapter(null, event -> {
            Intent intent = new Intent(EventListActivity.this, EventDetailActivity.class);
            intent.putExtra("EVENT_ID", event.getId());
            startActivity(intent);
        });
        rvEvents.setAdapter(adapter);

        fabAddEvent.setOnClickListener(v -> 
                startActivity(new Intent(EventListActivity.this, AddEditEventActivity.class))
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Load latest events from SQLite database
        loadEvents();
    }

    // Retrieve events from database and update adapter view state
    private void loadEvents() {
        List<Event> events = dbHelper.getAllEvents();
        if (events.isEmpty()) {
            tvEmptyEvents.setVisibility(View.VISIBLE);
            rvEvents.setVisibility(View.GONE);
        } else {
            tvEmptyEvents.setVisibility(View.GONE);
            rvEvents.setVisibility(View.VISIBLE);
            adapter.updateList(events);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}

package com.example.evenmanager2;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.evenmanager2.database.DatabaseHelper;

// MainActivity class serving as the Admin Dashboard for navigation and statistics overview
public class MainActivity extends AppCompatActivity {

    private Button btnManageEvents;
    private Button btnManageSessions;
    private Button btnSearch;
    private Button btnSyncCloud;

    private TextView tvTotalEventsCount;
    private TextView tvTotalSessionsCount;
    private TextView tvUnsyncedCount;

    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize DatabaseHelper instance
        dbHelper = DatabaseHelper.getInstance(this);

        // Bind UI Components
        btnManageEvents = findViewById(R.id.btnManageEvents);
        btnManageSessions = findViewById(R.id.btnManageSessions);
        btnSearch = findViewById(R.id.btnSearch);
        btnSyncCloud = findViewById(R.id.btnSyncCloud);

        tvTotalEventsCount = findViewById(R.id.tvTotalEventsCount);
        tvTotalSessionsCount = findViewById(R.id.tvTotalSessionsCount);
        tvUnsyncedCount = findViewById(R.id.tvUnsyncedCount);

        // Setup Admin Navigation Event Handlers
        btnManageEvents.setOnClickListener(v -> 
                startActivity(new Intent(MainActivity.this, EventListActivity.class))
        );

        btnManageSessions.setOnClickListener(v -> 
                startActivity(new Intent(MainActivity.this, SessionListActivity.class))
        );

        btnSearch.setOnClickListener(v -> 
                startActivity(new Intent(MainActivity.this, SearchActivity.class))
        );

        btnSyncCloud.setOnClickListener(v -> 
                startActivity(new Intent(MainActivity.this, CloudSyncActivity.class))
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh Dashboard summary metrics whenever returning to MainActivity
        updateDashboardStats();
    }

    // Refresh total counts for Events, Sessions, and Pending Unsynced Items
    private void updateDashboardStats() {
        int totalEvents = dbHelper.getTotalEventsCount();
        int totalSessions = dbHelper.getTotalSessionsCount();
        int unsynced = dbHelper.getUnsyncedCount();

        tvTotalEventsCount.setText(String.valueOf(totalEvents));
        tvTotalSessionsCount.setText(String.valueOf(totalSessions));
        tvUnsyncedCount.setText(String.valueOf(unsynced));
    }
}

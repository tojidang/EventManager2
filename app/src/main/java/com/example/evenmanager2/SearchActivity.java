package com.example.evenmanager2;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.evenmanager2.adapters.EventAdapter;
import com.example.evenmanager2.adapters.SessionAdapter;
import com.example.evenmanager2.database.DatabaseHelper;
import com.example.evenmanager2.models.Event;
import com.example.evenmanager2.models.Session;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

// SearchActivity class implementing live real-time keyword search and advanced filtering (date, organiser) for Events and Sessions (Feature d)
public class SearchActivity extends AppCompatActivity {

    private EditText etSearchQuery;
    private Button btnToggleAdvanced, btnResetFilters;
    private MaterialCardView cardAdvancedFilters;
    private TextInputEditText etFilterDate, etFilterOrganiser;
    private RecyclerView rvSearchResults;
    private TextView tvNoSearchResults;

    private DatabaseHelper dbHelper;
    private EventAdapter eventAdapter;
    private SessionAdapter sessionAdapter;

    private boolean isEventSearchMode = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.search_title);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = DatabaseHelper.getInstance(this);

        // Bind Views
        etSearchQuery = findViewById(R.id.etSearchQuery);
        ImageButton btnClearSearch = findViewById(R.id.btnClearSearch);
        btnToggleAdvanced = findViewById(R.id.btnToggleAdvanced);
        btnResetFilters = findViewById(R.id.btnResetFilters);
        cardAdvancedFilters = findViewById(R.id.cardAdvancedFilters);
        etFilterDate = findViewById(R.id.etFilterDate);
        etFilterOrganiser = findViewById(R.id.etFilterOrganiser);
        TabLayout tabSearchMode = findViewById(R.id.tabSearchMode);
        rvSearchResults = findViewById(R.id.rvSearchResults);
        tvNoSearchResults = findViewById(R.id.tvNoSearchResults);

        rvSearchResults.setLayoutManager(new LinearLayoutManager(this));

        // Event adapter for search results
        eventAdapter = new EventAdapter(null, event -> {
            Intent intent = new Intent(SearchActivity.this, EventDetailActivity.class);
            intent.putExtra("EVENT_ID", event.getId());
            startActivity(intent);
        });

        // Session adapter for search results
        sessionAdapter = new SessionAdapter(null, new SessionAdapter.OnSessionActionListener() {
            @Override
            public void onEdit(Session session) {
                Intent intent = new Intent(SearchActivity.this, EventDetailActivity.class);
                intent.putExtra("EVENT_ID", session.getEventId());
                startActivity(intent);
            }

            @Override
            public void onDelete(Session session) {
            }
        });
        sessionAdapter.setReadOnly(true);

        rvSearchResults.setAdapter(eventAdapter);

        // TextChangeListener for real-time search filtering (Feature d)
        TextWatcher searchWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                performSearch();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };

        etSearchQuery.addTextChangedListener(searchWatcher);
        etFilterDate.addTextChangedListener(searchWatcher);
        etFilterOrganiser.addTextChangedListener(searchWatcher);

        btnClearSearch.setOnClickListener(v -> etSearchQuery.setText(""));

        btnToggleAdvanced.setOnClickListener(v -> {
            if (cardAdvancedFilters.getVisibility() == View.VISIBLE) {
                cardAdvancedFilters.setVisibility(View.GONE);
                btnResetFilters.setVisibility(View.GONE);
            } else {
                cardAdvancedFilters.setVisibility(View.VISIBLE);
                btnResetFilters.setVisibility(View.VISIBLE);
            }
        });

        btnResetFilters.setOnClickListener(v -> {
            etFilterDate.setText("");
            etFilterOrganiser.setText("");
            etSearchQuery.setText("");
        });

        tabSearchMode.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                isEventSearchMode = tab.getPosition() == 0;
                if (isEventSearchMode) {
                    etSearchQuery.setHint(R.string.search_events_hint);
                    btnToggleAdvanced.setVisibility(View.VISIBLE);
                    rvSearchResults.setAdapter(eventAdapter);
                } else {
                    etSearchQuery.setHint(R.string.search_sessions_hint);
                    btnToggleAdvanced.setVisibility(View.GONE);
                    cardAdvancedFilters.setVisibility(View.GONE);
                    btnResetFilters.setVisibility(View.GONE);
                    rvSearchResults.setAdapter(sessionAdapter);
                }
                performSearch();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        performSearch();
    }

    // Perform live query search in SQLite database
    private void performSearch() {
        String query = etSearchQuery.getText() != null ? etSearchQuery.getText().toString().trim() : "";

        if (isEventSearchMode) {
            String dateFilter = etFilterDate.getText() != null ? etFilterDate.getText().toString().trim() : "";
            String organiserFilter = etFilterOrganiser.getText() != null ? etFilterOrganiser.getText().toString().trim() : "";

            List<Event> events = dbHelper.searchEvents(query, dateFilter, organiserFilter);
            if (events.isEmpty()) {
                tvNoSearchResults.setVisibility(View.VISIBLE);
                rvSearchResults.setVisibility(View.GONE);
            } else {
                tvNoSearchResults.setVisibility(View.GONE);
                rvSearchResults.setVisibility(View.VISIBLE);
                eventAdapter.updateList(events);
            }
        } else {
            List<Session> sessions = dbHelper.searchSessions(0, query);
            if (sessions.isEmpty()) {
                tvNoSearchResults.setVisibility(View.VISIBLE);
                rvSearchResults.setVisibility(View.GONE);
            } else {
                tvNoSearchResults.setVisibility(View.GONE);
                rvSearchResults.setVisibility(View.VISIBLE);
                sessionAdapter.updateList(sessions);
            }
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}

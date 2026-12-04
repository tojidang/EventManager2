package com.example.evenmanager2;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.evenmanager2.database.DatabaseHelper;
import com.example.evenmanager2.models.Event;
import com.example.evenmanager2.models.Session;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

// AddEditSessionActivity handling form input validation and SQLite saving for event sessions (Feature b)
public class AddEditSessionActivity extends AppCompatActivity {

    private Spinner spinnerParentEvent, spinnerSessionType;
    private TextInputLayout tilSessionName, tilSessionTime, tilSessionSpeaker, tilSessionRoom, tilSessionDescription;
    private TextInputEditText etSessionName, etSessionTime, etSessionSpeaker, etSessionRoom, etSessionDescription;
    private TextView tvSessionFormTitle;

    private DatabaseHelper dbHelper;
    private long sessionId = -1;
    private List<Event> eventList = new ArrayList<>();

    private static final String[] SESSION_TYPES = {
            "Workshop",
            "Presentation",
            "Panel Discussion",
            "Networking",
            "Keynote",
            "Others"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_session);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = DatabaseHelper.getInstance(this);

        // Bind Form Components
        tvSessionFormTitle = findViewById(R.id.tvSessionFormTitle);
        spinnerParentEvent = findViewById(R.id.spinnerParentEvent);
        spinnerSessionType = findViewById(R.id.spinnerSessionType);

        tilSessionName = findViewById(R.id.tilSessionName);
        tilSessionTime = findViewById(R.id.tilSessionTime);
        tilSessionSpeaker = findViewById(R.id.tilSessionSpeaker);
        tilSessionRoom = findViewById(R.id.tilSessionRoom);
        tilSessionDescription = findViewById(R.id.tilSessionDescription);

        etSessionName = findViewById(R.id.etSessionName);
        etSessionTime = findViewById(R.id.etSessionTime);
        etSessionSpeaker = findViewById(R.id.etSessionSpeaker);
        etSessionRoom = findViewById(R.id.etSessionRoom);
        etSessionDescription = findViewById(R.id.etSessionDescription);
        Button btnSaveSession = findViewById(R.id.btnSaveSession);

        setupTypeSpinner();
        loadEventSpinner();

        if (getIntent().hasExtra("EVENT_ID")) {
            long preselectedEventId = getIntent().getLongExtra("EVENT_ID", -1);
            selectEventInSpinner(preselectedEventId);
        }

        if (getIntent().hasExtra("SESSION_ID")) {
            sessionId = getIntent().getLongExtra("SESSION_ID", -1);
            if (sessionId != -1) {
                loadSessionForEdit(sessionId);
            }
        }

        btnSaveSession.setOnClickListener(v -> saveSession());
    }

    // Initialize Session Type Spinner dropdown options
    private void setupTypeSpinner() {
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, SESSION_TYPES);
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSessionType.setAdapter(typeAdapter);
    }

    // Load available parent events into Spinner
    private void loadEventSpinner() {
        eventList = dbHelper.getAllEvents();
        List<String> eventDisplayNames = new ArrayList<>();
        for (Event e : eventList) {
            eventDisplayNames.add(e.getName() + " (" + e.getDate() + ")");
        }

        ArrayAdapter<String> eventAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, eventDisplayNames);
        eventAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerParentEvent.setAdapter(eventAdapter);
    }

    // Set active selection in parent event spinner by Event ID
    private void selectEventInSpinner(long targetEventId) {
        for (int i = 0; i < eventList.size(); i++) {
            if (eventList.get(i).getId() == targetEventId) {
                spinnerParentEvent.setSelection(i);
                break;
            }
        }
    }

    // Load existing Session data into form fields for editing
    private void loadSessionForEdit(long id) {
        tvSessionFormTitle.setText(R.string.edit_session);
        if (getSupportActionBar() != null) getSupportActionBar().setTitle(R.string.edit_session);

        List<Session> allSessions = dbHelper.getAllSessions();
        Session currentSession = null;
        for (Session s : allSessions) {
            if (s.getId() == id) {
                currentSession = s;
                break;
            }
        }

        if (currentSession != null) {
            selectEventInSpinner(currentSession.getEventId());
            etSessionName.setText(currentSession.getName());
            etSessionTime.setText(currentSession.getTime());
            etSessionSpeaker.setText(currentSession.getSpeaker());
            etSessionRoom.setText(currentSession.getRoom());
            etSessionDescription.setText(currentSession.getDescription());

            for (int i = 0; i < SESSION_TYPES.length; i++) {
                if (SESSION_TYPES[i].equalsIgnoreCase(currentSession.getType())) {
                    spinnerSessionType.setSelection(i);
                    break;
                }
            }
        }
    }

    // Validate inputs and save session to SQLite database (Feature b)
    private void saveSession() {
        clearErrors();

        if (eventList.isEmpty()) {
            Toast.makeText(this, "Please create at least one event first before adding sessions.", Toast.LENGTH_LONG).show();
            return;
        }

        int selectedEventIndex = spinnerParentEvent.getSelectedItemPosition();
        if (selectedEventIndex < 0 || selectedEventIndex >= eventList.size()) {
            Toast.makeText(this, "Please select an event.", Toast.LENGTH_SHORT).show();
            return;
        }

        long parentEventId = eventList.get(selectedEventIndex).getId();
        String name = etSessionName.getText() != null ? etSessionName.getText().toString().trim() : "";
        String time = etSessionTime.getText() != null ? etSessionTime.getText().toString().trim() : "";
        String type = SESSION_TYPES[spinnerSessionType.getSelectedItemPosition()];
        String speaker = etSessionSpeaker.getText() != null ? etSessionSpeaker.getText().toString().trim() : "";
        String room = etSessionRoom.getText() != null ? etSessionRoom.getText().toString().trim() : "";
        String description = etSessionDescription.getText() != null ? etSessionDescription.getText().toString().trim() : "";

        boolean isValid = true;

        if (name.isEmpty()) {
            tilSessionName.setError("Please enter the session name");
            isValid = false;
        }

        if (time.isEmpty()) {
            tilSessionTime.setError("Please enter the session time");
            isValid = false;
        }

        if (!isValid) return;

        if (sessionId == -1) {
            Session session = new Session(parentEventId, name, time, speaker, room, type, description);
            long res = dbHelper.insertSession(session);
            if (res != -1) {
                Toast.makeText(this, "Session created successfully!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Error creating session.", Toast.LENGTH_SHORT).show();
            }
        } else {
            Session session = new Session(sessionId, parentEventId, name, time, speaker, room, type, description, false);
            int rows = dbHelper.updateSession(session);
            if (rows > 0) {
                Toast.makeText(this, "Session updated successfully!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Error updating session.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void clearErrors() {
        tilSessionName.setError(null);
        tilSessionTime.setError(null);
        tilSessionSpeaker.setError(null);
        tilSessionRoom.setError(null);
        tilSessionDescription.setError(null);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}

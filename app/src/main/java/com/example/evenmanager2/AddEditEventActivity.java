package com.example.evenmanager2;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.evenmanager2.database.DatabaseHelper;
import com.example.evenmanager2.models.Event;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

// AddEditEventActivity class handling form input validation, duplicate event checking, and confirmation step before saving (Feature a)
public class AddEditEventActivity extends AppCompatActivity {

    private TextInputLayout tilEventName, tilEventDate, tilEventLocation, tilEventOrganiser, tilContactEmail, tilContactPhone;
    private TextInputEditText etEventName, etEventDate, etEventLocation, etEventOrganiser, etEventDescription, etContactEmail, etContactPhone;
    private TextView tvTitle;

    private DatabaseHelper dbHelper;
    private long eventId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_event);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = DatabaseHelper.getInstance(this);

        // Bind Form Input Views
        tvTitle = findViewById(R.id.tvTitle);
        tilEventName = findViewById(R.id.tilEventName);
        tilEventDate = findViewById(R.id.tilEventDate);
        tilEventLocation = findViewById(R.id.tilEventLocation);
        tilEventOrganiser = findViewById(R.id.tilEventOrganiser);
        tilContactEmail = findViewById(R.id.tilContactEmail);
        tilContactPhone = findViewById(R.id.tilContactPhone);

        etEventName = findViewById(R.id.etEventName);
        etEventDate = findViewById(R.id.etEventDate);
        etEventLocation = findViewById(R.id.etEventLocation);
        etEventOrganiser = findViewById(R.id.etEventOrganiser);
        etEventDescription = findViewById(R.id.etEventDescription);
        etContactEmail = findViewById(R.id.etContactEmail);
        etContactPhone = findViewById(R.id.etContactPhone);
        Button btnSaveEvent = findViewById(R.id.btnSaveEvent);

        // Date Picker Handler
        etEventDate.setOnClickListener(v -> showDatePicker());
        tilEventDate.setEndIconOnClickListener(v -> showDatePicker());

        // Check Intent for Edit mode vs Create mode
        if (getIntent().hasExtra("EVENT_ID")) {
            eventId = getIntent().getLongExtra("EVENT_ID", -1);
            if (eventId != -1) {
                Event currentEvent = dbHelper.getEvent(eventId);
                if (currentEvent != null) {
                    populateFields(currentEvent);
                }
            }
        }

        btnSaveEvent.setOnClickListener(v -> validateAndConfirm());
    }

    // Populate form fields with existing event data during edit mode
    private void populateFields(Event event) {
        tvTitle.setText(R.string.edit_event);
        if (getSupportActionBar() != null) getSupportActionBar().setTitle(R.string.edit_event);
        etEventName.setText(event.getName());
        etEventDate.setText(event.getDate());
        etEventLocation.setText(event.getLocation());
        etEventOrganiser.setText(event.getOrganiser());
        etEventDescription.setText(event.getDescription());
        etContactEmail.setText(event.getEmail());
        etContactPhone.setText(event.getPhone());
    }

    // Show DatePickerDialog for DD/MM/YYYY formatting
    private void showDatePicker() {
        final Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, year1, monthOfYear, dayOfMonth) -> {
                    String formattedDate = String.format(Locale.getDefault(), "%02d/%02d/%04d", dayOfMonth, monthOfYear + 1, year1);
                    etEventDate.setText(formattedDate);
                    tilEventDate.setError(null);
                }, year, month, day);
        datePickerDialog.show();
    }

    // Validate form inputs (required fields, format checks, duplicate check) and prompt confirmation dialog (Feature a)
    private void validateAndConfirm() {
        clearErrors();

        String name = etEventName.getText() != null ? etEventName.getText().toString().trim() : "";
        String date = etEventDate.getText() != null ? etEventDate.getText().toString().trim() : "";
        String location = etEventLocation.getText() != null ? etEventLocation.getText().toString().trim() : "";
        String organiser = etEventOrganiser.getText() != null ? etEventOrganiser.getText().toString().trim() : "";
        String description = etEventDescription.getText() != null ? etEventDescription.getText().toString().trim() : "";
        String email = etContactEmail.getText() != null ? etContactEmail.getText().toString().trim() : "";
        String phone = etContactPhone.getText() != null ? etContactPhone.getText().toString().trim() : "";

        boolean isValid = true;

        // Check required fields
        if (name.isEmpty()) {
            tilEventName.setError("Please enter the event name");
            isValid = false;
        }

        if (date.isEmpty()) {
            tilEventDate.setError("Please select/enter the event date");
            isValid = false;
        } else if (!isValidDateFormat(date)) {
            tilEventDate.setError("Invalid date format. Expected DD/MM/YYYY");
            isValid = false;
        }

        if (location.isEmpty()) {
            tilEventLocation.setError("Please enter the event location");
            isValid = false;
        }

        if (organiser.isEmpty()) {
            tilEventOrganiser.setError("Please enter the event organiser");
            isValid = false;
        }

        // Validate optional fields if provided
        if (!email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilContactEmail.setError("Please enter a valid email address");
            isValid = false;
        }

        if (!phone.isEmpty() && !phone.matches("^[0-9+\\s\\-()]{7,15}$")) {
            tilContactPhone.setError("Please enter a valid phone number (min 7 digits)");
            isValid = false;
        }

        if (!isValid) return;

        // Check for duplicate event with same name and date in SQLite database (Feature a)
        if (dbHelper.existsEvent(name, date, eventId)) {
            new AlertDialog.Builder(this)
                    .setTitle("Duplicate Event Error")
                    .setMessage("An event with the name \"" + name + "\" on date " + date + " already exists in the database. Duplicate events are not allowed.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        // Display confirmation dialog before saving details (Feature a)
        showConfirmationDialog(name, date, location, organiser, description, email, phone);
    }

    // Strict DD/MM/YYYY date parsing check
    private boolean isValidDateFormat(String dateStr) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        sdf.setLenient(false);
        try {
            sdf.parse(dateStr);
            return true;
        } catch (ParseException e) {
            return false;
        }
    }

    private void clearErrors() {
        tilEventName.setError(null);
        tilEventDate.setError(null);
        tilEventLocation.setError(null);
        tilEventOrganiser.setError(null);
        tilContactEmail.setError(null);
        tilContactPhone.setError(null);
    }

    // Prompt user with full event summary for confirmation before inserting/updating (Feature a)
    private void showConfirmationDialog(String name, String date, String location, String organiser,
                                       String description, String email, String phone) {
        StringBuilder sb = new StringBuilder();
        sb.append("• Event Name: ").append(name).append("\n");
        sb.append("• Date: ").append(date).append("\n");
        sb.append("• Location: ").append(location).append("\n");
        sb.append("• Organiser: ").append(organiser).append("\n");
        if (!description.isEmpty()) sb.append("• Description: ").append(description).append("\n");
        if (!email.isEmpty()) sb.append("• Contact Email: ").append(email).append("\n");
        if (!phone.isEmpty()) sb.append("• Contact Phone: ").append(phone).append("\n");

        new AlertDialog.Builder(this)
                .setTitle(R.string.confirm_event_title)
                .setMessage(getString(R.string.confirm_event_msg) + "\n\n" + sb)
                .setPositiveButton("Confirm & Save", (dialog, which) -> 
                    saveEventToDatabase(name, date, location, organiser, description, email, phone)
                )
                .setNegativeButton("Back to Edit", null)
                .show();
    }

    // Save or update event entity in SQLite database
    private void saveEventToDatabase(String name, String date, String location, String organiser,
                                     String description, String email, String phone) {
        if (eventId == -1) {
            Event event = new Event(name, date, location, organiser, description, email, phone);
            long result = dbHelper.insertEvent(event);
            if (result != -1) {
                Toast.makeText(this, "Event added successfully!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Error saving event to database.", Toast.LENGTH_SHORT).show();
            }
        } else {
            Event event = new Event(eventId, name, date, location, organiser, description, email, phone, false);
            int rows = dbHelper.updateEvent(event);
            if (rows > 0) {
                Toast.makeText(this, "Event updated successfully!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Error updating event.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}

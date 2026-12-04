package com.example.evenmanager2;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.evenmanager2.database.DatabaseHelper;
import com.example.evenmanager2.models.Event;
import com.example.evenmanager2.models.Session;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// CloudSyncActivity class handling network connectivity check, background thread synchronization with Cloud REST Web Service, and local database sync state updates (Feature e)
public class CloudSyncActivity extends AppCompatActivity {

    // Cloud Web Service API Endpoint URLs (10.0.2.2 for Android Emulator loopback to Host machine)
    public static final String LOCAL_CLOUD_SERVICE_URL = "http://10.0.2.2:3000/api/events";
    public static final String FIREBASE_REST_URL = "https://eventmanager2-cloud-default-rtdb.firebaseio.com/events.json";

    private TextView tvNetworkState, tvUnsyncedEvents, tvUnsyncedSessions, tvSyncLog;
    private Button btnStartSync;
    private ProgressBar progressBarSync;

    private DatabaseHelper dbHelper;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cloud_sync);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.cloud_title);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = DatabaseHelper.getInstance(this);

        // Bind Views
        tvNetworkState = findViewById(R.id.tvNetworkState);
        tvUnsyncedEvents = findViewById(R.id.tvUnsyncedEvents);
        tvUnsyncedSessions = findViewById(R.id.tvUnsyncedSessions);
        tvSyncLog = findViewById(R.id.tvSyncLog);

        Button btnCheckNetwork = findViewById(R.id.btnCheckNetwork);
        btnStartSync = findViewById(R.id.btnStartSync);
        progressBarSync = findViewById(R.id.progressBarSync);

        btnCheckNetwork.setOnClickListener(v -> checkNetworkStatus());
        btnStartSync.setOnClickListener(v -> startCloudSync());

        checkNetworkStatus();
        updateSummary();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateSummary();
    }

    // Check internet network connectivity using ConnectivityManager (Feature e)
    private boolean isNetworkConnected() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            NetworkCapabilities capabilities = cm.getNetworkCapabilities(cm.getActiveNetwork());
            return capabilities != null &&
                    (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
        }
        return false;
    }

    private void checkNetworkStatus() {
        if (isNetworkConnected()) {
            tvNetworkState.setText("🟢 Online (Connected to Cloud Web Service)");
            tvNetworkState.setTextColor(getColor(R.color.status_green));
        } else {
            tvNetworkState.setText("🔴 Offline (No Internet Connection)");
            tvNetworkState.setTextColor(getColor(R.color.status_red));
        }
    }

    // Update pending unsynced events and sessions counts
    private void updateSummary() {
        List<Event> unsyncedEvents = dbHelper.getUnsyncedEvents();
        List<Session> unsyncedSessions = dbHelper.getUnsyncedSessions();

        tvUnsyncedEvents.setText("• Unsynced Events: " + unsyncedEvents.size());
        tvUnsyncedSessions.setText("• Unsynced Sessions: " + unsyncedSessions.size());
    }

    // Append log entry to sync execution log view
    private void appendLog(String message) {
        mainHandler.post(() -> {
            String currentLog = tvSyncLog.getText().toString();
            if (currentLog.startsWith("Log output will appear here")) {
                currentLog = "";
            }
            tvSyncLog.setText(currentLog + "\n" + message);
        });
    }

    // Upload data to Cloud Web Service using ExecutorService background thread (Feature e)
    private void startCloudSync() {
        if (!isNetworkConnected()) {
            Toast.makeText(this, "Cannot synchronize data: Device is offline. Please check network connection.", Toast.LENGTH_LONG).show();
            appendLog("[ERROR] Cloud sync failed: Network connection unavailable.");
            return;
        }

        List<Event> unsyncedEvents = dbHelper.getUnsyncedEvents();
        List<Session> unsyncedSessions = dbHelper.getUnsyncedSessions();

        if (unsyncedEvents.isEmpty() && unsyncedSessions.isEmpty()) {
            // Deleted events/sessions are not tracked as "unsynced" rows, so a full snapshot is
            // still pushed: it is the only way for deletions to disappear from the cloud/user app.
            appendLog("[INFO] No pending changes - pushing a full snapshot to keep the cloud identical to this device.");
        }

        btnStartSync.setEnabled(false);
        progressBarSync.setVisibility(View.VISIBLE);
        appendLog("[START] Initiating Cloud Synchronization via background thread...");

        executor.execute(() -> {
            try {
                List<Long> syncedEventIds = new ArrayList<>();
                for (Event event : unsyncedEvents) {
                    syncedEventIds.add(event.getId());
                }

                List<Long> syncedSessionIds = new ArrayList<>();
                for (Session session : unsyncedSessions) {
                    syncedSessionIds.add(session.getId());
                }

                // Snapshot of ALL events with their sessions (the cloud always mirrors the device)
                String jsonPayload = buildSnapshotJson();

                // Local REST service: POST. Firebase RTDB: PUT, because PUT replaces the whole
                // "events" node, whereas POST would create a new random child on every sync
                // (events/-Nabc.../[...]) which the User app cannot read as a list of events.
                boolean localOk = uploadToCloudEndpoint(LOCAL_CLOUD_SERVICE_URL, "POST", jsonPayload);
                boolean firebaseOk = uploadToCloudEndpoint(FIREBASE_REST_URL, "PUT", jsonPayload);

                if (!localOk && !firebaseOk) {
                    // Do NOT mark anything as synced: the data never reached the cloud
                    appendLog("[ERROR] Upload failed on every endpoint. Items stay 'Pending Sync'.");
                    mainHandler.post(() -> {
                        progressBarSync.setVisibility(View.GONE);
                        btnStartSync.setEnabled(true);
                        Toast.makeText(CloudSyncActivity.this, "Sync failed: cloud service unreachable.", Toast.LENGTH_LONG).show();
                    });
                    return;
                }

                // Only reached when at least one cloud endpoint accepted the data
                appendLog("[DATABASE] Marking local items as synced in SQLite...");
                dbHelper.markEventsAsSynced(syncedEventIds);
                dbHelper.markSessionsAsSynced(syncedSessionIds);
                exportLocalBackupFile(jsonPayload);

                mainHandler.post(() -> {
                    progressBarSync.setVisibility(View.GONE);
                    btnStartSync.setEnabled(true);
                    updateSummary();
                    appendLog("[SUCCESS] Synchronized " + syncedEventIds.size() + " events and " + syncedSessionIds.size() + " sessions to Cloud Database Service!");
                    Toast.makeText(CloudSyncActivity.this, "Synced Successfully to Cloud Web Service!", Toast.LENGTH_SHORT).show();
                });

            } catch (Exception e) {
                appendLog("[EXCEPTION] Error during sync process: " + e.getMessage());
                mainHandler.post(() -> {
                    progressBarSync.setVisibility(View.GONE);
                    btnStartSync.setEnabled(true);
                    Toast.makeText(CloudSyncActivity.this, "Sync Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    // Build the JSON array containing every event and its attached sessions
    private String buildSnapshotJson() throws JSONException {
        List<Event> allEvents = dbHelper.getAllEvents();
        JSONArray jsonArray = new JSONArray();

        for (Event event : allEvents) {
            JSONObject eventObj = new JSONObject();
            eventObj.put("id", event.getId());
            eventObj.put("name", event.getName());
            eventObj.put("date", event.getDate());
            eventObj.put("location", event.getLocation());
            eventObj.put("organiser", event.getOrganiser());
            eventObj.put("description", event.getDescription() != null ? event.getDescription() : "");
            eventObj.put("email", event.getEmail() != null ? event.getEmail() : "");
            eventObj.put("phone", event.getPhone() != null ? event.getPhone() : "");
            eventObj.put("isSynced", true);

            List<Session> sessions = dbHelper.getSessionsForEvent(event.getId());
            JSONArray sessionsArray = new JSONArray();
            for (Session s : sessions) {
                JSONObject sObj = new JSONObject();
                sObj.put("id", s.getId());
                sObj.put("eventId", s.getEventId());
                sObj.put("name", s.getName());
                sObj.put("time", s.getTime());
                sObj.put("speaker", s.getSpeaker() != null ? s.getSpeaker() : "");
                sObj.put("room", s.getRoom() != null ? s.getRoom() : "");
                sObj.put("type", s.getType());
                sObj.put("description", s.getDescription() != null ? s.getDescription() : "");
                sessionsArray.put(sObj);
            }
            eventObj.put("sessions", sessionsArray);
            jsonArray.put(eventObj);
        }
        return jsonArray.toString();
    }

    // Helper method to send the JSON payload to a Cloud Endpoint via HttpURLConnection.
    // Returns true only when the server answers with a 2xx status code.
    private boolean uploadToCloudEndpoint(String targetUrl, String method, String jsonPayload) {
        HttpURLConnection conn = null;
        try {
            appendLog("[NETWORK] " + method + " " + targetUrl);
            URL url = new URL(targetUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod(method);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setDoOutput(true);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonPayload.getBytes(StandardCharsets.UTF_8));
                os.flush();
            }

            int code = conn.getResponseCode();
            appendLog("[CLOUD API] Response Code: " + code);
            if (code == 401 || code == 403) {
                appendLog("[HINT] The server refused the write - check the Firebase Realtime Database rules (.write).");
            }
            return code >= 200 && code < 300;
        } catch (Exception e) {
            appendLog("[CLOUD API] Endpoint unreachable (" + targetUrl + "): " + e.getMessage());
            return false;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    // Save JSON backup in local app files directory
    private void exportLocalBackupFile(String jsonContent) {
        try {
            File file = new File(getFilesDir(), "events_cloud_data.json");
            FileOutputStream fos = new FileOutputStream(file);
            fos.write(jsonContent.getBytes(StandardCharsets.UTF_8));
            fos.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}

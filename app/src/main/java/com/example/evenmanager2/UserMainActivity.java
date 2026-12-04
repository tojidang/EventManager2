package com.example.evenmanager2;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.evenmanager2.database.DatabaseHelper;
import com.example.evenmanager2.models.Event;
import com.example.evenmanager2.models.Session;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;

// UserMainActivity embedding the Hybrid User App via WebView and exposing Android JavaScript Bridge interface (Feature g & h)
public class UserMainActivity extends AppCompatActivity {

    private DatabaseHelper dbHelper;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_main);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.user_app_title);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = DatabaseHelper.getInstance(this);

        WebView webViewHybridApp = findViewById(R.id.webViewHybridApp);
        WebSettings webSettings = webViewHybridApp.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setAllowFileAccess(true);

        webViewHybridApp.setWebViewClient(new WebViewClient());
        webViewHybridApp.setWebChromeClient(new WebChromeClient());

        // Expose JavaScript Interface to bridge Android SQLite DB data with Hybrid App
        webViewHybridApp.addJavascriptInterface(new WebAppInterface(), "AndroidBridge");

        // Load Hybrid App HTML page from assets
        webViewHybridApp.loadUrl("file:///android_asset/user_hybrid_app/index.html");
    }

    // JavaScript Bridge Interface methods for Hybrid App communication
    public class WebAppInterface {

        // Return JSON string of all Events and attached Sessions from SQLite
        @JavascriptInterface
        public String getEventsJson() {
            List<Event> events = dbHelper.getAllEvents();
            JSONArray jsonArray = new JSONArray();

            for (Event event : events) {
                try {
                    JSONObject eventObj = new JSONObject();
                    eventObj.put("id", event.getId());
                    eventObj.put("name", event.getName());
                    eventObj.put("date", event.getDate());
                    eventObj.put("location", event.getLocation());
                    eventObj.put("organiser", event.getOrganiser());
                    eventObj.put("description", event.getDescription() != null ? event.getDescription() : "");
                    eventObj.put("email", event.getEmail() != null ? event.getEmail() : "");
                    eventObj.put("phone", event.getPhone() != null ? event.getPhone() : "");
                    eventObj.put("sessionCount", event.getSessionCount());

                    List<Session> sessions = dbHelper.getSessionsForEvent(event.getId());
                    JSONArray sessionsArray = new JSONArray();
                    for (Session session : sessions) {
                        JSONObject sessionObj = new JSONObject();
                        sessionObj.put("id", session.getId());
                        sessionObj.put("eventId", session.getEventId());
                        sessionObj.put("name", session.getName());
                        sessionObj.put("time", session.getTime());
                        sessionObj.put("speaker", session.getSpeaker() != null ? session.getSpeaker() : "");
                        sessionObj.put("room", session.getRoom() != null ? session.getRoom() : "");
                        sessionObj.put("type", session.getType());
                        sessionObj.put("description", session.getDescription() != null ? session.getDescription() : "");
                        sessionsArray.put(sessionObj);
                    }
                    eventObj.put("sessions", sessionsArray);

                    jsonArray.put(eventObj);
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
            return jsonArray.toString();
        }

        // Return JSON string of favourite Event IDs from SQLite
        @JavascriptInterface
        public String getFavouriteIdsJson() {
            List<Event> favs = dbHelper.getFavouriteEvents();
            JSONArray array = new JSONArray();
            for (Event e : favs) {
                array.put(e.getId());
            }
            return array.toString();
        }

        // Toggle favourite status in SQLite
        @JavascriptInterface
        public void toggleFavourite(long eventId) {
            runOnUiThread(() -> {
                boolean isFav = dbHelper.isFavourite(eventId);
                if (isFav) {
                    dbHelper.removeFavourite(eventId);
                    Toast.makeText(UserMainActivity.this, "Removed from Favourites", Toast.LENGTH_SHORT).show();
                } else {
                    dbHelper.addFavourite(eventId);
                    Toast.makeText(UserMainActivity.this, "Added to Favourites", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}

package com.example.evenmanager2.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.evenmanager2.models.Event;
import com.example.evenmanager2.models.Session;

import java.util.ArrayList;
import java.util.List;

// DatabaseHelper class managing SQLite database schema, CRUD operations, cascade deletion, and sync state
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "event_manager.db";
    private static final int DATABASE_VERSION = 1;

    // Table Events Schema Definition
    public static final String TABLE_EVENTS = "events";
    public static final String COLUMN_EVENT_ID = "id";
    public static final String COLUMN_EVENT_NAME = "name";
    public static final String COLUMN_EVENT_DATE = "date";
    public static final String COLUMN_EVENT_LOCATION = "location";
    public static final String COLUMN_EVENT_ORGANISER = "organiser";
    public static final String COLUMN_EVENT_DESCRIPTION = "description";
    public static final String COLUMN_EVENT_EMAIL = "email";
    public static final String COLUMN_EVENT_PHONE = "phone";
    public static final String COLUMN_EVENT_SYNCED = "is_synced";

    // Table Sessions Schema Definition
    public static final String TABLE_SESSIONS = "sessions";
    public static final String COLUMN_SESSION_ID = "id";
    public static final String COLUMN_SESSION_EVENT_ID = "event_id";
    public static final String COLUMN_SESSION_NAME = "session_name";
    public static final String COLUMN_SESSION_TIME = "session_time";
    public static final String COLUMN_SESSION_SPEAKER = "speaker";
    public static final String COLUMN_SESSION_ROOM = "room";
    public static final String COLUMN_SESSION_TYPE = "type";
    public static final String COLUMN_SESSION_DESCRIPTION = "description";
    public static final String COLUMN_SESSION_SYNCED = "is_synced";

    // Table Favourites Schema Definition
    public static final String TABLE_FAVOURITES = "favourites";
    public static final String COLUMN_FAV_EVENT_ID = "event_id";

    private static DatabaseHelper instance;

    // Singleton pattern to retrieve DatabaseHelper instance
    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // Enable foreign key constraints for cascading deletions
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    // Create SQLite database tables (Events, Sessions with ON DELETE CASCADE, Favourites)
    @Override
    public void onCreate(SQLiteDatabase db) {
        String CREATE_EVENTS_TABLE = "CREATE TABLE " + TABLE_EVENTS + " (" +
                COLUMN_EVENT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_EVENT_NAME + " TEXT NOT NULL, " +
                COLUMN_EVENT_DATE + " TEXT NOT NULL, " +
                COLUMN_EVENT_LOCATION + " TEXT NOT NULL, " +
                COLUMN_EVENT_ORGANISER + " TEXT NOT NULL, " +
                COLUMN_EVENT_DESCRIPTION + " TEXT, " +
                COLUMN_EVENT_EMAIL + " TEXT, " +
                COLUMN_EVENT_PHONE + " TEXT, " +
                COLUMN_EVENT_SYNCED + " INTEGER DEFAULT 0" +
                ")";

        String CREATE_SESSIONS_TABLE = "CREATE TABLE " + TABLE_SESSIONS + " (" +
                COLUMN_SESSION_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_SESSION_EVENT_ID + " INTEGER NOT NULL, " +
                COLUMN_SESSION_NAME + " TEXT NOT NULL, " +
                COLUMN_SESSION_TIME + " TEXT NOT NULL, " +
                COLUMN_SESSION_SPEAKER + " TEXT, " +
                COLUMN_SESSION_ROOM + " TEXT, " +
                COLUMN_SESSION_TYPE + " TEXT NOT NULL, " +
                COLUMN_SESSION_DESCRIPTION + " TEXT, " +
                COLUMN_SESSION_SYNCED + " INTEGER DEFAULT 0, " +
                "FOREIGN KEY (" + COLUMN_SESSION_EVENT_ID + ") REFERENCES " + TABLE_EVENTS + "(" + COLUMN_EVENT_ID + ") ON DELETE CASCADE" +
                ")";

        String CREATE_FAVOURITES_TABLE = "CREATE TABLE " + TABLE_FAVOURITES + " (" +
                COLUMN_FAV_EVENT_ID + " INTEGER PRIMARY KEY, " +
                "FOREIGN KEY (" + COLUMN_FAV_EVENT_ID + ") REFERENCES " + TABLE_EVENTS + "(" + COLUMN_EVENT_ID + ") ON DELETE CASCADE" +
                ")";

        db.execSQL(CREATE_EVENTS_TABLE);
        db.execSQL(CREATE_SESSIONS_TABLE);
        db.execSQL(CREATE_FAVOURITES_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_FAVOURITES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SESSIONS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EVENTS);
        onCreate(db);
    }

    // ================= EVENT OPERATIONS =================

    // Check if an event with identical name and date already exists to prevent duplicates (Feature a)
    public boolean existsEvent(String name, String date, long excludeId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_EVENTS,
                new String[]{COLUMN_EVENT_ID},
                "LOWER(" + COLUMN_EVENT_NAME + ") = LOWER(?) AND " + COLUMN_EVENT_DATE + " = ? AND " + COLUMN_EVENT_ID + " != ?",
                new String[]{name.trim(), date.trim(), String.valueOf(excludeId)},
                null, null, null);
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    // Insert a new Event into SQLite database
    public long insertEvent(Event event) {
        if (existsEvent(event.getName(), event.getDate(), -1)) {
            return -1; // Duplicate event name and date
        }
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_EVENT_NAME, event.getName().trim());
        values.put(COLUMN_EVENT_DATE, event.getDate().trim());
        values.put(COLUMN_EVENT_LOCATION, event.getLocation().trim());
        values.put(COLUMN_EVENT_ORGANISER, event.getOrganiser().trim());
        values.put(COLUMN_EVENT_DESCRIPTION, event.getDescription());
        values.put(COLUMN_EVENT_EMAIL, event.getEmail());
        values.put(COLUMN_EVENT_PHONE, event.getPhone());
        values.put(COLUMN_EVENT_SYNCED, event.isSynced() ? 1 : 0);

        return db.insert(TABLE_EVENTS, null, values);
    }

    // Update existing Event in SQLite database and reset sync state
    public int updateEvent(Event event) {
        if (existsEvent(event.getName(), event.getDate(), event.getId())) {
            return -1; // Duplicate event
        }
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_EVENT_NAME, event.getName().trim());
        values.put(COLUMN_EVENT_DATE, event.getDate().trim());
        values.put(COLUMN_EVENT_LOCATION, event.getLocation().trim());
        values.put(COLUMN_EVENT_ORGANISER, event.getOrganiser().trim());
        values.put(COLUMN_EVENT_DESCRIPTION, event.getDescription());
        values.put(COLUMN_EVENT_EMAIL, event.getEmail());
        values.put(COLUMN_EVENT_PHONE, event.getPhone());
        values.put(COLUMN_EVENT_SYNCED, 0); // Reset sync flag on update

        return db.update(TABLE_EVENTS, values, COLUMN_EVENT_ID + " = ?", new String[]{String.valueOf(event.getId())});
    }

    // Delete Event from SQLite database (Sessions deleted automatically via ON DELETE CASCADE constraint)
    public int deleteEvent(long eventId) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_EVENTS, COLUMN_EVENT_ID + " = ?", new String[]{String.valueOf(eventId)});
    }

    // Fetch single Event by ID
    public Event getEvent(long eventId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_EVENTS, null, COLUMN_EVENT_ID + " = ?",
                new String[]{String.valueOf(eventId)}, null, null, null);
        Event event = null;
        if (cursor != null && cursor.moveToFirst()) {
            event = cursorToEvent(cursor);
            cursor.close();
        }
        if (event != null) {
            event.setSessionCount(getSessionCountForEvent(event.getId()));
        }
        return event;
    }

    // Retrieve all Events from SQLite database ordered by newest ID
    public List<Event> getAllEvents() {
        List<Event> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_EVENTS, null, null, null, null, null, COLUMN_EVENT_ID + " DESC");
        if (cursor != null && cursor.moveToFirst()) {
            do {
                Event event = cursorToEvent(cursor);
                event.setSessionCount(getSessionCountForEvent(event.getId()));
                list.add(event);
            } while (cursor.moveToNext());
            cursor.close();
        }
        return list;
    }

    // Search events by keyword (name/description) and advanced criteria (date, organiser) (Feature d)
    public List<Event> searchEvents(String keyword, String dateFilter, String organiserFilter) {
        List<Event> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        StringBuilder selection = new StringBuilder("1=1");
        List<String> selectionArgs = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            selection.append(" AND (LOWER(").append(COLUMN_EVENT_NAME).append(") LIKE ? OR LOWER(")
                     .append(COLUMN_EVENT_DESCRIPTION).append(") LIKE ?)");
            String pattern = "%" + keyword.trim().toLowerCase() + "%";
            selectionArgs.add(pattern);
            selectionArgs.add(pattern);
        }

        if (dateFilter != null && !dateFilter.trim().isEmpty()) {
            selection.append(" AND ").append(COLUMN_EVENT_DATE).append(" LIKE ?");
            selectionArgs.add("%" + dateFilter.trim() + "%");
        }

        if (organiserFilter != null && !organiserFilter.trim().isEmpty()) {
            selection.append(" AND LOWER(").append(COLUMN_EVENT_ORGANISER).append(") LIKE ?");
            selectionArgs.add("%" + organiserFilter.trim().toLowerCase() + "%");
        }

        Cursor cursor = db.query(TABLE_EVENTS, null, selection.toString(),
                selectionArgs.toArray(new String[0]), null, null, COLUMN_EVENT_ID + " DESC");

        if (cursor != null && cursor.moveToFirst()) {
            do {
                Event event = cursorToEvent(cursor);
                event.setSessionCount(getSessionCountForEvent(event.getId()));
                list.add(event);
            } while (cursor.moveToNext());
            cursor.close();
        }
        return list;
    }

    // Helper method converting SQLite Cursor row to Event object
    private Event cursorToEvent(Cursor cursor) {
        long id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_EVENT_ID));
        String name = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EVENT_NAME));
        String date = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EVENT_DATE));
        String location = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EVENT_LOCATION));
        String organiser = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EVENT_ORGANISER));
        String description = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EVENT_DESCRIPTION));
        String email = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EVENT_EMAIL));
        String phone = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EVENT_PHONE));
        boolean synced = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_EVENT_SYNCED)) == 1;

        return new Event(id, name, date, location, organiser, description, email, phone, synced);
    }

    // ================= SESSION OPERATIONS =================

    // Insert new Session linked to an Event ID (Feature b & c)
    public long insertSession(Session session) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_SESSION_EVENT_ID, session.getEventId());
        values.put(COLUMN_SESSION_NAME, session.getName().trim());
        values.put(COLUMN_SESSION_TIME, session.getTime().trim());
        values.put(COLUMN_SESSION_SPEAKER, session.getSpeaker());
        values.put(COLUMN_SESSION_ROOM, session.getRoom());
        values.put(COLUMN_SESSION_TYPE, session.getType());
        values.put(COLUMN_SESSION_DESCRIPTION, session.getDescription());
        values.put(COLUMN_SESSION_SYNCED, session.isSynced() ? 1 : 0);

        return db.insert(TABLE_SESSIONS, null, values);
    }

    // Update existing Session
    public int updateSession(Session session) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_SESSION_EVENT_ID, session.getEventId());
        values.put(COLUMN_SESSION_NAME, session.getName().trim());
        values.put(COLUMN_SESSION_TIME, session.getTime().trim());
        values.put(COLUMN_SESSION_SPEAKER, session.getSpeaker());
        values.put(COLUMN_SESSION_ROOM, session.getRoom());
        values.put(COLUMN_SESSION_TYPE, session.getType());
        values.put(COLUMN_SESSION_DESCRIPTION, session.getDescription());
        values.put(COLUMN_SESSION_SYNCED, 0);

        return db.update(TABLE_SESSIONS, values, COLUMN_SESSION_ID + " = ?", new String[]{String.valueOf(session.getId())});
    }

    // Delete Session by ID
    public int deleteSession(long sessionId) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_SESSIONS, COLUMN_SESSION_ID + " = ?", new String[]{String.valueOf(sessionId)});
    }

    // Fetch all Sessions attached to a specific Event ID (Feature c)
    public List<Session> getSessionsForEvent(long eventId) {
        List<Session> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_SESSIONS, null, COLUMN_SESSION_EVENT_ID + " = ?",
                new String[]{String.valueOf(eventId)}, null, null, COLUMN_SESSION_ID + " ASC");
        if (cursor != null && cursor.moveToFirst()) {
            do {
                list.add(cursorToSession(cursor));
            } while (cursor.moveToNext());
            cursor.close();
        }
        return list;
    }

    // Retrieve all Sessions across all events
    public List<Session> getAllSessions() {
        List<Session> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_SESSIONS, null, null, null, null, null, COLUMN_SESSION_ID + " DESC");
        if (cursor != null && cursor.moveToFirst()) {
            do {
                list.add(cursorToSession(cursor));
            } while (cursor.moveToNext());
            cursor.close();
        }
        return list;
    }

    // Search Sessions by keyword (name or description) (Feature d)
    public List<Session> searchSessions(long eventId, String keyword) {
        List<Session> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        StringBuilder selection = new StringBuilder();
        List<String> selectionArgs = new ArrayList<>();

        if (eventId > 0) {
            selection.append(COLUMN_SESSION_EVENT_ID).append(" = ?");
            selectionArgs.add(String.valueOf(eventId));
        }

        if (keyword != null && !keyword.trim().isEmpty()) {
            if (selection.length() > 0) selection.append(" AND ");
            selection.append("(LOWER(").append(COLUMN_SESSION_NAME).append(") LIKE ? OR LOWER(")
                     .append(COLUMN_SESSION_DESCRIPTION).append(") LIKE ?)");
            String pattern = "%" + keyword.trim().toLowerCase() + "%";
            selectionArgs.add(pattern);
            selectionArgs.add(pattern);
        }

        Cursor cursor = db.query(TABLE_SESSIONS, null, selection.length() == 0 ? null : selection.toString(),
                selectionArgs.toArray(new String[0]), null, null, COLUMN_SESSION_ID + " ASC");

        if (cursor != null && cursor.moveToFirst()) {
            do {
                list.add(cursorToSession(cursor));
            } while (cursor.moveToNext());
            cursor.close();
        }
        return list;
    }

    // Return total session count for an Event (Feature c)
    public int getSessionCountForEvent(long eventId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_SESSIONS + " WHERE " + COLUMN_SESSION_EVENT_ID + " = ?",
                new String[]{String.valueOf(eventId)});
        int count = 0;
        if (cursor != null && cursor.moveToFirst()) {
            count = cursor.getInt(0);
            cursor.close();
        }
        return count;
    }

    // Helper method converting SQLite Cursor row to Session object
    private Session cursorToSession(Cursor cursor) {
        long id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_SESSION_ID));
        long eventId = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_SESSION_EVENT_ID));
        String name = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SESSION_NAME));
        String time = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SESSION_TIME));
        String speaker = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SESSION_SPEAKER));
        String room = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SESSION_ROOM));
        String type = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SESSION_TYPE));
        String description = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SESSION_DESCRIPTION));
        boolean synced = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_SESSION_SYNCED)) == 1;

        return new Session(id, eventId, name, time, speaker, room, type, description, synced);
    }

    // ================= FAVOURITE OPERATIONS =================

    // Check if Event is marked as favourite (Feature h)
    public boolean isFavourite(long eventId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_FAVOURITES, new String[]{COLUMN_FAV_EVENT_ID},
                COLUMN_FAV_EVENT_ID + " = ?", new String[]{String.valueOf(eventId)}, null, null, null);
        boolean isFav = cursor.getCount() > 0;
        cursor.close();
        return isFav;
    }

    // Add Event ID to Favourites table
    public void addFavourite(long eventId) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_FAV_EVENT_ID, eventId);
        db.insertWithOnConflict(TABLE_FAVOURITES, null, values, SQLiteDatabase.CONFLICT_IGNORE);
    }

    // Remove Event ID from Favourites table
    public void removeFavourite(long eventId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_FAVOURITES, COLUMN_FAV_EVENT_ID + " = ?", new String[]{String.valueOf(eventId)});
    }

    // Fetch list of favourite Events (Feature h)
    public List<Event> getFavouriteEvents() {
        List<Event> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT e.* FROM " + TABLE_EVENTS + " e INNER JOIN " + TABLE_FAVOURITES +
                " f ON e." + COLUMN_EVENT_ID + " = f." + COLUMN_FAV_EVENT_ID + " ORDER BY e." + COLUMN_EVENT_ID + " DESC";
        Cursor cursor = db.rawQuery(query, null);
        if (cursor != null && cursor.moveToFirst()) {
            do {
                Event event = cursorToEvent(cursor);
                event.setSessionCount(getSessionCountForEvent(event.getId()));
                list.add(event);
            } while (cursor.moveToNext());
            cursor.close();
        }
        return list;
    }

    // ================= CLOUD SYNC HELPERS =================

    // Get unsynced events for Cloud Synchronization (Feature e)
    public List<Event> getUnsyncedEvents() {
        List<Event> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_EVENTS, null, COLUMN_EVENT_SYNCED + " = 0", null, null, null, null);
        if (cursor != null && cursor.moveToFirst()) {
            do {
                list.add(cursorToEvent(cursor));
            } while (cursor.moveToNext());
            cursor.close();
        }
        return list;
    }

    // Get unsynced sessions for Cloud Synchronization
    public List<Session> getUnsyncedSessions() {
        List<Session> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_SESSIONS, null, COLUMN_SESSION_SYNCED + " = 0", null, null, null, null);
        if (cursor != null && cursor.moveToFirst()) {
            do {
                list.add(cursorToSession(cursor));
            } while (cursor.moveToNext());
            cursor.close();
        }
        return list;
    }

    // Mark events as synced in SQLite database after successful upload
    public void markEventsAsSynced(List<Long> eventIds) {
        if (eventIds == null || eventIds.isEmpty()) return;
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_EVENT_SYNCED, 1);
        for (Long id : eventIds) {
            db.update(TABLE_EVENTS, values, COLUMN_EVENT_ID + " = ?", new String[]{String.valueOf(id)});
        }
    }

    // Mark sessions as synced in SQLite database
    public void markSessionsAsSynced(List<Long> sessionIds) {
        if (sessionIds == null || sessionIds.isEmpty()) return;
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_SESSION_SYNCED, 1);
        for (Long id : sessionIds) {
            db.update(TABLE_SESSIONS, values, COLUMN_SESSION_ID + " = ?", new String[]{String.valueOf(id)});
        }
    }

    // Count total events for Dashboard Counter
    public int getTotalEventsCount() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_EVENTS, null);
        int count = 0;
        if (cursor != null && cursor.moveToFirst()) {
            count = cursor.getInt(0);
            cursor.close();
        }
        return count;
    }

    // Count total sessions for Dashboard Counter
    public int getTotalSessionsCount() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_SESSIONS, null);
        int count = 0;
        if (cursor != null && cursor.moveToFirst()) {
            count = cursor.getInt(0);
            cursor.close();
        }
        return count;
    }

    // Count unsynced items for Dashboard Counter
    public int getUnsyncedCount() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor1 = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_EVENTS + " WHERE " + COLUMN_EVENT_SYNCED + " = 0", null);
        int count1 = 0;
        if (cursor1 != null && cursor1.moveToFirst()) {
            count1 = cursor1.getInt(0);
            cursor1.close();
        }
        Cursor cursor2 = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_SESSIONS + " WHERE " + COLUMN_SESSION_SYNCED + " = 0", null);
        int count2 = 0;
        if (cursor2 != null && cursor2.moveToFirst()) {
            count2 = cursor2.getInt(0);
            cursor2.close();
        }
        return count1 + count2;
    }
}

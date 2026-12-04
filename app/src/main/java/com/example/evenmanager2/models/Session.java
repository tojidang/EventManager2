package com.example.evenmanager2.models;

import java.io.Serializable;

// Model class representing a Session entity attached to an Event and stored in SQLite database
public class Session implements Serializable {
    private long id;
    private long eventId;
    private String name;
    private String time;
    private String speaker;
    private String room;
    private String type;
    private String description;
    private boolean isSynced;

    // Default constructor
    public Session() {
    }

    // Constructor with full attributes including sync state
    public Session(long id, long eventId, String name, String time, String speaker, 
                   String room, String type, String description, boolean isSynced) {
        this.id = id;
        this.eventId = eventId;
        this.name = name;
        this.time = time;
        this.speaker = speaker;
        this.room = room;
        this.type = type;
        this.description = description;
        this.isSynced = isSynced;
    }

    // Constructor for creating a new unsynced Session linked to an Event ID
    public Session(long eventId, String name, String time, String speaker, 
                   String room, String type, String description) {
        this.eventId = eventId;
        this.name = name;
        this.time = time;
        this.speaker = speaker;
        this.room = room;
        this.type = type;
        this.description = description;
        this.isSynced = false;
    }

    // Getters and Setters with English documentation comments
    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getEventId() {
        return eventId;
    }

    public void setEventId(long eventId) {
        this.eventId = eventId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String getSpeaker() {
        return speaker;
    }

    public void setSpeaker(String speaker) {
        this.speaker = speaker;
    }

    public String getRoom() {
        return room;
    }

    public void setRoom(String room) {
        this.room = room;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isSynced() {
        return isSynced;
    }

    public void setSynced(boolean synced) {
        isSynced = synced;
    }
}

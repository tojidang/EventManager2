package com.example.evenmanager2.models;

import java.io.Serializable;

// Model class representing an Event entity stored in SQLite database and synchronized with Cloud Service
public class Event implements Serializable {
    private long id;
    private String name;
    private String date;
    private String location;
    private String organiser;
    private String description;
    private String email;
    private String phone;
    private boolean isSynced;
    private int sessionCount;

    // Default constructor
    public Event() {
    }

    // Constructor with full attributes including sync state
    public Event(long id, String name, String date, String location, String organiser, 
                 String description, String email, String phone, boolean isSynced) {
        this.id = id;
        this.name = name;
        this.date = date;
        this.location = location;
        this.organiser = organiser;
        this.description = description;
        this.email = email;
        this.phone = phone;
        this.isSynced = isSynced;
    }

    // Constructor for creating a new unsynced Event
    public Event(String name, String date, String location, String organiser, 
                 String description, String email, String phone) {
        this.name = name;
        this.date = date;
        this.location = location;
        this.organiser = organiser;
        this.description = description;
        this.email = email;
        this.phone = phone;
        this.isSynced = false;
    }

    // Getters and Setters with English documentation comments
    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getOrganiser() {
        return organiser;
    }

    public void setOrganiser(String organiser) {
        this.organiser = organiser;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public boolean isSynced() {
        return isSynced;
    }

    public void setSynced(boolean synced) {
        isSynced = synced;
    }

    public int getSessionCount() {
        return sessionCount;
    }

    public void setSessionCount(int sessionCount) {
        this.sessionCount = sessionCount;
    }
}

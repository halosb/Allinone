package com.cdcas.allinone.model;

public class Todo {
    private int id;
    private String title;
    private boolean completed;
    private String createdAt;

    public Todo() {}

    public Todo(String title, String createdAt) {
        this.title = title;
        this.createdAt = createdAt;
        this.completed = false;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
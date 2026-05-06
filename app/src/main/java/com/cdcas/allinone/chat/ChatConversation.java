package com.cdcas.allinone.chat;

public class ChatConversation {
    private long id;
    private String title;
    private String createdAt;
    private String updatedAt;

    public ChatConversation() {}

    public ChatConversation(String title) {
        this.title = title;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}

package com.cdcas.allinone.chat;

public class ChatMessage {
    public static final int ROLE_USER = 0;
    public static final int ROLE_ASSISTANT = 1;

    private long id;
    private long conversationId;
    private int role;
    private String content;
    private long thinkingTimeMs;
    private String createdAt;

    public ChatMessage(int role, String content) {
        this.role = role;
        this.content = content;
        this.thinkingTimeMs = 0;
    }

    public ChatMessage(long conversationId, int role, String content, long thinkingTimeMs, String createdAt) {
        this.conversationId = conversationId;
        this.role = role;
        this.content = content;
        this.thinkingTimeMs = thinkingTimeMs;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getConversationId() { return conversationId; }
    public void setConversationId(long conversationId) { this.conversationId = conversationId; }
    public int getRole() { return role; }
    public String getContent() { return content; }
    public long getThinkingTimeMs() { return thinkingTimeMs; }
    public void setThinkingTimeMs(long thinkingTimeMs) { this.thinkingTimeMs = thinkingTimeMs; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public boolean isUser() { return role == ROLE_USER; }
}

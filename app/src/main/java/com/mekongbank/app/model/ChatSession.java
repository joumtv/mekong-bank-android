package com.mekongbank.app.model;

import java.util.List;

public class ChatSession {
    public final String id;
    public final String title;
    public final long timestamp;
    public final List<ChatMsg> messages;

    public ChatSession(String id, String title, long timestamp, List<ChatMsg> messages) {
        this.id = id;
        this.title = title;
        this.timestamp = timestamp;
        this.messages = messages;
    }
}

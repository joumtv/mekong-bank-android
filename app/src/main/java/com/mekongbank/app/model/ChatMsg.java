package com.mekongbank.app.model;

/** In-memory chat message. A bot message may carry one tappable action. */
public class ChatMsg {
    public final String text;
    public final boolean fromUser;
    public final String actionLabel;
    public final String actionId;

    public ChatMsg(String text, boolean fromUser, String actionLabel, String actionId) {
        this.text = text;
        this.fromUser = fromUser;
        this.actionLabel = actionLabel;
        this.actionId = actionId;
    }

    public static ChatMsg user(String t) { return new ChatMsg(t, true, null, null); }
    public static ChatMsg bot(String t) { return new ChatMsg(t, false, null, null); }
    public static ChatMsg bot(String t, String label, String action) { return new ChatMsg(t, false, label, action); }
}

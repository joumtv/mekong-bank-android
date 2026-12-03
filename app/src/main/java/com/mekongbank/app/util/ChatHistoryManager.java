package com.mekongbank.app.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.mekongbank.app.model.ChatMsg;
import com.mekongbank.app.model.ChatSession;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public final class ChatHistoryManager {
    private static final String PREF_NAME = "mekong_chat_history";
    private static final String KEY_SESSIONS = "sessions";

    private ChatHistoryManager() {}

    public static List<ChatSession> getSessions(Context context) {
        List<ChatSession> list = new ArrayList<>();
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String json = prefs.getString(KEY_SESSIONS, "[]");
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                String id = obj.optString("id");
                String title = obj.optString("title");
                long timestamp = obj.optLong("timestamp");
                List<ChatMsg> messages = new ArrayList<>();
                JSONArray msgsArr = obj.optJSONArray("messages");
                if (msgsArr != null) {
                    for (int j = 0; j < msgsArr.length(); j++) {
                        JSONObject mObj = msgsArr.getJSONObject(j);
                        String text = mObj.optString("text");
                        boolean fromUser = mObj.optBoolean("fromUser");
                        String actionLabel = mObj.optString("actionLabel", null);
                        if (actionLabel != null && actionLabel.isEmpty()) actionLabel = null;
                        String actionId = mObj.optString("actionId", null);
                        if (actionId != null && actionId.isEmpty()) actionId = null;
                        messages.add(new ChatMsg(text, fromUser, actionLabel, actionId));
                    }
                }
                list.add(new ChatSession(id, title, timestamp, messages));
            }
        } catch (Exception ignored) {}
        return list;
    }

    public static void saveSession(Context context, ChatSession session) {
        if (session == null || session.messages == null || session.messages.isEmpty()) return;
        List<ChatSession> sessions = getSessions(context);
        sessions.add(0, session); // Most recent first
        if (sessions.size() > 20) {
            sessions = sessions.subList(0, 20);
        }

        try {
            JSONArray arr = new JSONArray();
            for (ChatSession s : sessions) {
                JSONObject obj = new JSONObject();
                obj.put("id", s.id);
                obj.put("title", s.title);
                obj.put("timestamp", s.timestamp);
                JSONArray msgsArr = new JSONArray();
                for (ChatMsg m : s.messages) {
                    JSONObject mObj = new JSONObject();
                    mObj.put("text", m.text);
                    mObj.put("fromUser", m.fromUser);
                    mObj.put("actionLabel", m.actionLabel != null ? m.actionLabel : "");
                    mObj.put("actionId", m.actionId != null ? m.actionId : "");
                    msgsArr.put(mObj);
                }
                obj.put("messages", msgsArr);
                arr.put(obj);
            }
            SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            prefs.edit().putString(KEY_SESSIONS, arr.toString()).apply();
        } catch (Exception ignored) {}
    }
}

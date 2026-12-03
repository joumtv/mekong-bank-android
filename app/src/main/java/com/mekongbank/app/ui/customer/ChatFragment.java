package com.mekongbank.app.ui.customer;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.mekongbank.app.databinding.FragmentChatBinding;
import com.mekongbank.app.model.ChatMsg;
import com.mekongbank.app.model.ChatSession;
import com.mekongbank.app.ui.common.ChatAdapter;
import com.mekongbank.app.util.ChatBot;
import com.mekongbank.app.util.ChatHistoryManager;
import com.mekongbank.app.util.Fmt;
import com.mekongbank.app.util.Session;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatFragment extends Fragment {
    private FragmentChatBinding b;
    private ChatAdapter adapter;
    private boolean viewingPastChat = false;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        b = FragmentChatBinding.inflate(i, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        adapter = new ChatAdapter(action -> ((MainActivity) requireActivity()).handleAction(action));
        LinearLayoutManager lm = new LinearLayoutManager(requireContext());
        lm.setStackFromEnd(true);
        b.rvChat.setLayoutManager(lm);
        b.rvChat.setAdapter(adapter);

        startNewChat();

        b.btnHistory.setOnClickListener(x -> {
            if (viewingPastChat) {
                startNewChat();
            } else {
                showHistoryDialog();
            }
        });

        for (String q : new String[]{"Pay electricity bill", "Top up my phone", "This month's transactions", "Nearest branch"}) {
            Chip chip = new Chip(requireContext());
            chip.setText(q);
            chip.setOnClickListener(x -> send(q));
            b.chips.addView(chip);
        }
        b.btnSend.setOnClickListener(x -> {
            String t = String.valueOf(b.etMsg.getText()).trim();
            if (!t.isEmpty()) { b.etMsg.setText(""); send(t); }
        });
    }

    private void startNewChat() {
        saveCurrentSession();
        viewingPastChat = false;
        b.btnHistory.setText("History");
        adapter.setItems(new ArrayList<>());
        String name = Session.user == null ? "" : Fmt.firstName(Session.user.fullName);
        adapter.add(ChatMsg.bot("Hi " + name + "! Ask me to pay a bill, top up your phone, show this month's transactions, or find a branch."));
    }

    private void showHistoryDialog() {
        List<ChatSession> sessions = ChatHistoryManager.getSessions(requireContext());
        if (sessions.isEmpty()) {
            Toast.makeText(requireContext(), "No previous chat history", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] titles = new String[sessions.size()];
        for (int i = 0; i < sessions.size(); i++) {
            ChatSession s = sessions.get(i);
            String dateStr = new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(new Date(s.timestamp));
            titles[i] = s.title + "\n(" + dateStr + ")";
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Past Chats")
                .setItems(titles, (dialog, which) -> {
                    ChatSession selected = sessions.get(which);
                    loadPastSession(selected);
                })
                .setPositiveButton("Close", null)
                .show();
    }

    private void loadPastSession(ChatSession session) {
        saveCurrentSession();
        viewingPastChat = true;
        b.btnHistory.setText("New Chat");
        adapter.setItems(session.messages);
        Toast.makeText(requireContext(), "Viewing past chat: " + session.title, Toast.LENGTH_SHORT).show();
    }

    private void saveCurrentSession() {
        if (viewingPastChat) return;
        List<ChatMsg> msgs = adapter != null ? adapter.getItems() : null;
        if (msgs != null && msgs.size() > 1) {
            String title = "Chat Session";
            for (ChatMsg m : msgs) {
                if (m.fromUser) {
                    title = m.text;
                    if (title.length() > 30) title = title.substring(0, 30) + "...";
                    break;
                }
            }
            if (!title.equals("Chat Session")) {
                ChatSession session = new ChatSession(String.valueOf(System.currentTimeMillis()), title, System.currentTimeMillis(), new ArrayList<>(msgs));
                ChatHistoryManager.saveSession(requireContext(), session);
            }
        }
    }

    private void send(String text) {
        if (viewingPastChat) {
            viewingPastChat = false;
            b.btnHistory.setText("History");
        }
        adapter.add(ChatMsg.user(text));
        b.rvChat.scrollToPosition(adapter.last());
        ChatBot.reply(text, m -> {
            if (b == null) return;
            adapter.add(m);
            b.rvChat.scrollToPosition(adapter.last());
        });
    }

    @Override
    public void onPause() {
        super.onPause();
        saveCurrentSession();
    }

    @Override
    public void onDestroyView() {
        saveCurrentSession();
        b = null;
        super.onDestroyView();
    }
}

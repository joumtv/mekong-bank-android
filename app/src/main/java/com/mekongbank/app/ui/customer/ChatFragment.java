package com.mekongbank.app.ui.customer;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.chip.Chip;
import com.mekongbank.app.databinding.FragmentChatBinding;
import com.mekongbank.app.model.ChatMsg;
import com.mekongbank.app.ui.common.ChatAdapter;
import com.mekongbank.app.util.ChatBot;
import com.mekongbank.app.util.Fmt;
import com.mekongbank.app.util.Session;

public class ChatFragment extends Fragment {
    private FragmentChatBinding b;
    private ChatAdapter adapter;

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

        String name = Session.user == null ? "" : Fmt.firstName(Session.user.fullName);
        adapter.add(ChatMsg.bot("Hi " + name + "! Ask me to pay a bill, top up your phone, show this month's transactions, or find a branch."));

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

    private void send(String text) {
        adapter.add(ChatMsg.user(text));
        b.rvChat.scrollToPosition(adapter.last());
        ChatBot.reply(text, m -> {
            if (b == null) return;
            adapter.add(m);
            b.rvChat.scrollToPosition(adapter.last());
        });
    }

    @Override
    public void onDestroyView() { b = null; super.onDestroyView(); }
}

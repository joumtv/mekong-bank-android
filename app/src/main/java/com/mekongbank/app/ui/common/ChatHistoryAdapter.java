package com.mekongbank.app.ui.common;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.mekongbank.app.databinding.ItemChatSessionBinding;
import com.mekongbank.app.model.ChatSession;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatHistoryAdapter extends RecyclerView.Adapter<ChatHistoryAdapter.VH> {
    public interface OnClick { void run(ChatSession session); }

    private final List<ChatSession> items;
    private final OnClick onClick;

    public ChatHistoryAdapter(List<ChatSession> items, OnClick onClick) {
        this.items = items;
        this.onClick = onClick;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        return new VH(ItemChatSessionBinding.inflate(LayoutInflater.from(p.getContext()), p, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int i) {
        ChatSession s = items.get(i);
        ItemChatSessionBinding b = h.b;
        b.tvTitle.setText(s.title);
        b.tvDate.setText(new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(new Date(s.timestamp)));
        h.itemView.setOnClickListener(v -> onClick.run(s));
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final ItemChatSessionBinding b;
        VH(ItemChatSessionBinding b) { super(b.getRoot()); this.b = b; }
    }
}

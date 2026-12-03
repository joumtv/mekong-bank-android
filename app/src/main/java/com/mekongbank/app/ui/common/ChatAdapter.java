package com.mekongbank.app.ui.common;

import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.mekongbank.app.R;
import com.mekongbank.app.databinding.ItemChatBinding;
import com.mekongbank.app.model.ChatMsg;

import java.util.ArrayList;
import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.VH> {
    public interface OnAction { void run(String actionId); }

    private final List<ChatMsg> items = new ArrayList<>();
    private final OnAction onAction;

    public ChatAdapter(OnAction onAction) { this.onAction = onAction; }

    public void add(ChatMsg m) {
        items.add(m);
        notifyItemInserted(items.size() - 1);
    }

    public void setItems(List<ChatMsg> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    public List<ChatMsg> getItems() {
        return items;
    }

    public int last() { return items.size() - 1; }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        return new VH(ItemChatBinding.inflate(LayoutInflater.from(p.getContext()), p, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int i) {
        ChatMsg m = items.get(i);
        ItemChatBinding b = h.b;
        b.tvMsg.setText(m.text);
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) b.bubble.getLayoutParams();
        lp.gravity = m.fromUser ? Gravity.END : Gravity.START;
        b.bubble.setLayoutParams(lp);
        int bg = b.getRoot().getContext().getColor(m.fromUser ? R.color.green : R.color.white);
        b.bubble.setBackgroundTintList(ColorStateList.valueOf(bg));
        b.tvMsg.setTextColor(b.getRoot().getContext().getColor(m.fromUser ? R.color.white : R.color.green_dark));
        if (m.actionLabel != null) {
            b.btnAction.setVisibility(android.view.View.VISIBLE);
            b.btnAction.setText(m.actionLabel);
            b.btnAction.setOnClickListener(v -> onAction.run(m.actionId));
        } else {
            b.btnAction.setVisibility(android.view.View.GONE);
        }
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final ItemChatBinding b;
        VH(ItemChatBinding b) { super(b.getRoot()); this.b = b; }
    }
}

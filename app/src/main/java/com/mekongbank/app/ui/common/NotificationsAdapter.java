package com.mekongbank.app.ui.common;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.mekongbank.app.databinding.ItemNotificationBinding;
import com.mekongbank.app.model.Txn;
import com.mekongbank.app.util.Fmt;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NotificationsAdapter extends RecyclerView.Adapter<NotificationsAdapter.VH> {
    private final List<Txn> items = new ArrayList<>();
    private long[] balances = new long[0];

    public void set(List<Txn> list, long[] bals) {
        items.clear();
        items.addAll(list);
        balances = bals;
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        return new VH(ItemNotificationBinding.inflate(LayoutInflater.from(p.getContext()), p, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int i) {
        Txn t = items.get(i);
        ItemNotificationBinding b = h.b;
        boolean in = t.amount >= 0;

        String dateStr = new SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale.US).format(new Date(t.timestamp > 0 ? t.timestamp : System.currentTimeMillis()));
        String dateStrFull = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(new Date(t.timestamp > 0 ? t.timestamp : System.currentTimeMillis()));

        b.tvHeaderTime.setText(dateStr);
        b.tvTime.setText("Time: " + dateStrFull);
        b.tvAccount.setText("Account: " + (t.accountId != null ? t.accountId : "104877926822"));

        String formattedAmt = Fmt.vnd(Math.abs(t.amount)).replace("₫", "VND");
        b.tvTransaction.setText((in ? "+ " : "-") + formattedAmt);
        b.tvTransaction.setTextColor(b.getRoot().getContext().getColor(in ? android.R.color.holo_green_dark : android.R.color.holo_red_dark));

        long bal = t.balanceAfter > 0 ? t.balanceAfter : (i < balances.length ? balances[i] : 0);
        b.tvBalance.setText("Current balance: " + Fmt.vnd(bal).replace("₫", "VND"));
        b.tvContent.setText("Content: " + (t.title != null ? t.title : "") + (t.note != null ? " - " + t.note : "") + "; tai iPay");
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final ItemNotificationBinding b;
        VH(ItemNotificationBinding b) { super(b.getRoot()); this.b = b; }
    }
}

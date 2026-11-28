package com.mekongbank.app.ui.common;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.mekongbank.app.databinding.ItemTxnHistoryBinding;
import com.mekongbank.app.model.Txn;
import com.mekongbank.app.util.Fmt;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TxnHistoryAdapter extends RecyclerView.Adapter<TxnHistoryAdapter.VH> {
    public interface OnClick { void onClick(Txn t); }

    private final List<Txn> items = new ArrayList<>();
    private long[] balances = new long[0];
    private final OnClick onClick;

    public TxnHistoryAdapter(OnClick onClick) {
        this.onClick = onClick;
    }

    public void set(List<Txn> list, long[] bals) {
        items.clear();
        items.addAll(list);
        balances = bals;
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        return new VH(ItemTxnHistoryBinding.inflate(LayoutInflater.from(p.getContext()), p, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int i) {
        Txn t = items.get(i);
        ItemTxnHistoryBinding b = h.b;
        boolean in = t.amount >= 0;
        b.tvTitle.setText(t.title != null && !t.title.isEmpty() ? t.title : "Transaction");

        String formattedAmt = Fmt.vnd(Math.abs(t.amount)).replace("₫", "VND");
        b.tvAmount.setText((in ? "+ " : "− ") + formattedAmt);
        b.tvAmount.setTextColor(b.getRoot().getContext().getColor(in ? android.R.color.holo_green_dark : android.R.color.holo_red_dark));

        String timeStr = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(t.timestamp > 0 ? t.timestamp : System.currentTimeMillis()));
        b.tvTime.setText(timeStr);

        long bal = t.balanceAfter > 0 ? t.balanceAfter : (i < balances.length ? balances[i] : 0);
        b.tvBalance.setText("Balance " + Fmt.vnd(bal).replace("₫", "VND"));

        b.getRoot().setOnClickListener(v -> {
            if (onClick != null) onClick.onClick(t);
        });
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final ItemTxnHistoryBinding b;
        VH(ItemTxnHistoryBinding b) { super(b.getRoot()); this.b = b; }
    }
}

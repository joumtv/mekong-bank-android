package com.mekongbank.app.ui.common;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.mekongbank.app.R;
import com.mekongbank.app.databinding.ItemRowBinding;
import com.mekongbank.app.model.Txn;
import com.mekongbank.app.util.Fmt;

import java.util.ArrayList;
import java.util.List;

public class TxnAdapter extends RecyclerView.Adapter<TxnAdapter.VH> {
    public interface OnClick { void onClick(Txn t); }

    private final List<Txn> items = new ArrayList<>();
    private final OnClick onClick;

    public TxnAdapter(OnClick onClick) {
        this.onClick = onClick;
    }

    public TxnAdapter() {
        this.onClick = null;
    }

    public void set(List<Txn> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        return new VH(ItemRowBinding.inflate(LayoutInflater.from(p.getContext()), p, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int i) {
        Txn t = items.get(i);
        ItemRowBinding b = h.b;
        boolean in = t.amount >= 0;
        b.tvIcon.setText(in ? "↙" : "↗");
        b.tvIcon.setBackgroundTintList(ColorStateList.valueOf(
                b.getRoot().getContext().getColor(in ? R.color.green_light : R.color.gold)));
        b.tvTitle.setText(t.title);
        String bank = t.bank == null || t.bank.isEmpty() ? "" : " · " + t.bank;
        b.tvSub.setText(Fmt.dateTime(t.timestamp) + bank);
        b.tvAmount.setText(Fmt.signed(t.amount));
        b.tvAmount.setTextColor(b.getRoot().getContext().getColor(in ? R.color.green : R.color.red));
        b.tvAmountSub.setText("");

        b.getRoot().setOnClickListener(v -> {
            if (onClick != null) onClick.onClick(t);
        });
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final ItemRowBinding b;
        VH(ItemRowBinding b) { super(b.getRoot()); this.b = b; }
    }
}

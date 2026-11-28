package com.mekongbank.app.ui.common;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.mekongbank.app.R;
import com.mekongbank.app.databinding.ItemRowBinding;
import com.mekongbank.app.model.Account;
import com.mekongbank.app.util.Fmt;

import java.util.ArrayList;
import java.util.List;

public class AccountAdapter extends RecyclerView.Adapter<AccountAdapter.VH> {
    public interface OnClick { void onClick(Account a); }

    private final List<Account> items = new ArrayList<>();
    private final OnClick onClick;
    private boolean hideAmounts;

    public AccountAdapter(OnClick onClick) { this.onClick = onClick; }

    public void set(List<Account> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    public void setHideAmounts(boolean hide) { hideAmounts = hide; notifyDataSetChanged(); }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        return new VH(ItemRowBinding.inflate(LayoutInflater.from(p.getContext()), p, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int i) {
        Account a = items.get(i);
        ItemRowBinding b = h.b;
        int color;
        String sub;
        String amount;
        String amountSub = "";
        String last4 = a.id != null && a.id.length() >= 4 ? a.id.substring(a.id.length() - 4) : (a.id != null ? a.id : "");
        switch (a.type == null ? "" : a.type) {
            case Account.SAVING:
                color = R.color.gold;
                sub = "Saving · •••• " + last4 + " · " + a.interestRate + "% p.a.";
                amount = Fmt.vnd(a.balance);
                break;
            case Account.MORTGAGE:
                color = R.color.blue;
                sub = "Mortgage · •••• " + last4;
                amount = Fmt.vnd(a.installment());
                amountSub = "/ " + (a.frequencyLabel().contains("week") ? "2 weeks" : "month");
                break;
            default:
                color = R.color.green_light;
                sub = "Checking · •••• " + last4;
                amount = Fmt.vnd(a.balance);
        }
        String initialLetter = Fmt.initial(a.name != null && !a.name.isEmpty() ? a.name : a.typeLabel());
        b.tvIcon.setText(initialLetter);
        b.tvIcon.setBackgroundTintList(ColorStateList.valueOf(b.getRoot().getContext().getColor(color)));
        b.tvTitle.setText(a.name);
        b.tvSub.setText(sub);
        b.tvAmount.setText(hideAmounts ? "••••••" : amount);
        b.tvAmountSub.setText(amountSub);
        b.getRoot().setOnClickListener(v -> onClick.onClick(a));
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final ItemRowBinding b;
        VH(ItemRowBinding b) { super(b.getRoot()); this.b = b; }
    }
}

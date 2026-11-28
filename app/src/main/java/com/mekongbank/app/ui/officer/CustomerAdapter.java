package com.mekongbank.app.ui.officer;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.mekongbank.app.R;
import com.mekongbank.app.databinding.ItemRowBinding;
import com.mekongbank.app.model.AppUser;
import com.mekongbank.app.util.Fmt;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CustomerAdapter extends RecyclerView.Adapter<CustomerAdapter.VH> {
    public interface OnClick { void onClick(AppUser u); }

    private final List<AppUser> all = new ArrayList<>();
    private final List<AppUser> shown = new ArrayList<>();
    private final OnClick onClick;

    public CustomerAdapter(OnClick onClick) { this.onClick = onClick; }

    public void set(List<AppUser> list) { all.clear(); all.addAll(list); filter(""); }

    public void filter(String q) {
        String s = q == null ? "" : q.toLowerCase(Locale.ROOT).trim();
        shown.clear();
        for (AppUser u : all) {
            String hay = (String.valueOf(u.fullName) + " " + u.email + " " + u.phone).toLowerCase(Locale.ROOT);
            if (s.isEmpty() || hay.contains(s)) shown.add(u);
        }
        notifyDataSetChanged();
    }

    public int size() { return shown.size(); }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        return new VH(ItemRowBinding.inflate(LayoutInflater.from(p.getContext()), p, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int i) {
        AppUser u = shown.get(i);
        ItemRowBinding b = h.b;
        b.tvIcon.setText(Fmt.initial(u.fullName));
        b.tvIcon.setBackgroundTintList(ColorStateList.valueOf(b.getRoot().getContext().getColor(R.color.green_light)));
        b.tvTitle.setText(u.fullName);
        b.tvSub.setText(u.email);
        b.tvAmount.setText(u.faceEnrolled ? "eKYC ✓" : "No face");
        b.tvAmountSub.setText("");
        b.getRoot().setOnClickListener(v -> onClick.onClick(u));
    }

    @Override public int getItemCount() { return shown.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final ItemRowBinding b;
        VH(ItemRowBinding b) { super(b.getRoot()); this.b = b; }
    }
}

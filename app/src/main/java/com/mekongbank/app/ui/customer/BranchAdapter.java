package com.mekongbank.app.ui.customer;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.mekongbank.app.R;
import com.mekongbank.app.databinding.ItemBranchBinding;
import com.mekongbank.app.model.Branch;

import java.util.List;
import java.util.Locale;

/** Card list of branches. {@code meters} may be null when the user's location is unknown. */
public class BranchAdapter extends RecyclerView.Adapter<BranchAdapter.VH> {
    public interface OnClick { void onClick(Branch b); }

    private final List<Branch> items;
    private final float[] meters;
    private final OnClick onClick;

    public BranchAdapter(List<Branch> items, @Nullable float[] meters, OnClick onClick) {
        this.items = items;
        this.meters = meters;
        this.onClick = onClick;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        return new VH(ItemBranchBinding.inflate(LayoutInflater.from(p.getContext()), p, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int i) {
        Branch br = items.get(i);
        ItemBranchBinding b = h.b;
        boolean nearest = meters != null && i == 0;
        b.tvRank.setText(String.valueOf(i + 1));
        b.tvRank.setBackgroundTintList(ColorStateList.valueOf(b.getRoot().getContext().getColor(nearest ? R.color.green_light : R.color.bg)));
        b.tvName.setText(br.name);
        b.tvAddr.setText(br.address);
        b.tvDist.setText(meters == null ? "–" : String.format(Locale.US, "%.1f km", meters[i] / 1000f));
        b.tvTag.setVisibility(nearest ? View.VISIBLE : View.GONE);
        b.getRoot().setOnClickListener(v -> onClick.onClick(br));
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final ItemBranchBinding b;
        VH(ItemBranchBinding b) { super(b.getRoot()); this.b = b; }
    }
}
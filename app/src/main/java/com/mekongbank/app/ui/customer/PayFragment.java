package com.mekongbank.app.ui.customer;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.mekongbank.app.R;
import com.mekongbank.app.databinding.FragmentPayBinding;
import com.mekongbank.app.databinding.ItemServiceBinding;
import com.mekongbank.app.util.Services;

public class PayFragment extends Fragment {
    private FragmentPayBinding b;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        b = FragmentPayBinding.inflate(i, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        MainActivity host = (MainActivity) requireActivity();
        b.cardSend.setOnClickListener(x -> host.handleAction("transfer"));
        b.cardBranch.setOnClickListener(x -> host.handleAction("branches"));

        b.rvServices.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        b.rvServices.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup p, int t) {
                return new RecyclerView.ViewHolder(ItemServiceBinding.inflate(LayoutInflater.from(p.getContext()), p, false).getRoot()) { };
            }
            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
                Services.Svc svc = Services.ALL[pos];
                ItemServiceBinding ib = ItemServiceBinding.bind(h.itemView);
                ib.tvName.setText(svc.label);
                ib.tvSub.setText(svc.sub);

                int iconRes;
                switch (svc.key) {
                    case "electricity": iconRes = R.drawable.ic_electricity; break;
                    case "water": iconRes = R.drawable.ic_water; break;
                    case "flight": iconRes = R.drawable.ic_flight; break;
                    case "movie": iconRes = R.drawable.ic_movie; break;
                    case "hotel": iconRes = R.drawable.ic_hotel; break;
                    case "shop": iconRes = R.drawable.ic_shopping; break;
                    default: iconRes = R.drawable.ic_mobile; break;
                }
                ib.ivIcon.setImageResource(iconRes);

                h.itemView.setOnClickListener(x -> host.handleAction(svc.key));
            }
            @Override public int getItemCount() { return Services.ALL.length; }
        });
    }

    @Override
    public void onDestroyView() { b = null; super.onDestroyView(); }
}

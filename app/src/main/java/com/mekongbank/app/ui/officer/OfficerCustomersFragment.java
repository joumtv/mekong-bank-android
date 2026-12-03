package com.mekongbank.app.ui.officer;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.mekongbank.app.data.Repo;
import com.mekongbank.app.databinding.FragmentOfficerCustomersBinding;
import com.mekongbank.app.model.AppUser;

import java.util.List;

public class OfficerCustomersFragment extends Fragment {
    private FragmentOfficerCustomersBinding b;
    private CustomerAdapter adapter;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        b = FragmentOfficerCustomersBinding.inflate(i, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        adapter = new CustomerAdapter(u -> startActivity(new Intent(requireContext(), CustomerDetailActivity.class)
                .putExtra(CustomerDetailActivity.EXTRA_UID, u.id)));
        b.rvCustomers.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.rvCustomers.setAdapter(adapter);
        b.fabAdd.setOnClickListener(x -> startActivity(new Intent(requireContext(), CreateCustomerActivity.class)));
        b.etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b2, int c2) {}
            @Override public void onTextChanged(CharSequence c, int a, int b2, int c2) { adapter.filter(c.toString()); toggleEmpty(); }
            @Override public void afterTextChanged(Editable e) {}
        });
        load();
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        Repo.listCustomers(new Repo.Callback<List<AppUser>>() {
            @Override public void onSuccess(List<AppUser> list) {
                if (adapter != null) {
                    adapter.set(list);
                    toggleEmpty();
                }
            }
            @Override public void onError(String m) {}
        });
    }

    private void toggleEmpty() {
        if (b != null) b.tvEmpty.setVisibility(adapter.size() == 0 ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onDestroyView() {
        b = null;
        super.onDestroyView();
    }
}

package com.mekongbank.app.ui.officer;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.mekongbank.app.data.Repo;
import com.mekongbank.app.databinding.FragmentOfficerPoliciesBinding;

public class OfficerPoliciesFragment extends Fragment {
    private FragmentOfficerPoliciesBinding b;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        b = FragmentOfficerPoliciesBinding.inflate(i, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        b.btnApplyRate.setOnClickListener(x -> rateDialog());
        b.btnSeedBranches.setOnClickListener(x -> seed());
    }

    private void rateDialog() {
        EditText et = new EditText(requireContext());
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        et.setHint("Rate, % per year (e.g. 4.5)");
        FrameLayout box = new FrameLayout(requireContext());
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(et);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Savings interest rate")
                .setMessage("Applies to every savings account, following bank policy.")
                .setView(box)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Apply", (d, w) -> {
                    double rate;
                    try { rate = Double.parseDouble(et.getText().toString().trim()); }
                    catch (NumberFormatException e) { Toast.makeText(requireContext(), "Enter a valid rate", Toast.LENGTH_SHORT).show(); return; }
                    if (rate < 0 || rate > 20) { Toast.makeText(requireContext(), "Rate must be between 0 and 20", Toast.LENGTH_SHORT).show(); return; }
                    Repo.applyRateToAllSavings(rate, new Repo.Callback<Integer>() {
                        @Override public void onSuccess(Integer n) { Toast.makeText(requireContext(), "Updated " + n + " savings accounts", Toast.LENGTH_LONG).show(); }
                        @Override public void onError(String m) { Toast.makeText(requireContext(), m, Toast.LENGTH_LONG).show(); }
                    });
                })
                .show();
    }

    private void seed() {
        Repo.seedBranches(new Repo.Callback<Integer>() {
            @Override public void onSuccess(Integer n) { Toast.makeText(requireContext(), n + " branches saved", Toast.LENGTH_SHORT).show(); }
            @Override public void onError(String m) { Toast.makeText(requireContext(), m, Toast.LENGTH_LONG).show(); }
        });
    }

    @Override
    public void onDestroyView() {
        b = null;
        super.onDestroyView();
    }
}

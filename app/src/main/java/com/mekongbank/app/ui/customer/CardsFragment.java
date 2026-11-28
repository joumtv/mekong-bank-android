package com.mekongbank.app.ui.customer;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.firestore.ListenerRegistration;
import com.mekongbank.app.data.Repo;
import com.mekongbank.app.databinding.FragmentCardsBinding;
import com.mekongbank.app.databinding.SheetCardControlsBinding;
import com.mekongbank.app.databinding.SheetCardDetailsBinding;
import com.mekongbank.app.model.Account;
import com.mekongbank.app.ui.common.AccountAdapter;
import com.mekongbank.app.util.Fmt;
import com.mekongbank.app.util.Session;

import java.util.ArrayList;
import java.util.List;

public class CardsFragment extends Fragment {
    private FragmentCardsBinding b;
    private ListenerRegistration regAccounts;
    private AccountAdapter accountAdapter;
    private List<Account> accounts = new ArrayList<>();
    private String primaryLast4 = "4812";
    private String primaryAccountId = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        b = FragmentCardsBinding.inflate(i, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        String name = Session.user == null ? "MINH TRAN" : Session.user.fullName;
        b.tvCardHolder.setText(name.toUpperCase());

        accountAdapter = new AccountAdapter(a -> startActivity(new Intent(requireContext(), AccountDetailActivity.class)
                .putExtra(AccountDetailActivity.EXTRA_ID, a.id)));
        b.rvAccounts.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.rvAccounts.setAdapter(accountAdapter);

        b.btnViewCardDetails.setOnClickListener(x -> showCardDetailsSheet());
        b.btnCardControls.setOnClickListener(x -> showCardControlsSheet());

        String uid = Repo.uid();
        if (uid != null) {
            regAccounts = Repo.listenAccounts(uid, list -> {
                accounts = list;
                accountAdapter.set(list);
                updateCardDisplay();
            });
        }
    }

    private void updateCardDisplay() {
        primaryAccountId = "";
        for (Account a : accounts) {
            if (Account.CHECKING.equals(a.type) && a.id != null) {
                primaryAccountId = a.id;
                Session.primaryAccountId = a.id;
                break;
            }
        }
        if (primaryAccountId.isEmpty() && !accounts.isEmpty() && accounts.get(0).id != null) {
            primaryAccountId = accounts.get(0).id;
            Session.primaryAccountId = primaryAccountId;
        }
        if (!primaryAccountId.isEmpty() && primaryAccountId.length() >= 4) {
            primaryLast4 = primaryAccountId.substring(primaryAccountId.length() - 4);
        }
        b.tvCardNumber.setText("••••   ••••   ••••   " + primaryLast4);
    }

    private void showCardDetailsSheet() {
        SheetCardDetailsBinding sb = SheetCardDetailsBinding.inflate(getLayoutInflater());
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        dialog.setContentView(sb.getRoot());

        String fullCardNum = "4812 9012 3456 " + primaryLast4;
        String holderName = Session.user == null ? "MINH TRAN" : Session.user.fullName.toUpperCase();
        String accNumToDisplay = Session.primaryAccountId != null && !Session.primaryAccountId.isEmpty() ? Session.primaryAccountId : (!primaryAccountId.isEmpty() ? primaryAccountId : "3920685817");

        sb.tvFullAccountNumber.setText(accNumToDisplay);
        sb.tvFullCardNumber.setText(fullCardNum);
        sb.tvExpiry.setText("12/28");
        sb.tvCvv.setText("888");
        sb.tvHolder.setText(holderName);

        sb.btnCopyAccount.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("Account Number", accNumToDisplay));
                Toast.makeText(requireContext(), "Account number copied", Toast.LENGTH_SHORT).show();
            }
        });

        sb.btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("Card Number", fullCardNum.replace(" ", "")));
                Toast.makeText(requireContext(), "Card number copied", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }

    private void showCardControlsSheet() {
        SheetCardControlsBinding sb = SheetCardControlsBinding.inflate(getLayoutInflater());
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        dialog.setContentView(sb.getRoot());

        sb.switchFreeze.setOnCheckedChangeListener((vw, isChecked) ->
                Toast.makeText(requireContext(), isChecked ? "Card frozen" : "Card active", Toast.LENGTH_SHORT).show());

        sb.switchOnline.setOnCheckedChangeListener((vw, isChecked) ->
                Toast.makeText(requireContext(), isChecked ? "Online payments enabled" : "Online payments disabled", Toast.LENGTH_SHORT).show());

        sb.switchNfc.setOnCheckedChangeListener((vw, isChecked) ->
                Toast.makeText(requireContext(), isChecked ? "Contactless enabled" : "Contactless disabled", Toast.LENGTH_SHORT).show());

        dialog.show();
    }

    @Override
    public void onDestroyView() {
        if (regAccounts != null) regAccounts.remove();
        b = null;
        super.onDestroyView();
    }
}

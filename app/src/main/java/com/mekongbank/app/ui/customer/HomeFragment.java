package com.mekongbank.app.ui.customer;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.MediaStore;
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
import com.mekongbank.app.databinding.DialogMyQrBinding;
import com.mekongbank.app.databinding.DialogTransferSuccessBinding;
import com.mekongbank.app.databinding.FragmentHomeBinding;
import com.mekongbank.app.model.Account;
import com.mekongbank.app.model.AppUser;
import com.mekongbank.app.model.Txn;
import com.mekongbank.app.ui.common.AccountAdapter;
import com.mekongbank.app.ui.common.Dialogs;
import com.mekongbank.app.ui.common.TxnAdapter;
import com.mekongbank.app.util.Fmt;
import com.mekongbank.app.util.QrUtil;
import com.mekongbank.app.util.Session;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {
    private FragmentHomeBinding b;
    private ListenerRegistration regAccounts, regTxns;
    private List<Account> accounts = new ArrayList<>();
    private boolean hidden;
    private AccountAdapter accountAdapter;
    private final TxnAdapter txnAdapter = new TxnAdapter(this::showTxnDetails);
    private String primaryAccountId = "";

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        b = FragmentHomeBinding.inflate(i, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        Calendar cal = Calendar.getInstance();
        b.tvDateHeader.setText(new SimpleDateFormat("EEEE, MMMM d", Locale.US).format(cal.getTime()));

        int hour = cal.get(Calendar.HOUR_OF_DAY);
        String greetingPrefix = hour < 12 ? "Good morning" : (hour < 18 ? "Good afternoon" : "Good evening");
        String name = Session.user == null ? "" : Fmt.firstName(Session.user.fullName);
        b.tvGreeting.setText(greetingPrefix + (name.isEmpty() ? "" : ", " + name));

        AppUser u = Session.user;
        b.badgeVerified.setVisibility(View.VISIBLE);
        b.tvVerified.setText(u != null && u.faceEnrolled ? "Verified" : "Unverified");

        accountAdapter = new AccountAdapter(a -> startActivity(new Intent(requireContext(), AccountDetailActivity.class)
                .putExtra(AccountDetailActivity.EXTRA_ID, a.id)));
        b.rvAccounts.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.rvAccounts.setAdapter(accountAdapter);
        b.rvTxns.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.rvTxns.setAdapter(txnAdapter);

        b.btnTransferAction.setOnClickListener(x -> ((MainActivity) requireActivity()).handleAction("transfer"));
        b.btnScanAction.setOnClickListener(x -> startActivity(new Intent(requireContext(), ScanQrActivity.class)));
        b.btnAddMoneyAction.setOnClickListener(x -> quickMoney(true));
        b.btnMoreAction.setOnClickListener(x -> ((MainActivity) requireActivity()).handleAction("pay"));

        b.tvSeeAll.setOnClickListener(x -> ((MainActivity) requireActivity()).handleAction("history"));
        b.tvHide.setOnClickListener(x -> { hidden = !hidden; refreshBalance(); accountAdapter.setHideAmounts(hidden); });

        String uid = Repo.uid();
        regAccounts = Repo.listenAccounts(uid, list -> { accounts = list; accountAdapter.set(list); refreshBalance(); });
        regTxns = Repo.listenTxns(uid, list -> txnAdapter.set(list.subList(0, Math.min(5, list.size()))));
    }

    private void showMyQrDialog() {
        if (!isAdded()) return;
        DialogMyQrBinding sb = DialogMyQrBinding.inflate(getLayoutInflater());
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        dialog.setContentView(sb.getRoot());

        String name = Session.user == null ? "MEKONG BANK USER" : Session.user.fullName.toUpperCase(Locale.ROOT);
        String accNum = primaryAccountId.isEmpty() ? "3920685817" : primaryAccountId;

        sb.tvHolderName.setText(name);
        sb.tvAccountNumber.setText("Account: " + accNum);
        sb.tvBranchName.setText("MekongBank - Chi nhánh TP.HCM - Hội Sở");

        Bitmap qrBmp = QrUtil.generateQr(QrUtil.encodePayload(accNum, name), 500);
        if (qrBmp != null) {
            sb.ivQrCode.setImageBitmap(qrBmp);
        }

        sb.btnCopyAcc.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("Account Number", accNum));
                Toast.makeText(requireContext(), "Account number copied", Toast.LENGTH_SHORT).show();
            }
        });

        sb.btnDownload.setOnClickListener(v -> {
            Bitmap cardBmp = QrUtil.captureView(sb.cardQr);
            if (cardBmp != null) {
                try {
                    MediaStore.Images.Media.insertImage(
                            requireContext().getContentResolver(),
                            cardBmp,
                            "MekongBank_VietQR_" + accNum,
                            "Mekong Bank Account VietQR Card"
                    );
                    Toast.makeText(requireContext(), "Full VietQR card saved to gallery!", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(requireContext(), "Failed to save VietQR card", Toast.LENGTH_SHORT).show();
                }
            }
        });

        sb.btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void showTxnDetails(Txn t) {
        if (!isAdded()) return;
        DialogTransferSuccessBinding sb = DialogTransferSuccessBinding.inflate(getLayoutInflater());
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        dialog.setContentView(sb.getRoot());

        boolean in = t.amount >= 0;
        String formattedAmt = Fmt.vnd(Math.abs(t.amount)).replace("₫", "VND");
        sb.tvAmount.setText((in ? "+ " : "− ") + formattedAmt);
        sb.tvTimestamp.setText(Fmt.dateTime(t.timestamp));

        sb.tvRecipient.setText(t.counterparty != null && !t.counterparty.isEmpty() ? t.counterparty.toUpperCase(Locale.ROOT) : (t.title != null ? t.title.toUpperCase(Locale.ROOT) : "TRANSACTION"));
        String bank = t.bank != null && !t.bank.isEmpty() ? t.bank : "Mekong Bank";
        sb.tvBankInfo.setText((t.accountId != null ? t.accountId : "••••4812") + " • " + bank);

        sb.tvCategory.setText(t.category != null && !t.category.isEmpty() ? t.category : "Other");
        sb.tvRemark.setText(t.note != null && !t.note.isEmpty() ? t.note : (t.title != null ? t.title : "Transfer payment"));
        sb.tvTxnNumber.setText(Long.toHexString(Math.abs(t.hashCode())).toUpperCase(Locale.US) + "ICBVC2T7V");

        sb.btnDone.setText("Close");
        sb.btnDone.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private Account checking() {
        for (Account a : accounts) if (Account.CHECKING.equals(a.type)) return a;
        return null;
    }

    private void quickMoney(boolean deposit) {
        Account c = checking();
        if (c == null) { Toast.makeText(requireContext(), "No checking account yet", Toast.LENGTH_SHORT).show(); return; }
        Dialogs.moneyDialog(requireActivity(), c, deposit);
    }

    private void refreshBalance() {
        long total = 0;
        primaryAccountId = "";
        for (Account a : accounts) {
            if (!Account.MORTGAGE.equals(a.type)) total += a.balance;
            if (Account.CHECKING.equals(a.type) && primaryAccountId.isEmpty()) {
                primaryAccountId = a.id;
                Session.primaryAccountId = a.id;
            }
        }
        if (primaryAccountId.isEmpty() && !accounts.isEmpty()) {
            primaryAccountId = accounts.get(0).id;
            Session.primaryAccountId = primaryAccountId;
        }
        b.tvBalance.setText(hidden ? "••••••••" : Fmt.vnd(total));
        b.tvHide.setText(hidden ? "Show" : "Hide");

        String last4 = primaryAccountId.length() >= 4 ? primaryAccountId.substring(primaryAccountId.length() - 4) : primaryAccountId;
        b.tvPrimaryAccountLabel.setText("● Mekong Bank Everyday -- " + (last4.isEmpty() ? "4812" : last4));
    }

    @Override
    public void onDestroyView() {
        if (regAccounts != null) regAccounts.remove();
        if (regTxns != null) regTxns.remove();
        b = null;
        super.onDestroyView();
    }
}

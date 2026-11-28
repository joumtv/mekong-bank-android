package com.mekongbank.app.ui.customer;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.firebase.firestore.ListenerRegistration;
import com.mekongbank.app.Config;
import com.mekongbank.app.R;
import com.mekongbank.app.data.Repo;
import com.mekongbank.app.databinding.ActivityTransferBinding;
import com.mekongbank.app.databinding.SheetReviewTransferBinding;
import com.mekongbank.app.model.Account;
import com.mekongbank.app.model.AppUser;
import com.mekongbank.app.model.PendingTxn;
import com.mekongbank.app.ui.common.OtpActivity;
import com.mekongbank.app.util.Fmt;
import com.mekongbank.app.util.Session;

import java.util.Locale;

/** Transfer to the same bank (account looked up in Firestore) or another bank. */
public class TransferActivity extends AppCompatActivity {
    public static final String EXTRA_ACCOUNT = "prefill_account";

    private ActivityTransferBinding b;
    private ListenerRegistration reg;
    private Account source;
    private boolean sameBank = true;
    private String lookedUpName = "";

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        b = ActivityTransferBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        b.tilAccount.setHelperTextEnabled(true);
        b.tilAmount.setHelperTextEnabled(true);

        b.toggle.check(R.id.btnSame);
        b.tilBank.setVisibility(View.GONE);
        b.tilName.setVisibility(View.GONE);
        b.toggle.addOnButtonCheckedListener((g, id, checked) -> {
            if (!checked) return;
            sameBank = id == R.id.btnSame;
            b.tilBank.setVisibility(sameBank ? View.GONE : View.VISIBLE);
            b.tilName.setVisibility(sameBank ? View.GONE : View.VISIBLE);
            if (sameBank) lookupAccountName();
            else b.tilAccount.setHelperText(null);
        });
        b.acBank.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, Config.BANKS));
        b.acCategory.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, new String[]{"Food & drink", "Transport", "Shopping", "Bills & home", "Other"}));
        b.acCategory.setText("Food & drink", false);

        String username = Session.user != null && Session.user.fullName != null ? Fmt.firstName(Session.user.fullName).toLowerCase(Locale.ROOT) : "minh";
        b.etNote.setText(username + "_transfers");

        updateQuickAmountChips(0);

        b.etAccount.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b2, int c2) {}
            @Override public void onTextChanged(CharSequence c, int a, int b2, int c2) {
                if (sameBank) lookupAccountName();
            }
            @Override public void afterTextChanged(Editable e) {}
        });

        b.etAmount.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b2, int c2) {}
            @Override public void onTextChanged(CharSequence c, int a, int b2, int c2) {
                long val = Fmt.parse(c.toString());
                if (val > 0) {
                    long displayVal = val < 1000 ? val * 1000 : val;
                    String spelled = Fmt.spellVnd(displayVal);
                    b.tilAmount.setHelperText(spelled.substring(0, 1).toUpperCase(Locale.ROOT) + spelled.substring(1));
                    updateQuickAmountChips(displayVal);
                } else {
                    b.tilAmount.setHelperText(null);
                    updateQuickAmountChips(0);
                }
            }
            @Override public void afterTextChanged(Editable e) {}
        });

        reg = Repo.listenAccounts(Repo.uid(), list -> {
            for (Account a : list) if (Account.CHECKING.equals(a.type)) { source = a; break; }
            if (source != null) b.tvAvailable.setText("From " + source.name + " · available " + Fmt.vnd(source.balance));
        });

        String prefilled = getIntent().getStringExtra(EXTRA_ACCOUNT);
        if (prefilled != null && !prefilled.isEmpty()) {
            b.etAccount.setText(prefilled);
            lookupAccountName();
        }

        b.btnContinue.setOnClickListener(v -> submit());
    }

    private void updateQuickAmountChips(long base) {
        b.chipsAmount.removeAllViews();
        long[] amounts;
        if (base <= 0) {
            amounts = new long[]{50_000, 100_000, 200_000, 500_000, 1_000_000};
        } else {
            amounts = new long[]{
                    base,
                    base * 10,
                    base * 100,
                    base * 1000,
                    base * 10000
            };
        }
        for (long amt : amounts) {
            Chip c = new Chip(this);
            c.setText(Fmt.vnd(amt));
            c.setChipBackgroundColorResource(R.color.green_light);
            c.setTextColor(getColor(R.color.green_dark));
            c.setOnClickListener(v -> b.etAmount.setText(String.valueOf(amt)));
            b.chipsAmount.addView(c);
        }
    }

    private void lookupAccountName() {
        String number = String.valueOf(b.etAccount.getText()).trim();
        if (number.length() < 6) {
            lookedUpName = "";
            b.tilAccount.setHelperText(null);
            return;
        }
        if (source != null && number.equals(source.id)) {
            b.tilAccount.setError("You cannot transfer to yourself");
            lookedUpName = "";
            return;
        }
        Repo.getAccount(number, new Repo.Callback<Account>() {
            @Override public void onSuccess(Account acc) {
                if (Account.MORTGAGE.equals(acc.type)) {
                    b.tilAccount.setError("Mortgage accounts cannot receive transfers");
                    lookedUpName = "";
                    return;
                }
                Repo.getUser(acc.ownerUid, new Repo.Callback<AppUser>() {
                    @Override public void onSuccess(AppUser u) {
                        lookedUpName = u.fullName;
                        b.tilAccount.setError(null);
                        b.tilAccount.setHelperText("Recipient: " + u.fullName);
                    }
                    @Override public void onError(String m) {
                        lookedUpName = "";
                        b.tilAccount.setHelperText(null);
                    }
                });
            }
            @Override public void onError(String m) {
                lookedUpName = "";
                b.tilAccount.setHelperText(null);
            }
        });
    }

    private void submit() {
        b.tilAccount.setError(null); b.tilAmount.setError(null); b.tilBank.setError(null); b.tilName.setError(null);
        if (source == null) { b.tilAmount.setError("Your checking account is still loading"); return; }

        String number = String.valueOf(b.etAccount.getText()).trim();
        long rawAmount = Fmt.parse(b.etAmount.getText());
        long amount = rawAmount < 1000 ? rawAmount * 1000 : rawAmount;

        String note = String.valueOf(b.etNote.getText()).trim();
        String bank = String.valueOf(b.acBank.getText()).trim();
        String name = sameBank ? lookedUpName : String.valueOf(b.etName.getText()).trim();

        boolean ok = true;
        if (!number.matches("\\d{6,16}")) { b.tilAccount.setError("Enter a valid account number (6-16 digits)"); ok = false; }
        if (sameBank && name.isEmpty()) { b.tilAccount.setError("Recipient account not found"); ok = false; }
        if (amount < Config.MIN_AMOUNT) { b.tilAmount.setError("Minimum amount is " + Fmt.vnd(Config.MIN_AMOUNT)); ok = false; }
        else if (amount > source.balance) { b.tilAmount.setError("Insufficient balance"); ok = false; }
        if (!sameBank) {
            if (bank.isEmpty()) { b.tilBank.setError("Choose the receiving bank"); ok = false; }
            if (name.isEmpty()) { b.tilName.setError("Enter the recipient name"); ok = false; }
        }
        if (!ok) return;

        busy(true);
        if (sameBank) {
            if (number.equals(source.id)) { busy(false); b.tilAccount.setError("You cannot transfer to yourself"); return; }
            Repo.getAccount(number, new Repo.Callback<Account>() {
                @Override public void onSuccess(Account acc) {
                    if (Account.MORTGAGE.equals(acc.type)) { busy(false); b.tilAccount.setError("This account cannot receive transfers"); return; }
                    Repo.getUser(acc.ownerUid, new Repo.Callback<AppUser>() {
                        @Override public void onSuccess(AppUser u) { busy(false); review(acc.id, u.fullName, "Mekong Bank", amount, note); }
                        @Override public void onError(String m) { busy(false); b.tilAccount.setError(m); }
                    });
                }
                @Override public void onError(String m) { busy(false); b.tilAccount.setError("Recipient account not found"); }
            });
        } else {
            busy(false);
            review(number, name, bank, amount, note);
        }
    }

    private void review(String toAccount, String toName, String bank, long amount, String note) {
        SheetReviewTransferBinding sb = SheetReviewTransferBinding.inflate(getLayoutInflater());
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        dialog.setContentView(sb.getRoot());

        sb.tvReviewName.setText(toName);
        sb.tvReviewBank.setText(bank);
        sb.tvReviewAccount.setText(toAccount);
        sb.tvReviewAmount.setText(Fmt.vnd(amount));

        if (!note.isEmpty()) {
            sb.groupNote.setVisibility(View.VISIBLE);
            sb.tvReviewNote.setText(note);
        } else {
            sb.groupNote.setVisibility(View.GONE);
        }

        sb.btnConfirm.setOnClickListener(v -> {
            dialog.dismiss();
            PendingTxn p = new PendingTxn(sameBank ? PendingTxn.TRANSFER_SAME : PendingTxn.TRANSFER_OTHER, source.id, amount);
            p.toAccountId = sameBank ? toAccount : null;
            p.toName = toName;
            p.bank = bank;
            p.note = note;
            p.category = String.valueOf(b.acCategory.getText()).trim();
            if (p.category.isEmpty()) p.category = "Other";
            p.senderName = Session.user == null ? "" : Session.user.fullName;
            startActivity(new Intent(this, OtpActivity.class).putExtra(OtpActivity.EXTRA_PENDING, p));
        });

        sb.btnEdit.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void busy(boolean on) {
        b.progress.setVisibility(on ? View.VISIBLE : View.GONE);
        b.btnContinue.setEnabled(!on);
    }

    @Override
    protected void onDestroy() {
        if (reg != null) reg.remove();
        super.onDestroy();
    }
}

package com.mekongbank.app.ui.officer;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.ListenerRegistration;
import com.mekongbank.app.R;
import com.mekongbank.app.data.Repo;
import com.mekongbank.app.databinding.ActivityCustomerDetailBinding;
import com.mekongbank.app.databinding.DialogAddAccountBinding;
import com.mekongbank.app.databinding.SheetOfficerAccountDetailBinding;
import com.mekongbank.app.model.Account;
import com.mekongbank.app.model.AppUser;
import com.mekongbank.app.ui.common.AccountAdapter;
import com.mekongbank.app.ui.common.Dialogs;
import com.mekongbank.app.ui.common.EkycActivity;
import com.mekongbank.app.util.Fmt;

/** Officer view of one customer: edit data, register face (eKYC), manage accounts and savings rates. */
public class CustomerDetailActivity extends AppCompatActivity {
    public static final String EXTRA_UID = "uid";

    private ActivityCustomerDetailBinding b;
    private String uid;
    private ListenerRegistration reg;
    private AccountAdapter adapter;

    private final ActivityResultLauncher<Intent> faceLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), r -> { if (r.getResultCode() == RESULT_OK) load(); });

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        b = ActivityCustomerDetailBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        uid = getIntent().getStringExtra(EXTRA_UID);

        adapter = new AccountAdapter(this::onAccountClick);
        b.rvAccounts.setLayoutManager(new LinearLayoutManager(this));
        b.rvAccounts.setAdapter(adapter);

        b.btnFace.setOnClickListener(v -> faceLauncher.launch(new Intent(this, EkycActivity.class)
                .putExtra(EkycActivity.EXTRA_MODE, EkycActivity.ENROLL)
                .putExtra(EkycActivity.EXTRA_UID, uid)));
        b.btnSave.setOnClickListener(v -> save());
        b.btnAddAccount.setOnClickListener(v -> addAccountDialog());

        load();
        reg = Repo.listenAccounts(uid, list -> adapter.set(list));
    }

    private void load() {
        Repo.getUser(uid, new Repo.Callback<AppUser>() {
            @Override public void onSuccess(AppUser u) {
                b.tvTitle.setText(u.fullName);
                b.etEmail.setText(u.email);
                b.etName.setText(u.fullName);
                b.etPhone.setText(u.phone);
                b.tvFace.setText(u.faceEnrolled ? "✓ Face registered (eKYC)" : "Face not registered yet");

                if (u.locked) {
                    b.btnToggleUserLock.setText("Account Locked (Cannot Login)");
                    b.btnToggleUserLock.setTextColor(getColor(android.R.color.white));
                    b.btnToggleUserLock.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(android.R.color.holo_red_dark)));
                } else {
                    b.btnToggleUserLock.setText("Active (Tap to Lock Account)");
                    b.btnToggleUserLock.setTextColor(getColor(R.color.green_dark));
                    b.btnToggleUserLock.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(R.color.green_light)));
                }

                b.btnToggleUserLock.setOnClickListener(v -> Repo.updateUserLock(uid, !u.locked, new Repo.Callback<Void>() {
                    @Override public void onSuccess(Void r) {
                        Toast.makeText(CustomerDetailActivity.this, u.locked ? "Account login unlocked" : "Account locked (login disabled)", Toast.LENGTH_SHORT).show();
                        load();
                    }
                    @Override public void onError(String m) {
                        Toast.makeText(CustomerDetailActivity.this, m, Toast.LENGTH_LONG).show();
                    }
                }));
            }
            @Override public void onError(String m) { Toast.makeText(CustomerDetailActivity.this, m, Toast.LENGTH_LONG).show(); }
        });
    }

    private void save() {
        String name = String.valueOf(b.etName.getText()).trim();
        String phone = String.valueOf(b.etPhone.getText()).trim();
        String email = String.valueOf(b.etEmail.getText()).trim();
        if (name.isEmpty() || !phone.matches("0\\d{9}")) {
            Toast.makeText(this, "Enter a name and a 10-digit phone number", Toast.LENGTH_SHORT).show();
            return;
        }
        Repo.updateProfile(uid, name, phone, email, new Repo.Callback<Void>() {
            @Override public void onSuccess(Void r) { b.tvTitle.setText(name); Toast.makeText(CustomerDetailActivity.this, "Saved", Toast.LENGTH_SHORT).show(); }
            @Override public void onError(String m) { Toast.makeText(CustomerDetailActivity.this, m, Toast.LENGTH_LONG).show(); }
        });
    }

    private void onAccountClick(Account a) {
        SheetOfficerAccountDetailBinding sb = SheetOfficerAccountDetailBinding.inflate(getLayoutInflater());
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        dialog.setContentView(sb.getRoot());

        sb.tvAccName.setText(a.name);
        sb.tvAccNumber.setText("4812 9012 3456 " + (a.id != null && a.id.length() >= 4 ? a.id.substring(a.id.length() - 4) : "4812"));
        sb.tvAccType.setText(a.typeLabel());
        sb.tvAccBalance.setText(Fmt.vnd(a.balance));

        sb.btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("Account Number", a.id));
                Toast.makeText(this, "Account number copied", Toast.LENGTH_SHORT).show();
            }
        });

        sb.tvAccountStatus.setText(a.locked ? "Locked / Frozen" : "Active");
        sb.tvAccountStatus.setTextColor(getColor(a.locked ? android.R.color.holo_red_dark : R.color.green_dark));
        sb.layoutAccountStatus.setOnClickListener(v -> {
            dialog.dismiss();
            Repo.updateAccountLock(a.id, !a.locked, new Repo.Callback<Void>() {
                @Override public void onSuccess(Void r) { Toast.makeText(CustomerDetailActivity.this, "Account status updated", Toast.LENGTH_SHORT).show(); }
                @Override public void onError(String m) { Toast.makeText(CustomerDetailActivity.this, m, Toast.LENGTH_LONG).show(); }
            });
        });

        if (Account.SAVING.equals(a.type)) {
            sb.groupExtra.setVisibility(View.VISIBLE);
            sb.tvExtraLabel.setText("INTEREST RATE & MONTHLY PROFIT");
            sb.tvExtraValue.setText(a.interestRate + "% p.a. · " + Fmt.vnd(a.monthlyProfit()) + " / mo");
            sb.btnEditRate.setVisibility(View.VISIBLE);
            sb.groupTeller.setVisibility(View.VISIBLE);
            sb.btnEditRate.setOnClickListener(v -> {
                dialog.dismiss();
                showEditRateDialog(a);
            });
        } else if (Account.MORTGAGE.equals(a.type)) {
            sb.groupExtra.setVisibility(View.VISIBLE);
            sb.tvExtraLabel.setText("MORTGAGE INSTALLMENT & TERM");
            sb.tvExtraValue.setText(Fmt.vnd(a.installment()) + " " + a.frequencyLabel() + " · " + a.loanTermMonths + " mos");
            sb.btnEditRate.setVisibility(View.GONE);
            sb.groupTeller.setVisibility(View.GONE);
        } else {
            sb.groupExtra.setVisibility(View.GONE);
            sb.btnEditRate.setVisibility(View.GONE);
            sb.groupTeller.setVisibility(View.VISIBLE);
        }

        sb.btnOfficerDeposit.setOnClickListener(v -> {
            dialog.dismiss();
            Dialogs.officerCashDialog(this, a, true);
        });
        sb.btnOfficerWithdraw.setOnClickListener(v -> {
            dialog.dismiss();
            Dialogs.officerCashDialog(this, a, false);
        });

        sb.btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void showEditRateDialog(Account a) {
        EditText et = new EditText(this);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        et.setText(String.valueOf(a.interestRate));
        FrameLayout box = new FrameLayout(this);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(et);
        new MaterialAlertDialogBuilder(this)
                .setTitle("Interest rate for " + a.name)
                .setMessage("% per year")
                .setView(box)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d, w) -> {
                    double rate;
                    try { rate = Double.parseDouble(et.getText().toString().trim()); }
                    catch (NumberFormatException e) { Toast.makeText(this, "Invalid rate", Toast.LENGTH_SHORT).show(); return; }
                    if (rate < 0 || rate > 20) { Toast.makeText(this, "Rate must be between 0 and 20", Toast.LENGTH_SHORT).show(); return; }
                    Repo.updateSavingRate(a.id, rate, new Repo.Callback<Void>() {
                        @Override public void onSuccess(Void r) { Toast.makeText(CustomerDetailActivity.this, "Rate updated", Toast.LENGTH_SHORT).show(); }
                        @Override public void onError(String m) { Toast.makeText(CustomerDetailActivity.this, m, Toast.LENGTH_LONG).show(); }
                    });
                })
                .show();
    }

    private void addAccountDialog() {
        DialogAddAccountBinding d = DialogAddAccountBinding.inflate(getLayoutInflater());
        String[] types = {Account.CHECKING, Account.SAVING, Account.MORTGAGE};
        String[] freqs = {"monthly", "biweekly"};
        d.spType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, types));
        d.spFreq.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, freqs));
        d.spType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                String t = types[pos];
                d.groupSaving.setVisibility(Account.SAVING.equals(t) ? View.VISIBLE : View.GONE);
                d.groupLoan.setVisibility(Account.MORTGAGE.equals(t) ? View.VISIBLE : View.GONE);
                d.tilBalance.setVisibility(Account.MORTGAGE.equals(t) ? View.GONE : View.VISIBLE);
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Add account")
                .setView(d.getRoot())
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Create", null)
                .create();
        dialog.setOnShowListener(x -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String type = types[d.spType.getSelectedItemPosition()];
            String name = String.valueOf(d.etAccName.getText()).trim();
            if (name.isEmpty()) { Toast.makeText(this, "Enter an account name", Toast.LENGTH_SHORT).show(); return; }
            Account a = Repo.newAccount(uid, type, name);
            try {
                if (Account.SAVING.equals(type)) {
                    a.balance = Fmt.parse(d.etBalance.getText());
                    a.interestRate = Double.parseDouble(String.valueOf(d.etSaveRate.getText()).trim());
                    if (a.interestRate < 0 || a.interestRate > 20) throw new NumberFormatException();
                } else if (Account.MORTGAGE.equals(type)) {
                    a.loanPrincipal = Fmt.parse(d.etPrincipal.getText());
                    a.balance = a.loanPrincipal;
                    a.loanRate = Double.parseDouble(String.valueOf(d.etLoanRate.getText()).trim());
                    a.loanTermMonths = (int) Fmt.parse(d.etTerm.getText());
                    a.payFrequency = freqs[d.spFreq.getSelectedItemPosition()];
                    a.nextPaymentDate = Account.nextDue(System.currentTimeMillis(), a.payFrequency);
                    if (a.loanPrincipal <= 0 || a.loanTermMonths <= 0 || a.loanRate < 0 || a.loanRate > 40) throw new NumberFormatException();
                } else {
                    a.balance = Fmt.parse(d.etBalance.getText());
                }
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Please check the numbers you entered", Toast.LENGTH_SHORT).show();
                return;
            }
            Repo.saveAccount(a, new Repo.Callback<Void>() {
                @Override public void onSuccess(Void r) { dialog.dismiss(); Toast.makeText(CustomerDetailActivity.this, "Account " + a.id + " created", Toast.LENGTH_SHORT).show(); }
                @Override public void onError(String m) { Toast.makeText(CustomerDetailActivity.this, m, Toast.LENGTH_LONG).show(); }
            });
        }));
        dialog.show();
    }

    @Override
    protected void onDestroy() {
        @SuppressWarnings("unused")
        int unused = 0;
        if (reg != null) reg.remove();
        super.onDestroy();
    }
}

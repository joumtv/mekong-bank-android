package com.mekongbank.app.ui.customer;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.firestore.ListenerRegistration;
import com.mekongbank.app.R;
import com.mekongbank.app.data.Repo;
import com.mekongbank.app.databinding.ActivityHistoryBinding;
import com.mekongbank.app.databinding.DialogCustomFilterBinding;
import com.mekongbank.app.databinding.DialogTransferSuccessBinding;
import com.mekongbank.app.model.Account;
import com.mekongbank.app.model.Txn;
import com.mekongbank.app.ui.common.TxnHistoryAdapter;
import com.mekongbank.app.util.Fmt;
import com.mekongbank.app.util.Session;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** Transaction history for payment account with 2 weeks, 1 month, and custom search & filter dialog. */
public class HistoryActivity extends AppCompatActivity {
    public static final String EXTRA_ACCOUNT = "accountId";

    private ActivityHistoryBinding b;
    private ListenerRegistration regTxns, regAccounts;
    private final TxnHistoryAdapter adapter = new TxnHistoryAdapter(this::showTxnDetails);
    private List<Txn> all = new ArrayList<>();
    private String accountFilter;
    private long customStartTime = System.currentTimeMillis() - 30L * 24 * 3600 * 1000;
    private long customEndTime = System.currentTimeMillis();
    private int filterMode = 0; // 0 = 2 weeks, 1 = 1 month, 2 = custom
    private String searchQuery = "";
    private int typeFilter = 0; // 0 = All, 1 = Money in, 2 = Money out
    private long totalAccountBalance = 0;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        b = ActivityHistoryBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        accountFilter = getIntent().getStringExtra(EXTRA_ACCOUNT);

        updateHeader();
        b.rvTxns.setLayoutManager(new LinearLayoutManager(this));
        b.rvTxns.setAdapter(adapter);

        b.chipGroupFilter.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chip2Weeks) {
                filterMode = 0;
                searchQuery = "";
                typeFilter = 0;
                filterAndRender();
            } else if (checkedId == R.id.chip1Month) {
                filterMode = 1;
                searchQuery = "";
                typeFilter = 0;
                filterAndRender();
            } else if (checkedId == R.id.chipCustom) {
                filterMode = 2;
                showCustomFilterDialog();
            }
        });

        String uid = Repo.uid();
        if (uid != null) {
            regAccounts = Repo.listenAccounts(uid, list -> {
                totalAccountBalance = 0;
                for (Account a : list) {
                    if (accountFilter == null || accountFilter.equals(a.id)) {
                        totalAccountBalance += a.balance;
                    }
                }
                filterAndRender();
            });
            regTxns = Repo.listenTxns(uid, list -> {
                all = list;
                filterAndRender();
            });
        }
    }

    private void showCustomFilterDialog() {
        DialogCustomFilterBinding sb = DialogCustomFilterBinding.inflate(getLayoutInflater());
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        dialog.setContentView(sb.getRoot());

        sb.etSearch.setText(searchQuery);
        if (typeFilter == 1) sb.chipTypeIn.setChecked(true);
        else if (typeFilter == 2) sb.chipTypeOut.setChecked(true);
        else sb.chipTypeAll.setChecked(true);

        sb.tvDateRange.setText(Fmt.date(customStartTime) + " - " + Fmt.date(customEndTime));

        sb.cardDateRange.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(this, (view, startYear, startMonth, startDay) -> {
                Calendar startCal = Calendar.getInstance();
                startCal.set(startYear, startMonth, startDay, 0, 0, 0);
                long tempStart = startCal.getTimeInMillis();

                new DatePickerDialog(this, (v2, endYear, endMonth, endDay) -> {
                    Calendar endCal = Calendar.getInstance();
                    endCal.set(endYear, endMonth, endDay, 23, 59, 59);
                    long tempEnd = endCal.getTimeInMillis();

                    if (tempEnd < tempStart) {
                        Toast.makeText(this, "'To' date cannot be earlier than 'From' date", Toast.LENGTH_LONG).show();
                        return;
                    }

                    customStartTime = tempStart;
                    customEndTime = tempEnd;
                    sb.tvDateRange.setText(Fmt.date(customStartTime) + " - " + Fmt.date(customEndTime));
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();

            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        sb.btnApply.setOnClickListener(v -> {
            searchQuery = String.valueOf(sb.etSearch.getText()).trim();
            if (sb.chipTypeIn.isChecked()) typeFilter = 1;
            else if (sb.chipTypeOut.isChecked()) typeFilter = 2;
            else typeFilter = 0;

            dialog.dismiss();
            filterMode = 2;
            filterAndRender();
        });

        sb.btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void showTxnDetails(Txn t) {
        DialogTransferSuccessBinding sb = DialogTransferSuccessBinding.inflate(getLayoutInflater());
        BottomSheetDialog dialog = new BottomSheetDialog(this);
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

    private boolean matchesCustomFilter(Txn t) {
        if (!searchQuery.isEmpty()) {
            String q = searchQuery.toLowerCase(Locale.ROOT);
            String title = t.title != null ? t.title.toLowerCase(Locale.ROOT) : "";
            String note = t.note != null ? t.note.toLowerCase(Locale.ROOT) : "";
            String cp = t.counterparty != null ? t.counterparty.toLowerCase(Locale.ROOT) : "";
            if (!title.contains(q) && !note.contains(q) && !cp.contains(q)) return false;
        }
        if (typeFilter == 1 && t.amount < 0) return false;
        if (typeFilter == 2 && t.amount >= 0) return false;
        return true;
    }

    private void filterAndRender() {
        List<Txn> shown = new ArrayList<>();
        long now = System.currentTimeMillis();
        long thresholdStart = now;
        long thresholdEnd = now;

        if (filterMode == 0) {
            thresholdStart = now - 14L * 24 * 3600 * 1000; // 2 weeks ago
        } else if (filterMode == 1) {
            thresholdStart = now - 30L * 24 * 3600 * 1000; // 1 month ago
        } else if (filterMode == 2) {
            thresholdStart = customStartTime > 0 ? customStartTime : 0;
            thresholdEnd = customEndTime > 0 ? customEndTime : now;
        }

        for (Txn t : all) {
            if (accountFilter != null && !accountFilter.equals(t.accountId) && !accountFilter.equals(t.refAccountId)) continue;
            long ts = t.timestamp > 0 ? t.timestamp : now;
            if (filterMode == 2) {
                if (ts >= thresholdStart && ts <= thresholdEnd && matchesCustomFilter(t)) {
                    shown.add(t);
                }
            } else {
                if (ts >= thresholdStart) {
                    shown.add(t);
                }
            }
        }

        // Calculate true running balances backward from total account balance
        long runningBal = totalAccountBalance;
        long[] balances = new long[shown.size()];
        for (int i = 0; i < shown.size(); i++) {
            balances[i] = runningBal;
            runningBal -= shown.get(i).amount;
        }

        adapter.set(shown, balances);
        b.tvEmpty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void updateHeader() {
        String name = Session.getHeaderName();
        b.header.tvAvatar.setText(Fmt.initial(name));
        b.header.tvAvatar.setOnClickListener(v -> finish());
        b.header.btnNotification.setOnClickListener(v -> Toast.makeText(this, "No new notifications", Toast.LENGTH_SHORT).show());
    }

    @Override
    protected void onDestroy() {
        if (regTxns != null) regTxns.remove();
        if (regAccounts != null) regAccounts.remove();
        super.onDestroy();
    }
}

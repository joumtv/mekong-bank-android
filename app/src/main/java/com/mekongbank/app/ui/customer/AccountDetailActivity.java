package com.mekongbank.app.ui.customer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.firestore.ListenerRegistration;
import com.mekongbank.app.data.Repo;
import com.mekongbank.app.databinding.ActivityAccountDetailBinding;
import com.mekongbank.app.model.Account;
import com.mekongbank.app.model.PendingTxn;
import com.mekongbank.app.model.Txn;
import com.mekongbank.app.ui.common.Dialogs;
import com.mekongbank.app.ui.common.OtpActivity;
import com.mekongbank.app.ui.common.TxnAdapter;
import com.mekongbank.app.util.Fmt;
import com.mekongbank.app.util.Session;

import java.util.ArrayList;
import java.util.List;

/** Different view per account type: checking, saving (rate + monthly profit), mortgage (installment). */
public class AccountDetailActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "id";

    private ActivityAccountDetailBinding b;
    private ListenerRegistration regAcc, regTxn;
    private Account account, checking;
    private final TxnAdapter adapter = new TxnAdapter();

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        b = ActivityAccountDetailBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        String id = getIntent().getStringExtra(EXTRA_ID);

        b.rvTxns.setLayoutManager(new LinearLayoutManager(this));
        b.rvTxns.setAdapter(adapter);
        b.btnDeposit.setOnClickListener(v -> {
            if (account != null) {
                if (account.locked) {
                    Toast.makeText(this, "This account is locked / frozen by the bank", Toast.LENGTH_SHORT).show();
                    return;
                }
                Dialogs.moneyDialog(this, account, true);
            }
        });
        b.btnWithdraw.setOnClickListener(v -> {
            if (account != null) {
                if (account.locked) {
                    Toast.makeText(this, "This account is locked / frozen by the bank", Toast.LENGTH_SHORT).show();
                    return;
                }
                Dialogs.moneyDialog(this, account, false);
            }
        });
        b.btnPayLoan.setOnClickListener(v -> payInstallment());
        b.btnHistory.setOnClickListener(v -> startActivity(new Intent(this, HistoryActivity.class)
                .putExtra(HistoryActivity.EXTRA_ACCOUNT, id)));

        String uid = Repo.uid();
        regAcc = Repo.listenAccounts(uid, list -> {
            checking = null;
            account = null;
            for (Account a : list) {
                if (a.id.equals(id)) account = a;
                if (Account.CHECKING.equals(a.type) && checking == null) checking = a;
            }
            if (account != null) bind(account);
        });
        regTxn = Repo.listenTxns(uid, list -> {
            List<Txn> mine = new ArrayList<>();
            for (Txn t : list) {
                if (id.equals(t.accountId) || id.equals(t.refAccountId)) mine.add(t);
                if (mine.size() == 5) break;
            }
            adapter.set(mine);
        });
    }

    private void bind(Account a) {
        b.tvName.setText(a.name);
        b.tvNumber.setText(a.typeLabel() + " · " + a.id + (a.locked ? " · [LOCKED]" : ""));
        switch (a.type) {
            case Account.SAVING:
                b.tvBigLabel.setText("Balance");
                b.tvBig.setText(Fmt.vnd(a.balance));
                b.tvInfo1.setText("Interest rate: " + a.interestRate + "% per year");
                b.tvInfo2.setText("Estimated profit: " + Fmt.vnd(a.monthlyProfit()) + " per month");
                b.tvInfo3.setText("Rates are set by the bank and may change.");
                break;
            case Account.MORTGAGE:
                b.tvBigLabel.setText("Outstanding balance");
                b.tvBig.setText(Fmt.vnd(a.balance));
                b.tvInfo1.setText("Loan " + Fmt.vnd(a.loanPrincipal) + " · " + a.loanRate + "% per year · " + a.loanTermMonths + " months");
                b.tvInfo2.setText("You pay " + Fmt.vnd(a.installment()) + " " + a.frequencyLabel());
                b.tvInfo3.setText("Next payment: " + (a.nextPaymentDate > 0 ? Fmt.date(a.nextPaymentDate) : "-"));
                break;
            default:
                b.tvBigLabel.setText("Available balance");
                b.tvBig.setText(Fmt.vnd(a.balance));
                b.tvInfo1.setText("Use this account for transfers and payments.");
                b.tvInfo2.setText("");
                b.tvInfo3.setText("");
        }
        boolean mortgage = Account.MORTGAGE.equals(a.type);
        b.btnDeposit.setVisibility(mortgage ? View.GONE : View.VISIBLE);
        b.btnWithdraw.setVisibility(mortgage ? View.GONE : View.VISIBLE);
        b.btnPayLoan.setVisibility(mortgage ? View.VISIBLE : View.GONE);
    }

    private void payInstallment() {
        if (account == null || checking == null) {
            Toast.makeText(this, "You need a checking account to pay", Toast.LENGTH_SHORT).show();
            return;
        }
        long due = account.installment();
        if (checking.balance < due) {
            Toast.makeText(this, "Insufficient balance in " + checking.name, Toast.LENGTH_LONG).show();
            return;
        }
        PendingTxn p = new PendingTxn(PendingTxn.LOAN_PAY, checking.id, due);
        p.toAccountId = account.id;
        p.toName = account.name;
        p.senderName = Session.user == null ? "" : Session.user.fullName;
        startActivity(new Intent(this, OtpActivity.class).putExtra(OtpActivity.EXTRA_PENDING, p));
    }

    @Override
    protected void onDestroy() {
        if (regAcc != null) regAcc.remove();
        if (regTxn != null) regTxn.remove();
        super.onDestroy();
    }
}

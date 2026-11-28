package com.mekongbank.app.ui.customer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.chip.Chip;
import com.google.firebase.firestore.ListenerRegistration;
import com.mekongbank.app.Config;
import com.mekongbank.app.data.Repo;
import com.mekongbank.app.databinding.ActivityServiceBinding;
import com.mekongbank.app.model.Account;
import com.mekongbank.app.model.PendingTxn;
import com.mekongbank.app.ui.common.OtpActivity;
import com.mekongbank.app.util.Fmt;
import com.mekongbank.app.util.Services;
import com.mekongbank.app.util.Session;

import java.util.Locale;

/** One screen for every utility: electricity, water, phone top-up, flights, movies, hotels, shopping. */
public class ServiceActivity extends AppCompatActivity {
    public static final String EXTRA_KEY = "service";

    private ActivityServiceBinding b;
    private Services.Svc svc;
    private ListenerRegistration reg;
    private Account source;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        b = ActivityServiceBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        svc = Services.find(getIntent().getStringExtra(EXTRA_KEY));

        b.tvTitle.setText(svc.label);
        b.tvSubtitle.setText(svc.sub);
        b.tilCode.setHint(svc.codeLabel);
        b.acProvider.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, svc.providers));
        b.btnLookup.setVisibility(svc.lookup ? View.VISIBLE : View.GONE);
        b.btnLookup.setOnClickListener(v -> lookup());

        if (svc.quick != null) {
            for (long amt : svc.quick) {
                Chip c = new Chip(this);
                c.setText(Fmt.vnd(amt));
                c.setOnClickListener(v -> b.etAmount.setText(String.valueOf(amt)));
                b.chipsAmount.addView(c);
            }
        }
        reg = Repo.listenAccounts(Repo.uid(), list -> {
            for (Account a : list) if (Account.CHECKING.equals(a.type)) { source = a; break; }
            if (source != null) b.tvAvailable.setText("Paying from " + source.name + " · available " + Fmt.vnd(source.balance));
        });
        b.btnPay.setOnClickListener(v -> submit());
    }

    /** Demo bill lookup: a real app would call the provider's API. */
    private void lookup() {
        String code = String.valueOf(b.etCode.getText()).trim();
        if (code.length() < 4) { b.tilCode.setError("Enter a valid " + svc.codeLabel.toLowerCase(Locale.ROOT)); return; }
        b.tilCode.setError(null);
        long amount = 100_000 + (Math.abs(code.hashCode()) % 800) * 1_000L;
        b.etAmount.setText(String.valueOf(amount));
    }

    private void submit() {
        b.tilProvider.setError(null); b.tilCode.setError(null); b.tilAmount.setError(null);
        String provider = String.valueOf(b.acProvider.getText()).trim();
        String code = String.valueOf(b.etCode.getText()).trim();
        long amount = Fmt.parse(b.etAmount.getText());
        boolean ok = true;
        if (provider.isEmpty()) { b.tilProvider.setError("Choose a provider"); ok = false; }
        if (code.length() < 4) { b.tilCode.setError("Enter a valid " + svc.codeLabel.toLowerCase(Locale.ROOT)); ok = false; }
        if ("topup".equals(svc.key) && !code.matches("0\\d{9}")) { b.tilCode.setError("Phone number must be 10 digits starting with 0"); ok = false; }
        if (amount < Config.MIN_AMOUNT) { b.tilAmount.setError("Enter an amount"); ok = false; }
        else if (source != null && amount > source.balance) { b.tilAmount.setError("Insufficient balance"); ok = false; }
        if (source == null) { b.tilAmount.setError("Your checking account is still loading"); ok = false; }
        if (!ok) return;

        PendingTxn p = new PendingTxn(PendingTxn.BILL, source.id, amount);
        p.title = svc.label + " · " + provider;
        p.toName = provider;
        p.note = svc.codeLabel + ": " + code;
        p.senderName = Session.user == null ? "" : Session.user.fullName;

        String category;
        if ("flight".equals(svc.key)) {
            category = "Transport";
        } else if ("movie".equals(svc.key) || "shop".equals(svc.key)) {
            category = "Shopping";
        } else {
            category = "Bills & home";
        }
        p.category = category;

        startActivity(new Intent(this, OtpActivity.class).putExtra(OtpActivity.EXTRA_PENDING, p));
    }

    @Override
    protected void onDestroy() {
        if (reg != null) reg.remove();
        super.onDestroy();
    }
}

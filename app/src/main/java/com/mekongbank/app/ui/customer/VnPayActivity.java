package com.mekongbank.app.ui.customer;

import android.annotation.SuppressLint;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.mekongbank.app.Config;
import com.mekongbank.app.data.Repo;
import com.mekongbank.app.ui.common.Dialogs;
import com.mekongbank.app.util.Fmt;
import com.mekongbank.app.util.VnPay;

/** Deposit through the VNPay sandbox. The account is credited only after a verified success response. */
public class VnPayActivity extends AppCompatActivity {
    public static final String EXTRA_ACCOUNT = "account";
    public static final String EXTRA_AMOUNT = "amount";

    private String accountId;
    private long amount;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        accountId = getIntent().getStringExtra(EXTRA_ACCOUNT);
        amount = getIntent().getLongExtra(EXTRA_AMOUNT, 0);

        WebView wv = new WebView(this);
        setContentView(wv);
        wv.getSettings().setJavaScriptEnabled(true);
        wv.getSettings().setDomStorageEnabled(true);
        wv.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (u.toString().startsWith(Config.VNP_RETURN_URL)) { handleReturn(u); return true; }
                return false;
            }
        });
        String ref = String.valueOf(System.currentTimeMillis());
        wv.loadUrl(VnPay.paymentUrl(ref, amount, "Deposit to Mekong Bank " + accountId));
    }

    private void handleReturn(Uri u) {
        boolean valid = VnPay.verifyReturn(u);
        boolean paid = "00".equals(u.getQueryParameter("vnp_ResponseCode"))
                && "00".equals(u.getQueryParameter("vnp_TransactionStatus"));
        if (!valid) { Dialogs.message(this, "Payment not verified", "The response signature is invalid.", this::finish); return; }
        if (!paid) { Dialogs.message(this, "Payment cancelled", "No money was moved.", this::finish); return; }
        Repo.deposit(accountId, amount, "VNPay ref " + u.getQueryParameter("vnp_TxnRef"), new Repo.Callback<Long>() {
            @Override public void onSuccess(Long nb) {
                Dialogs.message(VnPayActivity.this, "Deposit successful",
                        Fmt.vnd(amount) + " added.\nNew balance: " + Fmt.vnd(nb), VnPayActivity.this::finish);
            }
            @Override public void onError(String m) {
                Toast.makeText(VnPayActivity.this, m, Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }
}

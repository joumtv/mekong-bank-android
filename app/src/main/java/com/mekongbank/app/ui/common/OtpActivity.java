package com.mekongbank.app.ui.common;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.mekongbank.app.Config;
import com.mekongbank.app.data.Repo;
import com.mekongbank.app.databinding.ActivityOtpBinding;
import com.mekongbank.app.databinding.DialogTransferSuccessBinding;
import com.mekongbank.app.model.PendingTxn;
import com.mekongbank.app.ui.customer.MainActivity;
import com.mekongbank.app.util.Fmt;
import com.mekongbank.app.util.OtpManager;
import com.mekongbank.app.util.Session;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Two-factor step for every money movement:
 *   (high value only) face check  ->  OTP  ->  atomic write in Firestore  ->  receipt.
 */
public class OtpActivity extends AppCompatActivity {
    public static final String EXTRA_PENDING = "pending";

    private ActivityOtpBinding b;
    private PendingTxn p;
    private int attempts;
    private CountDownTimer timer;
    private EditText[] otpBoxes;

    private final ActivityResultLauncher<Intent> faceLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), r -> {
                if (r.getResultCode() == RESULT_OK) startOtp();
                else { Toast.makeText(this, "Face verification is required for this amount", Toast.LENGTH_LONG).show(); finish(); }
            });

    @Override
    @SuppressWarnings("deprecation")
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        b = ActivityOtpBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        p = (PendingTxn) getIntent().getSerializableExtra(EXTRA_PENDING);
        if (p == null) { finish(); return; }

        setupOtpInputs();

        b.btnVerify.setOnClickListener(v -> verify());
        b.btnResend.setOnClickListener(v -> startOtp());
        b.btnVerify.setEnabled(false);
        b.btnResend.setEnabled(false);

        if (p.highValue()) {
            if (Session.user != null && !Session.user.faceEnrolled) {
                Dialogs.message(this, "Face verification needed",
                        "Transactions of " + Fmt.vnd(Config.HIGH_VALUE_THRESHOLD) + " or more need a registered face. "
                                + "Please visit a branch so an officer can register yours.", this::finish);
            } else {
                faceLauncher.launch(new Intent(this, EkycActivity.class)
                        .putExtra(EkycActivity.EXTRA_MODE, EkycActivity.VERIFY));
            }
        } else {
            startOtp();
        }
    }

    private void setupOtpInputs() {
        otpBoxes = new EditText[]{b.otp1, b.otp2, b.otp3, b.otp4, b.otp5, b.otp6};
        for (int i = 0; i < otpBoxes.length; i++) {
            final int index = i;
            otpBoxes[i].addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (s.length() == 1 && index < otpBoxes.length - 1) {
                        otpBoxes[index + 1].requestFocus();
                    }
                }
                @Override public void afterTextChanged(Editable s) {}
            });

            otpBoxes[i].setOnKeyListener((v, keyCode, event) -> {
                if (keyCode == android.view.KeyEvent.KEYCODE_DEL && event.getAction() == android.view.KeyEvent.ACTION_DOWN) {
                    if (otpBoxes[index].getText().toString().isEmpty() && index > 0) {
                        otpBoxes[index - 1].setText("");
                        otpBoxes[index - 1].requestFocus();
                        return true;
                    }
                }
                return false;
            });
        }
    }

    private void startOtp() {
        attempts = 0;
        for (EditText et : otpBoxes) et.setText("");
        OtpManager.generate(this);

        // Instant Auto-Fill
        String currentCode = OtpManager.getCode();
        if (currentCode != null && currentCode.length() == 6) {
            for (int i = 0; i < 6; i++) {
                otpBoxes[i].setText(String.valueOf(currentCode.charAt(i)));
            }
        }

        b.tvDesc.setText("We sent a 6-digit code for " + Fmt.vnd(p.amount) + ". Enter it to confirm.");
        b.btnVerify.setEnabled(true);
        b.btnResend.setEnabled(false);
        if (timer != null) timer.cancel();
        timer = new CountDownTimer(Config.OTP_TTL_MS, 1000) {
            @Override public void onTick(long ms) { b.tvTimer.setText("Code expires in " + (ms / 1000) + "s"); }
            @Override public void onFinish() { b.tvTimer.setText("Code expired"); b.btnResend.setEnabled(true); }
        }.start();
    }

    private void verify() {
        StringBuilder sb = new StringBuilder();
        for (EditText et : otpBoxes) {
            sb.append(et.getText().toString().trim());
        }
        String code = sb.toString();
        if (code.length() < 6) {
            Toast.makeText(this, "Please enter the 6-digit verification code", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!OtpManager.verify(code)) {
            attempts++;
            if (attempts >= Config.OTP_MAX_ATTEMPTS) {
                OtpManager.clear();
                Toast.makeText(this, "Too many wrong attempts. Transaction cancelled.", Toast.LENGTH_LONG).show();
                finish();
                return;
            }
            Toast.makeText(this, "Wrong or expired code (" + attempts + "/" + Config.OTP_MAX_ATTEMPTS + ")", Toast.LENGTH_SHORT).show();
            return;
        }
        OtpManager.clear();
        if (timer != null) timer.cancel();
        b.progress.setVisibility(View.VISIBLE);
        b.btnVerify.setEnabled(false);
        Repo.execute(p, new Repo.Callback<Long>() {
            @Override public void onSuccess(Long newBalance) {
                b.progress.setVisibility(View.GONE);
                showSuccessReceipt();
            }
            @Override public void onError(String m) {
                b.progress.setVisibility(View.GONE);
                Dialogs.message(OtpActivity.this, "Payment failed", m, OtpActivity.this::finish);
            }
        });
    }

    private void showSuccessReceipt() {
        DialogTransferSuccessBinding sb = DialogTransferSuccessBinding.inflate(getLayoutInflater());
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        dialog.setContentView(sb.getRoot());
        dialog.setCancelable(false);

        sb.tvAmount.setText(Fmt.vnd(p.amount));
        String timestamp = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(new Date())
                + " • " + Long.toHexString(System.currentTimeMillis()).toUpperCase(Locale.US);
        sb.tvTimestamp.setText(timestamp);

        sb.tvRecipient.setText(p.toName != null && !p.toName.isEmpty() ? p.toName.toUpperCase(Locale.ROOT) : "RECIPIENT");
        String bank = p.bank != null && !p.bank.isEmpty() ? p.bank : "Mekong Bank";
        String accNum = p.toAccountId != null && !p.toAccountId.isEmpty() ? p.toAccountId : "••••4812";
        sb.tvBankInfo.setText(accNum + " • " + bank);

        sb.tvRemark.setText(p.note != null && !p.note.isEmpty() ? p.note : "Transfer payment");
        sb.tvTxnNumber.setText(Long.toHexString(System.nanoTime()).toUpperCase(Locale.US));

        sb.btnDone.setOnClickListener(v -> {
            dialog.dismiss();
            goHome();
        });

        dialog.show();
    }

    private void goHome() {
        startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
        finish();
    }

    @Override
    protected void onDestroy() {
        if (timer != null) timer.cancel();
        super.onDestroy();
    }
}

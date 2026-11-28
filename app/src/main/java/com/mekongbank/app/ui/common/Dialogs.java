package com.mekongbank.app.ui.common;

import android.app.Activity;
import android.content.Intent;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Toast;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.mekongbank.app.Config;
import com.mekongbank.app.R;
import com.mekongbank.app.data.Repo;
import com.mekongbank.app.databinding.SheetMoneyDialogBinding;
import com.mekongbank.app.model.Account;
import com.mekongbank.app.model.PendingTxn;
import com.mekongbank.app.ui.customer.VnPayActivity;
import com.mekongbank.app.util.Fmt;
import com.mekongbank.app.util.Session;

import java.util.Locale;

public final class Dialogs {
    private Dialogs() {}

    private static boolean isDepositMode = true;

    /** Modern BottomSheetDialog for Customer Deposit (VNPay) or Withdraw (OTP) with side-by-side mode toggle pills. */
    public static void moneyDialog(Activity a, Account acc, boolean deposit) {
        SheetMoneyDialogBinding sb = SheetMoneyDialogBinding.inflate(a.getLayoutInflater());
        BottomSheetDialog dialog = new BottomSheetDialog(a);
        dialog.setContentView(sb.getRoot());

        isDepositMode = deposit;
        updateModeState(a, sb, acc);

        sb.btnModeDeposit.setOnClickListener(v -> {
            isDepositMode = true;
            updateModeState(a, sb, acc);
        });

        sb.btnModeWithdraw.setOnClickListener(v -> {
            isDepositMode = false;
            updateModeState(a, sb, acc);
        });

        long[] quickAmounts = {50_000, 100_000, 200_000, 500_000, 1_000_000};
        for (long amt : quickAmounts) {
            Chip chip = new Chip(a);
            chip.setText(Fmt.vnd(amt));
            chip.setChipBackgroundColorResource(R.color.green_light);
            chip.setTextColor(a.getColor(R.color.green_dark));
            chip.setOnClickListener(v -> sb.etAmount.setText(String.valueOf(amt)));
            sb.chipsAmount.addView(chip);
        }

        sb.etAmount.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                long val = Fmt.parse(s.toString());
                if (val > 0) {
                    long displayVal = val < 1000 ? val * 1000 : val;
                    String spelled = Fmt.spellVnd(displayVal);
                    sb.tilAmount.setHelperText(spelled.substring(0, 1).toUpperCase(Locale.ROOT) + spelled.substring(1));
                } else {
                    sb.tilAmount.setHelperText(null);
                }
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        sb.btnSubmit.setOnClickListener(v -> {
            long rawAmount = Fmt.parse(sb.etAmount.getText());
            long amount = rawAmount < 1000 ? rawAmount * 1000 : rawAmount;
            if (amount < Config.MIN_AMOUNT) {
                sb.tilAmount.setError("Minimum amount is " + Fmt.vnd(Config.MIN_AMOUNT));
                return;
            }
            if (isDepositMode) {
                dialog.dismiss();
                a.startActivity(new Intent(a, VnPayActivity.class)
                        .putExtra(VnPayActivity.EXTRA_ACCOUNT, acc.id)
                        .putExtra(VnPayActivity.EXTRA_AMOUNT, amount));
            } else {
                if (amount > acc.balance) {
                    sb.tilAmount.setError("Insufficient balance in account");
                    return;
                }
                dialog.dismiss();
                PendingTxn p = new PendingTxn(PendingTxn.WITHDRAW, acc.id, amount);
                p.senderName = Session.user == null ? "" : Session.user.fullName;
                a.startActivity(new Intent(a, OtpActivity.class).putExtra(OtpActivity.EXTRA_PENDING, p));
            }
        });

        dialog.show();
    }

    private static void updateModeState(Activity a, SheetMoneyDialogBinding sb, Account acc) {
        if (isDepositMode) {
            sb.btnModeDeposit.setBackgroundTintList(android.content.res.ColorStateList.valueOf(a.getColor(R.color.green_dark)));
            sb.btnModeDeposit.setTextColor(a.getColor(R.color.white));

            sb.btnModeWithdraw.setBackgroundTintList(android.content.res.ColorStateList.valueOf(a.getColor(R.color.green_light)));
            sb.btnModeWithdraw.setTextColor(a.getColor(R.color.green_dark));

            sb.tvTitle.setText("Deposit to " + acc.name);
            sb.tvSub.setText("Pay securely through VNPay gateway.");
            sb.btnSubmit.setText("Deposit via VNPay");
        } else {
            sb.btnModeWithdraw.setBackgroundTintList(android.content.res.ColorStateList.valueOf(a.getColor(R.color.green_dark)));
            sb.btnModeWithdraw.setTextColor(a.getColor(R.color.white));

            sb.btnModeDeposit.setBackgroundTintList(android.content.res.ColorStateList.valueOf(a.getColor(R.color.green_light)));
            sb.btnModeDeposit.setTextColor(a.getColor(R.color.green_dark));

            sb.tvTitle.setText("Withdraw from " + acc.name);
            sb.tvSub.setText("Available balance: " + Fmt.vnd(acc.balance));
            sb.btnSubmit.setText("Continue Withdrawal");
        }
    }

    /** Bank officer counter cash deposit or cash withdrawal (No VNPay) with confirmation alert. */
    public static void officerCashDialog(Activity a, Account acc, boolean isDeposit) {
        SheetMoneyDialogBinding sb = SheetMoneyDialogBinding.inflate(a.getLayoutInflater());
        BottomSheetDialog dialog = new BottomSheetDialog(a);
        dialog.setContentView(sb.getRoot());

        sb.btnModeDeposit.setText("Cash Deposit");
        sb.btnModeWithdraw.setText("Cash Withdrawal");

        final boolean[] depositMode = {isDeposit};
        updateOfficerModeState(a, sb, acc, depositMode[0]);

        sb.btnModeDeposit.setOnClickListener(v -> {
            depositMode[0] = true;
            updateOfficerModeState(a, sb, acc, true);
        });

        sb.btnModeWithdraw.setOnClickListener(v -> {
            depositMode[0] = false;
            updateOfficerModeState(a, sb, acc, false);
        });

        long[] quickAmounts = {100_000, 500_000, 1_000_000, 2_000_000, 5_000_000};
        for (long amt : quickAmounts) {
            Chip chip = new Chip(a);
            chip.setText(Fmt.vnd(amt));
            chip.setChipBackgroundColorResource(R.color.green_light);
            chip.setTextColor(a.getColor(R.color.green_dark));
            chip.setOnClickListener(v -> sb.etAmount.setText(String.valueOf(amt)));
            sb.chipsAmount.addView(chip);
        }

        sb.etAmount.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                long val = Fmt.parse(s.toString());
                if (val > 0) {
                    long displayVal = val < 1000 ? val * 1000 : val;
                    String spelled = Fmt.spellVnd(displayVal);
                    sb.tilAmount.setHelperText(spelled.substring(0, 1).toUpperCase(Locale.ROOT) + spelled.substring(1));
                } else {
                    sb.tilAmount.setHelperText(null);
                }
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        sb.btnSubmit.setOnClickListener(v -> {
            long rawAmount = Fmt.parse(sb.etAmount.getText());
            long amount = rawAmount < 1000 ? rawAmount * 1000 : rawAmount;
            if (amount < Config.MIN_AMOUNT) {
                sb.tilAmount.setError("Minimum amount is " + Fmt.vnd(Config.MIN_AMOUNT));
                return;
            }

            String actionName = depositMode[0] ? "Cash Deposit" : "Cash Withdrawal";
            new MaterialAlertDialogBuilder(a)
                    .setTitle("Confirm " + actionName)
                    .setMessage("Are you sure you want to process a " + actionName.toLowerCase(Locale.ROOT) + " of " + Fmt.vnd(amount) + " for account " + acc.name + "?")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Confirm", (d, w) -> {
                        dialog.dismiss();
                        if (depositMode[0]) {
                            Repo.cashDeposit(acc.id, amount, "Counter cash deposit", new Repo.Callback<Long>() {
                                @Override public void onSuccess(Long newBal) {
                                    Toast.makeText(a, "Cash deposited successfully. New balance: " + Fmt.vnd(newBal), Toast.LENGTH_LONG).show();
                                }
                                @Override public void onError(String m) {
                                    Toast.makeText(a, m, Toast.LENGTH_LONG).show();
                                }
                            });
                        } else {
                            if (amount > acc.balance) {
                                Toast.makeText(a, "Insufficient balance in account", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            Repo.cashWithdraw(acc.id, amount, "Counter cash withdrawal", new Repo.Callback<Long>() {
                                @Override public void onSuccess(Long newBal) {
                                    Toast.makeText(a, "Cash withdrawn successfully. New balance: " + Fmt.vnd(newBal), Toast.LENGTH_LONG).show();
                                }
                                @Override public void onError(String m) {
                                    Toast.makeText(a, m, Toast.LENGTH_LONG).show();
                                }
                            });
                        }
                    })
                    .show();
        });

        dialog.show();
    }

    private static void updateOfficerModeState(Activity a, SheetMoneyDialogBinding sb, Account acc, boolean isDep) {
        if (isDep) {
            sb.btnModeDeposit.setBackgroundTintList(android.content.res.ColorStateList.valueOf(a.getColor(R.color.green_dark)));
            sb.btnModeDeposit.setTextColor(a.getColor(R.color.white));

            sb.btnModeWithdraw.setBackgroundTintList(android.content.res.ColorStateList.valueOf(a.getColor(R.color.green_light)));
            sb.btnModeWithdraw.setTextColor(a.getColor(R.color.green_dark));

            sb.tvTitle.setText("Cash Deposit for " + acc.name);
            sb.tvSub.setText("Receive physical cash notes at branch counter.");
            sb.btnSubmit.setText("Confirm Cash Deposit");
        } else {
            sb.btnModeWithdraw.setBackgroundTintList(android.content.res.ColorStateList.valueOf(a.getColor(R.color.green_dark)));
            sb.btnModeWithdraw.setTextColor(a.getColor(R.color.white));

            sb.btnModeDeposit.setBackgroundTintList(android.content.res.ColorStateList.valueOf(a.getColor(R.color.green_light)));
            sb.btnModeDeposit.setTextColor(a.getColor(R.color.green_dark));

            sb.tvTitle.setText("Cash Withdrawal for " + acc.name);
            sb.tvSub.setText("Available balance: " + Fmt.vnd(acc.balance));
            sb.btnSubmit.setText("Confirm Cash Withdrawal");
        }
    }

    public static void message(Activity a, String title, String msg, Runnable onDone) {
        new MaterialAlertDialogBuilder(a)
                .setTitle(title)
                .setMessage(msg)
                .setCancelable(false)
                .setPositiveButton("OK", (d, w) -> { if (onDone != null) onDone.run(); })
                .show();
    }
}

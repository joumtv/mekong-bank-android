package com.mekongbank.app.ui.officer;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.mekongbank.app.data.Repo;
import com.mekongbank.app.databinding.ActivityCreateCustomerBinding;
import com.mekongbank.app.model.Account;
import com.mekongbank.app.util.Fmt;

/** Officer creates a customer login + initial account, then continues to face (eKYC) enrolment. */
public class CreateCustomerActivity extends AppCompatActivity {
    private ActivityCreateCustomerBinding b;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        b = ActivityCreateCustomerBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        String[] types = {Account.CHECKING, Account.SAVING, Account.MORTGAGE};
        String[] freqs = {"monthly", "biweekly"};
        b.spType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, types));
        b.spFreq.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, freqs));

        b.spType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                String t = types[pos];
                b.groupSaving.setVisibility(Account.SAVING.equals(t) ? View.VISIBLE : View.GONE);
                b.groupLoan.setVisibility(Account.MORTGAGE.equals(t) ? View.VISIBLE : View.GONE);
                b.tilBalance.setVisibility(Account.MORTGAGE.equals(t) ? View.GONE : View.VISIBLE);
                if (Account.SAVING.equals(t)) b.etAccName.setText("Savings account");
                else if (Account.MORTGAGE.equals(t)) b.etAccName.setText("Mortgage loan");
                else b.etAccName.setText("Everyday account");
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });

        b.btnCreate.setOnClickListener(v -> create());
    }

    private void create() {
        b.tilName.setError(null); b.tilPhone.setError(null); b.tilEmail.setError(null); b.tilPassword.setError(null);
        String name = String.valueOf(b.etName.getText()).trim();
        String phone = String.valueOf(b.etPhone.getText()).trim();
        String email = String.valueOf(b.etEmail.getText()).trim();
        String pass = String.valueOf(b.etPassword.getText());

        boolean ok = true;
        if (name.isEmpty()) { b.tilName.setError("Required"); ok = false; }
        if (!phone.matches("0\\d{9}")) { b.tilPhone.setError("10 digits starting with 0"); ok = false; }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { b.tilEmail.setError("Invalid email"); ok = false; }
        if (pass.length() < 6) { b.tilPassword.setError("At least 6 characters"); ok = false; }

        String[] types = {Account.CHECKING, Account.SAVING, Account.MORTGAGE};
        String[] freqs = {"monthly", "biweekly"};
        String type = types[b.spType.getSelectedItemPosition()];
        String accName = String.valueOf(b.etAccName.getText()).trim();
        if (accName.isEmpty()) { Toast.makeText(this, "Enter an account name", Toast.LENGTH_SHORT).show(); ok = false; }

        Account a = Repo.newAccount("", type, accName);
        try {
            if (Account.SAVING.equals(type)) {
                a.balance = Fmt.parse(b.etBalance.getText());
                a.interestRate = Double.parseDouble(String.valueOf(b.etSaveRate.getText()).trim());
                if (a.interestRate < 0 || a.interestRate > 20) throw new NumberFormatException();
            } else if (Account.MORTGAGE.equals(type)) {
                a.loanPrincipal = Fmt.parse(b.etPrincipal.getText());
                a.balance = a.loanPrincipal;
                a.loanRate = Double.parseDouble(String.valueOf(b.etLoanRate.getText()).trim());
                a.loanTermMonths = (int) Fmt.parse(b.etTerm.getText());
                a.payFrequency = freqs[b.spFreq.getSelectedItemPosition()];
                a.nextPaymentDate = Account.nextDue(System.currentTimeMillis(), a.payFrequency);
                if (a.loanPrincipal <= 0 || a.loanTermMonths <= 0 || a.loanRate < 0 || a.loanRate > 40) throw new NumberFormatException();
            } else {
                a.balance = Fmt.parse(b.etBalance.getText());
            }
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Please check the numbers you entered for the account", Toast.LENGTH_SHORT).show();
            ok = false;
        }

        if (!ok) return;

        b.progress.setVisibility(View.VISIBLE);
        b.btnCreate.setEnabled(false);
        Repo.createCustomer(this, name, phone, email, pass, a, new Repo.Callback<String>() {
            @Override public void onSuccess(String uid) {
                Toast.makeText(CreateCustomerActivity.this, "Customer created. Now scan their face.", Toast.LENGTH_LONG).show();
                startActivity(new Intent(CreateCustomerActivity.this, CustomerDetailActivity.class)
                        .putExtra(CustomerDetailActivity.EXTRA_UID, uid));
                finish();
            }
            @Override public void onError(String m) {
                b.progress.setVisibility(View.GONE);
                b.btnCreate.setEnabled(true);
                Toast.makeText(CreateCustomerActivity.this, m, Toast.LENGTH_LONG).show();
            }
        });
    }
}

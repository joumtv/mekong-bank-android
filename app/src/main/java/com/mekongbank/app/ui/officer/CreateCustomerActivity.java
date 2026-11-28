package com.mekongbank.app.ui.officer;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.mekongbank.app.data.Repo;
import com.mekongbank.app.databinding.ActivityCreateCustomerBinding;
import com.mekongbank.app.util.Fmt;

/** Officer creates a customer login + default checking account, then continues to face (eKYC) enrolment. */
public class CreateCustomerActivity extends AppCompatActivity {
    private ActivityCreateCustomerBinding b;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        b = ActivityCreateCustomerBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        b.btnCreate.setOnClickListener(v -> create());
    }

    private void create() {
        b.tilName.setError(null); b.tilPhone.setError(null); b.tilEmail.setError(null); b.tilPassword.setError(null);
        String name = String.valueOf(b.etName.getText()).trim();
        String phone = String.valueOf(b.etPhone.getText()).trim();
        String email = String.valueOf(b.etEmail.getText()).trim();
        String pass = String.valueOf(b.etPassword.getText());
        long opening = Fmt.parse(b.etOpening.getText());

        boolean ok = true;
        if (name.isEmpty()) { b.tilName.setError("Required"); ok = false; }
        if (!phone.matches("0\\d{9}")) { b.tilPhone.setError("10 digits starting with 0"); ok = false; }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { b.tilEmail.setError("Invalid email"); ok = false; }
        if (pass.length() < 6) { b.tilPassword.setError("At least 6 characters"); ok = false; }
        if (!ok) return;

        b.progress.setVisibility(View.VISIBLE);
        b.btnCreate.setEnabled(false);
        Repo.createCustomer(this, name, phone, email, pass, opening, new Repo.Callback<String>() {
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

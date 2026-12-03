package com.mekongbank.app.ui.common;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.mekongbank.app.data.Repo;
import com.mekongbank.app.databinding.ActivityLoginBinding;
import com.mekongbank.app.model.AppUser;
import com.mekongbank.app.ui.customer.MainActivity;
import com.mekongbank.app.ui.officer.OfficerMainActivity;
import com.mekongbank.app.util.Session;

public class LoginActivity extends AppCompatActivity {
    private ActivityLoginBinding b;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        b = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        b.btnLogin.setOnClickListener(v -> login());
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid != null) route(uid);   // already signed in
    }

    private void login() {
        String email = String.valueOf(b.etEmail.getText()).trim();
        String pass = String.valueOf(b.etPassword.getText());
        if (email.isEmpty() || pass.isEmpty()) {
            Toast.makeText(this, "Enter your email and password", Toast.LENGTH_SHORT).show();
            return;
        }
        busy(true);
        FirebaseAuth.getInstance().signInWithEmailAndPassword(email, pass)
                .addOnSuccessListener(r -> route(r.getUser().getUid()))
                .addOnFailureListener(e -> {
                    busy(false);
                    Toast.makeText(this, "Wrong username or password, or account does not exist.", Toast.LENGTH_LONG).show();
                });
    }

    private void route(String uid) {
        busy(true);
        Repo.getUser(uid, new Repo.Callback<AppUser>() {
            @Override public void onSuccess(AppUser u) {
                if (u == null) {
                    busy(false);
                    FirebaseAuth.getInstance().signOut();
                    Toast.makeText(LoginActivity.this, "Account does not exist or profile not found.", Toast.LENGTH_LONG).show();
                    return;
                }
                if (u.locked) {
                    busy(false);
                    FirebaseAuth.getInstance().signOut();
                    Toast.makeText(LoginActivity.this, "Your account has been locked by the bank.", Toast.LENGTH_LONG).show();
                    return;
                }
                Session.user = u;
                Class<?> target = u.isOfficer() ? OfficerMainActivity.class : MainActivity.class;
                startActivity(new Intent(LoginActivity.this, target));
                finish();
            }
            @Override public void onError(String m) {
                busy(false);
                FirebaseAuth.getInstance().signOut();
                Toast.makeText(LoginActivity.this, "Wrong username or password, or account does not exist.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void busy(boolean on) {
        b.progress.setVisibility(on ? View.VISIBLE : View.GONE);
        b.btnLogin.setEnabled(!on);
    }
}
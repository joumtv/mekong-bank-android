package com.mekongbank.app.ui.officer;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.mekongbank.app.R;
import com.mekongbank.app.data.Repo;
import com.mekongbank.app.databinding.ActivityOfficerBinding;
import com.mekongbank.app.databinding.SheetConfirmLogoutBinding;
import com.mekongbank.app.model.AppUser;
import com.mekongbank.app.ui.common.LoginActivity;
import com.mekongbank.app.util.Session;

import java.util.List;

/** Officer home: search customers, create accounts, apply bank-wide savings rates. */
public class OfficerMainActivity extends AppCompatActivity {
    private ActivityOfficerBinding b;
    private CustomerAdapter adapter;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        b = ActivityOfficerBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        adapter = new CustomerAdapter(u -> startActivity(new Intent(this, CustomerDetailActivity.class)
                .putExtra(CustomerDetailActivity.EXTRA_UID, u.id)));
        b.rvCustomers.setLayoutManager(new LinearLayoutManager(this));
        b.rvCustomers.setAdapter(adapter);
        b.fabAdd.setOnClickListener(v -> startActivity(new Intent(this, CreateCustomerActivity.class)));
        b.etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b2, int c2) { }
            @Override public void onTextChanged(CharSequence c, int a, int b2, int c2) { adapter.filter(c.toString()); toggleEmpty(); }
            @Override public void afterTextChanged(Editable e) { }
        });

        b.toolbar.inflateMenu(R.menu.officer_menu);
        b.toolbar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_rate) rateDialog();
            else if (id == R.id.action_seed) seed();
            else if (id == R.id.action_logout) {
                SheetConfirmLogoutBinding sb = SheetConfirmLogoutBinding.inflate(getLayoutInflater());
                BottomSheetDialog dialog = new BottomSheetDialog(this);
                dialog.setContentView(sb.getRoot());

                sb.btnCancel.setOnClickListener(v -> dialog.dismiss());
                sb.btnLogoutConfirm.setOnClickListener(v -> {
                    dialog.dismiss();
                    FirebaseAuth.getInstance().signOut();
                    Session.user = null;
                    startActivity(new Intent(this, LoginActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
                });

                dialog.show();
            }
            return true;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        Repo.listCustomers(new Repo.Callback<List<AppUser>>() {
            @Override public void onSuccess(List<AppUser> list) { adapter.set(list); toggleEmpty(); }
            @Override public void onError(String m) { Toast.makeText(OfficerMainActivity.this, m, Toast.LENGTH_LONG).show(); }
        });
    }

    private void toggleEmpty() { b.tvEmpty.setVisibility(adapter.size() == 0 ? View.VISIBLE : View.GONE); }

    private void rateDialog() {
        EditText et = new EditText(this);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        et.setHint("Rate, % per year (e.g. 4.5)");
        FrameLayout box = new FrameLayout(this);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(et);
        new MaterialAlertDialogBuilder(this)
                .setTitle("Savings interest rate")
                .setMessage("Applies to every savings account, following bank policy.")
                .setView(box)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Apply", (d, w) -> {
                    double rate;
                    try { rate = Double.parseDouble(et.getText().toString().trim()); }
                    catch (NumberFormatException e) { Toast.makeText(this, "Enter a valid rate", Toast.LENGTH_SHORT).show(); return; }
                    if (rate < 0 || rate > 20) { Toast.makeText(this, "Rate must be between 0 and 20", Toast.LENGTH_SHORT).show(); return; }
                    Repo.applyRateToAllSavings(rate, new Repo.Callback<Integer>() {
                        @Override public void onSuccess(Integer n) { Toast.makeText(OfficerMainActivity.this, "Updated " + n + " savings accounts", Toast.LENGTH_LONG).show(); }
                        @Override public void onError(String m) { Toast.makeText(OfficerMainActivity.this, m, Toast.LENGTH_LONG).show(); }
                    });
                })
                .show();
    }

    private void seed() {
        Repo.seedBranches(new Repo.Callback<Integer>() {
            @Override public void onSuccess(Integer n) { Toast.makeText(OfficerMainActivity.this, n + " branches saved", Toast.LENGTH_SHORT).show(); }
            @Override public void onError(String m) { Toast.makeText(OfficerMainActivity.this, m, Toast.LENGTH_LONG).show(); }
        });
    }
}

package com.mekongbank.app.ui.officer;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.mekongbank.app.R;
import com.mekongbank.app.databinding.ActivityOfficerBinding;
import com.mekongbank.app.databinding.SheetConfirmLogoutBinding;
import com.mekongbank.app.ui.common.LoginActivity;
import com.mekongbank.app.ui.customer.MapFragment;
import com.mekongbank.app.util.Session;

public class OfficerMainActivity extends AppCompatActivity {
    private ActivityOfficerBinding b;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        b = ActivityOfficerBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        if (s == null) {
            loadFragment(new OfficerCustomersFragment());
        }

        b.officerBottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            Fragment frag;
            if (id == R.id.nav_officer_policies) {
                frag = new OfficerPoliciesFragment();
            } else if (id == R.id.nav_officer_branches) {
                frag = new MapFragment();
            } else {
                frag = new OfficerCustomersFragment();
            }
            loadFragment(frag);
            return true;
        });

        b.btnLogout.setOnClickListener(v -> {
            SheetConfirmLogoutBinding sb = SheetConfirmLogoutBinding.inflate(getLayoutInflater());
            BottomSheetDialog dialog = new BottomSheetDialog(this);
            dialog.setContentView(sb.getRoot());

            sb.btnCancel.setOnClickListener(x -> dialog.dismiss());
            sb.btnLogoutConfirm.setOnClickListener(x -> {
                dialog.dismiss();
                FirebaseAuth.getInstance().signOut();
                Session.user = null;
                startActivity(new Intent(this, LoginActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
            });

            dialog.show();
        });
    }

    private void loadFragment(Fragment f) {
        getSupportFragmentManager().beginTransaction().replace(R.id.officerContainer, f).commit();
    }
}

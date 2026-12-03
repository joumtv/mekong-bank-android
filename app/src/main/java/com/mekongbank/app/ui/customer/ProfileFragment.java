package com.mekongbank.app.ui.customer;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.mekongbank.app.R;
import com.mekongbank.app.databinding.FragmentProfileBinding;
import com.mekongbank.app.databinding.SheetConfirmLogoutBinding;
import com.mekongbank.app.databinding.SheetEditProfileBinding;
import com.mekongbank.app.databinding.SheetPasswordVerifyBinding;
import com.mekongbank.app.model.AppUser;
import com.mekongbank.app.ui.common.LoginActivity;
import com.mekongbank.app.util.Fmt;
import com.mekongbank.app.util.Session;

import java.util.Calendar;

public class ProfileFragment extends Fragment {
    private FragmentProfileBinding b;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        b = FragmentProfileBinding.inflate(i, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        updateProfileDisplay();

        b.itemPersonalInfo.setOnClickListener(x -> showPasswordPromptForProfile());
        b.itemSecurity.setOnClickListener(x -> showSecurityDialog());
        b.itemManageCards.setOnClickListener(x -> ((MainActivity) requireActivity()).handleAction("cards"));
        b.itemHelpSupport.setOnClickListener(x -> ((MainActivity) requireActivity()).handleAction("chat"));
        b.itemFindBranch.setOnClickListener(x -> ((MainActivity) requireActivity()).handleAction("branches"));
        b.btnLogout.setOnClickListener(x -> confirmLogout());
    }

    private void confirmLogout() {
        SheetConfirmLogoutBinding sb = SheetConfirmLogoutBinding.inflate(getLayoutInflater());
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        dialog.setContentView(sb.getRoot());

        sb.btnCancel.setOnClickListener(v -> dialog.dismiss());
        sb.btnLogoutConfirm.setOnClickListener(v -> {
            dialog.dismiss();
            FirebaseAuth.getInstance().signOut();
            Session.user = null;
            startActivity(new Intent(requireContext(), LoginActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
        });

        dialog.show();
    }

    private void updateProfileDisplay() {
        AppUser u = Session.user;
        if (u != null) {
            String name = u.fullName != null && !u.fullName.isEmpty() ? u.fullName : "Minh Tran";
            b.tvProfileName.setText(name);
            b.tvAvatarCircle.setText(Fmt.initial(name));

            int year = 2023;
            if (u.createdAt > 0) {
                Calendar cal = Calendar.getInstance();
                cal.setTimeInMillis(u.createdAt);
                year = cal.get(Calendar.YEAR);
            }
            b.tvMemberSince.setText("Customer since " + year);

            b.badgeVerified.setVisibility(View.VISIBLE);
            b.tvVerified.setText(u.faceEnrolled ? "Verified" : "Unverified");
        }
    }

    private void showPasswordPromptForProfile() {
        SheetPasswordVerifyBinding sb = SheetPasswordVerifyBinding.inflate(getLayoutInflater());
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        dialog.setContentView(sb.getRoot());

        sb.btnCancel.setOnClickListener(v -> dialog.dismiss());
        sb.btnVerify.setOnClickListener(v -> {
            String pass = String.valueOf(sb.etPassword.getText()).trim();
            if (pass.isEmpty()) {
                sb.etPassword.setError("Password is required");
                return;
            }
            FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
            if (firebaseUser != null && firebaseUser.getEmail() != null) {
                FirebaseAuth.getInstance().signInWithEmailAndPassword(firebaseUser.getEmail(), pass)
                        .addOnSuccessListener(authResult -> {
                            dialog.dismiss();
                            showEditProfileSheet();
                        })
                        .addOnFailureListener(e -> sb.etPassword.setError("Incorrect password"));
            } else {
                Toast.makeText(requireContext(), "User session not found", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }

    private void showEditProfileSheet() {
        SheetEditProfileBinding sb = SheetEditProfileBinding.inflate(getLayoutInflater());
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        dialog.setContentView(sb.getRoot());

        AppUser u = Session.user;
        if (u != null) {
            sb.etName.setText(u.fullName);
            sb.etPhone.setText(u.phone);
            sb.etEmail.setText(u.email);
            sb.etEkyc.setText(u.faceEnrolled ? "✓ Verified via eKYC Biometrics" : "Unverified");
        }

        sb.btnClose.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void showSecurityDialog() {
        AppUser u = Session.user;
        boolean verified = u != null && u.faceEnrolled;
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Security & Privacy")
                .setIcon(R.drawable.ic_shield)
                .setMessage(verified ?
                        "✓ Identity verified via eKYC biometrics.\n\nPasscode & 2FA active and fully secured." :
                        "Identity not yet verified with eKYC biometrics.\n\nPlease visit a branch to complete face enrollment and verify your identity.");

        if (verified) {
            builder.setPositiveButton("OK", null);
        } else {
            builder.setPositiveButton("Find nearest branches", (dialog, which) -> {
                dialog.dismiss();
                if (requireActivity() instanceof MainActivity) {
                    ((MainActivity) requireActivity()).handleAction("branches");
                }
            });
            builder.setNegativeButton("Cancel", null);
        }
        androidx.appcompat.app.AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> {
            android.widget.Button posBtn = dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE);
            if (posBtn != null) {
                posBtn.setTextColor(requireContext().getColor(R.color.green_dark));
            }
            android.widget.Button negBtn = dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE);
            if (negBtn != null) {
                negBtn.setTextColor(requireContext().getColor(R.color.green_dark));
            }
        });
        dialog.show();
    }

    @Override
    public void onDestroyView() {
        b = null;
        super.onDestroyView();
    }
}

package com.mekongbank.app.util;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.mekongbank.app.model.AppUser;

/** Holds the signed-in user's profile for the lifetime of the process. */
public final class Session {
    private Session() {}
    public static AppUser user;
    public static String primaryAccountId;
    public static String officerEmail;
    public static String officerPassword;

    public static String getHeaderName() {
        if (user != null && user.fullName != null && !user.fullName.isEmpty()) {
            return user.fullName;
        }
        FirebaseUser fb = FirebaseAuth.getInstance().getCurrentUser();
        if (fb != null && fb.getEmail() != null) {
            String email = fb.getEmail();
            int at = email.indexOf('@');
            return at > 0 ? email.substring(0, at) : email;
        }
        return "User";
    }
}

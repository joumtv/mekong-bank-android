package com.mekongbank.app.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;

/** Firestore: users/{uid}. role = "customer" | "officer". */
public class AppUser {
    @DocumentId public String id;
    public String fullName;
    public String email;
    public String phone;
    public String role;
    public boolean faceEnrolled;
    public long createdAt;
    public boolean locked;

    @Exclude
    public boolean isOfficer() { return "officer".equals(role); }
}

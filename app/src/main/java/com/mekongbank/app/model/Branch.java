package com.mekongbank.app.model;

import com.google.firebase.firestore.DocumentId;

/** Firestore: branches/{id}. */
public class Branch {
    @DocumentId public String id;
    public String name;
    public String address;
    public double lat;
    public double lng;
}

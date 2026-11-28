package com.mekongbank.app.model;

import com.google.firebase.firestore.DocumentId;

/** Firestore: transactions/{auto}. amount is signed: negative = money out. */
public class Txn {
    @DocumentId public String id;
    public String ownerUid;
    public String accountId;
    public String refAccountId;   // e.g. the mortgage paid by this payment
    public String type;           // transfer_out, transfer_in, deposit, withdraw, bill, loan_payment
    public String title;
    public String counterparty;
    public String bank;
    public String note;
    public String category;
    public String status;
    public long amount;
    public long timestamp;
    public long balanceAfter;
}

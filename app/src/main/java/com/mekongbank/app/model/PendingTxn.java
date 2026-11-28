package com.mekongbank.app.model;

import com.mekongbank.app.Config;

import java.io.Serializable;

/** A money movement that has been reviewed by the user but not yet authorised (OTP). */
public class PendingTxn implements Serializable {
    public static final String TRANSFER_SAME = "TRANSFER_SAME";
    public static final String TRANSFER_OTHER = "TRANSFER_OTHER";
    public static final String WITHDRAW = "WITHDRAW";
    public static final String BILL = "BILL";
    public static final String LOAN_PAY = "LOAN_PAY";

    public final String kind;
    public final String fromAccountId;
    public final long amount;
    public String toAccountId;
    public String toName;
    public String bank;
    public String note;
    public String title;
    public String senderName;
    public String category;

    public PendingTxn(String kind, String fromAccountId, long amount) {
        this.kind = kind;
        this.fromAccountId = fromAccountId;
        this.amount = amount;
    }

    public boolean highValue() { return amount >= Config.HIGH_VALUE_THRESHOLD; }
}

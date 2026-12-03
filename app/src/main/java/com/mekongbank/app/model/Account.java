package com.mekongbank.app.model;

import com.google.firebase.firestore.DocumentId;

import java.util.Calendar;

/**
 * Firestore: accounts/{accountNumber}. type = "checking" | "saving" | "mortgage".
 * For a mortgage, {@code balance} is the outstanding principal.
 */
public class Account {
    public static final String CHECKING = "checking", SAVING = "saving", MORTGAGE = "mortgage";

    @DocumentId public String id;          // = 10-digit account number
    public String ownerUid;
    public String type;
    public String name;
    public long balance;
    public double interestRate;            // saving: % per year
    public long loanPrincipal;             // mortgage: original amount
    public double loanRate;                // mortgage: % per year
    public int loanTermMonths;
    public String payFrequency;            // "monthly" | "biweekly"
    public long nextPaymentDate;           // millis
    public long createdAt;
    public boolean locked;                 // true if frozen/locked by bank officer

    public long monthlyProfit() {
        return Math.round(balance * interestRate / 100.0 / 12.0);
    }

    public double periodsPerYear() { return "biweekly".equals(payFrequency) ? 26 : 12; }

    public double periodRate() { return loanRate / 100.0 / periodsPerYear(); }

    /** Standard annuity payment (PMT) for the mortgage. */
    public long installment() {
        double ppy = periodsPerYear();
        int n = (int) Math.round(loanTermMonths / 12.0 * ppy);
        if (n <= 0) return 0;
        double r = periodRate();
        if (r == 0) return Math.round((double) loanPrincipal / n);
        return Math.round(loanPrincipal * r / (1 - Math.pow(1 + r, -n)));
    }

    public String frequencyLabel() { return "biweekly".equals(payFrequency) ? "every 2 weeks" : "per month"; }

    public static long nextDue(long from, String frequency) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(from);
        if ("biweekly".equals(frequency)) c.add(Calendar.DAY_OF_YEAR, 14); else c.add(Calendar.MONTH, 1);
        return c.getTimeInMillis();
    }

    public String typeLabel() {
        switch (type == null ? "" : type) {
            case SAVING: return "Savings";
            case MORTGAGE: return "Mortgage";
            default: return "Checking";
        }
    }
}

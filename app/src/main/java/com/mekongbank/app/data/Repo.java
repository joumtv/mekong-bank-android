package com.mekongbank.app.data;

import android.content.Context;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Transaction;
import com.google.firebase.firestore.WriteBatch;
import com.mekongbank.app.Config;
import com.mekongbank.app.model.Account;
import com.mekongbank.app.model.AppUser;
import com.mekongbank.app.model.Branch;
import com.mekongbank.app.model.PendingTxn;
import com.mekongbank.app.model.Txn;
import com.mekongbank.app.util.Fmt;
import com.mekongbank.app.util.NotificationHelper;
import com.mekongbank.app.util.Session;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Single access point to Firestore. Collections:
 *  users/{uid}, accounts/{accountNumber}, transactions/{auto}, branches/{id}, faces/{uid}
 */
public final class Repo {
    private Repo() {}

    public static Context context;

    public interface Callback<T> { void onSuccess(T result); void onError(String message); }
    public interface Listener<T> { void onChange(T value); }

    private static FirebaseFirestore db() { return FirebaseFirestore.getInstance(); }

    public static String uid() { return FirebaseAuth.getInstance().getUid(); }

    private static String msg(Exception e) { return e.getMessage() == null ? "Something went wrong" : e.getMessage(); }

    private static FirebaseFirestoreException fail(String m) {
        return new FirebaseFirestoreException(m, FirebaseFirestoreException.Code.ABORTED);
    }

    // ------------------------------------------------------------------ users

    public static void getUser(String uid, Callback<AppUser> cb) {
        db().collection("users").document(uid).get()
                .addOnSuccessListener(d -> {
                    AppUser u = d.toObject(AppUser.class);
                    if (u == null) cb.onError("User profile not found. Ask a bank officer to set up your account.");
                    else cb.onSuccess(u);
                })
                .addOnFailureListener(e -> cb.onError(msg(e)));
    }

    public static void updateProfile(String uid, String name, String phone, String email, Callback<Void> cb) {
        Map<String, Object> m = new HashMap<>();
        m.put("fullName", name);
        m.put("phone", phone);
        if (email != null && !email.isEmpty()) m.put("email", email);
        db().collection("users").document(uid).update(m)
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(msg(e)));
    }

    public static void updateProfile(String uid, String name, String phone, Callback<Void> cb) {
        updateProfile(uid, name, phone, null, cb);
    }

    public static void updateUserLock(String uid, boolean locked, Callback<Void> cb) {
        db().collection("users").document(uid).update("locked", locked)
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(msg(e)));
    }

    public static void listCustomers(Callback<List<AppUser>> cb) {
        db().collection("users").whereEqualTo("role", "customer").get()
                .addOnSuccessListener(s -> cb.onSuccess(s.toObjects(AppUser.class)))
                .addOnFailureListener(e -> cb.onError(msg(e)));
    }

    /**
     * Officer creates a customer. A secondary FirebaseApp is used so that creating the new Auth user
     * does not sign the officer out (and the officer's password never has to be kept in memory).
     */
    public static void createCustomer(Context ctx, String name, String phone, String email, String pass,
                                      Account initialAccount, Callback<String> cb) {
        com.google.firebase.FirebaseApp secondary;
        try {
            secondary = com.google.firebase.FirebaseApp.getInstance("officer-create");
        } catch (IllegalStateException e) {
            secondary = com.google.firebase.FirebaseApp.initializeApp(ctx.getApplicationContext(),
                    com.google.firebase.FirebaseApp.getInstance().getOptions(), "officer-create");
        }
        FirebaseAuth auth2 = FirebaseAuth.getInstance(secondary);
        auth2.createUserWithEmailAndPassword(email, pass)
                .addOnSuccessListener(r -> {
                    if (r.getUser() == null) { cb.onError("Authentication failed"); return; }
                    String uid = r.getUser().getUid();
                    auth2.signOut();
                    Map<String, Object> u = new HashMap<>();
                    u.put("fullName", name);
                    u.put("email", email);
                    u.put("phone", phone);
                    u.put("role", "customer");
                    u.put("faceEnrolled", false);
                    u.put("createdAt", System.currentTimeMillis());
                    Account acc = initialAccount != null ? initialAccount : newAccount(uid, Account.CHECKING, "Everyday account");
                    acc.ownerUid = uid;
                    WriteBatch batch = db().batch();
                    batch.set(db().collection("users").document(uid), u);
                    batch.set(db().collection("accounts").document(acc.id), acc);
                    batch.commit().addOnSuccessListener(v -> cb.onSuccess(uid))
                            .addOnFailureListener(e -> cb.onError(msg(e)));
                })
                .addOnFailureListener(e -> cb.onError(msg(e)));
    }

    public static void saveFace(String uid, String base64, Callback<Void> cb) {
        Map<String, Object> m = new HashMap<>();
        m.put("faceBase64", base64);
        db().collection("faces").document(uid).set(m)
                .addOnSuccessListener(v -> {
                    db().collection("users").document(uid).update("faceEnrolled", true)
                            .addOnSuccessListener(r -> cb.onSuccess(null))
                            .addOnFailureListener(e -> cb.onError(msg(e)));
                })
                .addOnFailureListener(e -> cb.onError(msg(e)));
    }

    // ---------------------------------------------------------------- accounts

    public static ListenerRegistration listenAccounts(String uid, Listener<List<Account>> l) {
        return db().collection("accounts").whereEqualTo("ownerUid", uid).addSnapshotListener((snap, e) -> {
            if (snap == null) return;
            l.onChange(snap.toObjects(Account.class));
        });
    }

    public static void getAccount(String id, Callback<Account> cb) {
        db().collection("accounts").document(id).get()
                .addOnSuccessListener(d -> {
                    Account a = d.toObject(Account.class);
                    if (a != null) cb.onSuccess(a);
                    else cb.onError("Account not found");
                })
                .addOnFailureListener(e -> cb.onError(msg(e)));
    }

    public static void updateAccountLock(String accountId, boolean locked, Callback<Void> cb) {
        db().collection("accounts").document(accountId).update("locked", locked)
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(msg(e)));
    }

    public static Account newAccount(String uid, String type, String name) {
        Account a = new Account();
        a.id = String.format(java.util.Locale.US, "%010d",
                java.util.concurrent.ThreadLocalRandom.current().nextLong(1_000_000_000L, 10_000_000_000L));
        a.ownerUid = uid;
        a.type = type;
        a.name = name;
        a.balance = 0;
        a.createdAt = System.currentTimeMillis();
        return a;
    }

    public static void saveAccount(Account a, Callback<Void> cb) {
        db().collection("accounts").document(a.id).set(a)
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(msg(e)));
    }

    public static void updateSavingRate(String accountId, double rate, Callback<Void> cb) {
        db().collection("accounts").document(accountId).update("interestRate", rate)
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(msg(e)));
    }

    public static void applyRateToAllSavings(double rate, Callback<Integer> cb) {
        db().collection("accounts").whereEqualTo("type", Account.SAVING).get()
                .addOnSuccessListener(s -> {
                    WriteBatch b = db().batch();
                    for (com.google.firebase.firestore.DocumentSnapshot d : s.getDocuments()) {
                        b.update(d.getReference(), "interestRate", rate);
                    }
                    b.commit().addOnSuccessListener(v -> cb.onSuccess(s.size()))
                            .addOnFailureListener(e -> cb.onError(msg(e)));
                })
                .addOnFailureListener(e -> cb.onError(msg(e)));
    }

    // ----------------------------------------------------------- transactions

    public static ListenerRegistration listenTxns(String uid, Listener<List<Txn>> l) {
        return db().collection("transactions").whereEqualTo("ownerUid", uid).addSnapshotListener((snap, e) -> {
            if (snap == null) return;
            List<Txn> list = snap.toObjects(Txn.class);
            Collections.sort(list, (a, b) -> Long.compare(b.timestamp, a.timestamp));
            l.onChange(list);
        });
    }

    private static void log(Transaction tx, String owner, String accountId, String refAccountId, String type,
                            String title, long amount, String counterparty, String bank, String note, String category, long balanceAfter) {
        Map<String, Object> m = new HashMap<>();
        m.put("ownerUid", owner);
        m.put("accountId", accountId);
        m.put("refAccountId", refAccountId);
        m.put("type", type);
        m.put("title", title);
        m.put("amount", amount);
        m.put("counterparty", counterparty);
        m.put("bank", bank);
        m.put("note", note);
        m.put("category", category != null && !category.isEmpty() ? category : "Other");
        m.put("balanceAfter", balanceAfter);
        m.put("status", "success");
        m.put("timestamp", System.currentTimeMillis());
        tx.set(db().collection("transactions").document(), m);
    }

    /**
     * Validates and persists an authorised transaction atomically.
     * Callback returns the sender's new balance.
     */
    public static void execute(PendingTxn p, Callback<Long> cb) {
        String me = uid();
        DocumentReference fromRef = db().collection("accounts").document(p.fromAccountId);
        DocumentReference toRef = p.toAccountId == null ? null : db().collection("accounts").document(p.toAccountId);

        db().runTransaction((Transaction.Function<Long>) tx -> {
            Account a = tx.get(fromRef).toObject(Account.class);
            Account b = toRef == null ? null : tx.get(toRef).toObject(Account.class);   // all reads first

            if (a == null) throw fail("Source account not found");
            if (me == null || !me.equals(a.ownerUid)) throw fail("This is not your account");
            if (p.amount < Config.MIN_AMOUNT) throw fail("Minimum amount is " + Config.MIN_AMOUNT + " VND");
            if (Account.MORTGAGE.equals(a.type)) throw fail("Cannot pay from a mortgage account");
            if (a.balance < p.amount) throw fail("Insufficient balance");

            long newBalance = a.balance - p.amount;
            switch (p.kind) {
                case PendingTxn.TRANSFER_SAME: {
                    if (b == null) throw fail("Recipient account not found");
                    if (Account.MORTGAGE.equals(b.type)) throw fail("Recipient account cannot receive transfers");
                    if (b.id.equals(a.id)) throw fail("You cannot transfer to yourself");
                    tx.update(fromRef, "balance", newBalance);
                    long receiverNewBalance = b.balance + p.amount;
                    tx.update(toRef, "balance", receiverNewBalance);
                    log(tx, a.ownerUid, a.id, null, "transfer_out", "Transfer to " + p.toName, -p.amount, p.toName, "Mekong Bank", p.note, p.category, newBalance);
                    log(tx, b.ownerUid, b.id, null, "transfer_in", "Transfer from " + p.senderName, p.amount, p.senderName, "Mekong Bank", p.note, p.category, receiverNewBalance);
                    break;
                }
                case PendingTxn.TRANSFER_OTHER: {
                    tx.update(fromRef, "balance", newBalance);
                    log(tx, a.ownerUid, a.id, null, "transfer_out", "Transfer to " + p.toName, -p.amount, p.toName, p.bank, p.note, p.category, newBalance);
                    break;
                }
                case PendingTxn.WITHDRAW: {
                    tx.update(fromRef, "balance", newBalance);
                    log(tx, a.ownerUid, a.id, null, "withdraw", "Cash withdrawal", -p.amount, "ATM / counter", "Mekong Bank", p.note, "Bills & home", newBalance);
                    break;
                }
                case PendingTxn.BILL: {
                    tx.update(fromRef, "balance", newBalance);
                    log(tx, a.ownerUid, a.id, null, "bill", p.title, -p.amount, p.toName, null, p.note, "Bills & home", newBalance);
                    break;
                }
                case PendingTxn.LOAN_PAY: {
                    if (b == null || !Account.MORTGAGE.equals(b.type) || !me.equals(b.ownerUid)) throw fail("Mortgage account not found");
                    long interest = Math.round(b.balance * b.periodRate());
                    long principalPart = Math.max(0, p.amount - interest);
                    tx.update(fromRef, "balance", newBalance);
                    tx.update(toRef, "balance", Math.max(0, b.balance - principalPart),
                            "nextPaymentDate", Account.nextDue(Math.max(b.nextPaymentDate, System.currentTimeMillis()), b.payFrequency));
                    log(tx, a.ownerUid, a.id, b.id, "loan_payment", "Mortgage payment · " + b.name, -p.amount, b.name, "Mekong Bank", p.note, "Bills & home", newBalance);
                    break;
                }
                default:
                    throw fail("Unknown transaction type");
            }
            return newBalance;
        }).addOnSuccessListener(res -> {
            if (context != null) {
                NotificationHelper.showTxnNotification(context, "Transaction Successful", "Successfully processed " + Fmt.vnd(p.amount));
            }
            cb.onSuccess(res);
        }).addOnFailureListener(e -> cb.onError(msg(e)));
    }

    /** Credits an account after a successful VNPay payment. Returns the new balance. */
    public static void deposit(String accountId, long amount, String note, Callback<Long> cb) {
        String me = uid();
        DocumentReference ref = db().collection("accounts").document(accountId);
        db().runTransaction((Transaction.Function<Long>) tx -> {
            Account a = tx.get(ref).toObject(Account.class);
            if (a == null || me == null) throw fail("Account not found");
            if (Account.MORTGAGE.equals(a.type)) throw fail("Cannot deposit into a mortgage account");
            if (amount < Config.MIN_AMOUNT) throw fail("Amount is too small");
            long nb = a.balance + amount;
            tx.update(ref, "balance", nb);
            log(tx, a.ownerUid, a.id, null, "deposit", "Deposit via VNPay", amount, "VNPay", null, note, "Other", nb);
            return nb;
        }).addOnSuccessListener(res -> {
            if (context != null) {
                NotificationHelper.showTxnNotification(context, "Deposit Successful", "Added " + Fmt.vnd(amount) + " to your account.");
            }
            cb.onSuccess(res);
        }).addOnFailureListener(e -> cb.onError(msg(e)));
    }

    /** Bank officer counter cash deposit at branch counter (No VNPay). */
    public static void cashDeposit(String accountId, long amount, String note, Callback<Long> cb) {
        DocumentReference ref = db().collection("accounts").document(accountId);
        db().runTransaction((Transaction.Function<Long>) tx -> {
            Account a = tx.get(ref).toObject(Account.class);
            if (a == null) throw fail("Account not found");
            if (Account.MORTGAGE.equals(a.type)) throw fail("Cannot deposit into a mortgage account");
            if (amount < Config.MIN_AMOUNT) throw fail("Amount is too small");
            long nb = a.balance + amount;
            tx.update(ref, "balance", nb);
            log(tx, a.ownerUid, a.id, null, "deposit", "Branch cash deposit", amount, "Bank Teller (Cash)", "Mekong Bank", note != null && !note.isEmpty() ? note : "Counter cash deposit", "Other", nb);
            return nb;
        }).addOnSuccessListener(res -> {
            if (context != null) {
                NotificationHelper.showTxnNotification(context, "Cash Deposit Successful", "Teller deposited " + Fmt.vnd(amount) + " cash.");
            }
            cb.onSuccess(res);
        }).addOnFailureListener(e -> cb.onError(msg(e)));
    }

    /** Bank officer counter cash withdrawal at branch counter. */
    public static void cashWithdraw(String accountId, long amount, String note, Callback<Long> cb) {
        DocumentReference ref = db().collection("accounts").document(accountId);
        db().runTransaction((Transaction.Function<Long>) tx -> {
            Account a = tx.get(ref).toObject(Account.class);
            if (a == null) throw fail("Account not found");
            if (a.balance < amount) throw fail("Insufficient account balance for cash withdrawal");
            long nb = a.balance - amount;
            tx.update(ref, "balance", nb);
            log(tx, a.ownerUid, a.id, null, "withdraw", "Branch cash withdrawal", -amount, "Bank Teller (Cash)", "Mekong Bank", note != null && !note.isEmpty() ? note : "Counter cash withdrawal", "Bills & home", nb);
            return nb;
        }).addOnSuccessListener(res -> {
            if (context != null) {
                NotificationHelper.showTxnNotification(context, "Cash Withdrawal Successful", "Teller disbursed " + Fmt.vnd(amount) + " cash.");
            }
            cb.onSuccess(res);
        }).addOnFailureListener(e -> cb.onError(msg(e)));
    }

    // --------------------------------------------------------------- branches

    public static void loadBranches(Callback<List<Branch>> cb) {
        db().collection("branches").get()
                .addOnSuccessListener(s -> cb.onSuccess(s.toObjects(Branch.class)))
                .addOnFailureListener(e -> cb.onError(msg(e)));
    }

    /** Sample branches in Ho Chi Minh City (approximate coordinates). */
    public static void seedBranches(Callback<Integer> cb) {
        Object[][] data = {
                {"b1", "Mekong Bank - District 7", "19 Nguyen Huu Tho, District 7", 10.7324, 106.6993},
                {"b2", "Mekong Bank - Phu My Hung", "Nguyen Van Linh, District 7", 10.7298, 106.7219},
                {"b3", "Mekong Bank - Ben Thanh", "Le Loi, District 1", 10.7725, 106.6980},
                {"b4", "Mekong Bank - Tan Binh", "Cong Hoa, Tan Binh District", 10.8010, 106.6520},
                {"b5", "Mekong Bank - Thu Duc", "Vo Van Ngan, Thu Duc City", 10.8500, 106.7717},
        };
        WriteBatch b = db().batch();
        for (Object[] r : data) {
            Map<String, Object> m = new HashMap<>();
            m.put("name", r[1]);
            m.put("address", r[2]);
            m.put("lat", r[3]);
            m.put("lng", r[4]);
            b.set(db().collection("branches").document((String) r[0]), m);
        }
        b.commit().addOnSuccessListener(v -> cb.onSuccess(data.length))
                .addOnFailureListener(e -> cb.onError(msg(e)));
    }
}
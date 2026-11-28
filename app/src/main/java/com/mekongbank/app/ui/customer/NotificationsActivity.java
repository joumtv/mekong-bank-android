package com.mekongbank.app.ui.customer;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.firestore.ListenerRegistration;
import com.mekongbank.app.data.Repo;
import com.mekongbank.app.databinding.ActivityNotificationsBinding;
import com.mekongbank.app.model.Account;
import com.mekongbank.app.model.Txn;
import com.mekongbank.app.ui.common.NotificationsAdapter;
import com.mekongbank.app.util.Fmt;
import com.mekongbank.app.util.NotificationPrefs;
import com.mekongbank.app.util.Session;

import java.util.ArrayList;
import java.util.List;

/** Notifications activity showing transaction alerts in card feed format. */
public class NotificationsActivity extends AppCompatActivity {
    private ActivityNotificationsBinding b;
    private ListenerRegistration regTxns, regAccounts;
    private final NotificationsAdapter adapter = new NotificationsAdapter();
    private List<Txn> all = new ArrayList<>();
    private long totalAccountBalance = 0;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        b = ActivityNotificationsBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        // Mark all as read when opening notifications
        NotificationPrefs.setLastViewed(this, System.currentTimeMillis());

        updateHeader();
        b.rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        b.rvNotifications.setAdapter(adapter);

        b.btnReadAll.setOnClickListener(v -> {
            NotificationPrefs.setLastViewed(this, System.currentTimeMillis());
            Toast.makeText(this, "All notifications marked as read", Toast.LENGTH_SHORT).show();
            finish();
        });

        String uid = Repo.uid();
        if (uid != null) {
            regAccounts = Repo.listenAccounts(uid, list -> {
                totalAccountBalance = 0;
                for (Account a : list) {
                    totalAccountBalance += a.balance;
                }
                filterAndRender();
            });
            regTxns = Repo.listenTxns(uid, list -> {
                all = list;
                filterAndRender();
            });
        }
    }

    private void filterAndRender() {
        long runningBal = totalAccountBalance;
        long[] balances = new long[all.size()];
        for (int i = 0; i < all.size(); i++) {
            balances[i] = all.get(i).balanceAfter > 0 ? all.get(i).balanceAfter : runningBal;
            runningBal -= all.get(i).amount;
        }
        adapter.set(all, balances);
        b.tvEmpty.setVisibility(all.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void updateHeader() {
        String name = Session.user == null ? "MT" : Session.user.fullName;
        b.header.tvAvatar.setText(Fmt.initial(name));
        b.header.tvAvatar.setOnClickListener(v -> finish());
        b.header.btnNotification.setOnClickListener(v -> Toast.makeText(this, "You are viewing notifications", Toast.LENGTH_SHORT).show());
    }

    @Override
    protected void onDestroy() {
        if (regTxns != null) regTxns.remove();
        if (regAccounts != null) regAccounts.remove();
        super.onDestroy();
    }
}

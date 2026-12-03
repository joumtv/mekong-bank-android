package com.mekongbank.app.ui.customer;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.ListenerRegistration;
import com.mekongbank.app.R;
import com.mekongbank.app.data.Repo;
import com.mekongbank.app.databinding.ActivityMainBinding;
import com.mekongbank.app.databinding.SheetChatBinding;
import com.mekongbank.app.databinding.SheetChatHistoryBinding;
import com.mekongbank.app.model.AppUser;
import com.mekongbank.app.model.ChatMsg;
import com.mekongbank.app.model.ChatSession;
import com.mekongbank.app.model.Txn;
import com.mekongbank.app.ui.common.ChatAdapter;
import com.mekongbank.app.ui.common.ChatHistoryAdapter;
import com.mekongbank.app.util.ChatBot;
import com.mekongbank.app.util.ChatHistoryManager;
import com.mekongbank.app.util.Fmt;
import com.mekongbank.app.util.NotificationHelper;
import com.mekongbank.app.util.NotificationPrefs;
import com.mekongbank.app.util.Session;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Customer shell: bottom navigation hosting Home, Cards, Pay, Insights, Profile. */
public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding b;
    private ListenerRegistration regNotifTxns;

    private final ActivityResultLauncher<String> notifPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), ok -> { });

    public void openQrScanner() {
        startActivity(new Intent(this, ScanQrActivity.class));
    }

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        Repo.context = getApplicationContext();

        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS);   // needed to show OTP notifications
        }

        if (Session.user != null) {
            init(s);
        } else {
            String uid = Repo.uid();
            if (uid == null) {
                finish();
                return;
            }
            Repo.getUser(uid, new Repo.Callback<AppUser>() {
                @Override public void onSuccess(AppUser u) {
                    if (u != null) {
                        Session.user = u;
                        init(s);
                    } else {
                        AppUser def = new AppUser();
                        def.id = uid;
                        def.fullName = "Mekong User";
                        def.role = "customer";
                        Session.user = def;
                        init(s);
                    }
                }
                @Override public void onError(String m) {
                    AppUser def = new AppUser();
                    def.id = uid;
                    def.fullName = "Mekong User";
                    def.role = "customer";
                    Session.user = def;
                    init(s);
                }
            });
        }

        String uid = Repo.uid();
        if (uid != null) {
            regNotifTxns = Repo.listenTxns(uid, this::updateNotificationBadge);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        String uid = Repo.uid();
        if (uid != null) {
            Repo.listenTxns(uid, this::updateNotificationBadge);
        }
    }

    private final java.util.Set<String> notifiedTxIds = new java.util.HashSet<>();
    private boolean initialLoadDone = false;

    private void updateNotificationBadge(List<Txn> list) {
        long lastViewed = NotificationPrefs.getLastViewed(this);
        int unread = 0;
        for (Txn t : list) {
            if (t.timestamp > lastViewed) {
                unread++;
            }
            if (initialLoadDone && t.id != null && !notifiedTxIds.contains(t.id) && t.timestamp > System.currentTimeMillis() - 20000) {
                notifiedTxIds.add(t.id);
                String title = t.amount > 0 ? "Money Received!" : "Transaction Processed";
                String body = (t.title != null ? t.title : "Transaction") + ": " + (t.amount > 0 ? "+" : "") + Fmt.vnd(t.amount);
                NotificationHelper.showTxnNotification(this, title, body);
            }
            if (t.id != null) notifiedTxIds.add(t.id);
        }
        initialLoadDone = true;
        if (b != null && b.header.tvNotifBadge != null) {
            if (unread > 0) {
                b.header.tvNotifBadge.setVisibility(View.VISIBLE);
                b.header.tvNotifBadge.setText(unread > 9 ? "9+" : String.valueOf(unread));
            } else {
                b.header.tvNotifBadge.setVisibility(View.GONE);
            }
        }
    }

    private void init(Bundle saved) {
        updateHeader();
        b.fabChat.setOnClickListener(v -> showChatDialog());

        b.bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            Fragment f;
            if (id == R.id.nav_cards) f = new CardsFragment();
            else if (id == R.id.nav_pay) f = new PayFragment();
            else if (id == R.id.nav_insights) f = new InsightsFragment();
            else if (id == R.id.nav_profile) f = new ProfileFragment();
            else f = new HomeFragment();
            getSupportFragmentManager().beginTransaction().replace(R.id.container, f).commit();
            return true;
        });
        if (saved == null) b.bottomNav.setSelectedItemId(R.id.nav_home);
    }

    private void updateHeader() {
        String name = Session.user == null ? "MT" : Session.user.fullName;
        b.header.tvAvatar.setText(Fmt.initial(name));
        b.header.tvAvatar.setOnClickListener(v -> b.bottomNav.setSelectedItemId(R.id.nav_profile));
        b.header.btnNotification.setOnClickListener(v -> startActivity(new Intent(this, NotificationsActivity.class)));
    }

    /** Pop-up Chatbot Assistant Dialog */
    public void showChatDialog() {
        SheetChatBinding sb = SheetChatBinding.inflate(getLayoutInflater());
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        dialog.setContentView(sb.getRoot());

        ChatAdapter adapter = new ChatAdapter(action -> {
            dialog.dismiss();
            handleAction(action);
        });
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        sb.rvChat.setLayoutManager(lm);
        sb.rvChat.setAdapter(adapter);

        final boolean[] viewingPastChat = {false};

        Runnable startNewChat = () -> {
            saveChatSession(adapter, viewingPastChat[0]);
            viewingPastChat[0] = false;
            sb.btnHistory.setText("History");
            adapter.setItems(new ArrayList<>());
            String name = Session.user == null ? "" : Fmt.firstName(Session.user.fullName);
            adapter.add(ChatMsg.bot("Hi " + name + "! Ask me to pay a bill, top up your phone, show this month's transactions, or find a branch."));
        };

        startNewChat.run();

        sb.btnHistory.setOnClickListener(x -> {
            if (viewingPastChat[0]) {
                startNewChat.run();
            } else {
                showHistoryDialog(adapter, viewingPastChat, sb);
            }
        });

        for (String q : new String[]{"Pay electricity bill", "Top up my phone", "This month's transactions", "Nearest branch"}) {
            Chip chip = new Chip(this);
            chip.setText(q);
            chip.setOnClickListener(x -> sendChatMsg(sb, adapter, q, viewingPastChat));
            sb.chips.addView(chip);
        }

        sb.btnSend.setOnClickListener(x -> {
            String t = String.valueOf(sb.etMsg.getText()).trim();
            if (!t.isEmpty()) { sb.etMsg.setText(""); sendChatMsg(sb, adapter, t, viewingPastChat); }
        });

        sb.btnClose.setOnClickListener(x -> {
            saveChatSession(adapter, viewingPastChat[0]);
            dialog.dismiss();
        });

        dialog.setOnDismissListener(d -> saveChatSession(adapter, viewingPastChat[0]));
        dialog.show();
    }

    private void showHistoryDialog(ChatAdapter adapter, boolean[] viewingPastChat, SheetChatBinding sb) {
        List<ChatSession> sessions = ChatHistoryManager.getSessions(this);
        if (sessions.isEmpty()) {
            Toast.makeText(this, "No previous chat history", Toast.LENGTH_SHORT).show();
            return;
        }

        SheetChatHistoryBinding hb = SheetChatHistoryBinding.inflate(getLayoutInflater());
        BottomSheetDialog historyDialog = new BottomSheetDialog(this);
        historyDialog.setContentView(hb.getRoot());

        hb.rvHistory.setLayoutManager(new LinearLayoutManager(this));
        hb.rvHistory.setAdapter(new ChatHistoryAdapter(sessions, selected -> {
            historyDialog.dismiss();
            viewingPastChat[0] = true;
            sb.btnHistory.setText("New Chat");
            adapter.setItems(selected.messages);
            Toast.makeText(this, "Viewing past chat: " + selected.title, Toast.LENGTH_SHORT).show();
        }));

        hb.btnClose.setOnClickListener(v -> historyDialog.dismiss());
        historyDialog.show();
    }

    private void saveChatSession(ChatAdapter adapter, boolean viewingPastChat) {
        if (viewingPastChat) return;
        List<ChatMsg> msgs = adapter != null ? adapter.getItems() : null;
        if (msgs != null && msgs.size() > 1) {
            String title = "Chat Session";
            for (ChatMsg m : msgs) {
                if (m.fromUser) {
                    title = m.text;
                    if (title.length() > 30) title = title.substring(0, 30) + "...";
                    break;
                }
            }
            if (!title.equals("Chat Session")) {
                ChatSession session = new ChatSession(String.valueOf(System.currentTimeMillis()), title, System.currentTimeMillis(), new ArrayList<>(msgs));
                ChatHistoryManager.saveSession(this, session);
            }
        }
    }

    private void sendChatMsg(SheetChatBinding sb, ChatAdapter adapter, String text, boolean[] viewingPastChat) {
        if (viewingPastChat[0]) {
            viewingPastChat[0] = false;
            sb.btnHistory.setText("History");
        }
        adapter.add(ChatMsg.user(text));
        sb.rvChat.scrollToPosition(adapter.last());
        ChatBot.reply(text, m -> {
            adapter.add(m);
            sb.rvChat.scrollToPosition(adapter.last());
        });
    }

    /** Central router used by buttons, service tiles and the chatbot's action links. */
    public void handleAction(String action) {
        switch (action) {
            case "transfer": startActivity(new Intent(this, TransferActivity.class)); break;
            case "history": startActivity(new Intent(this, HistoryActivity.class)); break;
            case "accounts": case "cards": b.bottomNav.setSelectedItemId(R.id.nav_cards); break;
            case "pay": b.bottomNav.setSelectedItemId(R.id.nav_pay); break;
            case "scan": case "qr": openQrScanner(); break;
            case "insights": b.bottomNav.setSelectedItemId(R.id.nav_insights); break;
            case "chat": showChatDialog(); break;
            case "profile": b.bottomNav.setSelectedItemId(R.id.nav_profile); break;
            case "branches": case "map":
                getSupportFragmentManager().beginTransaction().replace(R.id.container, new MapFragment()).commit();
                break;
            case "topup": case "electricity": case "water": case "flight":
            case "movie": case "hotel": case "shop":
                startActivity(new Intent(this, ServiceActivity.class).putExtra(ServiceActivity.EXTRA_KEY, action));
                break;
            default: break;
        }
    }

    @Override
    protected void onDestroy() {
        if (regNotifTxns != null) regNotifTxns.remove();
        super.onDestroy();
    }
}

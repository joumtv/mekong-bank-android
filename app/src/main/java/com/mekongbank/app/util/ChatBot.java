package com.mekongbank.app.util;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.mekongbank.app.BuildConfig;
import com.mekongbank.app.Config;
import com.mekongbank.app.model.ChatMsg;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.Locale;

import okhttp3.Call;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Banking assistant.
 * 1) Intent matching (English + Vietnamese) returns an answer with a tappable link to the requested activity.
 * 2) Anything else goes to an LLM (Gemini) when GEMINI_API_KEY is set in local.properties.
 * NOTE: an API key inside an app can be extracted. For production, call the LLM from a backend you control.
 */
public final class ChatBot {
    private ChatBot() {}

    public interface OnReply { void done(ChatMsg m); }

    private static final OkHttpClient HTTP = new OkHttpClient();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static final String SYSTEM = "You are the in-app assistant of Mekong Bank, a Vietnamese retail bank. "
            + "Answer briefly and politely in the user's language. Help with accounts, transfers, bills, top-ups, savings, mortgages and branches. "
            + "Never ask for passwords, PINs or OTP codes, and never invent account data. If you cannot help, suggest visiting a branch.";

    public static void reply(String question, OnReply cb) {
        ChatMsg local = local(question);
        if (local != null) { cb.done(local); return; }
        if (BuildConfig.GEMINI_API_KEY.isEmpty()) {
            cb.done(ChatMsg.bot(vi(question)
                    ? "Mình chưa hiểu ý bạn. Bạn có thể hỏi về chuyển tiền, hóa đơn, nạp điện thoại, giao dịch hoặc chi nhánh."
                    : "I didn't quite get that. Try asking about transfers, bills, phone top-up, your transactions or nearby branches."));
            return;
        }
        gemini(question, cb);
    }

    private static boolean has(String q, String... keys) {
        for (String k : keys) if (q.contains(k)) return true;
        return false;
    }

    private static boolean vi(String q) { return q.matches(".*[^\\x00-\\x7F].*"); }

    private static ChatMsg msg(String q, String en, String vn, String labelEn, String labelVn, String action) {
        boolean v = vi(q);
        return ChatMsg.bot(v ? vn : en, v ? labelVn : labelEn, action);
    }

    static ChatMsg local(String raw) {
        String q = raw.toLowerCase(Locale.ROOT).trim();
        if (has(q, "top up", "topup", "top-up", "phone credit", "điện thoại", "dien thoai", "nạp tiền điện thoại", "nap dt", "sim"))
            return msg(q, "Sure. You can top up any network from the Pay tab.", "Bạn có thể nạp tiền điện thoại ở mục Thanh toán.", "Top up phone", "Nạp điện thoại", "topup");
        if (has(q, "electric", "tiền điện", "tien dien", "điện", "evn"))
            return msg(q, "You can pay your electricity bill here.", "Bạn có thể thanh toán tiền điện tại đây.", "Pay electricity bill", "Thanh toán tiền điện", "electricity");
        if (has(q, "water", "nước", "nuoc"))
            return msg(q, "You can pay your water bill here.", "Bạn có thể thanh toán tiền nước tại đây.", "Pay water bill", "Thanh toán tiền nước", "water");
        if (has(q, "transaction", "history", "statement", "giao dịch", "giao dich", "lịch sử", "lich su", "sao kê", "sao ke"))
            return msg(q, "Here is your transaction history. You can switch months.", "Đây là lịch sử giao dịch của bạn, bạn có thể đổi tháng.", "View this month's transactions", "Xem giao dịch tháng này", "history");
        if (has(q, "transfer", "send money", "chuyển", "chuyen"))
            return msg(q, "I can take you to the transfer screen.", "Mình đưa bạn đến màn hình chuyển tiền nhé.", "Transfer money", "Chuyển tiền", "transfer");
        if (has(q, "branch", "atm", "office", "nearest", "chi nhánh", "chi nhanh", "gần"))
            return msg(q, "Let's find the closest branch and a walking route.", "Mình tìm chi nhánh gần nhất và đường đi bộ cho bạn.", "Find nearest branch", "Tìm chi nhánh gần nhất", "branches");
        if (has(q, "balance", "account", "saving", "mortgage", "loan", "số dư", "so du", "tài khoản", "tai khoan", "tiết kiệm", "vay"))
            return msg(q, "Your accounts, balances, savings rates and mortgage payments are on the Home screen.", "Tài khoản, số dư, lãi suất tiết kiệm và khoản vay nằm ở màn hình chính.", "Open my accounts", "Xem tài khoản", "accounts");
        if (has(q, "flight", "ticket", "vé máy bay", "ve may bay"))
            return msg(q, "You can book flights from the Pay tab.", "Bạn có thể đặt vé máy bay ở mục Thanh toán.", "Book a flight", "Đặt vé máy bay", "flight");
        if (has(q, "movie", "cinema", "phim"))
            return msg(q, "You can buy movie tickets from the Pay tab.", "Bạn có thể mua vé xem phim ở mục Thanh toán.", "Buy movie tickets", "Mua vé xem phim", "movie");
        if (has(q, "hotel", "khách sạn", "khach san"))
            return msg(q, "You can book hotels from the Pay tab.", "Bạn có thể đặt phòng khách sạn ở mục Thanh toán.", "Book a hotel", "Đặt khách sạn", "hotel");
        if (has(q, "hello", "hi ", "xin chào", "chào", "chao"))
            return ChatMsg.bot(vi(q) ? "Xin chào! Mình có thể giúp gì cho bạn?" : "Hello! How can I help you today?");
        return null;
    }

    private static void gemini(String question, OnReply cb) {
        try {
            JSONObject body = new JSONObject()
                    .put("systemInstruction", new JSONObject().put("parts", new JSONArray().put(new JSONObject().put("text", SYSTEM))))
                    .put("contents", new JSONArray().put(new JSONObject().put("role", "user")
                            .put("parts", new JSONArray().put(new JSONObject().put("text", question)))));
            Request req = new Request.Builder()
                    .url("https://generativelanguage.googleapis.com/v1beta/models/" + Config.GEMINI_MODEL
                            + ":generateContent?key=" + BuildConfig.GEMINI_API_KEY)
                    .post(RequestBody.create(body.toString(), MediaType.parse("application/json")))
                    .build();
            HTTP.newCall(req).enqueue(new okhttp3.Callback() {
                @Override public void onFailure(@NonNull Call call, @NonNull IOException e) { post(cb, offline(question)); }
                @Override public void onResponse(@NonNull Call call, @NonNull Response r) throws IOException {
                    String s = r.body() == null ? "" : r.body().string();
                    try {
                        String text = new JSONObject(s).getJSONArray("candidates").getJSONObject(0)
                                .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text");
                        post(cb, ChatMsg.bot(text.trim()));
                    } catch (Exception e) { post(cb, offline(question)); }
                }
            });
        } catch (Exception e) { cb.done(offline(question)); }
    }

    private static ChatMsg offline(String q) {
        return ChatMsg.bot(vi(q) ? "Xin lỗi, hiện mình chưa trả lời được. Vui lòng thử lại sau."
                : "Sorry, I can't answer right now. Please try again later.");
    }

    private static void post(OnReply cb, ChatMsg m) { MAIN.post(() -> cb.done(m)); }
}

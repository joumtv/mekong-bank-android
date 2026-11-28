package com.mekongbank.app.util;

import android.net.Uri;

import com.mekongbank.app.Config;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.TreeMap;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * VNPay sandbox helper (payment URL + return-signature check).
 * SECURITY NOTE: the hash secret should live on a server, not in the app.
 * It is kept here only so the course demo works without a backend.
 */
public final class VnPay {
    private VnPay() {}

    public static String paymentUrl(String txnRef, long amountVnd, String orderInfo) {
        Map<String, String> p = new TreeMap<>();
        SimpleDateFormat f = new SimpleDateFormat("yyyyMMddHHmmss", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        Date now = new Date();
        p.put("vnp_Version", "2.1.0");
        p.put("vnp_Command", "pay");
        p.put("vnp_TmnCode", Config.VNP_TMN_CODE);
        p.put("vnp_Amount", String.valueOf(amountVnd * 100));
        p.put("vnp_CurrCode", "VND");
        p.put("vnp_TxnRef", txnRef);
        p.put("vnp_OrderInfo", orderInfo);
        p.put("vnp_OrderType", "other");
        p.put("vnp_Locale", "vn");
        p.put("vnp_ReturnUrl", Config.VNP_RETURN_URL);
        p.put("vnp_IpAddr", "127.0.0.1");
        p.put("vnp_CreateDate", f.format(now));
        p.put("vnp_ExpireDate", f.format(new Date(now.getTime() + 15 * 60_000L)));
        String query = join(p);
        return Config.VNP_URL + "?" + query + "&vnp_SecureHash=" + hmacSha512(Config.VNP_HASH_SECRET, query);
    }

    /** Verifies the signature on the URL VNPay redirects to. */
    public static boolean verifyReturn(Uri uri) {
        String given = uri.getQueryParameter("vnp_SecureHash");
        if (given == null) return false;
        Map<String, String> p = new TreeMap<>();
        for (String k : uri.getQueryParameterNames()) {
            if (k.startsWith("vnp_") && !k.equals("vnp_SecureHash") && !k.equals("vnp_SecureHashType")) {
                String v = uri.getQueryParameter(k);
                if (v != null && !v.isEmpty()) p.put(k, v);
            }
        }
        return hmacSha512(Config.VNP_HASH_SECRET, join(p)).equalsIgnoreCase(given);
    }

    private static String join(Map<String, String> sorted) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : sorted.entrySet()) {
            if (sb.length() > 0) sb.append('&');
            sb.append(e.getKey()).append('=').append(enc(e.getValue()));
        }
        return sb.toString();
    }

    private static String enc(String s) {
        try { return URLEncoder.encode(s, StandardCharsets.US_ASCII.name()); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }

    private static String hmacSha512(String key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            byte[] h = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format(Locale.US, "%02x", b));
            return sb.toString();
        } catch (Exception e) { throw new IllegalStateException(e); }
    }
}

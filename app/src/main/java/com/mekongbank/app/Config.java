package com.mekongbank.app;

/** App-wide constants. Replace the VNPay placeholders with your sandbox credentials. */
public final class Config {
    private Config() {}

    public static final long MIN_AMOUNT = 1_000L;
    /** Transactions at or above this amount require a face check (eKYC) before the OTP. */
    public static final long HIGH_VALUE_THRESHOLD = 10_000_000L;
    public static final long OTP_TTL_MS = 60_000L;
    public static final int OTP_MAX_ATTEMPTS = 3;

    public static final String[] BANKS = {
            "Vietcombank", "BIDV", "OCB", "Techcombank", "MB Bank", "ACB", "VPBank", "Sacombank"
    };

    // ---- VNPay sandbox (https://sandbox.vnpayment.vn/devreg) ----
    public static final String VNP_URL = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";
    public static final String VNP_TMN_CODE = BuildConfig.VNP_TMN_CODE;       // set in local.properties
    public static final String VNP_HASH_SECRET = BuildConfig.VNP_HASH_SECRET; // set in local.properties
    /** Any URL you own; the WebView intercepts it, nothing is actually loaded. */
    public static final String VNP_RETURN_URL = "https://mekongbank.example/vnpay-return";

    // ---- Chatbot (optional LLM fallback) ----
    public static final String GEMINI_MODEL = "gemini-3.5-flash-lite";
}
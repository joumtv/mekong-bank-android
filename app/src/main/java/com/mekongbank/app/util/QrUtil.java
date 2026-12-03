package com.mekongbank.app.util;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.net.Uri;
import android.view.View;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;

import java.util.EnumMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class QrUtil {
    private QrUtil() {}

    public static String encodePayload(String accountId, String fullName) {
        return "mekongbank://transfer?account=" + accountId + "&name=" + (fullName != null ? fullName : "");
    }

    public static Bitmap generateQr(String content, int size) {
        try {
            BitMatrix matrix = new MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, size, size);
            int width = matrix.getWidth();
            int height = matrix.getHeight();
            Bitmap bmp = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565);
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    bmp.setPixel(x, y, matrix.get(x, y) ? Color.parseColor("#16402D") : Color.WHITE);
                }
            }
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }

    public static Bitmap captureView(View v) {
        if (v == null || v.getWidth() <= 0 || v.getHeight() <= 0) return null;
        Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        v.draw(c);
        return b;
    }

    public static String decodeQrBitmap(Bitmap bitmap) {
        if (bitmap == null) return null;
        try {
            int width = bitmap.getWidth();
            int height = bitmap.getHeight();
            int[] pixels = new int[width * height];
            try {
                bitmap.getPixels(pixels, 0, width, 0, 0, width, height);
            } catch (IllegalArgumentException e) {
                Bitmap mutableBmp = bitmap.copy(Bitmap.Config.ARGB_8888, false);
                if (mutableBmp == null) return null;
                mutableBmp.getPixels(pixels, 0, width, 0, 0, width, height);
                bitmap = mutableBmp;
            }

            LuminanceSource source = new RGBLuminanceSource(width, height, pixels);
            BinaryBitmap binaryBitmap = new BinaryBitmap(new HybridBinarizer(source));

            Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
            hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);

            Result result;
            try {
                result = new MultiFormatReader().decode(binaryBitmap, hints);
            } catch (Exception e) {
                result = new MultiFormatReader().decode(binaryBitmap);
            }
            if (result != null) return result.getText();
        } catch (Exception ignored) {}

        // Pass 2: try scaled down if large
        try {
            Bitmap scaled = Bitmap.createScaledBitmap(bitmap, 500, 500, true);
            int width = scaled.getWidth();
            int height = scaled.getHeight();
            int[] pixels = new int[width * height];
            try {
                scaled.getPixels(pixels, 0, width, 0, 0, width, height);
            } catch (IllegalArgumentException e) {
                Bitmap mutableBmp = scaled.copy(Bitmap.Config.ARGB_8888, false);
                if (mutableBmp == null) return null;
                mutableBmp.getPixels(pixels, 0, width, 0, 0, width, height);
            }
            LuminanceSource source = new RGBLuminanceSource(width, height, pixels);
            BinaryBitmap binaryBitmap = new BinaryBitmap(new HybridBinarizer(source));
            Result result = new MultiFormatReader().decode(binaryBitmap);
            if (result != null) return result.getText();
        } catch (Exception ignored) {}

        return null;
    }

    public static String parseAccount(String scanned) {
        if (scanned == null) return null;

        // 1. Check custom URI schema or URL parameters (e.g., account= or vnp_...)
        if (scanned.contains("account=")) {
            int start = scanned.indexOf("account=") + 8;
            int end = scanned.indexOf("&", start);
            if (end == -1) end = scanned.length();
            return scanned.substring(start, end).trim();
        }

        if (scanned.contains("vnp_") || scanned.contains("vnpayment")) {
            try {
                Uri uri = Uri.parse(scanned);
                String orderInfo = uri.getQueryParameter("vnp_OrderInfo");
                if (orderInfo != null) {
                    Matcher matcher = Pattern.compile("\\b\\d{6,16}\\b").matcher(orderInfo);
                    if (matcher.find()) return matcher.group();
                }
            } catch (Exception ignored) {}
        }

        // 2. Parse EMVCo / VietQR / VNPay QR payload
        if (scanned.startsWith("000201") || scanned.length() > 20) {
            String acc = extractEmvcoAccount(scanned);
            if (acc != null && !acc.isEmpty()) return acc;
        }

        // 3. Direct numeric string or 6-16 digit number
        Matcher matcher = Pattern.compile("\\b\\d{6,16}\\b").matcher(scanned);
        if (matcher.find()) {
            return matcher.group();
        }

        return null;
    }

    private static String extractEmvcoAccount(String qr) {
        try {
            for (String tag : new String[]{"38", "26", "27", "28", "29", "30", "31", "32", "33", "34", "35", "36", "37"}) {
                int idx = qr.indexOf(tag);
                if (idx != -1 && idx + 4 < qr.length()) {
                    String lenStr = qr.substring(idx + 2, idx + 4);
                    int len = Integer.parseInt(lenStr);
                    String val = qr.substring(idx + 4, Math.min(qr.length(), idx + 4 + len));

                    int subIdx = val.indexOf("02");
                    if (subIdx != -1 && subIdx + 4 < val.length()) {
                        String subLenStr = val.substring(subIdx + 2, subIdx + 4);
                        int subLen = Integer.parseInt(subLenStr);
                        String acc = val.substring(subIdx + 4, Math.min(val.length(), subIdx + 4 + subLen));
                        if (acc.matches("\\d{6,16}")) return acc;
                    }

                    Matcher m = Pattern.compile("\\d{6,16}").matcher(val);
                    if (m.find()) return m.group();
                }
            }
        } catch (Exception ignored) {}

        Matcher m = Pattern.compile("\\b\\d{10}\\b").matcher(qr);
        if (m.find()) return m.group();

        return null;
    }
}

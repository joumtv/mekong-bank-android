# Mekong Bank Android App – Technical Fixes & Feature Implementation Report

This report documents the architectural improvements, bug fixes, and new features implemented in the Mekong Bank mobile application.

---

## 1. VNPay & QR Code Scanning Robustness Fix
- **Problem**: Scanning or uploading QR code images (such as VNPay QR or VietQR) from the device gallery resulted in *"No QR code found in selected photo"* because bitmaps retrieved via `MediaStore.Images.Media.getBitmap()` on modern Android versions defaulted to `Bitmap.Config.HARDWARE`, making pixel read operations (`getPixels()`) throw an `IllegalArgumentException`.
- **Solution**:
  - Upgraded `ScanQrActivity` to use `ImageDecoder` with `ALLOCATOR_SOFTWARE` (API 28+) to guarantee software-readable `ARGB_8888` bitmaps.
  - Added robust fallback handling in `QrUtil.decodeQrBitmap()` to catch unreadable/`HARDWARE` bitmaps and automatically copy them to software-compatible `ARGB_8888` bitmaps.
  - Enhanced `QrUtil.parseAccount()` to support parsing VNPay payment URLs (`vnp_` / `vnpayment.vn`), EMVCo/VietQR payloads (`000201...`), custom app URIs (`mekongbank://transfer?account=...`), and direct account numbers.

---

## 2. Dynamic Chart Month Selector & X-Axis Update
- **Problem**: When users changed the viewing month in the financial insights screen (`InsightsFragment`), the spending statistics and category breakdown updated correctly, but the bar chart's X-axis date labels remained hardcoded to `"01 Nov"`, `"08 Nov"`, etc.
- **Solution**:
  - Added unique IDs (`tvX1` to `tvX5`) to the X-axis date `TextView`s in `fragment_insights.xml`.
  - Updated `InsightsFragment.updateMonthPillLabel()` to dynamically calculate and format dates (1st, 8th, 15th, 22nd, and the last day of the selected month) matching the selected month and year.

---

## 3. Hotels Service Icon Correction
- **Problem**: The **Hotels** service tile in the payment catalogue (`PayFragment`) incorrectly displayed a Wi-Fi icon (`ic_wifi`).
- **Solution**:
  - Created a dedicated vector drawable for hotels (`ic_hotel.xml`).
  - Updated `PayFragment` service adapter switch-case for `"hotel"` to load `R.drawable.ic_hotel`.

---

## 4. Security & Privacy Dialog & eKYC Branch Routing
- **Problem**: The "Security & Privacy" profile dialog lacked clear actionability for unverified users and didn't align with the app's green theme.
- **Solution**:
  - Integrated dynamic eKYC verification checking (`Session.user.faceEnrolled`).
  - If **unverified**, the dialog presents a warning and a **"Find nearest branches"** button (styled in dark green `@color/green_dark`), which navigates directly to the branch locator map (`MapFragment`) so users can complete face enrollment.
  - If **verified**, it displays the active security status with an **"OK"** button.

---

## 5. AI Chatbot History Persistence & Material 3 UI
- **Problem**: Chat assistant conversations were ephemeral and cleared whenever the assistant dialog was closed, offering no way to review past queries.
- **Solution**:
  - **Data Model & Persistence (`ChatSession.java`, `ChatHistoryManager.java`)**: Implemented local session serialization and persistence using `SharedPreferences` and `org.json` to store up to 20 recent chat sessions per user.
  - **History UI (`sheet_chat_history.xml`, `item_chat_session.xml`, `ChatHistoryAdapter.java`)**: Created a Material 3 bottom sheet dialog listing past chat sessions with titles and timestamps.
  - **Session Management (`MainActivity.java`, `ChatFragment.java`)**: Automatically saves active conversations on close/pause, starts fresh sessions on open, allows users to browse and load past chat transcripts, and seamlessly appends follow-up questions without losing message context.

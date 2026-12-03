# Mekong Bank – Comprehensive 18-Minute Video Demonstration Script

This script is structured for an in-depth 18-minute demonstration of the Mekong Bank Android application. It provides a leisurely, thorough walkthrough of all architecture layers, security mechanisms, teller controls, utility payments, map navigation, and the AI chatbot with persistent history.

---

## Part 1. Introduction & App Architecture (0:00 to 1:30)
- **Do**:
  - Show the device home screen displaying the custom **Mekong Bank app launcher icon**.
  - Tap the icon to launch the application. Show the clean, modern login screen (`LoginActivity`).
- **Say**:
  - *"Welcome to the demonstration of Mekong Bank, a full-featured retail banking Android application built following modern Android best practices with Jetpack UI components, Kotlin, Firebase Authentication, and Cloud Firestore.*
  - *The application provides two distinct operational interfaces: one tailored for Bank Officers (tellers and administrators) and one for Bank Customers. Security and state management are handled securely through session tokens and reactive Firestore listeners."*

---

## Part 2. Bank Officer Console & Customer Creation (1:30 to 4:30)
- **Do**:
  - Sign in using a bank officer account.
  - **Say**: *"Upon authentication, the app checks the user's role and routes them to the Officer Console, which features a modern Material 3 bottom navigation bar allowing officers to seamlessly switch between Customer Management, Bank-Wide Policies, and Branch Network mapping."*
- **Do**:
  - In the **Customers tab**, tap the floating action button (`+`) to open `CreateCustomerActivity`.
  - Enter customer details: full name, phone number (10 digits starting with 0), email, temporary password, and select an **Initial Account Type** (e.g., Savings account with initial balance and interest rate).
  - Tap **Create customer**.
  - **Say**: *"Bank officers can provision new customer credentials and simultaneously establish their primary account—whether Checking, Savings, or Mortgage—right from creation. Once created, the system guides the teller directly to the customer profile view."*
  - Tap **Scan face (eKYC)**. Capture the customer's face using ML Kit Face Detection to register biometric data.
  - **Say**: *"Officers can enroll customer facial biometrics directly on-device to support the eKYC verification pipeline required for high-value transactions."*

---

## Part 3. Security & Access Control: Account Freezing & Login Locking (4:30 to 7:00)
- **Do**:
  - In the customer detail view, point out the **Account Status** row.
  - Tap the status row to toggle between **Active** and **Locked / Frozen**.
  - **Say**: *"Bank officers have full administrative control over customer accounts. Tapping the account status instantly freezes or unfreezes the account bank-side, blocking any unauthorized deposits, withdrawals, or transfers."*
  - Point out the **Account Locked (Cannot Login)** button below customer details.
  - Tap it to lock the customer's login access.
  - **Say**: *"Furthermore, officers can disable a customer's login access entirely if fraudulent activity is suspected. When locked, the customer is immediately blocked from signing into the mobile application."*
  - Navigate to the **Bank Policies tab** (`OfficerPoliciesFragment`).
  - Demonstrate updating the **Savings Interest Rate** bank-wide (e.g., updating to 6.5% p.a., which instantly recalculates across all customer savings accounts) and seeding sample branch locations.
- **Do**: Sign out of the officer account.

---

## Part 4. Customer Authentication & Three Account Types (7:00 to 9:30)
- **Do**:
  - Attempt to sign in as a locked customer to demonstrate the login restriction toast message (*"Your account has been locked by the bank"*).
  - Sign in as an active customer sender (with checking balance ≥ 11,000,000 ₫ and registered face).
  - **Say**: *"Signing in as an active customer, the Home screen displays a consolidated overview of liquid balances, active accounts, and recent activity (noting that mortgage principal is structured separately from liquid balances)."*
- **Do**:
  - Open each of the three account types:
    1. **Checking Account**: Shows available liquid balance, direct access to deposit/withdraw, and linked transaction history.
    2. **Savings Account**: Displays balance, annual interest rate, and monthly estimated profit.
    3. **Mortgage Account**: Displays outstanding principal, annual interest rate, loan term, calculated monthly/bi-weekly installment, and next payment due date.
  - Navigate to the **Cards tab**: Inspect the digital debit/credit card, copy card details, and toggle security controls (freeze card, online payments, contactless toggles).

---

## Part 5. Transactions, 2FA OTP & High-Value Face Verification (9:30 to 12:00)
- **Do**:
  - Navigate to Transfer (`TransferActivity`). Enter a recipient account number. Show the real-time Firestore lookup displaying the recipient's verified name.
  - Enter **50,000 ₫**, select category, and tap Continue to open the review bottom sheet. Tap Confirm.
  - **Say**: *"Every financial transaction enforces strict two-factor authentication. Here, an OTP code arrives instantly as an in-app notification, simulating a secure SMS gateway."*
  - Enter the OTP code to successfully persist the transaction and view the official receipt.
  - Next, initiate a high-value transfer of **10,000,000 ₫**.
  - **Say**: *"For transactions equal to or exceeding 10 million dong, the system automatically triggers a mandatory eKYC facial biometrics check before allowing the OTP step."*
  - Complete the live face verification check on the device camera.
  - Demonstrate validation error handling by trying to transfer an amount exceeding the available account balance, or attempting a transfer from a **Locked Account** to show that frozen accounts correctly block outgoing funds.

---

## Part 6. VNPay Gateway Deposits, Utility Payments & QR Code Scanner (12:00 to 14:30)
- **Do**:
  - **VNPay Gateway Deposit**: Open the deposit dialog, enter an amount, and proceed to the VNPay sandbox web gateway (`VnPayActivity`). Complete the payment using sandbox test card credentials provided in VNPay documentation.
  - **Say**: *"Deposits are integrated with the VNPay sandbox payment gateway. The request URL is cryptographically signed using HMAC-SHA512, and the customer's balance is credited only after verifying the return signature response."*
  - **Utility Payments (`PayFragment`, `ServiceActivity`)**:
    - Open the Pay tab. Top up mobile phone credit using quick amount chips.
    - Pay an electricity bill using the customer code bill lookup feature.
    - Showcase other integrated services: flights, movie tickets, e-commerce shopping, and hotel bookings (highlighting the custom `ic_hotel` vector icon).
  - **QR Code Scanning (`ScanQrActivity`, `QrUtil`)**:
    - Open **My QR** to view the personal VietQR card and save/download it to the gallery.
    - Open the QR scanner, tap **Gallery / Choose Photo**, and select the saved QR card.
    - **Say**: *"Using modern Android ImageDecoder with software allocators and robust ZXing binarization, the scanner instantly decodes VietQR / VNPay QR codes and automatically prefills the transfer recipient form."*

---

## Part 7. Financial Insights, History & Interactive Branch Map (14:30 to 16:30)
- **Do**:
  - **Transaction History (`HistoryActivity`)**: Filter transactions across 2 weeks, 1 month, and custom date ranges. Tap any transaction item to inspect its detailed receipt.
  - **Insights Tab (`InsightsFragment`)**: Use the month selector pill to switch between months (e.g., November and December).
  - **Say**: *"The financial insights screen provides a spending bar chart and category breakdown. Notice how changing the month dynamically updates both the transaction data and the X-axis date labels."*
  - **Navigation & Branch Locator (`MapFragment`)**:
    - Grant location permissions.
    - Show user location, all nearby bank branches with distance badges, and the intelligent walking route polyline generated via the Google Routes API.

---

## Part 8. AI Chatbot Assistant & Persistent Chat History (16:30 to 18:00)
- **Do**:
  - Tap the floating action button (`fabChat`) to open the AI Assistant bottom sheet (`sheet_chat.xml`).
  - Tap a suggested question chip (e.g., *"Pay electricity bill"* or *"Nearest branch"*). Tap the tappable action link embedded in the bot's response to navigate directly to that feature.
  - Type a custom question in Vietnamese (e.g., *"Lịch sử giao dịch tháng này"*).
  - **Say**: *"The built-in AI chatbot handles banking inquiries in both English and Vietnamese, supporting intent matching as well as fallback to Google Gemini LLM when an API key is configured. Tapping action links navigates the user instantly."*
  - Close the chat sheet. Reopen it to show that a fresh new chat session starts automatically.
  - Tap the **History** button in the chat header to open the new **Chat History Bottom Sheet** (`sheet_chat_history.xml`).
  - **Say**: *"Conversations are automatically persisted locally using SharedPreferences and JSON serialization. Users can browse past chat sessions with timestamps and titles, and tap any past conversation to review its complete transcript."*
  - Tap an old chat session to review it, demonstrating that old message history is fully preserved.

---

## Closing Summary (18:00 to 19:00)
- **Say**: *"In conclusion, the Mekong Bank Android application successfully satisfies all functional and technical requirements defined in our project brief: dual-role interfaces with Material 3 bottom navigation, robust eKYC facial biometrics and 2FA OTP security, three distinct account types with officer locking controls, validated transfers integrated with the VNPay sandbox gateway, comprehensive utility payments, interactive branch mapping with Google walking routes, and an intelligent AI chatbot with persistent chat history. Certain banking integrations such as actual SMS delivery and inter-bank clearing are simulated as noted in our future work. Thank you for watching!"*

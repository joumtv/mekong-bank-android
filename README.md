# Mekong Bank – Android (Java) + Firebase

Final project for Mobile Apps Development. Customer app + bank officer console in one APK.
**Status: written but not compiled or run yet** – expect to fix a few small errors on first build.

## 1. Open the project
Open the `MekongBank` folder in Android Studio (Koala or newer, JDK 17). If Gradle sync complains about the wrapper,
create a new *Empty Views Activity* project (Java, package `com.mekongbank.app`, min SDK 24), then copy over
`app/src/main`, `app/build.gradle`, root `build.gradle` and `settings.gradle`.
Versions in the Gradle files may be outdated – accept Android Studio's upgrade suggestions.

## 2. Firebase (console.firebase.google.com)
1. Create a project, add an **Android app** with package `com.mekongbank.app`, download `google-services.json` into `app/`.
2. **Authentication → Sign-in method → Email/Password → Enable.**
3. **Firestore Database → Create** (production mode), then paste `firestore.rules` into the *Rules* tab and publish.
4. **Create the first officer (one time, manual):**
   - Authentication → Users → Add user (e.g. `officer@mekongbank.vn` / password). Copy its **UID**.
   - Firestore → start collection `users` → document ID = that UID → fields:
     `fullName` (string), `email` (string), `phone` (string), `role` = `officer` (string), `faceEnrolled` = false (boolean), `createdAt` = 0 (number).

## 3. API keys
Copy `local.properties.example` to `local.properties` and fill in:
- `MAPS_API_KEY` – Google Cloud: enable **Maps SDK for Android** and **Directions API**; add the key.
- `GEMINI_API_KEY` – optional (chatbot free-form answers). Without it the chatbot still answers its built-in intents.

VNPay: register at https://sandbox.vnpayment.vn/devreg, then put your `TMN_CODE` and `HASH_SECRET` in `Config.java`.

## 4. Demo script
1. Log in as the officer → menu ⋮ → **Seed sample branches**.
2. **+** → create a customer (name, phone `0xxxxxxxxx`, email, password, opening balance) → on the next screen tap **Scan face (eKYC)**.
3. In the customer screen: **Add account** → a savings account (rate) and a mortgage (principal, rate, term, monthly/biweekly).
4. Create a second customer to receive transfers. Note its checking account number (shown in the customer's account list).
5. Log out, log in as customer 1: view accounts, transfer (OTP arrives as a notification), pay a bill, deposit via VNPay, open the map, chat with the assistant.
6. Transfer ≥ 10,000,000 ₫ to see the face check before the OTP.
7. Log in as officer → change the savings rate → customer's saving screen shows the new rate and monthly profit.

## 5. Where each requirement lives (useful for the report)
| Requirement | Code |
|---|---|
| Two user types, different UIs | `LoginActivity` routes by `users/{uid}.role` → `ui/customer/*` or `ui/officer/*` |
| Officer creates accounts / edits data | `CreateCustomerActivity`, `CustomerDetailActivity`, `Repo.createCustomer` |
| Login | `LoginActivity` (Firebase Auth) |
| eKYC face | `EkycActivity` (CameraX + ML Kit), enrolled by officer, checked before high-value payments |
| 2FA OTP on every transaction | `OtpActivity`, `OtpManager` |
| Account views (checking / saving / mortgage) | `AccountDetailActivity`, `Account` (profit, PMT installment) |
| Officer modifies profit rates | `CustomerDetailActivity` (per account), `OfficerMainActivity` (all savings) |
| History, deposit, withdraw | `HistoryActivity`, `Dialogs.moneyDialog`, `VnPayActivity`, `Repo.execute/deposit` |
| Validated transfers, same / other bank | `TransferActivity`, `Repo.execute` (Firestore transaction) |
| VNPay integration | `VnPay`, `VnPayActivity` |
| Utilities | `ServiceActivity`, `Services` |
| Map, nearby branches, walking route | `MapFragment` |
| AI chatbot with action links | `ChatFragment`, `ChatBot`, `ChatAdapter` |

## 6. Known limitations (say these in the report – they are good "future work")
- **Face matching:** `EkycActivity` checks one live face with eyes open; it does **not** compare against the enrolled photo. Add a TFLite face-embedding model for real matching.
- **OTP delivery:** shown as a local notification (simulated SMS). Swap `OtpManager.deliver()` for SMS/email.
- **Security model:** transfers run in the client (Firestore transaction) and the VNPay secret / Gemini key live in the app. A production bank would do all of this in a backend (e.g. Cloud Functions). The included rules are demo-grade.
- **Other-bank transfers** are recorded and debited but not sent to a real interbank network (NAPAS).
- **Bill lookup** is simulated; flights/movies/hotels/shopping are simple pay-by-code forms.
- Branch coordinates are approximate sample data.

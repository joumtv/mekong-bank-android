package com.mekongbank.app.ui.customer;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.ListenerRegistration;
import com.mekongbank.app.data.Repo;
import com.mekongbank.app.databinding.FragmentInsightsBinding;
import com.mekongbank.app.model.Account;
import com.mekongbank.app.model.Txn;
import com.mekongbank.app.util.Fmt;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class InsightsFragment extends Fragment {
    private FragmentInsightsBinding b;
    private ListenerRegistration regTxns, regAccounts;
    private Calendar selectedCal = Calendar.getInstance();
    private List<Txn> cachedTxns = new ArrayList<>();
    private long totalAccountBalance = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        b = FragmentInsightsBinding.inflate(i, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        updateMonthPillLabel();
        b.btnMonthPill.setOnClickListener(x -> showMonthPicker());

        String uid = Repo.uid();
        if (uid != null) {
            regAccounts = Repo.listenAccounts(uid, list -> {
                totalAccountBalance = 0;
                for (Account a : list) {
                    if (!Account.MORTGAGE.equals(a.type)) {
                        totalAccountBalance += a.balance;
                    }
                }
                updateSpendingData(cachedTxns);
            });
            regTxns = Repo.listenTxns(uid, txns -> {
                cachedTxns = txns;
                updateSpendingData(txns);
            });
        }
    }

    private void updateMonthPillLabel() {
        String monthName = new SimpleDateFormat("MMMM", Locale.US).format(selectedCal.getTime());
        b.btnMonthPill.setText(monthName + " ›");

        // Update X-axis labels based on selected month
        Calendar cal = (Calendar) selectedCal.clone();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        SimpleDateFormat df = new SimpleDateFormat("dd MMM", Locale.US);

        String d1 = df.format(cal.getTime());
        cal.set(Calendar.DAY_OF_MONTH, 8);
        String d2 = df.format(cal.getTime());
        cal.set(Calendar.DAY_OF_MONTH, 15);
        String d3 = df.format(cal.getTime());
        cal.set(Calendar.DAY_OF_MONTH, 22);
        String d4 = df.format(cal.getTime());
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
        String d5 = df.format(cal.getTime());

        b.tvX1.setText(d1);
        b.tvX2.setText(d2);
        b.tvX3.setText(d3);
        b.tvX4.setText(d4);
        b.tvX5.setText(d5);
    }

    private void showMonthPicker() {
        SimpleDateFormat sdf = new SimpleDateFormat("MMMM yyyy", Locale.US);
        List<String> options = new ArrayList<>();
        List<Calendar> cals = new ArrayList<>();

        Calendar c = Calendar.getInstance();
        for (int i = 0; i < 12; i++) {
            Calendar optionCal = (Calendar) c.clone();
            optionCal.add(Calendar.MONTH, -i);
            options.add(sdf.format(optionCal.getTime()));
            cals.add(optionCal);
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Select month")
                .setItems(options.toArray(new String[0]), (dialog, which) -> {
                    selectedCal = cals.get(which);
                    updateMonthPillLabel();
                    updateSpendingData(cachedTxns);
                })
                .show();
    }

    private void updateSpendingData(List<Txn> txns) {
        if (b == null) return;

        int targetMonth = selectedCal.get(Calendar.MONTH);
        int targetYear = selectedCal.get(Calendar.YEAR);

        Calendar prevCal = (Calendar) selectedCal.clone();
        prevCal.add(Calendar.MONTH, -1);
        int prevMonth = prevCal.get(Calendar.MONTH);
        int prevMonthYear = prevCal.get(Calendar.YEAR);

        long thisMonthSpent = 0;
        long lastMonthSpent = 0;
        long totalIncome = 0;
        long totalExpenses = 0;

        long food = 0, transport = 0, shopping = 0, bills = 0;
        long[] bucketSpent = new long[12]; // 12 time buckets across the month

        Calendar txCal = Calendar.getInstance();

        for (Txn t : txns) {
            long amt = Math.abs(t.amount);
            boolean isIncome = t.amount > 0 || "transfer_in".equals(t.type) || "deposit".equals(t.type);
            boolean isOutgoing = t.amount < 0 || "transfer_out".equals(t.type) || "bill".equals(t.type) || "withdraw".equals(t.type) || "loan_payment".equals(t.type);

            txCal.setTimeInMillis(t.timestamp > 0 ? t.timestamp : System.currentTimeMillis());
            int m = txCal.get(Calendar.MONTH);
            int y = txCal.get(Calendar.YEAR);

            if (m == targetMonth && y == targetYear) {
                if (isIncome) {
                    totalIncome += amt;
                }
                if (isOutgoing) {
                    totalExpenses += amt;
                    thisMonthSpent += amt;

                    // Bucket for bar chart
                    int dayOfMonth = txCal.get(Calendar.DAY_OF_MONTH);
                    int bucketIndex = Math.min(11, (dayOfMonth - 1) * 12 / 31);
                    bucketSpent[bucketIndex] += amt;

                    // Categorize based on transaction category or title
                    String cat = t.category != null ? t.category.toLowerCase(Locale.ROOT) : "";
                    String title = ((t.title != null ? t.title : "") + " " + (t.note != null ? t.note : "") + " " + (t.counterparty != null ? t.counterparty : "")).toLowerCase(Locale.ROOT);

                    if (cat.contains("food") || title.contains("food") || title.contains("coffee") || title.contains("restaurant") || title.contains("eats")) {
                        food += amt;
                    } else if (cat.contains("transport") || title.contains("transport") || title.contains("grab") || title.contains("flight") || title.contains("taxi") || title.contains("travel")) {
                        transport += amt;
                    } else if (cat.contains("shop") || title.contains("shop") || title.contains("movie") || title.contains("hotel") || title.contains("cinema") || title.contains("ticket")) {
                        shopping += amt;
                    } else {
                        bills += amt;
                    }
                }
            } else if (m == prevMonth && y == prevMonthYear) {
                if (isOutgoing) {
                    lastMonthSpent += amt;
                }
            }
        }

        // Display Available balance, income, and expenses
        b.tvTotalSpent.setText(Fmt.vnd(totalAccountBalance));
        b.tvIncomeAmount.setText(Fmt.vnd(totalIncome));
        b.tvExpensesAmount.setText(Fmt.vnd(totalExpenses));

        // Comparison text
        if (lastMonthSpent > 0 && thisMonthSpent > 0) {
            if (thisMonthSpent < lastMonthSpent) {
                long diffPct = Math.round((lastMonthSpent - thisMonthSpent) * 100.0 / lastMonthSpent);
                b.tvComparison.setText("↙ " + diffPct + "% less than previous month");
            } else {
                long diffPct = Math.round((thisMonthSpent - lastMonthSpent) * 100.0 / lastMonthSpent);
                b.tvComparison.setText("↗ " + diffPct + "% more than previous month");
            }
        } else if (thisMonthSpent > 0) {
            b.tvComparison.setText("Active spending in " + new SimpleDateFormat("MMMM", Locale.US).format(selectedCal.getTime()));
        } else {
            b.tvComparison.setText("No spending recorded in " + new SimpleDateFormat("MMMM", Locale.US).format(selectedCal.getTime()));
        }

        // Category Amounts & Percentages
        long denominator = thisMonthSpent > 0 ? thisMonthSpent : 1;
        long pctFood = Math.round(food * 100.0 / denominator);
        long pctTransport = Math.round(transport * 100.0 / denominator);
        long pctShopping = Math.round(shopping * 100.0 / denominator);
        long pctBills = Math.round(bills * 100.0 / denominator);

        b.tvAmtFood.setText(Fmt.vnd(food));
        b.tvPctFood.setText(pctFood + "% of spending");

        b.tvAmtTransport.setText(Fmt.vnd(transport));
        b.tvPctTransport.setText(pctTransport + "% of spending");

        b.tvAmtShopping.setText(Fmt.vnd(shopping));
        b.tvPctShopping.setText(pctShopping + "% of spending");

        b.tvAmtBills.setText(Fmt.vnd(bills));
        b.tvPctBills.setText(pctBills + "% of spending");

        // Dynamically update bar chart heights
        updateBarChartHeights(bucketSpent);
    }

    private void updateBarChartHeights(long[] buckets) {
        long maxBucket = 1;
        for (long b : buckets) if (b > maxBucket) maxBucket = b;

        // Scale bar heights dynamically between 20dp and 150dp
        float density = requireContext().getResources().getDisplayMetrics().density;
        View[] bars = {
                b.bar1, b.bar2, b.bar3, b.bar4, b.bar5, b.bar6,
                b.bar7, b.bar8, b.bar9, b.bar10, b.bar11, b.bar12
        };

        for (int i = 0; i < bars.length && i < buckets.length; i++) {
            View bar = bars[i];
            if (bar != null) {
                int heightDp = buckets[i] == 0 ? 20 : (int) (20 + (buckets[i] * 130.0 / maxBucket));
                ViewGroup.LayoutParams params = bar.getLayoutParams();
                params.height = (int) (heightDp * density);
                bar.setLayoutParams(params);
            }
        }
    }

    @Override
    public void onDestroyView() {
        if (regTxns != null) regTxns.remove();
        if (regAccounts != null) regAccounts.remove();
        b = null;
        super.onDestroyView();
    }
}

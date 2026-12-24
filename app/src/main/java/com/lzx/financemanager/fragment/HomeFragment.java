package com.lzx.financemanager.fragment;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.lzx.financemanager.R;
import com.lzx.financemanager.activity.MainActivity;
import com.lzx.financemanager.model.Record;
import com.lzx.financemanager.utils.RecordStats;
import com.lzx.financemanager.viewmodel.RecordViewModel;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private TextView tvCurrentDate, tvGreeting, tvTotalIncome, tvTotalExpense, tvBalance;
    private TextView tvMonthlyBudget, tvDailyQuota, tvBudgetWarning, tvBudgetRemainingTip, tvBalanceTip;
    private CardView cardAddExpense, cardAddIncome, cardBudget;

    private static final String PREFS_NAME = "budget_prefs";
    private static final String KEY_MONTHLY_BUDGET = "monthly_budget";
    private SharedPreferences prefs;

    private RecordViewModel recordViewModel;
    private List<Record> allRecords = new ArrayList<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        recordViewModel = new ViewModelProvider(requireActivity()).get(RecordViewModel.class);
        prefs = requireContext().getSharedPreferences(PREFS_NAME, 0);

        initViews(view);
        setupListeners();
        refreshStatistics();
        updateBudgetDisplay();

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        recordViewModel.getRecords().observe(getViewLifecycleOwner(), records -> {
            allRecords = records == null ? new ArrayList<>() : records;
            updateStatistics();
            updateBudgetDisplay();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshStatistics();
        updateBudgetDisplay();
        // 确保标题在Fragment恢复时也正确
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).setToolbarTitle("个人记账与财务管理");
        }
    }

    private void initViews(View view) {
        tvCurrentDate = view.findViewById(R.id.tv_current_date);
        tvGreeting = view.findViewById(R.id.tv_greeting);
        tvTotalIncome = view.findViewById(R.id.tv_total_income);
        tvTotalExpense = view.findViewById(R.id.tv_total_expense);
        tvBalance = view.findViewById(R.id.tv_balance);
        tvMonthlyBudget = view.findViewById(R.id.tv_monthly_budget);
        tvDailyQuota = view.findViewById(R.id.tv_daily_quota);
        tvBudgetWarning = view.findViewById(R.id.tv_budget_warning);
        tvBudgetRemainingTip = view.findViewById(R.id.tv_budget_remaining_tip);
        tvBalanceTip = view.findViewById(R.id.tv_balance_tip);

        cardAddExpense = view.findViewById(R.id.card_add_expense);
        cardAddIncome = view.findViewById(R.id.card_add_income);
        cardBudget = view.findViewById(R.id.card_budget);

        // 设置当前日期
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy年MM月dd日", Locale.CHINA);
        tvCurrentDate.setText(dateFormat.format(new Date()));

        // 设置问候语
        setGreetingMessage();
    }

    private void setGreetingMessage() {
        int hour = new Date().getHours();
        String greeting;

        if (hour >= 5 && hour < 12) {
            greeting = "早上好！";
        } else if (hour >= 12 && hour < 14) {
            greeting = "中午好！";
        } else if (hour >= 14 && hour < 18) {
            greeting = "下午好！";
        } else if (hour >= 18 && hour < 22) {
            greeting = "晚上好！";
        } else {
            greeting = "夜深了，早点休息哦！";
        }

        tvGreeting.setText(greeting);
    }

    private void setupListeners() {
        // 添加支出记录按钮点击事件
        cardAddExpense.setOnClickListener(v -> {
            AddRecordFragment fragment = new AddRecordFragment();
            Bundle args = new Bundle();
            args.putString("type", "expense");
            fragment.setArguments(args);

            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToFragment(fragment, true);
            }
        });

        // 添加入记录按钮点击事件
        cardAddIncome.setOnClickListener(v -> {
            AddRecordFragment fragment = new AddRecordFragment();
            Bundle args = new Bundle();
            args.putString("type", "income");
            fragment.setArguments(args);

            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToFragment(fragment, true);
            }
        });

        // 预算管理卡片点击事件
        cardBudget.setOnClickListener(v -> showBudgetDialog());
    }

    public void refreshStatistics() {
        updateStatistics();
    }

    private void updateStatistics() {
        // 获取本月收入和支出
        double monthlyIncome = getCurrentMonthIncome();
        double monthlyExpense = getCurrentMonthExpense();
        double balance = monthlyIncome - monthlyExpense;

        tvTotalIncome.setText(com.lzx.financemanager.utils.CurrencyUtils.formatAmountWithSpace(monthlyIncome));
        tvTotalExpense.setText(com.lzx.financemanager.utils.CurrencyUtils.formatAmountWithSpace(monthlyExpense));
        tvBalance.setText(com.lzx.financemanager.utils.CurrencyUtils.formatAmountWithSpace(balance));
    }

    private void showBudgetDialog() {
        EditText input = new EditText(requireContext());
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setHint("请输入每月预算金额");
        input.setTextColor(getResources().getColor(R.color.dialog_button, null));
        input.setHintTextColor(getResources().getColor(R.color.dialog_button, null));

        double currentBudget = prefs.getFloat(KEY_MONTHLY_BUDGET, 0);
        if (currentBudget > 0) {
            input.setText(String.valueOf(currentBudget));
        }

        new AlertDialog.Builder(requireContext(), R.style.DialogTheme)
                .setTitle("设置每月预算")
                .setMessage("请输入您的每月预算金额")
                .setView(input)
                .setPositiveButton("确定", (dialog, which) -> {
                    String budgetStr = input.getText().toString().trim();
                    if (!budgetStr.isEmpty()) {
                        try {
                            double budget = Double.parseDouble(budgetStr);
                            if (budget > 0) {
                                saveBudget(budget);
                                updateBudgetDisplay();
                            }
                        } catch (NumberFormatException e) {
                            e.printStackTrace();
                        }
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void saveBudget(double budget) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putFloat(KEY_MONTHLY_BUDGET, (float) budget);
        editor.apply();
    }

    private void updateBudgetDisplay() {
        double monthlyBudget = prefs.getFloat(KEY_MONTHLY_BUDGET, 0);

        if (monthlyBudget > 0) {
            tvMonthlyBudget.setText(com.lzx.financemanager.utils.CurrencyUtils.formatAmountWithSpace(monthlyBudget));

            double dailyQuota = calculateDailyQuota(monthlyBudget);
            tvDailyQuota.setText(com.lzx.financemanager.utils.CurrencyUtils.formatAmountWithSpace(dailyQuota));

            // 检查预算超支情况
            checkBudgetWarning(monthlyBudget);

            // 检查预算剩余与每日预算的关系
            checkBudgetRemainingTip(monthlyBudget, dailyQuota);

            // 检查本月结余与每日预算的关系
            checkBalanceTip(monthlyBudget, dailyQuota);
        } else {
            tvMonthlyBudget.setText("未设置");
            tvDailyQuota.setText("未设置");
            tvBudgetWarning.setVisibility(View.GONE);
            tvBudgetRemainingTip.setVisibility(View.GONE);
            tvBalanceTip.setVisibility(View.GONE);
        }
    }

    private double calculateDailyQuota(double monthlyBudget) {
        Calendar calendar = Calendar.getInstance();
        int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);

        return monthlyBudget / daysInMonth;
    }

    private void checkBudgetWarning(double monthlyBudget) {
        Calendar calendar = Calendar.getInstance();
        int currentDay = calendar.get(Calendar.DAY_OF_MONTH);
        int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);

        // 获取本月支出
        double currentMonthExpense = getCurrentMonthExpense();

        // 计算支出占预算的百分比
        double expensePercentage = (currentMonthExpense / monthlyBudget) * 100;

        // 计算当前日期占本月的百分比
        double dayPercentage = ((double) currentDay / daysInMonth) * 100;

        String warningMessage = null;

        // 检查是否超支100%
        if (expensePercentage >= 100) {
            warningMessage = String.format("🚨 严重警告：您已花费本月预算的 %.1f%%，预算已超支，请立即控制支出！",
                expensePercentage);
        }
        // 检查是否超支75%但未到月份的3/4
        else if (expensePercentage >= 75 && dayPercentage < 75) {
            warningMessage = String.format("⚠️ 温馨提示：您已花费本月预算的 %.1f%%，但本月才过去 %.1f%%，请注意控制支出哦！",
                expensePercentage, dayPercentage);
        }
        // 检查是否超支50%但未到月份的一半
        else if (expensePercentage >= 50 && dayPercentage < 50) {
            warningMessage = String.format("⚠️ 温馨提示：您已花费本月预算的 %.1f%%，但本月才过去 %.1f%%，请注意控制支出哦！",
                expensePercentage, dayPercentage);
        }
        // 检查是否超支25%但未到月份的1/4
        else if (expensePercentage >= 25 && dayPercentage < 25) {
            warningMessage = String.format("⚠️ 温馨提示：您已花费本月预算的 %.1f%%，但本月才过去 %.1f%%，请注意控制支出哦！",
                expensePercentage, dayPercentage);
        }

        // 显示或隐藏提示
        if (warningMessage != null) {
            tvBudgetWarning.setText(warningMessage);
            tvBudgetWarning.setVisibility(View.VISIBLE);

            // 根据是否为警告设置不同颜色
            if (expensePercentage >= 100) {
                tvBudgetWarning.setTextColor(getResources().getColor(R.color.red, null));
            } else if (expensePercentage >= 25 && dayPercentage < 25) {
                tvBudgetWarning.setTextColor(getResources().getColor(R.color.red, null));
            } else {
                // 鼓励话语使用绿色
                tvBudgetWarning.setTextColor(getResources().getColor(R.color.green, null));
            }
        } else {
            tvBudgetWarning.setVisibility(View.GONE);
        }
    }

    private void checkBudgetRemainingTip(double monthlyBudget, double dailyQuota) {
        Calendar calendar = Calendar.getInstance();
        int currentDay = calendar.get(Calendar.DAY_OF_MONTH);
        int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
        int remainingDays = daysInMonth - currentDay + 1;

        // 获取本月已支出金额
        double monthlyExpense = getCurrentMonthExpense();

        // 计算预算剩余 = 每月预算 - 本月已支出
        double budgetRemaining = monthlyBudget - monthlyExpense;

        // 计算剩余天数所需的每日预算总和
        double requiredAmount = dailyQuota * remainingDays;

        // 计算差额
        double difference = budgetRemaining - requiredAmount;

        String tipMessage;
        int textColor;

        if (difference >= 0) {
            // 预算剩余充足
            tipMessage = String.format("📊 预算管理：您的预算剩余为 %s，足以支持剩余 %d 天按每日预算 %s 的开销，还能结余 %s！",
                com.lzx.financemanager.utils.CurrencyUtils.formatAmount(budgetRemaining), remainingDays, com.lzx.financemanager.utils.CurrencyUtils.formatAmount(dailyQuota), com.lzx.financemanager.utils.CurrencyUtils.formatAmount(difference));
            textColor = getResources().getColor(R.color.green, null);
        } else {
            // 预算剩余不足
            double shortage = Math.abs(difference);
            tipMessage = String.format("⚠️ 预算警告：您的预算剩余为 %s，不足以支持剩余 %d 天按每日预算 %s 的开销，缺口为 %s，请注意控制支出！",
                com.lzx.financemanager.utils.CurrencyUtils.formatAmount(budgetRemaining), remainingDays, com.lzx.financemanager.utils.CurrencyUtils.formatAmount(dailyQuota), com.lzx.financemanager.utils.CurrencyUtils.formatAmount(shortage));
            textColor = getResources().getColor(R.color.red, null);
        }

        // 显示提示
        tvBudgetRemainingTip.setText(tipMessage);
        tvBudgetRemainingTip.setTextColor(textColor);
        tvBudgetRemainingTip.setVisibility(View.VISIBLE);
    }

    private void checkBalanceTip(double monthlyBudget, double dailyQuota) {
        Calendar calendar = Calendar.getInstance();
        int currentDay = calendar.get(Calendar.DAY_OF_MONTH);
        int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
        int remainingDays = daysInMonth - currentDay + 1;

        // 获取本月收入和支出
        double monthlyIncome = getCurrentMonthIncome();
        double monthlyExpense = getCurrentMonthExpense();

        // 计算本月结余 = 本月收入 - 本月支出
        double balance = monthlyIncome - monthlyExpense;

        // 当结余刚好等于预算剩余时，上面已经有一条内容相同的预算提醒，不重复刷屏。
        double budgetRemaining = monthlyBudget - monthlyExpense;
        if (Math.abs(balance - budgetRemaining) < 0.01) {
            tvBalanceTip.setVisibility(View.GONE);
            return;
        }

        // 计算剩余天数所需的每日预算总和
        double requiredAmount = dailyQuota * remainingDays;

        // 计算差额
        double difference = balance - requiredAmount;

        String tipMessage;
        int textColor;

        if (difference >= 0) {
            // 结余充足
            tipMessage = String.format("💰 太好了！您的本月结余为 %s，足以支持剩余 %d 天按每日预算 %s 的开销，还能结余 %s！",
                com.lzx.financemanager.utils.CurrencyUtils.formatAmount(balance), remainingDays, com.lzx.financemanager.utils.CurrencyUtils.formatAmount(dailyQuota), com.lzx.financemanager.utils.CurrencyUtils.formatAmount(difference));
            textColor = getResources().getColor(R.color.green, null);
        } else {
            // 结余不足
            double shortage = Math.abs(difference);
            tipMessage = String.format("⚠️ 严重警告：您的本月结余为 %s，不足以支持剩余 %d 天按每日预算 %s 的开销，缺口为 %s，请注意控制支出！",
                com.lzx.financemanager.utils.CurrencyUtils.formatAmount(balance), remainingDays, com.lzx.financemanager.utils.CurrencyUtils.formatAmount(dailyQuota), com.lzx.financemanager.utils.CurrencyUtils.formatAmount(shortage));
            textColor = getResources().getColor(R.color.red, null);
        }

        // 显示提示
        tvBalanceTip.setText(tipMessage);
        tvBalanceTip.setTextColor(textColor);
        tvBalanceTip.setVisibility(View.VISIBLE);
    }

    // 获取本月收入
    private double getCurrentMonthIncome() {
        return getCurrentMonthAmount("income");
    }

    // 获取本月支出
    private double getCurrentMonthExpense() {
        return getCurrentMonthAmount("expense");
    }

    // 获取本月指定类型的金额
    private double getCurrentMonthAmount(String type) {
        Calendar now = Calendar.getInstance();
        return RecordStats.totalByTypeInMonth(
                allRecords, type, now.get(Calendar.YEAR), now.get(Calendar.MONTH));
    }
}

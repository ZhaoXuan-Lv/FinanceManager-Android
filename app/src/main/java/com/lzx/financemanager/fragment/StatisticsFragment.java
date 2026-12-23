package com.lzx.financemanager.fragment;

import android.app.DatePickerDialog;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.interfaces.dataprovider.BarDataProvider;
import com.github.mikephil.charting.interfaces.datasets.IBarDataSet;
import com.github.mikephil.charting.renderer.BarChartRenderer;
import com.github.mikephil.charting.utils.MPPointF;
import com.github.mikephil.charting.utils.Utils;
import com.github.mikephil.charting.utils.ViewPortHandler;
import com.google.android.material.button.MaterialButton;
import com.lzx.financemanager.R;
import com.lzx.financemanager.model.Record;
import com.lzx.financemanager.viewmodel.RecordViewModel;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class StatisticsFragment extends Fragment {

    private BarChart chartExpense, chartIncome;
    private TextView tvExpenseTotal, tvIncomeTotal, tvSelectedDate;
    private MaterialButton btnDaily, btnMonthly, btnYearly, btnTotal, btnSelectDate;
    private MaterialButton btnShowExpense, btnShowIncome;
    private LinearLayout layoutDateSelector;

    private enum StatisticsMode {
        DAILY, MONTHLY, YEARLY, TOTAL
    }

    private enum ChartType {
        EXPENSE, INCOME
    }

    private StatisticsMode currentMode = StatisticsMode.MONTHLY;
    private ChartType currentChartType = ChartType.EXPENSE; // 默认显示支出
    private Calendar selectedCalendar = Calendar.getInstance(); // 用户选择的日期
    private RecordViewModel recordViewModel;
    private List<Record> allRecords = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_statistics, container, false);

        recordViewModel = new ViewModelProvider(requireActivity()).get(RecordViewModel.class);
        initViews(view);
        setupCharts();
        updateData();

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        recordViewModel.getRecords().observe(getViewLifecycleOwner(), records -> {
            allRecords = records == null ? new ArrayList<>() : records;
            updateData();
        });
    }

    private void initViews(View view) {
        chartExpense = view.findViewById(R.id.chart_expense);
        chartIncome = view.findViewById(R.id.chart_income);
        tvExpenseTotal = view.findViewById(R.id.tv_expense_total);
        tvIncomeTotal = view.findViewById(R.id.tv_income_total);
        tvSelectedDate = view.findViewById(R.id.tv_selected_date);
        btnDaily = view.findViewById(R.id.btn_daily);
        btnMonthly = view.findViewById(R.id.btn_monthly);
        btnYearly = view.findViewById(R.id.btn_yearly);
        btnTotal = view.findViewById(R.id.btn_total);
        btnSelectDate = view.findViewById(R.id.btn_select_date);
        layoutDateSelector = view.findViewById(R.id.layout_date_selector);
        btnShowExpense = view.findViewById(R.id.btn_show_expense);
        btnShowIncome = view.findViewById(R.id.btn_show_income);

        // 设置按钮点击事件
        btnDaily.setOnClickListener(v -> switchMode(StatisticsMode.DAILY));
        btnMonthly.setOnClickListener(v -> switchMode(StatisticsMode.MONTHLY));
        btnYearly.setOnClickListener(v -> switchMode(StatisticsMode.YEARLY));
        btnTotal.setOnClickListener(v -> switchMode(StatisticsMode.TOTAL));
        btnSelectDate.setOnClickListener(v -> showDatePicker());
        btnShowExpense.setOnClickListener(v -> switchChartType(ChartType.EXPENSE));
        btnShowIncome.setOnClickListener(v -> switchChartType(ChartType.INCOME));

        // 默认选中按月统计
        updateButtonStates();
        updateChartTypeButtons();
        updateDateDisplay();
    }

    private void setupCharts() {
        // 设置支出图表
        setupBarChart(chartExpense, "支出分类统计");

        // 设置收入图表
        setupBarChart(chartIncome, "收入分类统计");
    }

    private void setupBarChart(BarChart chart, String title) {
        chart.getDescription().setEnabled(false);
        chart.setNoDataText("暂无图表数据");
        chart.setDrawGridBackground(false);
        chart.setDrawBarShadow(false);
        chart.setDrawValueAboveBar(true);
        chart.setPinchZoom(false);
        chart.setScaleEnabled(false);
        chart.setFitBars(true);

        // 根据主题设置文字颜色
        int textColor = ContextCompat.getColor(requireContext(), R.color.text_primary);

        // 设置 X 轴（底部的分类名称）
        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setTextColor(textColor);
        xAxis.setTextSize(10f);
        xAxis.setLabelRotationAngle(-45f); // 旋转标签避免重叠

        // 设置左侧 Y 轴（金额）
        YAxis leftAxis = chart.getAxisLeft();
        leftAxis.setDrawGridLines(true);
        leftAxis.setAxisMinimum(0f);
        leftAxis.setTextColor(textColor);
        leftAxis.setTextSize(10f);

        // 禁用右侧 Y 轴
        YAxis rightAxis = chart.getAxisRight();
        rightAxis.setEnabled(false);

        // 禁用图例
        chart.getLegend().setEnabled(false);
    }

    private void updateData() {
        Log.d("StatisticsFragment", "updateData start, currentMode: " + currentMode + ", currentChartType: " + currentChartType);

        // 根据统计模式和图表类型获取数据
        String modeText = getDateDisplayText();

        if (currentChartType == ChartType.EXPENSE) {
            // 显示支出图表
            Log.d("StatisticsFragment", "Getting expense data");
            Map<String, Double> expenseData = getStatisticsByMode("expense");

            double expenseTotal = 0;
            for (double amount : expenseData.values()) {
                expenseTotal += amount;
            }

            tvExpenseTotal.setText(String.format("%s总支出：%s", modeText, com.lzx.financemanager.utils.CurrencyUtils.formatAmount(expenseTotal)));
            tvExpenseTotal.setVisibility(View.VISIBLE);
            chartExpense.setVisibility(View.VISIBLE);

            tvIncomeTotal.setVisibility(View.GONE);
            chartIncome.setVisibility(View.GONE);

            updateChart(chartExpense, expenseData, expenseTotal, "支出分类统计");
        } else {
            // 显示收入图表
            Log.d("StatisticsFragment", "Getting income data");
            Map<String, Double> incomeData = getStatisticsByMode("income");

            double incomeTotal = 0;
            for (double amount : incomeData.values()) {
                incomeTotal += amount;
            }

            tvIncomeTotal.setText(String.format("%s总收入：%s", modeText, com.lzx.financemanager.utils.CurrencyUtils.formatAmount(incomeTotal)));
            tvIncomeTotal.setVisibility(View.VISIBLE);
            chartIncome.setVisibility(View.VISIBLE);

            tvExpenseTotal.setVisibility(View.GONE);
            chartExpense.setVisibility(View.GONE);

            updateChart(chartIncome, incomeData, incomeTotal, "收入分类统计");
        }

        Log.d("StatisticsFragment", "updateData completed");
    }

    // 切换统计模式
    private void switchMode(StatisticsMode mode) {
        Log.d("StatisticsFragment", "switchMode: " + mode);
        currentMode = mode;
        Log.d("StatisticsFragment", "Calling updateButtonStates");
        updateButtonStates();
        Log.d("StatisticsFragment", "Calling updateDateDisplay");
        updateDateDisplay();
        Log.d("StatisticsFragment", "Calling updateData");
        updateData();
        Log.d("StatisticsFragment", "switchMode completed");
    }

    // 切换图表类型
    private void switchChartType(ChartType type) {
        Log.d("StatisticsFragment", "switchChartType: " + type);
        currentChartType = type;
        updateChartTypeButtons();
        updateData();
        Log.d("StatisticsFragment", "switchChartType completed");
    }

    // 更新按钮状态
    private void updateButtonStates() {
        Log.d("StatisticsFragment", "updateButtonStates start");

        if (!isAdded() || getContext() == null) {
            Log.e("StatisticsFragment", "Fragment not attached, skipping updateButtonStates");
            return;
        }

        int primaryColor = ContextCompat.getColor(requireContext(), R.color.primary);
        int grayColor = Color.GRAY;
        Log.d("StatisticsFragment", "Got primary color: " + primaryColor);

        // 按日按钮
        if (currentMode == StatisticsMode.DAILY) {
            btnDaily.setStrokeColor(android.content.res.ColorStateList.valueOf(primaryColor));
        } else {
            btnDaily.setStrokeColor(android.content.res.ColorStateList.valueOf(grayColor));
        }

        // 按月按钮
        if (currentMode == StatisticsMode.MONTHLY) {
            btnMonthly.setStrokeColor(android.content.res.ColorStateList.valueOf(primaryColor));
        } else {
            btnMonthly.setStrokeColor(android.content.res.ColorStateList.valueOf(grayColor));
        }

        // 按年按钮
        if (currentMode == StatisticsMode.YEARLY) {
            btnYearly.setStrokeColor(android.content.res.ColorStateList.valueOf(primaryColor));
        } else {
            btnYearly.setStrokeColor(android.content.res.ColorStateList.valueOf(grayColor));
        }

        // 总计按钮
        if (currentMode == StatisticsMode.TOTAL) {
            btnTotal.setStrokeColor(android.content.res.ColorStateList.valueOf(primaryColor));
        } else {
            btnTotal.setStrokeColor(android.content.res.ColorStateList.valueOf(grayColor));
        }

        // 总计模式下隐藏日期选择
        if (currentMode == StatisticsMode.TOTAL) {
            layoutDateSelector.setVisibility(View.GONE);
        } else {
            layoutDateSelector.setVisibility(View.VISIBLE);
        }
        Log.d("StatisticsFragment", "updateButtonStates end");
    }

    // 更新图表类型按钮状态
    private void updateChartTypeButtons() {
        Log.d("StatisticsFragment", "updateChartTypeButtons start");

        if (!isAdded() || getContext() == null) {
            Log.e("StatisticsFragment", "Fragment not attached, skipping updateChartTypeButtons");
            return;
        }

        int primaryColor = ContextCompat.getColor(requireContext(), R.color.primary);
        int grayColor = Color.GRAY;

        // 支出按钮
        if (currentChartType == ChartType.EXPENSE) {
            btnShowExpense.setStrokeColor(android.content.res.ColorStateList.valueOf(primaryColor));
        } else {
            btnShowExpense.setStrokeColor(android.content.res.ColorStateList.valueOf(grayColor));
        }

        // 收入按钮
        if (currentChartType == ChartType.INCOME) {
            btnShowIncome.setStrokeColor(android.content.res.ColorStateList.valueOf(primaryColor));
        } else {
            btnShowIncome.setStrokeColor(android.content.res.ColorStateList.valueOf(grayColor));
        }

        Log.d("StatisticsFragment", "updateChartTypeButtons end");
    }

    // 根据统计模式获取数据
    private Map<String, Double> getStatisticsByMode(String type) {
        Map<String, Double> result = new HashMap<>();

        if (allRecords.isEmpty()) {
            return result;
        }

        // 总计模式：统计所有记录
        if (currentMode == StatisticsMode.TOTAL) {
            for (Record record : allRecords) {
                if (record.getType().equals(type)) {
                    String category = record.getCategory();
                    double amount = record.getAmount();
                    result.put(category, result.getOrDefault(category, 0.0) + amount);
                }
            }
            return result;
        }

        // 其他模式：根据日期过滤
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        for (Record record : allRecords) {
            if (!record.getType().equals(type)) {
                continue;
            }

            try {
                Date recordDate = sdf.parse(record.getDate());
                if (recordDate == null) continue;

                Calendar recordCalendar = Calendar.getInstance();
                recordCalendar.setTime(recordDate);
                boolean shouldInclude = false;

                switch (currentMode) {
                    case DAILY:
                        shouldInclude = isSameDay(recordCalendar, selectedCalendar);
                        break;
                    case MONTHLY:
                        shouldInclude = isSameMonth(recordCalendar, selectedCalendar);
                        break;
                    case YEARLY:
                        shouldInclude = isSameYear(recordCalendar, selectedCalendar);
                        break;
                }

                if (shouldInclude) {
                    String category = record.getCategory();
                    double amount = record.getAmount();
                    result.put(category, result.getOrDefault(category, 0.0) + amount);
                }
            } catch (ParseException e) {
                e.printStackTrace();
            }
        }

        return result;
    }

    // 判断是否为同一天
    private boolean isSameDay(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }

    // 判断是否为同一月
    private boolean isSameMonth(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.MONTH) == cal2.get(Calendar.MONTH);
    }

    // 判断是否为同一年
    private boolean isSameYear(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR);
    }

    // 更新图表
    private void updateChart(BarChart chart, Map<String, Double> data, double total, String title) {
        try {
            Log.d("StatisticsFragment", "updateChart start: " + title + ", data size: " + data.size());

            if (data.isEmpty() || total == 0) {
                chart.clear();
                chart.invalidate();
                return;
            }

            List<BarEntry> entries = new ArrayList<>();
            List<Integer> colors = new ArrayList<>();
            final List<String> labels = new ArrayList<>();

            // 将数据转换为列表并按值排序（从大到小）
            List<Map.Entry<String, Double>> sortedEntries = new ArrayList<>(data.entrySet());
            sortedEntries.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

            // 创建条目和颜色
            int index = 0;
            for (Map.Entry<String, Double> entry : sortedEntries) {
                entries.add(new BarEntry(index, entry.getValue().floatValue()));
                labels.add(entry.getKey());

                if (title.contains("支出")) {
                    colors.add(getExpenseColor(index));
                } else {
                    colors.add(getIncomeColor(index));
                }
                index++;
            }

            Log.d("StatisticsFragment", "Created " + entries.size() + " entries");

            BarDataSet dataSet = new BarDataSet(entries, "");
            dataSet.setColors(colors);
            dataSet.setValueTextSize(9f);

            // 根据主题设置文字颜色
            int textColor = ContextCompat.getColor(requireContext(), R.color.text_primary);
            dataSet.setValueTextColor(textColor);

            // 显示金额和百分比（分两行显示）
            dataSet.setValueFormatter(new ValueFormatter() {
                @Override
                public String getBarLabel(BarEntry barEntry) {
                    float value = barEntry.getY();
                    float percentage = (value / (float) total) * 100f;
                    return String.format("%s\n(%.1f%%)", com.lzx.financemanager.utils.CurrencyUtils.formatAmount(value), percentage);
                }
            });

            // 启用绘制值
            dataSet.setDrawValues(true);

            BarData barData = new BarData(dataSet);
            barData.setBarWidth(0.8f);

            // 设置 X 轴标签
            XAxis xAxis = chart.getXAxis();
            xAxis.setValueFormatter(new ValueFormatter() {
                @Override
                public String getFormattedValue(float value) {
                    int index = (int) value;
                    if (index >= 0 && index < labels.size()) {
                        return labels.get(index);
                    }
                    return "";
                }
            });

            // 设置自定义渲染器以支持多行文本
            chart.setRenderer(new MultiLineBarChartRenderer(chart, chart.getAnimator(), chart.getViewPortHandler()));

            chart.setData(barData);
            chart.invalidate();
            Log.d("StatisticsFragment", "updateChart completed successfully");

        } catch (Exception e) {
            Log.e("StatisticsFragment", "Error in updateChart: " + title, e);
            e.printStackTrace();
            chart.clear();
            chart.invalidate();
        }
    }

    private int getExpenseColor(int index) {
        int[] colors = {
                Color.parseColor("#FF6B6B"),
                Color.parseColor("#FF8E53"),
                Color.parseColor("#FFC154"),
                Color.parseColor("#47B39C"),
                Color.parseColor("#4A90E2"),
                Color.parseColor("#5D62B5"),
                Color.parseColor("#F2727F"),
                Color.parseColor("#A78BFA")
        };
        return colors[index % colors.length];
    }

    private int getIncomeColor(int index) {
        int[] colors = {
                Color.parseColor("#4CAF50"),
                Color.parseColor("#8BC34A"),
                Color.parseColor("#CDDC39"),
                Color.parseColor("#FFEB3B"),
                Color.parseColor("#FFC107"),
                Color.parseColor("#FF9800"),
                Color.parseColor("#009688"),
                Color.parseColor("#00BCD4")
        };
        return colors[index % colors.length];
    }

    // 更新日期显示
    private void updateDateDisplay() {
        Log.d("StatisticsFragment", "updateDateDisplay start, currentMode: " + currentMode);
        String dateText = "";

        try {
            switch (currentMode) {
                case DAILY:
                    SimpleDateFormat sdfDaily = new SimpleDateFormat("yyyy年MM月dd日", Locale.CHINA);
                    dateText = sdfDaily.format(selectedCalendar.getTime());
                    break;
                case MONTHLY:
                    SimpleDateFormat sdfMonthly = new SimpleDateFormat("yyyy年MM月", Locale.CHINA);
                    dateText = sdfMonthly.format(selectedCalendar.getTime());
                    break;
                case YEARLY:
                    SimpleDateFormat sdfYearly = new SimpleDateFormat("yyyy年", Locale.CHINA);
                    dateText = sdfYearly.format(selectedCalendar.getTime());
                    break;
                case TOTAL:
                    dateText = "全部时间";
                    break;
            }

            Log.d("StatisticsFragment", "Date text: " + dateText);
            tvSelectedDate.setText(dateText);
            Log.d("StatisticsFragment", "updateDateDisplay completed");
        } catch (Exception e) {
            Log.e("StatisticsFragment", "Error in updateDateDisplay", e);
            e.printStackTrace();
        }
    }

    // 获取日期显示文本（用于标题）
    private String getDateDisplayText() {
        Log.d("StatisticsFragment", "getDateDisplayText start, currentMode: " + currentMode);
        String prefix = "";

        try {
            switch (currentMode) {
                case DAILY:
                    SimpleDateFormat sdfDaily = new SimpleDateFormat("MM月dd日", Locale.CHINA);
                    prefix = sdfDaily.format(selectedCalendar.getTime());
                    break;
                case MONTHLY:
                    SimpleDateFormat sdfMonthly = new SimpleDateFormat("MM月", Locale.CHINA);
                    prefix = sdfMonthly.format(selectedCalendar.getTime());
                    break;
                case YEARLY:
                    SimpleDateFormat sdfYearly = new SimpleDateFormat("yyyy年", Locale.CHINA);
                    prefix = sdfYearly.format(selectedCalendar.getTime());
                    break;
                case TOTAL:
                    prefix = "总计";
                    break;
            }

            Log.d("StatisticsFragment", "Date display text: " + prefix);
            return prefix;
        } catch (Exception e) {
            Log.e("StatisticsFragment", "Error in getDateDisplayText", e);
            e.printStackTrace();
            return "统计";
        }
    }

    // 显示日期选择器
    private void showDatePicker() {
        Log.d("StatisticsFragment", "showDatePicker called");

        if (!isAdded() || getContext() == null) {
            Log.e("StatisticsFragment", "Fragment not attached, cannot show DatePicker");
            return;
        }

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                requireContext(),
                R.style.DatePickerTheme,
                (view, year, month, dayOfMonth) -> {
                    selectedCalendar.set(year, month, dayOfMonth);
                    updateDateDisplay();
                    updateData();
                },
                selectedCalendar.get(Calendar.YEAR),
                selectedCalendar.get(Calendar.MONTH),
                selectedCalendar.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
        Log.d("StatisticsFragment", "DatePicker shown");
    }

    // 自定义渲染器，支持多行文本显示
    private static class MultiLineBarChartRenderer extends BarChartRenderer {

        public MultiLineBarChartRenderer(BarDataProvider chart, com.github.mikephil.charting.animation.ChartAnimator animator, ViewPortHandler viewPortHandler) {
            super(chart, animator, viewPortHandler);
        }

        @Override
        public void drawValue(Canvas c, String valueText, float x, float y, int color) {
            // 分割文本为多行
            String[] lines = valueText.split("\n");

            mValuePaint.setColor(color);

            // 计算行高
            float lineHeight = Utils.calcTextHeight(mValuePaint, "1") + 2;

            // 从上往下绘制每一行
            float startY = y - (lines.length - 1) * lineHeight / 2;

            for (int i = 0; i < lines.length; i++) {
                float drawY = startY + i * lineHeight;
                c.drawText(lines[i], x, drawY, mValuePaint);
            }
        }
    }
}

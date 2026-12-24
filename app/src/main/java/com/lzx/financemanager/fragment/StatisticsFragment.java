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

/** 统计页：按日 / 月 / 年 / 全部维度汇总分类金额，切换查看支出或收入柱状图。 */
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
    private ChartType currentChartType = ChartType.EXPENSE;
    private Calendar selectedCalendar = Calendar.getInstance();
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

        btnDaily.setOnClickListener(v -> switchMode(StatisticsMode.DAILY));
        btnMonthly.setOnClickListener(v -> switchMode(StatisticsMode.MONTHLY));
        btnYearly.setOnClickListener(v -> switchMode(StatisticsMode.YEARLY));
        btnTotal.setOnClickListener(v -> switchMode(StatisticsMode.TOTAL));
        btnSelectDate.setOnClickListener(v -> showDatePicker());
        btnShowExpense.setOnClickListener(v -> switchChartType(ChartType.EXPENSE));
        btnShowIncome.setOnClickListener(v -> switchChartType(ChartType.INCOME));

        updateButtonStates();
        updateChartTypeButtons();
        updateDateDisplay();
    }

    private void setupCharts() {

        setupBarChart(chartExpense, "支出分类统计");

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

        int textColor = ContextCompat.getColor(requireContext(), R.color.text_primary);

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setTextColor(textColor);
        xAxis.setTextSize(10f);
        xAxis.setLabelRotationAngle(-45f);

        YAxis leftAxis = chart.getAxisLeft();
        leftAxis.setDrawGridLines(true);
        leftAxis.setAxisMinimum(0f);
        leftAxis.setTextColor(textColor);
        leftAxis.setTextSize(10f);

        YAxis rightAxis = chart.getAxisRight();
        rightAxis.setEnabled(false);

        chart.getLegend().setEnabled(false);
    }

    private void updateData() {
        Log.d("StatisticsFragment", "updateData start, currentMode: " + currentMode + ", currentChartType: " + currentChartType);

        String modeText = getDateDisplayText();

        if (currentChartType == ChartType.EXPENSE) {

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

    private void switchChartType(ChartType type) {
        Log.d("StatisticsFragment", "switchChartType: " + type);
        currentChartType = type;
        updateChartTypeButtons();
        updateData();
        Log.d("StatisticsFragment", "switchChartType completed");
    }

    private void updateButtonStates() {
        Log.d("StatisticsFragment", "updateButtonStates start");

        if (!isAdded() || getContext() == null) {
            Log.e("StatisticsFragment", "Fragment not attached, skipping updateButtonStates");
            return;
        }

        int primaryColor = ContextCompat.getColor(requireContext(), R.color.primary);
        int grayColor = ContextCompat.getColor(requireContext(), R.color.gray_light);
        Log.d("StatisticsFragment", "Got primary color: " + primaryColor);

        if (currentMode == StatisticsMode.DAILY) {
            btnDaily.setStrokeColor(android.content.res.ColorStateList.valueOf(primaryColor));
        } else {
            btnDaily.setStrokeColor(android.content.res.ColorStateList.valueOf(grayColor));
        }

        if (currentMode == StatisticsMode.MONTHLY) {
            btnMonthly.setStrokeColor(android.content.res.ColorStateList.valueOf(primaryColor));
        } else {
            btnMonthly.setStrokeColor(android.content.res.ColorStateList.valueOf(grayColor));
        }

        if (currentMode == StatisticsMode.YEARLY) {
            btnYearly.setStrokeColor(android.content.res.ColorStateList.valueOf(primaryColor));
        } else {
            btnYearly.setStrokeColor(android.content.res.ColorStateList.valueOf(grayColor));
        }

        if (currentMode == StatisticsMode.TOTAL) {
            btnTotal.setStrokeColor(android.content.res.ColorStateList.valueOf(primaryColor));
        } else {
            btnTotal.setStrokeColor(android.content.res.ColorStateList.valueOf(grayColor));
        }

        if (currentMode == StatisticsMode.TOTAL) {
            layoutDateSelector.setVisibility(View.GONE);
        } else {
            layoutDateSelector.setVisibility(View.VISIBLE);
        }
        Log.d("StatisticsFragment", "updateButtonStates end");
    }

    private void updateChartTypeButtons() {
        Log.d("StatisticsFragment", "updateChartTypeButtons start");

        if (!isAdded() || getContext() == null) {
            Log.e("StatisticsFragment", "Fragment not attached, skipping updateChartTypeButtons");
            return;
        }

        int primaryColor = ContextCompat.getColor(requireContext(), R.color.primary);
        int grayColor = ContextCompat.getColor(requireContext(), R.color.gray_light);

        if (currentChartType == ChartType.EXPENSE) {
            btnShowExpense.setStrokeColor(android.content.res.ColorStateList.valueOf(primaryColor));
        } else {
            btnShowExpense.setStrokeColor(android.content.res.ColorStateList.valueOf(grayColor));
        }

        if (currentChartType == ChartType.INCOME) {
            btnShowIncome.setStrokeColor(android.content.res.ColorStateList.valueOf(primaryColor));
        } else {
            btnShowIncome.setStrokeColor(android.content.res.ColorStateList.valueOf(grayColor));
        }

        Log.d("StatisticsFragment", "updateChartTypeButtons end");
    }

    private Map<String, Double> getStatisticsByMode(String type) {
        Map<String, Double> result = new HashMap<>();

        if (allRecords.isEmpty()) {
            return result;
        }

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

    private boolean isSameDay(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }

    private boolean isSameMonth(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.MONTH) == cal2.get(Calendar.MONTH);
    }

    private boolean isSameYear(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR);
    }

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

            List<Map.Entry<String, Double>> sortedEntries = new ArrayList<>(data.entrySet());
            sortedEntries.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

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

            int textColor = ContextCompat.getColor(requireContext(), R.color.text_primary);
            dataSet.setValueTextColor(textColor);

            dataSet.setValueFormatter(new ValueFormatter() {
                @Override
                public String getBarLabel(BarEntry barEntry) {
                    float value = barEntry.getY();
                    float percentage = (value / (float) total) * 100f;
                    return String.format("%s\n(%.1f%%)", com.lzx.financemanager.utils.CurrencyUtils.formatAmount(value), percentage);
                }
            });

            dataSet.setDrawValues(true);

            BarData barData = new BarData(dataSet);
            barData.setBarWidth(0.8f);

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
                Color.parseColor("#E0685A"),
                Color.parseColor("#E8965A"),
                Color.parseColor("#D9B04E"),
                Color.parseColor("#55A99A"),
                Color.parseColor("#5E8CD6"),
                Color.parseColor("#7D7DE0"),
                Color.parseColor("#D67D9A"),
                Color.parseColor("#A394E8")
        };
        return colors[index % colors.length];
    }

    private int getIncomeColor(int index) {
        int[] colors = {
                Color.parseColor("#3C9D6B"),
                Color.parseColor("#63B36B"),
                Color.parseColor("#91B95B"),
                Color.parseColor("#C7B956"),
                Color.parseColor("#D6A044"),
                Color.parseColor("#CC8756"),
                Color.parseColor("#3D9D9F"),
                Color.parseColor("#5A9CCB")
        };
        return colors[index % colors.length];
    }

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

    /** 自定义柱状图渲染器：分类名称过长时按两行绘制 X 轴标签。 */
    private static class MultiLineBarChartRenderer extends BarChartRenderer {

        public MultiLineBarChartRenderer(BarDataProvider chart, com.github.mikephil.charting.animation.ChartAnimator animator, ViewPortHandler viewPortHandler) {
            super(chart, animator, viewPortHandler);
        }

        @Override
        public void drawValue(Canvas c, String valueText, float x, float y, int color) {

            String[] lines = valueText.split("\n");

            mValuePaint.setColor(color);

            float lineHeight = Utils.calcTextHeight(mValuePaint, "1") + 2;

            float startY = y - (lines.length - 1) * lineHeight / 2;

            for (int i = 0; i < lines.length; i++) {
                float drawY = startY + i * lineHeight;
                c.drawText(lines[i], x, drawY, mValuePaint);
            }
        }
    }
}

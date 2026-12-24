package com.lzx.financemanager.fragment;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageButton;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.lzx.financemanager.activity.MainActivity;
import com.lzx.financemanager.R;
import com.lzx.financemanager.model.Record;
import com.lzx.financemanager.viewmodel.RecordViewModel;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AddRecordFragment extends Fragment {

    private MaterialToolbar toolbar;
    private MaterialCardView cardExpense, cardIncome;
    private EditText etAmount, etDate, etNote;
    private GridLayout gridCategories;
    private ImageButton btnCalendar;
    private Button btnSave;

    private String currentType = "expense";
    private String selectedCategory = "餐饮";
    private Calendar selectedCalendar = Calendar.getInstance();

    private List<String> expenseCategories = new ArrayList<>();
    private List<String> incomeCategories = new ArrayList<>();

    private List<Button> categoryButtons = new ArrayList<>();
    private RecordViewModel recordViewModel;
    private boolean editMode = false;
    private int recordId = -1;

    /**
     * 用已有记录创建编辑页面：复用新增记录的表单，保存时按原 ID 更新。
     */
    public static AddRecordFragment newEditInstance(Record record) {
        AddRecordFragment fragment = new AddRecordFragment();
        Bundle args = new Bundle();
        args.putString("type", record.getType());
        args.putInt("record_id", record.getId());
        args.putString("title", record.getTitle());
        args.putDouble("amount", record.getAmount());
        args.putString("category", record.getCategory());
        args.putString("date", record.getDate());
        fragment.setArguments(args);
        return fragment;
    }

    public boolean isEditMode() {
        return editMode;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_add_record, container, false);

        recordViewModel = new ViewModelProvider(requireActivity()).get(RecordViewModel.class);
        initViews(view);
        initData();
        setupListeners();
        setupCategories();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        // 隐藏 MainActivity 的 ActionBar，显示自己的 Toolbar
        if (getActivity() instanceof MainActivity) {
            MainActivity activity = (MainActivity) getActivity();
            activity.hideActionBar();
            if (editMode) {
                toolbar.setTitle("编辑记录");
                activity.setToolbarTitle("编辑记录");
            } else {
                activity.setAddRecordTitle(); // 设置标题为"添加记录"
            }
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        // 不在这里恢复 ActionBar，让目标页面自己决定是否显示
        // 这样可以避免跳转到无 Toolbar 页面时出现闪烁
    }

    private void initViews(View view) {
        toolbar = view.findViewById(R.id.toolbar);
        cardExpense = view.findViewById(R.id.card_expense);
        cardIncome = view.findViewById(R.id.card_income);
        etAmount = view.findViewById(R.id.et_amount);
        etDate = view.findViewById(R.id.et_date);
        etNote = view.findViewById(R.id.et_note);
        gridCategories = view.findViewById(R.id.grid_categories);
        btnCalendar = view.findViewById(R.id.btn_calendar);
        btnSave = view.findViewById(R.id.btn_save);

        Bundle args = getArguments();
        if (args != null) {
            currentType = args.getString("type", "expense");
            recordId = args.getInt("record_id", -1);
            editMode = recordId > 0;
        }

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String dateText = sdf.format(new Date());
        if (editMode) {
            double amount = args.getDouble("amount", 0);
            etAmount.setText(amount == Math.rint(amount)
                    ? String.valueOf((long) amount)
                    : String.valueOf(amount));
            etNote.setText(args.getString("title", ""));
            selectedCategory = args.getString("category", selectedCategory);
            String savedDate = args.getString("date", "");
            if (savedDate != null && !savedDate.isEmpty()) {
                dateText = savedDate;
            }
            toolbar.setTitle("编辑记录");
            btnSave.setText("保存修改");
        }
        etDate.setText(dateText);
        try {
            selectedCalendar.setTime(sdf.parse(dateText));
        } catch (ParseException ignored) {
            // 日期格式异常时沿用今天，用户仍可在日期选择器里重新选择
        }

        updateTypeSelection(currentType);
    }

    private void initData() {
        expenseCategories.add("餐饮");
        expenseCategories.add("交通");
        expenseCategories.add("娱乐");
        expenseCategories.add("生活用品");
        expenseCategories.add("医疗");
        expenseCategories.add("教育");
        expenseCategories.add("其他");

        incomeCategories.add("工资");
        incomeCategories.add("兼职");
        incomeCategories.add("理财");
        incomeCategories.add("奖金");
        incomeCategories.add("红包");
        incomeCategories.add("退款");
        incomeCategories.add("其他");
    }

    private void setupCategories() {
        List<String> categories = currentType.equals("expense") ? expenseCategories : incomeCategories;
        if (categories.isEmpty()) {
            return;
        }
        if (!categories.contains(selectedCategory)) {
            selectedCategory = categories.get(0);
        }

        gridCategories.removeAllViews();
        categoryButtons.clear();

        for (String category : categories) {
            Button button = new Button(getContext());

            button.setText(category);
            button.setBackgroundResource(R.drawable.category_button_background);
            try {
                button.setTextColor(getResources().getColorStateList(R.color.category_button_text));
            } catch (Exception e) {
                button.setTextColor(getResources().getColorStateList(android.R.color.black));
            }
            button.setPadding(8, 12, 8, 12);
            button.setAllCaps(false);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = GridLayout.LayoutParams.WRAP_CONTENT;
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.setMargins(4, 4, 4, 4);
            button.setLayoutParams(params);

            button.setOnClickListener(v -> {
                selectedCategory = category;
                updateCategorySelection(button);
            });

            if (category.equals(selectedCategory)) {
                button.setSelected(true);
            }

            gridCategories.addView(button);
            categoryButtons.add(button);
        }
    }

    private void updateTypeSelection(String type) {
        currentType = type;

        try {
            if (type.equals("expense")) {
                cardExpense.setStrokeWidth(dpToPx(2));
                cardExpense.setStrokeColor(getResources().getColor(R.color.red_dark));
                cardIncome.setStrokeWidth(0);
                cardExpense.setCardBackgroundColor(getResources().getColor(R.color.red_light));
                cardIncome.setCardBackgroundColor(getResources().getColor(R.color.green_light));
            } else {
                cardExpense.setStrokeWidth(0);
                cardIncome.setStrokeWidth(dpToPx(2));
                cardIncome.setStrokeColor(getResources().getColor(R.color.green_dark));
                cardExpense.setCardBackgroundColor(getResources().getColor(R.color.red_light));
                cardIncome.setCardBackgroundColor(getResources().getColor(R.color.green_light));
            }
        } catch (Exception e) {
            if (type.equals("expense")) {
                cardExpense.setCardBackgroundColor(getResources().getColor(R.color.red));
                cardIncome.setCardBackgroundColor(getResources().getColor(R.color.green_light));
            } else {
                cardExpense.setCardBackgroundColor(getResources().getColor(R.color.red_light));
                cardIncome.setCardBackgroundColor(getResources().getColor(R.color.green));
            }
        }

        setupCategories();
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    private void updateCategorySelection(Button selectedButton) {
        for (Button button : categoryButtons) {
            button.setSelected(false);
        }
        selectedButton.setSelected(true);
    }

    private void setupListeners() {
        toolbar.setNavigationOnClickListener(v -> {
            if (getActivity() != null) {
                getActivity().onBackPressed();
            }
        });

        cardExpense.setOnClickListener(v -> updateTypeSelection("expense"));
        cardIncome.setOnClickListener(v -> updateTypeSelection("income"));

        etDate.setOnClickListener(v -> showDatePicker());
        btnCalendar.setOnClickListener(v -> showDatePicker());

        btnSave.setOnClickListener(v -> saveRecord());
    }

    private void showDatePicker() {
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                getContext(),
                R.style.DatePickerTheme,
                (view, year, month, dayOfMonth) -> {
                    selectedCalendar.set(year, month, dayOfMonth);
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                    etDate.setText(sdf.format(selectedCalendar.getTime()));
                },
                selectedCalendar.get(Calendar.YEAR),
                selectedCalendar.get(Calendar.MONTH),
                selectedCalendar.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }

    private void saveRecord() {
        try {
            String amountStr = etAmount.getText().toString().trim();
            String note = etNote.getText().toString().trim();
            String date = etDate.getText().toString().trim();

            if (amountStr.isEmpty()) {
                showToast("请输入金额");
                etAmount.requestFocus();
                return;
            }

            double amount;
            try {
                amount = Double.parseDouble(amountStr);
                if (amount <= 0) {
                    showToast("金额必须大于0");
                    return;
                }
                if (amount > 1000000) {
                    showToast("金额过大，请检查");
                    return;
                }
            } catch (NumberFormatException e) {
                showToast("请输入有效的金额");
                return;
            }

            if (date.isEmpty()) {
                showToast("请选择日期");
                return;
            }

            if (note.isEmpty()) {
                note = "无备注";
            }

            Record record = new Record(note, amount, selectedCategory, date, currentType);
            if (editMode) {
                record.setId(recordId);
                recordViewModel.updateRecord(record);
                showToast("记录已更新");

                // 编辑页面是从历史页进入的，保存后直接回到历史页并保留筛选状态
                if (getParentFragmentManager().getBackStackEntryCount() > 0) {
                    getParentFragmentManager().popBackStack();
                } else if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).navigateToHistory();
                }
                return;
            }

            recordViewModel.addRecord(record);
            showToast("记录保存成功");

            // 清空输入
            etAmount.setText("");
            etNote.setText("");

            // 返回首页并刷新数据
            if (getActivity() != null) {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).navigateToHome();
                } else {
                    getActivity().onBackPressed();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            showToast("保存失败：" + e.getMessage());
        }
    }

    private void showToast(String message) {
        Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
    }
}

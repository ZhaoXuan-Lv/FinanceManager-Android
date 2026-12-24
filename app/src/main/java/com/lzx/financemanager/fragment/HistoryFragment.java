package com.lzx.financemanager.fragment;

import androidx.appcompat.app.AlertDialog;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.lzx.financemanager.activity.MainActivity;
import com.lzx.financemanager.R;
import com.lzx.financemanager.adapter.RecordAdapter;
import com.lzx.financemanager.model.Record;
import com.lzx.financemanager.viewmodel.RecordViewModel;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 历史记录页：本月 / 全部切换、关键词搜索、查看详情、编辑与删除。 */
public class HistoryFragment extends Fragment {

    private LinearLayout searchLayout;
    private EditText etSearch;
    private ImageButton btnClearSearch;
    private TextView tvEmptyState;
    private TextView tvModeTitle;
    private MaterialButton btnShowMore;

    private RecyclerView rvRecords;
    private RecordAdapter recordAdapter;
    private List<Record> recordList = new ArrayList<>();
    private List<Record> allRecords = new ArrayList<>();
    private RecordViewModel recordViewModel;

    private boolean showingAllRecords = false;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_history, container, false);

        recordViewModel = new ViewModelProvider(requireActivity()).get(RecordViewModel.class);
        initViews(view);
        setupListeners();

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        recordViewModel.getRecords().observe(getViewLifecycleOwner(), records -> {
            allRecords = records == null ? new ArrayList<>() : new ArrayList<>(records);
            refreshData();
        });
    }

    private void initViews(View view) {

        searchLayout = view.findViewById(R.id.search_layout);
        etSearch = view.findViewById(R.id.et_search);
        btnClearSearch = view.findViewById(R.id.btn_clear_search);
        tvEmptyState = view.findViewById(R.id.tv_empty_state);
        tvModeTitle = view.findViewById(R.id.tv_mode_title);
        btnShowMore = view.findViewById(R.id.btn_show_more);

        rvRecords = view.findViewById(R.id.rv_records);

        recordAdapter = new RecordAdapter(recordList);
        rvRecords.setLayoutManager(new GridLayoutManager(getContext(), getSpanCount()));
        rvRecords.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets(@NonNull Rect outRect, @NonNull View view,
                                       @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
                GridLayoutManager manager = (GridLayoutManager) parent.getLayoutManager();
                int position = parent.getChildAdapterPosition(view);
                if (manager != null && manager.getSpanCount() > 1 && position != RecyclerView.NO_POSITION) {
                    int spanIndex = manager.getSpanSizeLookup().getSpanIndex(position, manager.getSpanCount());
                    if (spanIndex < manager.getSpanCount() - 1) {
                        outRect.right = getResources().getDimensionPixelSize(R.dimen.card_gap);
                    }
                }
            }
        });
        rvRecords.setAdapter(recordAdapter);
    }

    private int getSpanCount() {
        return spanCountForWidth(getResources().getConfiguration().screenWidthDp);
    }

    private int spanCountForWidth(int widthDp) {
        if (widthDp >= 1000) {
            return 3;
        }
        return widthDp >= 600 ? 2 : 1;
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (rvRecords != null && rvRecords.getLayoutManager() instanceof GridLayoutManager) {
            GridLayoutManager manager = (GridLayoutManager) rvRecords.getLayoutManager();
            manager.setSpanCount(spanCountForWidth(newConfig.screenWidthDp));
        }
    }

    private void setupListeners() {

        recordAdapter.setOnItemClickListener(position -> {
            if (position >= 0 && position < recordList.size()) {
                Record record = recordList.get(position);
                showRecordDetail(record);
            }
        });

        recordAdapter.setOnItemLongClickListener(position -> {
            if (position >= 0 && position < recordList.size()) {
                showDeleteDialog(position);
                return true;
            }
            return false;
        });

        btnClearSearch.setOnClickListener(v -> {
            etSearch.setText("");
            btnClearSearch.setVisibility(View.GONE);
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnClearSearch.setVisibility(TextUtils.isEmpty(s) ? View.GONE : View.VISIBLE);
                refreshData();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        etSearch.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                hideKeyboard();
            }
        });

        btnShowMore.setOnClickListener(v -> {
            if (showingAllRecords) {

                showingAllRecords = false;
            } else {

                showingAllRecords = true;
            }
            updateModeDisplay();
            refreshData();
        });
    }

    public void refreshData() {
        if (recordAdapter == null || etSearch == null) {
            return;
        }
        try {

            List<Record> sortedRecords = new ArrayList<>(allRecords);
            sortRecordsByDate(sortedRecords);

            List<Record> baseRecords = showingAllRecords
                    ? sortedRecords
                    : filterCurrentMonthRecords(sortedRecords);

            String keyword = etSearch.getText().toString().trim().toLowerCase();
            List<Record> visibleRecords = new ArrayList<>();
            for (Record record : baseRecords) {
                if (keyword.isEmpty()) {
                    visibleRecords.add(record);
                    continue;
                }
                boolean titleMatch = record.getTitle() != null
                        && record.getTitle().toLowerCase().contains(keyword);
                boolean categoryMatch = record.getCategory() != null
                        && record.getCategory().toLowerCase().contains(keyword);
                if (titleMatch || categoryMatch) {
                    visibleRecords.add(record);
                }
            }

            recordList.clear();
            recordList.addAll(visibleRecords);
            recordAdapter.notifyDataSetChanged();
            updateModeDisplay();
            updateEmptyState();
        } catch (Exception e) {
            e.printStackTrace();
            tvEmptyState.setVisibility(View.VISIBLE);
            rvRecords.setVisibility(View.GONE);
        }
    }

    private void updateEmptyState() {

        btnShowMore.setVisibility(View.VISIBLE);

        if (recordList.isEmpty()) {
            if (!TextUtils.isEmpty(etSearch.getText())) {
                tvEmptyState.setText("未找到相关记录");
            } else {
                tvEmptyState.setText("暂无记录");
            }
            tvEmptyState.setVisibility(View.VISIBLE);
            rvRecords.setVisibility(View.GONE);

            if (showingAllRecords) {
                btnShowMore.setText("返回本月");
            } else {
                btnShowMore.setText("查看全部历史");
            }
        } else {
            tvEmptyState.setVisibility(View.GONE);
            rvRecords.setVisibility(View.VISIBLE);

            if (showingAllRecords) {
                btnShowMore.setText("返回本月");
            } else {
                btnShowMore.setText("查看全部历史");
            }
        }
    }

    private void updateModeDisplay() {
        if (getContext() == null) {
            return;
        }

        if (showingAllRecords) {

            tvModeTitle.setText("全部记录");
            btnShowMore.setText("返回本月");

            btnShowMore.setBackgroundColor(getResources().getColor(R.color.primary));
            btnShowMore.setTextColor(getResources().getColor(R.color.white));
        } else {

            tvModeTitle.setText("本月记录");
            btnShowMore.setText("查看全部历史");

            btnShowMore.setBackgroundColor(getResources().getColor(android.R.color.transparent));
            btnShowMore.setTextColor(getResources().getColor(R.color.primary));
        }
    }

    private void showDeleteDialog(int position) {
        if (position < 0 || position >= recordList.size()) {
            return;
        }

        Record record = recordList.get(position);

        new AlertDialog.Builder(getContext(), R.style.DialogTheme)
                .setTitle("删除记录")
                .setMessage("确定要删除这条记录吗？\n\n" +
                        "类型: " + ("income".equals(record.getType()) ? "收入" : "支出") + "\n" +
                        "金额: " + com.lzx.financemanager.utils.CurrencyUtils.formatAmount(record.getAmount()) + "\n" +
                        "分类: " + record.getCategory() + "\n" +
                        "日期: " + record.getDate())
                .setPositiveButton("删除", (dialog, which) -> {

                    recordViewModel.deleteRecord(record.getId());
                    Toast.makeText(getContext(), "记录已删除", Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton("编辑", (dialog, which) -> openEditRecord(record))
                .setNegativeButton("取消", null)
                .show();
    }

    private void openEditRecord(Record record) {
        if (record == null || !(getActivity() instanceof MainActivity)) {
            return;
        }
        AddRecordFragment editFragment = AddRecordFragment.newEditInstance(record);
        ((MainActivity) getActivity()).navigateToFragment(editFragment, true);
    }

    private void showRecordDetail(Record record) {
        String message = String.format(
                "类型: %s\n金额: %s\n分类: %s\n日期: %s\n备注: %s",
                "income".equals(record.getType()) ? "收入" : "支出",
                com.lzx.financemanager.utils.CurrencyUtils.formatAmount(record.getAmount()),
                record.getCategory(),
                record.getDate(),
                record.getTitle()
        );

        new AlertDialog.Builder(getContext(), R.style.DialogTheme)
                .setTitle("记录详情")
                .setMessage(message)
                .setPositiveButton("确定", null)
                .setNeutralButton("编辑", (dialog, which) -> openEditRecord(record))
                .setNegativeButton("删除", (dialog, which) -> {
                    int position = recordList.indexOf(record);
                    if (position >= 0) {
                        showDeleteDialog(position);
                    }
                })
                .show();
    }

    private void runOnUiThread(Runnable action) {
        if (getActivity() != null) {
            getActivity().runOnUiThread(action);
        }
    }

    private void hideKeyboard() {
        if (etSearch != null && getContext() != null) {
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager) getContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(etSearch.getWindowToken(), 0);
            }
        }
    }

    private void sortRecordsByDate(List<Record> records) {
        Collections.sort(records, new Comparator<Record>() {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

            @Override
            public int compare(Record r1, Record r2) {
                try {
                    Date date1 = sdf.parse(r1.getDate());
                    Date date2 = sdf.parse(r2.getDate());

                    return date2.compareTo(date1);
                } catch (ParseException e) {
                    e.printStackTrace();
                    return 0;
                }
            }
        });
    }

    private List<Record> filterCurrentMonthRecords(List<Record> records) {
        List<Record> currentMonthRecords = new ArrayList<>();
        Calendar calendar = Calendar.getInstance();
        int currentYear = calendar.get(Calendar.YEAR);
        int currentMonth = calendar.get(Calendar.MONTH);

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        for (Record record : records) {
            try {
                Date recordDate = sdf.parse(record.getDate());
                if (recordDate != null) {
                    calendar.setTime(recordDate);
                    int recordYear = calendar.get(Calendar.YEAR);
                    int recordMonth = calendar.get(Calendar.MONTH);

                    if (recordYear == currentYear && recordMonth == currentMonth) {
                        currentMonthRecords.add(record);
                    }
                }
            } catch (ParseException e) {
                e.printStackTrace();
            }
        }

        return currentMonthRecords;
    }

    private boolean hasMoreRecords() {
        if (allRecords.isEmpty()) {
            return false;
        }

        List<Record> currentMonthRecords = filterCurrentMonthRecords(allRecords);
        return allRecords.size() > currentMonthRecords.size();
    }
}

package com.lzx.financemanager.fragment;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import com.lzx.financemanager.R;
import com.lzx.financemanager.activity.MainActivity;
import com.lzx.financemanager.model.Record;
import com.lzx.financemanager.viewmodel.RecordViewModel;

public class RecordDetailDialogFragment extends DialogFragment {

    private static final String ARG_RECORD_ID = "record_id";
    private int recordId;
    private Record record;
    private RecordViewModel recordViewModel;

    public static RecordDetailDialogFragment newInstance(int recordId) {
        RecordDetailDialogFragment fragment = new RecordDetailDialogFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_RECORD_ID, recordId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        recordViewModel = new ViewModelProvider(requireActivity()).get(RecordViewModel.class);
        if (getArguments() != null) {
            recordId = getArguments().getInt(ARG_RECORD_ID);
            recordViewModel.getRecords().observe(this, records -> {
                record = null;
                if (records != null) {
                    for (Record item : records) {
                        if (item.getId() == recordId) {
                            record = item;
                            break;
                        }
                    }
                }
                if (record != null && tvType != null) {
                    setupData();
                } else if (record == null && isAdded()) {
                    Toast.makeText(getContext(), "记录不存在", Toast.LENGTH_SHORT).show();
                    dismiss();
                }
            });
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        // 设置对话框宽度
        if (getDialog() != null && getDialog().getWindow() != null) {
            getDialog().getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
        }
    }

    private TextView tvType, tvAmount, tvCategory, tvDate, tvNote;

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        // 修改这里：使用DialogTheme样式
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext(), R.style.DialogTheme);

        LayoutInflater inflater = requireActivity().getLayoutInflater();
        View view = inflater.inflate(R.layout.dialog_record_detail, null);

        initViews(view);
        setupData();
        setupListeners(view);

        builder.setView(view);
        return builder.create();
    }

    private void initViews(View view) {
        tvType = view.findViewById(R.id.tv_type);
        tvAmount = view.findViewById(R.id.tv_amount);
        tvCategory = view.findViewById(R.id.tv_category);
        tvDate = view.findViewById(R.id.tv_date);
        tvNote = view.findViewById(R.id.tv_note);
    }

    private void setupData() {
        if (record == null) {
            dismiss();
            return;
        }

        if (tvType == null || tvAmount == null || tvCategory == null || tvDate == null || tvNote == null) {
            return;
        }

        if ("expense".equals(record.getType())) {
            tvType.setText("支出");
            tvType.setBackgroundResource(R.drawable.type_background_expense);
            tvAmount.setText("-" + com.lzx.financemanager.utils.CurrencyUtils.formatAmount(record.getAmount()));
            tvAmount.setTextColor(getResources().getColor(R.color.expense_text));
        } else {
            tvType.setText("收入");
            tvType.setBackgroundResource(R.drawable.type_background_income);
            tvAmount.setText("+" + com.lzx.financemanager.utils.CurrencyUtils.formatAmount(record.getAmount()));
            tvAmount.setTextColor(getResources().getColor(R.color.income_text));
        }

        tvCategory.setText(record.getCategory());
        tvDate.setText(record.getDate());
        tvNote.setText(record.getTitle());
    }

    private void setupListeners(View view) {
        View btnEdit = view.findViewById(R.id.btn_edit);
        View btnDelete = view.findViewById(R.id.btn_delete);

        if (btnEdit != null) {
            btnEdit.setOnClickListener(v -> editRecord());
        }
        if (btnDelete != null) {
            btnDelete.setOnClickListener(v -> deleteRecord());
        }
        
        // 注意：setCanceledOnTouchOutside 是 Dialog 的方法，需要等 Dialog 创建后设置
        // 但通常 AlertDialog 默认就是 true
    }

    private void editRecord() {
        if (record == null || !(getActivity() instanceof MainActivity)) {
            return;
        }
        AddRecordFragment editFragment = AddRecordFragment.newEditInstance(record);
        ((MainActivity) getActivity()).navigateToFragment(editFragment, true);
        dismiss();
    }

    private void deleteRecord() {
        if (record == null) {
            Toast.makeText(getContext(), "记录不存在", Toast.LENGTH_SHORT).show();
            dismiss();
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("删除记录")
                .setMessage("确定要删除这条记录吗？")
                .setPositiveButton("删除", (dialog, which) -> {
                    recordViewModel.deleteRecord(record.getId());
                    Toast.makeText(getContext(), "记录已删除", Toast.LENGTH_SHORT).show();
                    dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

}

package com.lzx.financemanager.adapter;

import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.lzx.financemanager.R;
import com.lzx.financemanager.model.Record;
import java.util.List;

/** 记录列表适配器：绑定记录内容和收支颜色，搜索时高亮标题、分类中的关键词。 */
public class RecordAdapter extends RecyclerView.Adapter<RecordAdapter.ViewHolder> {

    private List<Record> recordList;
    private OnItemClickListener onItemClickListener;
    private OnItemLongClickListener onItemLongClickListener;
    private String searchKeyword = "";

    public interface OnItemClickListener {
        void onItemClick(int position);
    }

    public interface OnItemLongClickListener {
        boolean onItemLongClick(int position);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.onItemClickListener = listener;
    }

    public void setOnItemLongClickListener(OnItemLongClickListener listener) {
        this.onItemLongClickListener = listener;
    }

    public void setSearchKeyword(String keyword) {
        this.searchKeyword = (keyword != null) ? keyword.toLowerCase().trim() : "";
        notifyDataSetChanged();
    }

    public RecordAdapter(List<Record> recordList) {
        this.recordList = recordList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_record, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Record record = recordList.get(position);

        holder.tvTitle.setText(record.getTitle());
        holder.tvCategory.setText(record.getCategory());
        holder.tvDate.setText(record.getDate());

        if ("income".equals(record.getType())) {
            holder.tvAmount.setText("+" + com.lzx.financemanager.utils.CurrencyUtils.formatAmount(record.getAmount()));

            holder.tvAmount.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.income_text));
            holder.ivIcon.setImageResource(R.drawable.ic_income_small);
        } else {
            holder.tvAmount.setText("-" + com.lzx.financemanager.utils.CurrencyUtils.formatAmount(record.getAmount()));

            holder.tvAmount.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.expense_text));
            holder.ivIcon.setImageResource(R.drawable.ic_expense_small);
        }

        if (!TextUtils.isEmpty(searchKeyword)) {

            applyHighlighting(holder.tvTitle, record.getTitle(), searchKeyword);
            applyHighlighting(holder.tvCategory, record.getCategory(), searchKeyword);

        }

        holder.itemView.setOnClickListener(v -> {
            if (onItemClickListener != null) {
                onItemClickListener.onItemClick(position);
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (onItemLongClickListener != null) {
                return onItemLongClickListener.onItemLongClick(position);
            }
            return false;
        });
    }

    private void applyHighlighting(TextView textView, String fullText, String keyword) {
        if (fullText == null || keyword.isEmpty()) {
            return;
        }
        String lowerFullText = fullText.toLowerCase();
        String lowerKeyword = keyword.toLowerCase();

        if (lowerFullText.contains(lowerKeyword)) {
            SpannableString spannableString = new SpannableString(fullText);
            int start = lowerFullText.indexOf(lowerKeyword);
            int end = start + keyword.length();

            ForegroundColorSpan colorSpan = new ForegroundColorSpan(
                    textView.getContext().getResources().getColor(R.color.primary)
            );
            spannableString.setSpan(colorSpan, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            textView.setText(spannableString);
        }

    }

    @Override
    public int getItemCount() {
        return recordList != null ? recordList.size() : 0;
    }

    public void updateData(List<Record> newList) {
        recordList = newList;
        notifyDataSetChanged();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivIcon;
        TextView tvTitle, tvCategory, tvAmount, tvDate;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.iv_icon);
            tvTitle = itemView.findViewById(R.id.tv_title);
            tvCategory = itemView.findViewById(R.id.tv_category);
            tvAmount = itemView.findViewById(R.id.tv_amount);
            tvDate = itemView.findViewById(R.id.tv_date);
        }
    }
}

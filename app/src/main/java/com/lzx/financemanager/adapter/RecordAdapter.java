package com.lzx.financemanager.adapter;

// 1. 添加缺失的导入（在文件顶部添加）
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.content.Context; // 用于获取颜色资源（可选）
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

public class RecordAdapter extends RecyclerView.Adapter<RecordAdapter.ViewHolder> { // 使用原 ViewHolder

    private List<Record> recordList;
    private OnItemClickListener onItemClickListener;
    private OnItemLongClickListener onItemLongClickListener;
    private String searchKeyword = ""; // 2. 在类成员位置声明搜索关键词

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

    // 3. 添加设置搜索关键词的方法
    public void setSearchKeyword(String keyword) {
        this.searchKeyword = (keyword != null) ? keyword.toLowerCase().trim() : "";
        notifyDataSetChanged(); // 关键词改变，刷新列表以应用高亮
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

        // 设置基本数据
        holder.tvTitle.setText(record.getTitle());
        holder.tvCategory.setText(record.getCategory());
        holder.tvDate.setText(record.getDate());

        // 处理金额显示和颜色
        if ("income".equals(record.getType())) {
            holder.tvAmount.setText("+" + com.lzx.financemanager.utils.CurrencyUtils.formatAmount(record.getAmount()));
            // 使用收入专用颜色(浅色模式-亮绿色, 深色模式-深绿色)
            holder.tvAmount.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.income_text));
            holder.ivIcon.setImageResource(R.drawable.ic_income_small);
        } else {
            holder.tvAmount.setText("-" + com.lzx.financemanager.utils.CurrencyUtils.formatAmount(record.getAmount()));
            // 使用支出专用颜色(浅色模式-亮红色, 深色模式-深红色)
            holder.tvAmount.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.expense_text));
            holder.ivIcon.setImageResource(R.drawable.ic_expense_small);
        }

        // 5. 在设置完基础文本后，执行搜索高亮逻辑
        if (!TextUtils.isEmpty(searchKeyword)) {
            // 对标题和类别进行高亮处理
            applyHighlighting(holder.tvTitle, record.getTitle(), searchKeyword);
            applyHighlighting(holder.tvCategory, record.getCategory(), searchKeyword);
            // 你也可以选择对备注(record.getNote())等进行高亮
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

    // 6. 实现高亮文本的方法
    private void applyHighlighting(TextView textView, String fullText, String keyword) {
        if (fullText == null || keyword.isEmpty()) {
            return;
        }
        String lowerFullText = fullText.toLowerCase();
        String lowerKeyword = keyword.toLowerCase();

        if (lowerFullText.contains(lowerKeyword)) {
            SpannableString spannableString = new SpannableString(fullText);
            int start = lowerFullText.indexOf(lowerKeyword);
            int end = start + keyword.length(); // 注意：使用原keyword的长度，因为大小写可能不同

            // 使用主色调进行高亮
            ForegroundColorSpan colorSpan = new ForegroundColorSpan(
                    textView.getContext().getResources().getColor(R.color.primary) // 确保R.color.primary存在
            );
            spannableString.setSpan(colorSpan, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            textView.setText(spannableString);
        }
        // 如果关键词不匹配，textView的文本已经在前面设置好了，这里无需处理
    }

    @Override
    public int getItemCount() {
        return recordList != null ? recordList.size() : 0;
    }

    public void updateData(List<Record> newList) {
        recordList = newList;
        notifyDataSetChanged();
    }

    // 7. 移除重复的 onBindViewHolder 和 highlightText 方法（你追加在文件末尾的那些代码）
    // 注意：你的原始文件末尾有一段重复的 onBindViewHolder(RecordViewHolder...) 和 highlightText 方法
    // 在应用上述修改后，请务必手动删除从 “// 在 RecordAdapter 类中添加” 这一行注释开始，
    // 一直到文件结尾的所有代码。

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
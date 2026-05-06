package com.cdcas.allinone.expense;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cdcas.allinone.R;
import com.cdcas.allinone.model.Expense;

import java.util.List;
import java.util.Locale;

public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ViewHolder> {

    public interface OnExpenseClickListener {
        void onExpenseLongClick(Expense expense);
    }

    private final List<Expense> list;
    private final OnExpenseClickListener listener;

    public ExpenseAdapter(List<Expense> list, OnExpenseClickListener listener) {
        this.list = list;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_expense, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Expense expense = list.get(position);
        holder.tvNote.setText(expense.getNote());
        holder.tvDate.setText(expense.getCreatedAt());
        String prefix = expense.isIncome() ? "+" : "-";
        holder.tvAmount.setText(String.format(Locale.getDefault(), "%s¥%.2f", prefix, expense.getAmount()));
        holder.tvAmount.setTextColor(expense.isIncome() ? 0xFF4CAF50 : 0xFFE53935);
        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) listener.onExpenseLongClick(expense);
            return true;
        });
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvNote, tvAmount, tvDate;
        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNote = itemView.findViewById(R.id.tv_expense_note);
            tvAmount = itemView.findViewById(R.id.tv_expense_amount);
            tvDate = itemView.findViewById(R.id.tv_expense_date);
        }
    }
}

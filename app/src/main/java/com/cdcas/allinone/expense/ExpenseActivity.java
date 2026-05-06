package com.cdcas.allinone.expense;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cdcas.allinone.R;
import com.cdcas.allinone.db.DatabaseHelper;
import com.cdcas.allinone.model.Expense;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ExpenseActivity extends AppCompatActivity implements ExpenseAdapter.OnExpenseClickListener {

    private RecyclerView recyclerView;
    private ExpenseAdapter adapter;
    private List<Expense> expenseList;
    private DatabaseHelper dbHelper;
    private TextView tvEmpty, tvTotal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense);
        dbHelper = DatabaseHelper.getInstance(this);
        initViews();
        setupRecyclerView();
        loadExpenses();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadExpenses();
    }

    private void initViews() {
        ImageView ivBack = findViewById(R.id.iv_back);
        ivBack.setOnClickListener(v -> finish());
        recyclerView = findViewById(R.id.rv_expenses);
        tvEmpty = findViewById(R.id.tv_empty);
        tvTotal = findViewById(R.id.tv_total);
        FloatingActionButton fabAdd = findViewById(R.id.fab_add);
        fabAdd.setOnClickListener(v -> showAddDialog());
    }

    private void setupRecyclerView() {
        expenseList = new ArrayList<>();
        adapter = new ExpenseAdapter(expenseList, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void loadExpenses() {
        expenseList.clear();
        expenseList.addAll(dbHelper.getAllExpenses());
        adapter.notifyDataSetChanged();
        tvEmpty.setVisibility(expenseList.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(expenseList.isEmpty() ? View.GONE : View.VISIBLE);
        updateTotal();
    }

    private void updateTotal() {
        double total = 0;
        for (Expense e : expenseList) {
            total += e.isIncome() ? e.getAmount() : -e.getAmount();
        }
        tvTotal.setText(String.format(Locale.getDefault(), "余额: ¥%.2f", total));
    }

    private void showAddDialog() {
        View view = getLayoutInflater().inflate(R.layout.dialog_add_expense, null);
        EditText etAmount = view.findViewById(R.id.et_amount);
        EditText etNote = view.findViewById(R.id.et_note);
        TextView tvType = view.findViewById(R.id.tv_type);
        final boolean[] isIncome = {false};
        tvType.setOnClickListener(v -> {
            isIncome[0] = !isIncome[0];
            tvType.setText(isIncome[0] ? "收入" : "支出");
            tvType.setTextColor(isIncome[0] ? 0xFF4CAF50 : 0xFFE53935);
        });

        new AlertDialog.Builder(this, R.style.DarkDialog)
                .setTitle("记一笔")
                .setView(view)
                .setPositiveButton("确定", (d, w) -> {
                    String amountStr = etAmount.getText().toString().trim();
                    if (!TextUtils.isEmpty(amountStr)) {
                        try {
                            double amount = Double.parseDouble(amountStr);
                            String note = etNote.getText().toString().trim();
                            if (TextUtils.isEmpty(note)) note = isIncome[0] ? "收入" : "支出";
                            String now = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
                            Expense expense = new Expense(amount, note, isIncome[0], now);
                            dbHelper.insertExpense(expense);
                            loadExpenses();
                        } catch (NumberFormatException ignored) {}
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    @Override
    public void onExpenseLongClick(Expense expense) {
        new AlertDialog.Builder(this, R.style.DarkDialog)
                .setTitle("删除记录")
                .setMessage("确定删除「" + expense.getNote() + "」吗？")
                .setPositiveButton("删除", (d, w) -> {
                    dbHelper.deleteExpense(expense.getId());
                    loadExpenses();
                })
                .setNegativeButton("取消", null)
                .show();
    }
}

package com.cdcas.allinone.todo;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cdcas.allinone.R;
import com.cdcas.allinone.db.DatabaseHelper;
import com.cdcas.allinone.model.Todo;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TodoActivity extends AppCompatActivity implements TodoAdapter.OnTodoClickListener {

    private RecyclerView recyclerView;
    private TodoAdapter adapter;
    private List<Todo> todoList;
    private DatabaseHelper dbHelper;
    private TextView tvEmpty, tvStats;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_todo);

        // 处理状态栏间距
        View topBar = findViewById(R.id.layout_top_bar);
        ViewCompat.setOnApplyWindowInsetsListener(topBar, (v, insets) -> {
            int statusBarHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            v.setPadding(v.getPaddingLeft(), statusBarHeight, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });

        dbHelper = DatabaseHelper.getInstance(this);
        initViews();
        setupRecyclerView();
        loadTodos();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadTodos();
    }

    private void initViews() {
        ImageView ivBack = findViewById(R.id.iv_back);
        ivBack.setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.rv_todos);
        tvEmpty = findViewById(R.id.tv_empty);
        tvStats = findViewById(R.id.tv_stats);
        FloatingActionButton fabAdd = findViewById(R.id.fab_add);

        fabAdd.setOnClickListener(v -> showAddTodoDialog());
    }

    private void setupRecyclerView() {
        todoList = new ArrayList<>();
        adapter = new TodoAdapter(todoList, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void loadTodos() {
        todoList.clear();
        todoList.addAll(dbHelper.getAllTodos());
        adapter.notifyDataSetChanged();

        if (todoList.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
        updateStats();
    }

    private void updateStats() {
        int total = todoList.size();
        int completed = 0;
        for (Todo todo : todoList) {
            if (todo.isCompleted()) completed++;
        }
        tvStats.setText("共 " + total + " 项，已完成 " + completed + " 项");
    }

    private void showAddTodoDialog() {
        EditText editText = new EditText(this);
        editText.setHint("输入待办事项");
        editText.setPadding(64, 32, 64, 32);

        new AlertDialog.Builder(this, R.style.DarkDialog)
                .setTitle("新增待办")
                .setView(editText)
                .setPositiveButton("添加", (dialog, which) -> {
                    String title = editText.getText().toString().trim();
                    if (!TextUtils.isEmpty(title)) {
                        String now = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                                .format(new Date());
                        Todo todo = new Todo(title, now);
                        dbHelper.insertTodo(todo);
                        loadTodos();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    @Override
    public void onTodoClick(Todo todo) {
        todo.setCompleted(!todo.isCompleted());
        dbHelper.updateTodo(todo);
        loadTodos();
    }

    @Override
    public void onTodoLongClick(Todo todo) {
        String[] options = {"删除"};
        new AlertDialog.Builder(this, R.style.DarkDialog)
                .setTitle(todo.getTitle())
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        new AlertDialog.Builder(this, R.style.DarkDialog)
                                .setTitle("删除确认")
                                .setMessage("确定要删除「" + todo.getTitle() + "」吗？")
                                .setPositiveButton("删除", (d, w) -> {
                                    dbHelper.deleteTodo(todo.getId());
                                    loadTodos();
                                })
                                .setNegativeButton("取消", null)
                                .show();
                    }
                })
                .show();
    }
}
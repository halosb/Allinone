package com.cdcas.allinone.todo;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cdcas.allinone.R;
import com.cdcas.allinone.model.Todo;

import java.util.List;

public class TodoAdapter extends RecyclerView.Adapter<TodoAdapter.ViewHolder> {

    public interface OnTodoClickListener {
        void onTodoClick(Todo todo);
        void onTodoLongClick(Todo todo);
    }

    private final List<Todo> todoList;
    private final OnTodoClickListener listener;

    public TodoAdapter(List<Todo> todoList, OnTodoClickListener listener) {
        this.todoList = todoList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_todo, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Todo todo = todoList.get(position);
        holder.bind(todo);
    }

    @Override
    public int getItemCount() {
        return todoList.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final CheckBox cbTodo;
        private final TextView tvTitle, tvDate;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            cbTodo = itemView.findViewById(R.id.cb_todo);
            tvTitle = itemView.findViewById(R.id.tv_todo_title);
            tvDate = itemView.findViewById(R.id.tv_todo_date);
        }

        void bind(Todo todo) {
            tvTitle.setText(todo.getTitle());
            tvDate.setText(todo.getCreatedAt());

            // 避免复用时触发监听器
            cbTodo.setOnCheckedChangeListener(null);
            cbTodo.setChecked(todo.isCompleted());

            // 已完成的加删除线
            if (todo.isCompleted()) {
                tvTitle.setPaintFlags(tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                tvTitle.setAlpha(0.5f);
            } else {
                tvTitle.setPaintFlags(tvTitle.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
                tvTitle.setAlpha(1.0f);
            }

            cbTodo.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (listener != null) listener.onTodoClick(todo);
            });

            itemView.setOnLongClickListener(v -> {
                if (listener != null) listener.onTodoLongClick(todo);
                return true;
            });
        }
    }
}

package com.cdcas.textbook;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cdcas.textbook.adapter.NoteAdapter;
import com.cdcas.textbook.db.DatabaseHelper;
import com.cdcas.textbook.model.Note;
import com.cdcas.textbook.receiver.AlarmReceiver;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements NoteAdapter.OnNoteClickListener {

    private RecyclerView recyclerView;
    private NoteAdapter adapter;
    private List<Note> noteList;
    private DatabaseHelper dbHelper;
    private TextView tvEmpty, tvGreeting;
    private FloatingActionButton fabAdd, fabMusic, fabSettings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = DatabaseHelper.getInstance(this);
        initViews();
        setupRecyclerView();
        loadNotes();
        updateGreeting();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadNotes();
    }

    private void initViews() {
        recyclerView = findViewById(R.id.rv_notes);
        tvEmpty = findViewById(R.id.tv_empty);
        tvGreeting = findViewById(R.id.tv_greeting);
        fabAdd = findViewById(R.id.fab_add);
        fabMusic = findViewById(R.id.fab_music);
        fabSettings = findViewById(R.id.fab_settings);

        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(this, EditNoteActivity.class);
            startActivity(intent);
        });

        fabMusic.setOnClickListener(v -> {
            Intent intent = new Intent(this, MusicActivity.class);
            startActivity(intent);
        });

        fabSettings.setOnClickListener(v -> {
            Intent intent = new Intent(this, SettingsActivity.class);
            startActivity(intent);
        });
    }

    private void setupRecyclerView() {
        noteList = new ArrayList<>();
        adapter = new NoteAdapter(noteList, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void loadNotes() {
        noteList.clear();
        noteList.addAll(dbHelper.getAllNotes());
        adapter.notifyDataSetChanged();

        if (noteList.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void updateGreeting() {
        Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        String greeting;

        if (hour < 6) {
            greeting = "夜深了，注意休息";
        } else if (hour < 12) {
            greeting = "早上好";
        } else if (hour < 14) {
            greeting = "中午好";
        } else if (hour < 18) {
            greeting = "下午好";
        } else {
            greeting = "晚上好";
        }

        SharedPreferences prefs = getSharedPreferences("memo_app", MODE_PRIVATE);
        String user = prefs.getString("current_user", "用户");
        tvGreeting.setText(greeting + "，" + user);
    }

    @Override
    public void onNoteClick(Note note) {
        Intent intent = new Intent(this, EditNoteActivity.class);
        intent.putExtra("note_id", note.getId());
        startActivity(intent);
    }

    @Override
    public void onNoteLongClick(Note note) {
        String[] options = {"编辑", "删除", note.isPinned() ? "取消置顶" : "置顶"};
        new AlertDialog.Builder(this, R.style.DarkDialog)
                .setTitle(note.getTitle())
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            onNoteClick(note);
                            break;
                        case 1:
                            confirmDelete(note);
                            break;
                        case 2:
                            togglePin(note);
                            break;
                    }
                })
                .show();
    }

    private void confirmDelete(Note note) {
        new AlertDialog.Builder(this, R.style.DarkDialog)
                .setTitle("删除确认")
                .setMessage("确定要删除「" + note.getTitle() + "」吗？")
                .setPositiveButton("删除", (dialog, which) -> {
                    dbHelper.deleteNote(note.getId());
                    loadNotes();
                    Toast.makeText(this, "已删除", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void togglePin(Note note) {
        note.setPinned(!note.isPinned());
        note.setUpdatedAt(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                .format(new Date()));
        dbHelper.updateNote(note);
        loadNotes();
        Toast.makeText(this, note.isPinned() ? "已置顶" : "已取消置顶", Toast.LENGTH_SHORT).show();
    }
}

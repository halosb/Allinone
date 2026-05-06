package com.cdcas.textbook;

import android.Manifest;
import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.cdcas.textbook.db.DatabaseHelper;
import com.cdcas.textbook.model.Note;
import com.cdcas.textbook.receiver.AlarmReceiver;
import com.cdcas.textbook.util.CryptoUtil;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class EditNoteActivity extends AppCompatActivity {

    private static final int NOTIFICATION_PERMISSION_REQUEST = 1002;

    private EditText etTitle, etContent;
    private SwitchCompat switchEncrypt, switchReminder;
    private MaterialButton btnSave;
    private ImageView btnBack;
    private TextView tvReminderTime;
    private LinearLayout layoutReminder;
    private DatabaseHelper dbHelper;
    private Note currentNote;
    private boolean isEditMode = false;
    private String selectedReminderTime = null;
    private String currentUsername;
    private String encryptPassword = null; // 当前会话的加密密码
    private boolean isLoadingNote = false; // 是否正在加载已有备忘录（防止listener误触发）

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_note);

        dbHelper = DatabaseHelper.getInstance(this);
        
        SharedPreferences prefs = getSharedPreferences("memo_app", MODE_PRIVATE);
        currentUsername = prefs.getString("current_user", "admin");

        initViews();

        int noteId = getIntent().getIntExtra("note_id", -1);
        if (noteId != -1) {
            isEditMode = true;
            currentNote = dbHelper.getNoteById(noteId);
            if (currentNote != null) {
                if (currentNote.isEncrypted()) {
                    // 加密的备忘录需要先验证密码
                    showDecryptPasswordDialog();
                } else {
                    populateFields();
                }
            }
        }
    }

    private void initViews() {
        etTitle = findViewById(R.id.et_title);
        etContent = findViewById(R.id.et_content);
        switchEncrypt = findViewById(R.id.switch_encrypt);
        switchReminder = findViewById(R.id.switch_reminder);
        btnSave = findViewById(R.id.btn_save);
        btnBack = findViewById(R.id.btn_back);
        tvReminderTime = findViewById(R.id.tv_reminder_time);
        layoutReminder = findViewById(R.id.layout_reminder);

        btnBack.setOnClickListener(v -> finish());

        switchReminder.setOnCheckedChangeListener((buttonView, isChecked) -> {
            layoutReminder.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            if (!isChecked) {
                selectedReminderTime = null;
                tvReminderTime.setText("点击设置提醒时间");
            } else {
                // 开启提醒时检查通知权限
                checkNotificationPermission();
            }
        });

        // 加密开关变化时的处理
        switchEncrypt.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isLoadingNote) return; // 加载已有备忘录时不触发
            if (isChecked) {
                // 开启加密时需要设置密码
                showSetEncryptPasswordDialog();
            } else {
                encryptPassword = null;
            }
        });

        tvReminderTime.setOnClickListener(v -> showDateTimePicker());

        btnSave.setOnClickListener(v -> saveNote());
    }

    /**
     * 显示设置加密密码对话框
     */
    private void showSetEncryptPasswordDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_encrypt_password, null);
        EditText etPassword = dialogView.findViewById(R.id.et_encrypt_password);
        EditText etConfirmPassword = dialogView.findViewById(R.id.et_encrypt_confirm_password);

        AlertDialog dialog = new AlertDialog.Builder(this, R.style.DarkDialog)
                .setTitle("设置加密密码")
                .setMessage("请设置一个独立的加密密码，用于保护此备忘录的内容。\n注意：此密码不同于登录密码。")
                .setView(dialogView)
                .setCancelable(false)
                .setPositiveButton("确认", null)
                .setNegativeButton("取消", (d, w) -> switchEncrypt.setChecked(false))
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String password = etPassword.getText().toString().trim();
            String confirmPassword = etConfirmPassword.getText().toString().trim();

            if (password.isEmpty()) {
                Toast.makeText(this, "请输入加密密码", Toast.LENGTH_SHORT).show();
                return;
            }

            if (password.length() < 4) {
                Toast.makeText(this, "加密密码长度不能少于4位", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!password.equals(confirmPassword)) {
                Toast.makeText(this, "两次输入的密码不一致", Toast.LENGTH_SHORT).show();
                return;
            }

            encryptPassword = password;
            dialog.dismiss();
        });
    }

    /**
     * 显示解密密码验证对话框
     */
    private void showDecryptPasswordDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_verify_encrypt_password, null);
        EditText etPassword = dialogView.findViewById(R.id.et_verify_encrypt_password);

        AlertDialog dialog = new AlertDialog.Builder(this, R.style.DarkDialog)
                .setTitle("验证加密密码")
                .setMessage("此备忘录已加密，请输入加密密码查看内容。")
                .setView(dialogView)
                .setCancelable(false)
                .setPositiveButton("验证", null)
                .setNegativeButton("返回", (d, w) -> finish())
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String password = etPassword.getText().toString().trim();

            if (password.isEmpty()) {
                Toast.makeText(this, "请输入加密密码", Toast.LENGTH_SHORT).show();
                return;
            }

            // 尝试解密内容
            String decryptedContent = CryptoUtil.decrypt(currentNote.getContent(), password);
            if (decryptedContent != null) {
                // 解密成功
                encryptPassword = password;
                currentNote.setContent(decryptedContent);
                populateFields();
                dialog.dismiss();
            } else {
                Toast.makeText(this, "密码错误，请重试", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void populateFields() {
        isLoadingNote = true;
        etTitle.setText(currentNote.getTitle());
        etContent.setText(currentNote.getContent());
        switchEncrypt.setChecked(currentNote.isEncrypted());
        isLoadingNote = false;

        if (currentNote.getReminderTime() != null && !currentNote.getReminderTime().isEmpty()) {
            switchReminder.setChecked(true);
            selectedReminderTime = currentNote.getReminderTime();
            tvReminderTime.setText("提醒时间: " + selectedReminderTime);
        }
    }

    private void showDateTimePicker() {
        Calendar calendar = Calendar.getInstance();

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                R.style.DarkDialog,
                (view, year, month, dayOfMonth) -> {
                    calendar.set(Calendar.YEAR, year);
                    calendar.set(Calendar.MONTH, month);
                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                    TimePickerDialog timePickerDialog = new TimePickerDialog(this,
                            R.style.DarkDialog,
                            (timeView, hourOfDay, minute) -> {
                                calendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                                calendar.set(Calendar.MINUTE, minute);
                                calendar.set(Calendar.SECOND, 0);

                                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
                                selectedReminderTime = sdf.format(calendar.getTime());
                                tvReminderTime.setText("提醒时间: " + selectedReminderTime);
                            },
                            calendar.get(Calendar.HOUR_OF_DAY),
                            calendar.get(Calendar.MINUTE),
                            true);
                    timePickerDialog.show();
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH));
        datePickerDialog.show();
    }

    private void saveNote() {
        String title = etTitle.getText().toString().trim();
        String content = etContent.getText().toString().trim();
        boolean isEncrypted = switchEncrypt.isChecked();

        if (TextUtils.isEmpty(title)) {
            Toast.makeText(this, "请输入标题", Toast.LENGTH_SHORT).show();
            return;
        }

        // 如果要加密但没有设置密码
        if (isEncrypted && encryptPassword == null) {
            Toast.makeText(this, "请先设置加密密码", Toast.LENGTH_SHORT).show();
            return;
        }

        // 如果要加密，对内容进行加密
        String savedContent = content;
        if (isEncrypted && encryptPassword != null) {
            savedContent = CryptoUtil.encrypt(content, encryptPassword);
            if (savedContent == null) {
                Toast.makeText(this, "加密失败，请重试", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        String now = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                .format(new Date());

        if (isEditMode && currentNote != null) {
            currentNote.setTitle(title);
            currentNote.setContent(savedContent);
            currentNote.setEncrypted(isEncrypted);
            currentNote.setUpdatedAt(now);
            currentNote.setReminderTime(selectedReminderTime);
            dbHelper.updateNote(currentNote);

            if (selectedReminderTime != null) {
                setAlarm(currentNote.getId(), title, selectedReminderTime);
            }

            Toast.makeText(this, "已更新", Toast.LENGTH_SHORT).show();
        } else {
            Note note = new Note(title, savedContent, now, now);
            note.setEncrypted(isEncrypted);
            note.setReminderTime(selectedReminderTime);
            long id = dbHelper.insertNote(note);

            if (selectedReminderTime != null) {
                setAlarm((int) id, title, selectedReminderTime);
            }

            Toast.makeText(this, "已保存", Toast.LENGTH_SHORT).show();
        }

        finish();
    }

    private void checkNotificationPermission() {
        // 检查通知权限 (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        NOTIFICATION_PERMISSION_REQUEST);
            }
        }
        // 检查精确闹钟权限 (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
            if (!alarmManager.canScheduleExactAlarms()) {
                Toast.makeText(this, "请授予精确闹钟权限以确保提醒正常工作", Toast.LENGTH_LONG).show();
                Intent intent = new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                intent.setData(android.net.Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == NOTIFICATION_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "通知权限已授予，提醒功能将正常工作", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "通知权限被拒绝，提醒功能可能无法正常工作", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void setAlarm(int noteId, String title, String reminderTime) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            Date date = sdf.parse(reminderTime);
            if (date == null) return;

            // 检查是否设置了过去的时间
            if (date.before(new Date())) {
                Toast.makeText(this, "提醒时间不能早于当前时间", Toast.LENGTH_SHORT).show();
                return;
            }

            AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
            Intent intent = new Intent(this, AlarmReceiver.class);
            intent.putExtra("note_title", title);
            intent.putExtra("note_id", noteId);

            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    this, noteId, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            // Android 12+ 需要检查精确闹钟权限
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                            date.getTime(), pendingIntent);
                } else {
                    // 降级为非精确闹钟，仍然会在后台触发（可能有几分钟延迟）
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                            date.getTime(), pendingIntent);
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                        date.getTime(), pendingIntent);
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP,
                        date.getTime(), pendingIntent);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

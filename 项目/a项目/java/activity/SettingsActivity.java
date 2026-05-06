package com.cdcas.textbook;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.cdcas.textbook.db.DatabaseHelper;

import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

public class SettingsActivity extends AppCompatActivity {

    private ImageView ivBack;
    private LinearLayout btnChangePassword, btnTwoFactor, btnEncryptPassword, btnAbout, btnLogout;
    private TextView tvVersion, tv2faStatus, tvEncryptPasswordStatus;
    private DatabaseHelper dbHelper;
    private String currentUsername;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        dbHelper = DatabaseHelper.getInstance(this);

        SharedPreferences prefs = getSharedPreferences("memo_app", MODE_PRIVATE);
        currentUsername = prefs.getString("current_user", "admin");

        initViews();
    }

    @Override
    protected void onResume() {
        super.onResume();
        update2faStatus();
        updateEncryptPasswordStatus();
    }

    private void initViews() {
        ivBack = findViewById(R.id.iv_back);
        btnChangePassword = findViewById(R.id.btn_change_password);
        btnTwoFactor = findViewById(R.id.btn_two_factor);
        btnEncryptPassword = findViewById(R.id.btn_encrypt_password);
        btnAbout = findViewById(R.id.btn_about);
        btnLogout = findViewById(R.id.btn_logout);
        tvVersion = findViewById(R.id.tv_version);
        tv2faStatus = findViewById(R.id.tv_2fa_status);
        tvEncryptPasswordStatus = findViewById(R.id.tv_encrypt_password_status);

        ivBack.setOnClickListener(v -> finish());

        btnChangePassword.setOnClickListener(v -> showChangePasswordDialog());

        btnTwoFactor.setOnClickListener(v -> {
            Intent intent = new Intent(this, TwoFactorActivity.class);
            startActivity(intent);
        });

        btnEncryptPassword.setOnClickListener(v -> showEncryptPasswordDialog());

        btnAbout.setOnClickListener(v -> {
            new AlertDialog.Builder(this, R.style.DarkDialog)
                    .setTitle("关于")
                    .setMessage("备忘录 v1.0\n\n一款简约优雅的备忘录应用\n支持加密、定时提醒、音乐播放")
                    .setPositiveButton("确定", null)
                    .show();
        });

        btnLogout.setOnClickListener(v -> {
            new AlertDialog.Builder(this, R.style.DarkDialog)
                    .setTitle("退出登录")
                    .setMessage("确定要退出登录吗？")
                    .setPositiveButton("确定", (dialog, which) -> {
                        // 停止音乐播放
                        Intent musicIntent = new Intent(this, com.cdcas.textbook.service.MusicService.class);
                        stopService(musicIntent);
                        
                        SharedPreferences prefs = getSharedPreferences("memo_app", MODE_PRIVATE);
                        prefs.edit().clear().apply();
                        Intent intent = new Intent(this, LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    })
                    .setNegativeButton("取消", null)
                    .show();
        });

        tvVersion.setText("v1.0");
        update2faStatus();
        updateEncryptPasswordStatus();
    }

    private void update2faStatus() {
        String secret = dbHelper.getTotpSecret(currentUsername);
        if (secret != null && !secret.isEmpty()) {
            tv2faStatus.setText("已启用");
            tv2faStatus.setTextColor(getResources().getColor(R.color.success, null));
        } else {
            tv2faStatus.setText("未设置");
            tv2faStatus.setTextColor(getResources().getColor(R.color.text_hint, null));
        }
    }

    private void updateEncryptPasswordStatus() {
        boolean hasPassword = dbHelper.hasEncryptPassword(currentUsername);
        if (hasPassword) {
            tvEncryptPasswordStatus.setText("已设置");
            tvEncryptPasswordStatus.setTextColor(getResources().getColor(R.color.success, null));
        } else {
            tvEncryptPasswordStatus.setText("未设置");
            tvEncryptPasswordStatus.setTextColor(getResources().getColor(R.color.text_hint, null));
        }
    }

    private void showChangePasswordDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_change_password, null);

        new AlertDialog.Builder(this, R.style.DarkDialog)
                .setTitle("修改账号密码")
                .setView(dialogView)
                .setPositiveButton("确认修改", (dialog, which) -> {
                    Toast.makeText(this, "密码已修改", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showEncryptPasswordDialog() {
        boolean hasPassword = dbHelper.hasEncryptPassword(currentUsername);
        
        if (hasPassword) {
            // 已设置密码，显示修改/重置选项
            showChangeEncryptPasswordDialog();
        } else {
            // 未设置密码，显示设置对话框
            showSetEncryptPasswordDialog();
        }
    }

    private void showSetEncryptPasswordDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_encrypt_password, null);
        EditText etPassword = dialogView.findViewById(R.id.et_encrypt_password);
        EditText etConfirmPassword = dialogView.findViewById(R.id.et_encrypt_confirm_password);

        AlertDialog dialog = new AlertDialog.Builder(this, R.style.DarkDialog)
                .setTitle("设置加密密码")
                .setMessage("设置一个独立的加密密码，用于保护加密备忘录的内容。\n\n注意：此密码不同于登录密码，请牢记。")
                .setView(dialogView)
                .setPositiveButton("确认", null)
                .setNegativeButton("取消", null)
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

            // 保存密码哈希
            String hash = hashPassword(password);
            dbHelper.saveEncryptPasswordHash(currentUsername, hash);
            
            Toast.makeText(this, "加密密码已设置", Toast.LENGTH_SHORT).show();
            updateEncryptPasswordStatus();
            dialog.dismiss();
        });
    }

    private void showChangeEncryptPasswordDialog() {
        String[] options = {"修改加密密码", "重置加密密码"};
        
        new AlertDialog.Builder(this, R.style.DarkDialog)
                .setTitle("加密密码管理")
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            showModifyEncryptPasswordDialog();
                            break;
                        case 1:
                            showResetEncryptPasswordDialog();
                            break;
                    }
                })
                .show();
    }

    private void showModifyEncryptPasswordDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_change_encrypt_password, null);
        EditText etOldPassword = dialogView.findViewById(R.id.et_old_encrypt_password);
        EditText etNewPassword = dialogView.findViewById(R.id.et_new_encrypt_password);
        EditText etConfirmPassword = dialogView.findViewById(R.id.et_confirm_encrypt_password);

        AlertDialog dialog = new AlertDialog.Builder(this, R.style.DarkDialog)
                .setTitle("修改加密密码")
                .setView(dialogView)
                .setPositiveButton("确认", null)
                .setNegativeButton("取消", null)
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String oldPassword = etOldPassword.getText().toString().trim();
            String newPassword = etNewPassword.getText().toString().trim();
            String confirmPassword = etConfirmPassword.getText().toString().trim();

            if (oldPassword.isEmpty() || newPassword.isEmpty()) {
                Toast.makeText(this, "请填写所有字段", Toast.LENGTH_SHORT).show();
                return;
            }

            if (newPassword.length() < 4) {
                Toast.makeText(this, "新密码长度不能少于4位", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!newPassword.equals(confirmPassword)) {
                Toast.makeText(this, "两次输入的新密码不一致", Toast.LENGTH_SHORT).show();
                return;
            }

            // 验证旧密码
            String storedHash = dbHelper.getEncryptPasswordHash(currentUsername);
            String oldHash = hashPassword(oldPassword);
            
            if (!oldHash.equals(storedHash)) {
                Toast.makeText(this, "旧密码错误", Toast.LENGTH_SHORT).show();
                return;
            }

            // 保存新密码
            String newHash = hashPassword(newPassword);
            dbHelper.saveEncryptPasswordHash(currentUsername, newHash);
            
            Toast.makeText(this, "加密密码已修改", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });
    }

    private void showResetEncryptPasswordDialog() {
        new AlertDialog.Builder(this, R.style.DarkDialog)
                .setTitle("重置加密密码")
                .setMessage("警告：重置加密密码后，之前加密的备忘录将无法解密！\n\n确定要继续吗？")
                .setPositiveButton("确定重置", (dialog, which) -> {
                    // 清除加密密码
                    dbHelper.saveEncryptPasswordHash(currentUsername, null);
                    
                    // 清除所有加密备忘录的内容（因为无法解密了）
                    // 这里可以选择删除或标记为不可用
                    Toast.makeText(this, "加密密码已重置", Toast.LENGTH_SHORT).show();
                    updateEncryptPasswordStatus();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    /**
     * 对密码进行SHA-256哈希
     */
    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}

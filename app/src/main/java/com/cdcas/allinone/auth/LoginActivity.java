package com.cdcas.allinone.auth;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.cdcas.allinone.MainActivity;
import com.cdcas.allinone.R;
import com.cdcas.allinone.db.DatabaseHelper;
import com.cdcas.allinone.model.User;
import com.cdcas.allinone.util.TotpUtil;

public class LoginActivity extends AppCompatActivity {

    private EditText etUsername, etPassword;
    private Button btnLogin;
    private TextView tvTitle, tvSubtitle, tvForgotPassword, tvDefaultAccount;
    private LinearLayout loginContainer;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        dbHelper = DatabaseHelper.getInstance(this);

        // 检查是否已登录
        SharedPreferences prefs = getSharedPreferences("memo_app", MODE_PRIVATE);
        boolean isLoggedIn = prefs.getBoolean("is_logged_in", false);
        if (isLoggedIn) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        initViews();
        setupAnimations();
    }

    private void initViews() {
        etUsername = findViewById(R.id.et_username);
        etPassword = findViewById(R.id.et_password);
        btnLogin = findViewById(R.id.btn_login);
        tvTitle = findViewById(R.id.tv_title);
        tvSubtitle = findViewById(R.id.tv_subtitle);
        tvForgotPassword = findViewById(R.id.tv_forgot_password);
        tvDefaultAccount = findViewById(R.id.tv_default_account);
        loginContainer = findViewById(R.id.login_container);

        // 检查是否已修改过默认密码，如果已修改则隐藏默认账号提示
        checkDefaultAccountHint();

        btnLogin.setOnClickListener(v -> attemptLogin());
        tvForgotPassword.setOnClickListener(v -> showForgotPasswordDialog());
    }

    private void checkDefaultAccountHint() {
        // 检查默认管理员是否还是初始密码
        boolean isDefaultPassword = dbHelper.checkLogin("admin", "123456");
        if (!isDefaultPassword) {
            // 已修改默认密码，隐藏提示
            tvDefaultAccount.setVisibility(View.GONE);
        }
    }

    private void setupAnimations() {
        // 标题动画
        tvTitle.setAlpha(0f);
        tvTitle.setTranslationY(-50f);
        tvTitle.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(800)
                .setStartDelay(200)
                .start();

        // 副标题动画
        tvSubtitle.setAlpha(0f);
        tvSubtitle.setTranslationY(-30f);
        tvSubtitle.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(800)
                .setStartDelay(400)
                .start();

        // 登录容器动画
        loginContainer.setAlpha(0f);
        loginContainer.setTranslationY(100f);
        loginContainer.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(1000)
                .setStartDelay(600)
                .setInterpolator(new OvershootInterpolator(0.8f))
                .start();
    }

    private void attemptLogin() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "请输入账号和密码", Toast.LENGTH_SHORT).show();
            return;
        }

        if (dbHelper.checkLogin(username, password)) {
            User user = dbHelper.getUser(username);
            if (user != null && user.isFirstLogin()) {
                // 首次登录，强制修改密码
                showChangePasswordDialog(username);
            } else {
                // 登录成功
                saveLoginState(username);
                startActivity(new Intent(this, MainActivity.class));
                finish();
            }
        } else {
            Toast.makeText(this, "账号或密码错误", Toast.LENGTH_SHORT).show();
            // 抖动动画
            ObjectAnimator shake = ObjectAnimator.ofFloat(etPassword, "translationX",
                    0, 25, -25, 25, -25, 15, -15, 6, -6, 0);
            shake.setDuration(600);
            shake.start();
        }
    }

    private void showChangePasswordDialog(String currentUsername) {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_change_password, null);
        EditText etNewUsername = dialogView.findViewById(R.id.et_new_username);
        EditText etNewPassword = dialogView.findViewById(R.id.et_new_password);
        EditText etConfirmPassword = dialogView.findViewById(R.id.et_confirm_password);

        etNewUsername.setText(currentUsername);

        AlertDialog dialog = new AlertDialog.Builder(this, R.style.DarkDialog)
                .setTitle("首次登录 - 修改账号密码")
                .setView(dialogView)
                .setCancelable(false)
                .setPositiveButton("确认修改", null)
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String newUsername = etNewUsername.getText().toString().trim();
            String newPassword = etNewPassword.getText().toString().trim();
            String confirmPassword = etConfirmPassword.getText().toString().trim();

            if (newUsername.isEmpty() || newPassword.isEmpty()) {
                Toast.makeText(this, "账号和密码不能为空", Toast.LENGTH_SHORT).show();
                return;
            }

            if (newPassword.length() < 6) {
                Toast.makeText(this, "密码长度不能少于6位", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!newPassword.equals(confirmPassword)) {
                Toast.makeText(this, "两次输入的密码不一致", Toast.LENGTH_SHORT).show();
                return;
            }

            dbHelper.updateUser(currentUsername, newUsername, newPassword);
            saveLoginState(newUsername);
            Toast.makeText(this, "修改成功，请牢记新账号密码", Toast.LENGTH_LONG).show();
            dialog.dismiss();
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
    }

    private void showForgotPasswordDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_forgot_password, null);
        EditText etUsername = dialogView.findViewById(R.id.et_fp_username);
        EditText etCode = dialogView.findViewById(R.id.et_fp_code);
        EditText etNewPassword = dialogView.findViewById(R.id.et_fp_new_password);
        EditText etConfirmPassword = dialogView.findViewById(R.id.et_fp_confirm_password);

        AlertDialog dialog = new AlertDialog.Builder(this, R.style.DarkDialog)
                .setTitle("忘记密码 - 2FA验证")
                .setView(dialogView)
                .setPositiveButton("重置密码", null)
                .setNegativeButton("取消", null)
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String username = etUsername.getText().toString().trim();
            String code = etCode.getText().toString().trim();
            String newPassword = etNewPassword.getText().toString().trim();
            String confirmPassword = etConfirmPassword.getText().toString().trim();

            if (username.isEmpty() || code.isEmpty() || newPassword.isEmpty()) {
                Toast.makeText(this, "请填写所有字段", Toast.LENGTH_SHORT).show();
                return;
            }

            if (code.length() != 6) {
                Toast.makeText(this, "验证码为6位数字", Toast.LENGTH_SHORT).show();
                return;
            }

            if (newPassword.length() < 6) {
                Toast.makeText(this, "密码长度不能少于6位", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!newPassword.equals(confirmPassword)) {
                Toast.makeText(this, "两次输入的密码不一致", Toast.LENGTH_SHORT).show();
                return;
            }

            // 检查用户是否存在
            User user = dbHelper.getUser(username);
            if (user == null) {
                Toast.makeText(this, "用户不存在", Toast.LENGTH_SHORT).show();
                return;
            }

            // 获取用户的2FA密钥
            String secret = dbHelper.getTotpSecret(username);
            if (secret == null || secret.isEmpty()) {
                Toast.makeText(this, "该用户未设置两步验证，无法重置密码", Toast.LENGTH_LONG).show();
                return;
            }

            // 验证TOTP码
            if (TotpUtil.verifyCode(secret, code)) {
                // 验证成功，重置密码
                dbHelper.resetPassword(username, newPassword);
                Toast.makeText(this, "密码已重置，请使用新密码登录", Toast.LENGTH_LONG).show();
                dialog.dismiss();
            } else {
                Toast.makeText(this, "验证码错误，请重试", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveLoginState(String username) {
        SharedPreferences prefs = getSharedPreferences("memo_app", MODE_PRIVATE);
        prefs.edit()
                .putBoolean("is_logged_in", true)
                .putString("current_user", username)
                .apply();
    }
}

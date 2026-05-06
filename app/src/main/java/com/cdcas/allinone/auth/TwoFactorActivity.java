package com.cdcas.allinone.auth;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.cdcas.allinone.R;
import com.cdcas.allinone.db.DatabaseHelper;
import com.cdcas.allinone.util.QrCodeUtil;
import com.cdcas.allinone.util.TotpUtil;

public class TwoFactorActivity extends AppCompatActivity {

    private ImageView ivBack, ivQrCode;
    private EditText etVerifyCode;
    private Button btnVerify, btnRegenerate;
    private TextView tvDescription, tvSecret, tvStatus;
    private DatabaseHelper dbHelper;
    private String currentSecret;
    private String currentUsername;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_two_factor);

        dbHelper = DatabaseHelper.getInstance(this);

        SharedPreferences prefs = getSharedPreferences("memo_app", MODE_PRIVATE);
        currentUsername = prefs.getString("current_user", "admin");

        initViews();
        loadOrCreateSecret();
    }

    private void initViews() {
        ivBack = findViewById(R.id.iv_back);
        ivQrCode = findViewById(R.id.iv_qr_code);
        etVerifyCode = findViewById(R.id.et_verify_code);
        btnVerify = findViewById(R.id.btn_verify);
        btnRegenerate = findViewById(R.id.btn_regenerate);
        tvDescription = findViewById(R.id.tv_description);
        tvSecret = findViewById(R.id.tv_secret);
        tvStatus = findViewById(R.id.tv_status);

        ivBack.setOnClickListener(v -> finish());

        btnVerify.setOnClickListener(v -> verifyCode());
        btnRegenerate.setOnClickListener(v -> confirmRegenerate());
    }

    private void loadOrCreateSecret() {
        String existingSecret = dbHelper.getTotpSecret(currentUsername);

        if (existingSecret != null && !existingSecret.isEmpty()) {
            // 已有密钥，显示当前状态
            currentSecret = existingSecret;
            tvStatus.setText("✅ 两步验证已启用");
            tvStatus.setTextColor(getResources().getColor(R.color.success, null));
            btnVerify.setText("更新验证");
            showQrCode();
        } else {
            // 未设置，生成新密钥
            generateNewSecret();
        }
    }

    private void generateNewSecret() {
        currentSecret = TotpUtil.generateSecret();
        showQrCode();
        tvStatus.setText("请扫描二维码并输入验证码以启用");
        tvStatus.setTextColor(getResources().getColor(R.color.text_hint, null));
        btnVerify.setText("验证并启用");
    }

    private void showQrCode() {
        String otpAuthUri = TotpUtil.generateOtpAuthUri(
                currentSecret, currentUsername, "AllInOne");

        Bitmap qrBitmap = QrCodeUtil.generateQrCode(otpAuthUri, 600, 600);
        if (qrBitmap != null) {
            ivQrCode.setImageBitmap(qrBitmap);
        }

        // 显示密钥（分组显示便于手动输入）
        String formatted = formatSecret(currentSecret);
        tvSecret.setText("密钥: " + formatted);
    }

    private String formatSecret(String secret) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < secret.length(); i++) {
            if (i > 0 && i % 4 == 0) sb.append(' ');
            sb.append(Character.toUpperCase(secret.charAt(i)));
        }
        return sb.toString();
    }

    private void verifyCode() {
        String code = etVerifyCode.getText().toString().trim();

        if (code.isEmpty() || code.length() != 6) {
            Toast.makeText(this, "请输入6位验证码", Toast.LENGTH_SHORT).show();
            return;
        }

        if (TotpUtil.verifyCode(currentSecret, code)) {
            // 验证成功，保存密钥
            dbHelper.saveTotpSecret(currentUsername, currentSecret);
            tvStatus.setText("✅ 两步验证已启用");
            tvStatus.setTextColor(getResources().getColor(R.color.success, null));
            etVerifyCode.setText("");
            Toast.makeText(this, "两步验证已启用，请妥善保管二维码", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, "验证码错误，请重试", Toast.LENGTH_SHORT).show();
            // 抖动动画
            etVerifyCode.animate()
                    .translationX(20f).setDuration(50)
                    .withEndAction(() ->
                            etVerifyCode.animate()
                                    .translationX(-20f).setDuration(50)
                                    .withEndAction(() ->
                                            etVerifyCode.animate()
                                                    .translationX(0f).setDuration(50)
                                                    .start())
                                    .start())
                    .start();
        }
    }

    private void confirmRegenerate() {
        new AlertDialog.Builder(this, R.style.DarkDialog)
                .setTitle("重新生成密钥")
                .setMessage("重新生成后，之前的二维码将失效。确定要继续吗？")
                .setPositiveButton("确定", (dialog, which) -> {
                    generateNewSecret();
                    Toast.makeText(this, "已生成新密钥，请重新验证", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
    }
}

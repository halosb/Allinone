package com.cdcas.allinone.qr;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.cdcas.allinone.R;
import com.cdcas.allinone.util.QrCodeUtil;

public class QrToolActivity extends AppCompatActivity {

    private EditText etInput;
    private ImageView ivQrCode;
    private TextView tvResult;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qr_tool);

        // 处理状态栏间距
        View topBar = findViewById(R.id.layout_top_bar);
        ViewCompat.setOnApplyWindowInsetsListener(topBar, (v, insets) -> {
            int statusBarHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            v.setPadding(v.getPaddingLeft(), statusBarHeight, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });

        initViews();
    }

    private void initViews() {
        ImageView ivBack = findViewById(R.id.iv_back);
        ivBack.setOnClickListener(v -> finish());

        etInput = findViewById(R.id.et_input);
        ivQrCode = findViewById(R.id.iv_qr_code);
        tvResult = findViewById(R.id.tv_result);

        findViewById(R.id.btn_generate).setOnClickListener(v -> generateQrCode());
        findViewById(R.id.btn_scan).setOnClickListener(v -> scanQrCode());
    }

    private void generateQrCode() {
        String content = etInput.getText().toString().trim();
        if (TextUtils.isEmpty(content)) {
            Toast.makeText(this, "请输入内容", Toast.LENGTH_SHORT).show();
            return;
        }

        Bitmap qrBitmap = QrCodeUtil.generateQrCode(content, 600, 600);
        if (qrBitmap != null) {
            ivQrCode.setImageBitmap(qrBitmap);
            ivQrCode.setVisibility(android.view.View.VISIBLE);
            tvResult.setText("已生成二维码");
        } else {
            Toast.makeText(this, "生成失败", Toast.LENGTH_SHORT).show();
        }
    }

    private void scanQrCode() {
        // 简单实现：提示用户使用系统扫码
        Toast.makeText(this, "请使用系统相机扫码", Toast.LENGTH_SHORT).show();
    }
}

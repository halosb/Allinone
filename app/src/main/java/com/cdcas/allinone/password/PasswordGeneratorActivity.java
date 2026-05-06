package com.cdcas.allinone.password;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.cdcas.allinone.R;

import java.security.SecureRandom;

public class PasswordGeneratorActivity extends AppCompatActivity {

    private TextView tvPassword, tvLength;
    private SeekBar seekBar;
    private boolean useUpper = true, useLower = true, useDigit = true, useSymbol = true;
    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";
    private static final String DIGITS = "0123456789";
    private static final String SYMBOLS = "!@#$%^&*()-_=+[]{}|;:,.<>?";
    private final SecureRandom random = new SecureRandom();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_password_generator);
        initViews();
        generate();
    }

    private void initViews() {
        ImageView ivBack = findViewById(R.id.iv_back);
        ivBack.setOnClickListener(v -> finish());
        tvPassword = findViewById(R.id.tv_password);
        tvLength = findViewById(R.id.tv_length);
        seekBar = findViewById(R.id.seekbar_length);

        seekBar.setProgress(16);
        tvLength.setText("16");
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                int len = Math.max(4, progress);
                tvLength.setText(String.valueOf(len));
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) { generate(); }
        });

        findViewById(R.id.btn_generate).setOnClickListener(v -> generate());
        findViewById(R.id.btn_copy).setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("password", tvPassword.getText().toString()));
            Toast.makeText(this, "已复制到剪贴板", Toast.LENGTH_SHORT).show();
        });

        setupToggle(R.id.cb_upper, true, v -> { useUpper = !useUpper; generate(); });
        setupToggle(R.id.cb_lower, true, v -> { useLower = !useLower; generate(); });
        setupToggle(R.id.cb_digit, true, v -> { useDigit = !useDigit; generate(); });
        setupToggle(R.id.cb_symbol, true, v -> { useSymbol = !useSymbol; generate(); });
    }

    private void setupToggle(int id, boolean initial, View.OnClickListener listener) {
        TextView tv = findViewById(id);
        tv.setOnClickListener(listener);
    }

    private void generate() {
        int len = seekBar.getProgress();
        if (len < 4) len = 4;
        StringBuilder chars = new StringBuilder();
        if (useUpper) chars.append(UPPER);
        if (useLower) chars.append(LOWER);
        if (useDigit) chars.append(DIGITS);
        if (useSymbol) chars.append(SYMBOLS);
        if (chars.length() == 0) { chars.append(LOWER); }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        tvPassword.setText(sb.toString());
    }
}

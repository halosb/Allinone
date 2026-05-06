package com.cdcas.allinone.baseconv;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.cdcas.allinone.R;

public class BaseConverterActivity extends AppCompatActivity {

    private EditText etInput;
    private TextView tvBin, tvOct, tvDec, tvHex;
    private boolean updating = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_base_converter);
        initViews();
    }

    private void initViews() {
        ImageView ivBack = findViewById(R.id.iv_back);
        ivBack.setOnClickListener(v -> finish());
        etInput = findViewById(R.id.et_input);
        tvBin = findViewById(R.id.tv_bin);
        tvOct = findViewById(R.id.tv_oct);
        tvDec = findViewById(R.id.tv_dec);
        tvHex = findViewById(R.id.tv_hex);

        etInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { convert(); }
        });
    }

    private void convert() {
        if (updating) return;
        String input = etInput.getText().toString().trim();
        if (input.isEmpty()) {
            tvBin.setText("--"); tvOct.setText("--"); tvDec.setText("--"); tvHex.setText("--");
            return;
        }
        try {
            long value;
            if (input.startsWith("0x") || input.startsWith("0X")) {
                value = Long.parseLong(input.substring(2), 16);
            } else if (input.startsWith("0b") || input.startsWith("0B")) {
                value = Long.parseLong(input.substring(2), 2);
            } else if (input.startsWith("0o") || input.startsWith("0O")) {
                value = Long.parseLong(input.substring(2), 8);
            } else {
                value = Long.parseLong(input);
            }
            updating = true;
            tvBin.setText(Long.toBinaryString(value));
            tvOct.setText(Long.toOctalString(value));
            tvDec.setText(String.valueOf(value));
            tvHex.setText(Long.toHexString(value).toUpperCase());
            updating = false;
        } catch (NumberFormatException e) {
            tvBin.setText("错误"); tvOct.setText("错误"); tvDec.setText("错误"); tvHex.setText("错误");
        }
    }
}

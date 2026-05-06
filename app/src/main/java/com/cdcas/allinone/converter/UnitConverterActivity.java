package com.cdcas.allinone.converter;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.cdcas.allinone.R;

public class UnitConverterActivity extends AppCompatActivity {

    private EditText etInput;
    private TextView tvResult;
    private Spinner spFrom, spTo;
    private static final String[] UNITS = {"米", "千米", "厘米", "毫米", "英里", "英尺", "英寸"};
    // 转换到米的系数
    private static final double[] TO_METER = {1, 1000, 0.01, 0.001, 1609.344, 0.3048, 0.0254};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_unit_converter);
        initViews();
    }

    private void initViews() {
        ImageView ivBack = findViewById(R.id.iv_back);
        ivBack.setOnClickListener(v -> finish());
        etInput = findViewById(R.id.et_input);
        tvResult = findViewById(R.id.tv_result);
        spFrom = findViewById(R.id.sp_from);
        spTo = findViewById(R.id.sp_to);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, UNITS);
        spFrom.setAdapter(adapter);
        spTo.setAdapter(adapter);
        spTo.setSelection(1);

        etInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { convert(); }
        });

        spFrom.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> p, android.view.View v, int pos, long id) { convert(); }
            @Override public void onNothingSelected(android.widget.AdapterView<?> p) {}
        });
        spTo.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> p, android.view.View v, int pos, long id) { convert(); }
            @Override public void onNothingSelected(android.widget.AdapterView<?> p) {}
        });
    }

    private void convert() {
        String input = etInput.getText().toString().trim();
        if (input.isEmpty()) { tvResult.setText("结果"); return; }
        try {
            double value = Double.parseDouble(input);
            double meters = value * TO_METER[spFrom.getSelectedItemPosition()];
            double result = meters / TO_METER[spTo.getSelectedItemPosition()];
            tvResult.setText(String.format("%.6f %s", result, UNITS[spTo.getSelectedItemPosition()]));
        } catch (NumberFormatException e) {
            tvResult.setText("输入无效");
        }
    }
}

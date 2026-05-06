package com.cdcas.allinone.bmi;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.cdcas.allinone.R;

public class BmiActivity extends AppCompatActivity {

    private EditText etHeight, etWeight;
    private TextView tvResult, tvCategory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bmi);
        initViews();
    }

    private void initViews() {
        ImageView ivBack = findViewById(R.id.iv_back);
        ivBack.setOnClickListener(v -> finish());
        etHeight = findViewById(R.id.et_height);
        etWeight = findViewById(R.id.et_weight);
        tvResult = findViewById(R.id.tv_result);
        tvCategory = findViewById(R.id.tv_category);
        findViewById(R.id.btn_calculate).setOnClickListener(v -> calculate());
    }

    private void calculate() {
        String hStr = etHeight.getText().toString().trim();
        String wStr = etWeight.getText().toString().trim();
        if (TextUtils.isEmpty(hStr) || TextUtils.isEmpty(wStr)) {
            Toast.makeText(this, "请输入身高和体重", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            double height = Double.parseDouble(hStr) / 100; // cm to m
            double weight = Double.parseDouble(wStr);
            if (height <= 0 || weight <= 0) {
                Toast.makeText(this, "请输入有效数值", Toast.LENGTH_SHORT).show();
                return;
            }
            double bmi = weight / (height * height);
            tvResult.setText(String.format("%.1f", bmi));

            String category;
            int color;
            if (bmi < 18.5) {
                category = "偏瘦";
                color = 0xFF2196F3;
            } else if (bmi < 24) {
                category = "正常";
                color = 0xFF4CAF50;
            } else if (bmi < 28) {
                category = "偏胖";
                color = 0xFFFF9800;
            } else {
                category = "肥胖";
                color = 0xFFE53935;
            }
            tvCategory.setText(category);
            tvCategory.setTextColor(color);
            tvResult.setTextColor(color);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "请输入有效数字", Toast.LENGTH_SHORT).show();
        }
    }
}

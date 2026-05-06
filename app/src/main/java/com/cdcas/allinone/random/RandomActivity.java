package com.cdcas.allinone.random;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.cdcas.allinone.R;

import java.util.Random;

public class RandomActivity extends AppCompatActivity {

    private EditText etMin, etMax, etCount;
    private TextView tvResult;
    private final Random random = new Random();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_random);
        initViews();
    }

    private void initViews() {
        ImageView ivBack = findViewById(R.id.iv_back);
        ivBack.setOnClickListener(v -> finish());
        etMin = findViewById(R.id.et_min);
        etMax = findViewById(R.id.et_max);
        etCount = findViewById(R.id.et_count);
        tvResult = findViewById(R.id.tv_result);

        findViewById(R.id.btn_generate).setOnClickListener(v -> generate());
        findViewById(R.id.btn_dice).setOnClickListener(v -> dice());
        findViewById(R.id.btn_coin).setOnClickListener(v -> coin());
    }

    private void generate() {
        String minStr = etMin.getText().toString().trim();
        String maxStr = etMax.getText().toString().trim();
        String countStr = etCount.getText().toString().trim();
        if (minStr.isEmpty() || maxStr.isEmpty()) {
            Toast.makeText(this, "请输入范围", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            int min = Integer.parseInt(minStr);
            int max = Integer.parseInt(maxStr);
            int count = countStr.isEmpty() ? 1 : Integer.parseInt(countStr);
            if (min > max) { int t = min; min = max; max = t; }
            if (count < 1) count = 1;
            if (count > 100) count = 100;

            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < count; i++) {
                if (i > 0) sb.append(", ");
                sb.append(random.nextInt(max - min + 1) + min);
            }
            tvResult.setText(sb.toString());
        } catch (NumberFormatException e) {
            Toast.makeText(this, "请输入有效数字", Toast.LENGTH_SHORT).show();
        }
    }

    private void dice() {
        int result = random.nextInt(6) + 1;
        String[] faces = {"⚀", "⚁", "⚂", "⚃", "⚄", "⚅"};
        tvResult.setText(faces[result - 1] + "  " + result);
    }

    private void coin() {
        tvResult.setText(random.nextBoolean() ? "正面  (●)" : "反面  (○)");
    }
}

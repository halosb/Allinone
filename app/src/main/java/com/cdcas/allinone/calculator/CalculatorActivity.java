package com.cdcas.allinone.calculator;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.cdcas.allinone.R;

public class CalculatorActivity extends AppCompatActivity {

    private TextView tvExpression, tvResult;
    private StringBuilder expression = new StringBuilder();
    private double result = 0;
    private String lastOperator = "";
    private boolean isNewNumber = true;
    private boolean hasDecimal = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calculator);

        initViews();
    }

    private void initViews() {
        ImageView ivBack = findViewById(R.id.iv_back);
        ivBack.setOnClickListener(v -> finish());

        tvExpression = findViewById(R.id.tv_expression);
        tvResult = findViewById(R.id.tv_result);

        // 数字按钮
        int[] numberIds = {
                R.id.btn_0, R.id.btn_1, R.id.btn_2, R.id.btn_3, R.id.btn_4,
                R.id.btn_5, R.id.btn_6, R.id.btn_7, R.id.btn_8, R.id.btn_9
        };

        for (int i = 0; i < numberIds.length; i++) {
            final int num = i;
            findViewById(numberIds[i]).setOnClickListener(v -> onNumberClick(String.valueOf(num)));
        }

        // 运算符按钮
        findViewById(R.id.btn_add).setOnClickListener(v -> onOperatorClick("+"));
        findViewById(R.id.btn_subtract).setOnClickListener(v -> onOperatorClick("-"));
        findViewById(R.id.btn_multiply).setOnClickListener(v -> onOperatorClick("×"));
        findViewById(R.id.btn_divide).setOnClickListener(v -> onOperatorClick("÷"));

        // 小数点
        findViewById(R.id.btn_dot).setOnClickListener(v -> onDotClick());

        // 等号
        findViewById(R.id.btn_equals).setOnClickListener(v -> onEqualsClick());

        // 清除
        findViewById(R.id.btn_clear).setOnClickListener(v -> onClearClick());

        // 退格
        findViewById(R.id.btn_backspace).setOnClickListener(v -> onBackspaceClick());

        // 百分号
        findViewById(R.id.btn_percent).setOnClickListener(v -> onPercentClick());

        // 正负号
        findViewById(R.id.btn_plus_minus).setOnClickListener(v -> onPlusMinusClick());
    }

    private void onNumberClick(String number) {
        if (isNewNumber) {
            expression = new StringBuilder();
            isNewNumber = false;
            hasDecimal = false;
        }
        expression.append(number);
        tvExpression.setText(expression.toString());
        calculateResult();
    }

    private void onOperatorClick(String operator) {
        if (expression.length() > 0) {
            char lastChar = expression.charAt(expression.length() - 1);
            if (lastChar == '+' || lastChar == '-' || lastChar == '×' || lastChar == '÷') {
                expression.deleteCharAt(expression.length() - 1);
            }
        }
        expression.append(operator);
        tvExpression.setText(expression.toString());
        isNewNumber = false;
        hasDecimal = false;
    }

    private void onDotClick() {
        if (isNewNumber) {
            expression = new StringBuilder("0");
            isNewNumber = false;
            hasDecimal = true;
        }
        if (!hasDecimal) {
            expression.append(".");
            tvExpression.setText(expression.toString());
            hasDecimal = true;
        }
    }

    private void onEqualsClick() {
        if (expression.length() > 0) {
            calculateResult();
            tvExpression.setText(tvResult.getText().toString());
            expression = new StringBuilder(tvResult.getText().toString());
            isNewNumber = true;
        }
    }

    private void onClearClick() {
        expression = new StringBuilder();
        result = 0;
        lastOperator = "";
        isNewNumber = true;
        hasDecimal = false;
        tvExpression.setText("");
        tvResult.setText("0");
    }

    private void onBackspaceClick() {
        if (expression.length() > 0) {
            char lastChar = expression.charAt(expression.length() - 1);
            if (lastChar == '.') hasDecimal = false;
            expression.deleteCharAt(expression.length() - 1);
            tvExpression.setText(expression.toString());
            calculateResult();
        }
    }

    private void onPercentClick() {
        if (expression.length() > 0) {
            try {
                double value = Double.parseDouble(expression.toString());
                value /= 100;
                expression = new StringBuilder(String.valueOf(value));
                tvExpression.setText(expression.toString());
                tvResult.setText(formatResult(value));
            } catch (NumberFormatException e) {
                // 忽略
            }
        }
    }

    private void onPlusMinusClick() {
        if (expression.length() > 0) {
            try {
                double value = Double.parseDouble(expression.toString());
                value = -value;
                expression = new StringBuilder(String.valueOf(value));
                tvExpression.setText(expression.toString());
                tvResult.setText(formatResult(value));
            } catch (NumberFormatException e) {
                // 忽略
            }
        }
    }

    private void calculateResult() {
        try {
            String expr = expression.toString();
            if (expr.isEmpty()) {
                tvResult.setText("0");
                return;
            }

            // 简单的表达式计算
            result = evaluateExpression(expr);
            tvResult.setText(formatResult(result));
        } catch (Exception e) {
            tvResult.setText("错误");
        }
    }

    private double evaluateExpression(String expr) {
        // 移除末尾的运算符
        while (expr.length() > 0 && (expr.endsWith("+") || expr.endsWith("-") || 
               expr.endsWith("×") || expr.endsWith("÷"))) {
            expr = expr.substring(0, expr.length() - 1);
        }

        if (expr.isEmpty()) return 0;

        // 分割数字和运算符
        StringBuilder currentNumber = new StringBuilder();
        double total = 0;
        double current = 0;
        char lastOp = '+';

        for (int i = 0; i < expr.length(); i++) {
            char c = expr.charAt(i);
            if (c == '+' || c == '-' || c == '×' || c == '÷') {
                if (currentNumber.length() > 0) {
                    current = Double.parseDouble(currentNumber.toString());
                    switch (lastOp) {
                        case '+': total += current; break;
                        case '-': total -= current; break;
                        case '×': total *= current; break;
                        case '÷': 
                            if (current != 0) total /= current;
                            else return 0;
                            break;
                    }
                }
                lastOp = c;
                currentNumber = new StringBuilder();
            } else {
                currentNumber.append(c);
            }
        }

        // 处理最后一个数字
        if (currentNumber.length() > 0) {
            current = Double.parseDouble(currentNumber.toString());
            switch (lastOp) {
                case '+': total += current; break;
                case '-': total -= current; break;
                case '×': total *= current; break;
                case '÷': 
                    if (current != 0) total /= current;
                    else return 0;
                    break;
            }
        }

        return total;
    }

    private String formatResult(double value) {
        if (value == (long) value) {
            return String.valueOf((long) value);
        } else {
            return String.valueOf(value);
        }
    }
}
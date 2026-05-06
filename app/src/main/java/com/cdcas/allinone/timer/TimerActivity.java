package com.cdcas.allinone.timer;

import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.cdcas.allinone.R;

public class TimerActivity extends AppCompatActivity {

    private EditText etMinutes, etSeconds;
    private TextView tvTimer, tvStatus;
    private CountDownTimer countDownTimer;
    private boolean isRunning = false;
    private long remainingMillis = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_timer);
        initViews();
    }

    private void initViews() {
        ImageView ivBack = findViewById(R.id.iv_back);
        ivBack.setOnClickListener(v -> { stopTimer(); finish(); });
        etMinutes = findViewById(R.id.et_minutes);
        etSeconds = findViewById(R.id.et_seconds);
        tvTimer = findViewById(R.id.tv_timer);
        tvStatus = findViewById(R.id.tv_status);

        findViewById(R.id.btn_start).setOnClickListener(v -> startTimer());
        findViewById(R.id.btn_pause).setOnClickListener(v -> pauseTimer());
        findViewById(R.id.btn_reset).setOnClickListener(v -> resetTimer());
    }

    private void startTimer() {
        if (isRunning) return;
        if (remainingMillis == 0) {
            String minStr = etMinutes.getText().toString().trim();
            String secStr = etSeconds.getText().toString().trim();
            int minutes = minStr.isEmpty() ? 0 : Integer.parseInt(minStr);
            int seconds = secStr.isEmpty() ? 0 : Integer.parseInt(secStr);
            remainingMillis = (minutes * 60L + seconds) * 1000;
        }
        if (remainingMillis <= 0) return;

        isRunning = true;
        tvStatus.setText("计时中...");
        countDownTimer = new CountDownTimer(remainingMillis, 100) {
            @Override
            public void onTick(long millisUntilFinished) {
                remainingMillis = millisUntilFinished;
                updateDisplay();
            }

            @Override
            public void onFinish() {
                isRunning = false;
                remainingMillis = 0;
                tvTimer.setText("00:00");
                tvStatus.setText("时间到！");
                playAlarm();
            }
        }.start();
    }

    private void pauseTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        isRunning = false;
        tvStatus.setText("已暂停");
    }

    private void resetTimer() {
        stopTimer();
        remainingMillis = 0;
        tvTimer.setText("00:00");
        tvStatus.setText("就绪");
        etMinutes.setText("");
        etSeconds.setText("");
    }

    private void stopTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        isRunning = false;
    }

    private void updateDisplay() {
        long totalSeconds = remainingMillis / 1000;
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        tvTimer.setText(String.format("%02d:%02d", minutes, seconds));
    }

    private void playAlarm() {
        try {
            Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            Ringtone ringtone = RingtoneManager.getRingtone(this, uri);
            if (ringtone != null) ringtone.play();
        } catch (Exception ignored) {}
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopTimer();
    }
}

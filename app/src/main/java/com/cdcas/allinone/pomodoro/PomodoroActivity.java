package com.cdcas.allinone.pomodoro;

import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.cdcas.allinone.R;

public class PomodoroActivity extends AppCompatActivity {

    private TextView tvTimer, tvStatus, tvSession;
    private CountDownTimer timer;
    private boolean isRunning = false;
    private boolean isBreak = false;
    private int sessionCount = 0;
    private long remainingMillis = 25 * 60 * 1000; // 25 min
    private static final long WORK_MILLIS = 25 * 60 * 1000;
    private static final long BREAK_MILLIS = 5 * 60 * 1000;
    private static final long LONG_BREAK_MILLIS = 15 * 60 * 1000;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pomodoro);
        initViews();
        updateDisplay();
    }

    private void initViews() {
        ImageView ivBack = findViewById(R.id.iv_back);
        ivBack.setOnClickListener(v -> { stopTimer(); finish(); });
        tvTimer = findViewById(R.id.tv_timer);
        tvStatus = findViewById(R.id.tv_status);
        tvSession = findViewById(R.id.tv_session);

        findViewById(R.id.btn_start).setOnClickListener(v -> startTimer());
        findViewById(R.id.btn_pause).setOnClickListener(v -> pauseTimer());
        findViewById(R.id.btn_reset).setOnClickListener(v -> resetTimer());
    }

    private void startTimer() {
        if (isRunning) return;
        isRunning = true;
        tvStatus.setText(isBreak ? "休息中..." : "专注中...");

        timer = new CountDownTimer(remainingMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                remainingMillis = millisUntilFinished;
                updateDisplay();
            }

            @Override
            public void onFinish() {
                isRunning = false;
                playAlarm();
                if (!isBreak) {
                    sessionCount++;
                    tvSession.setText("已完成 " + sessionCount + " 个番茄");
                    isBreak = true;
                    remainingMillis = (sessionCount % 4 == 0) ? LONG_BREAK_MILLIS : BREAK_MILLIS;
                    tvStatus.setText("休息一下");
                } else {
                    isBreak = false;
                    remainingMillis = WORK_MILLIS;
                    tvStatus.setText("开始专注");
                }
                updateDisplay();
            }
        }.start();
    }

    private void pauseTimer() {
        if (timer != null) timer.cancel();
        isRunning = false;
        tvStatus.setText("已暂停");
    }

    private void resetTimer() {
        stopTimer();
        isBreak = false;
        remainingMillis = WORK_MILLIS;
        tvStatus.setText("准备开始");
        updateDisplay();
    }

    private void stopTimer() {
        if (timer != null) timer.cancel();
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
            Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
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

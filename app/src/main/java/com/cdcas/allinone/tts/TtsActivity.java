package com.cdcas.allinone.tts;

import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.cdcas.allinone.R;

import java.util.Locale;

public class TtsActivity extends AppCompatActivity implements TextToSpeech.OnInitListener {

    private EditText etInput;
    private TextView tvSpeed, tvPitch;
    private TextToSpeech tts;
    private float speed = 1.0f, pitch = 1.0f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tts);
        tts = new TextToSpeech(this, this);
        initViews();
    }

    private void initViews() {
        ImageView ivBack = findViewById(R.id.iv_back);
        ivBack.setOnClickListener(v -> finish());
        etInput = findViewById(R.id.et_input);
        tvSpeed = findViewById(R.id.tv_speed);
        tvPitch = findViewById(R.id.tv_pitch);

        SeekBar sbSpeed = findViewById(R.id.seekbar_speed);
        sbSpeed.setProgress(50);
        sbSpeed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                speed = progress / 50f;
                tvSpeed.setText(String.format("语速: %.1fx", speed));
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        SeekBar sbPitch = findViewById(R.id.seekbar_pitch);
        sbPitch.setProgress(50);
        sbPitch.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                pitch = progress / 50f;
                tvPitch.setText(String.format("音调: %.1f", pitch));
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        findViewById(R.id.btn_speak).setOnClickListener(v -> speak());
        findViewById(R.id.btn_stop).setOnClickListener(v -> tts.stop());
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            tts.setLanguage(Locale.CHINESE);
        }
    }

    private void speak() {
        String text = etInput.getText().toString().trim();
        if (TextUtils.isEmpty(text)) {
            Toast.makeText(this, "请输入要朗读的文字", Toast.LENGTH_SHORT).show();
            return;
        }
        tts.setSpeechRate(speed);
        tts.setPitch(pitch);
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tts_id");
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}

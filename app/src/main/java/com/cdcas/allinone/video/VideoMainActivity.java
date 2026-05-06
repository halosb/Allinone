package com.cdcas.allinone.video;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.cdcas.allinone.R;

public class VideoMainActivity extends AppCompatActivity {

    private EditText etVideoLink;
    private static final String DEFAULT_SOURCE = "https://jx.xmflv.cc/?=";
    private String lastProcessedUrl = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_video);

        initViews();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            checkClipboardOnOpen();
        }
    }

    private void initViews() {
        etVideoLink = findViewById(R.id.et_video_link);
        
        findViewById(R.id.btn_paste).setOnClickListener(v -> pasteFromClipboard());
        findViewById(R.id.btn_clear).setOnClickListener(v -> etVideoLink.setText(""));
        findViewById(R.id.btn_play).setOnClickListener(v -> playVideo(etVideoLink.getText().toString()));

        findViewById(R.id.btn_iqiyi).setOnClickListener(v -> openUrl("https://www.iqiyi.com"));
        findViewById(R.id.btn_tencent).setOnClickListener(v -> openUrl("https://v.qq.com"));
        findViewById(R.id.btn_youku).setOnClickListener(v -> openUrl("https://www.youku.com"));
        
        findViewById(R.id.tv_author).setOnClickListener(v -> openUrl("https://github.com/halosb"));
    }

    private void pasteFromClipboard() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard.hasPrimaryClip() && clipboard.getPrimaryClipDescription().hasMimeType("text/plain")) {
            ClipData.Item item = clipboard.getPrimaryClip().getItemAt(0);
            if (item.getText() != null) {
                String pasteData = item.getText().toString();
                etVideoLink.setText(pasteData);
            }
        } else {
            Toast.makeText(this, "剪贴板为空", Toast.LENGTH_SHORT).show();
        }
    }

    private void checkClipboardOnOpen() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard.hasPrimaryClip() && clipboard.getPrimaryClipDescription().hasMimeType("text/plain")) {
            ClipData.Item item = clipboard.getPrimaryClip().getItemAt(0);
            if (item.getText() == null) return;
            String pasteData = item.getText().toString();
            
            if (isValidVideoUrl(pasteData) && !pasteData.equals(lastProcessedUrl)) {
                lastProcessedUrl = pasteData;
                Toast.makeText(this, "检测到剪贴板中的链接", Toast.LENGTH_SHORT).show();
                playVideo(pasteData);
            }
        }
    }

    private boolean isValidVideoUrl(String url) {
        if (TextUtils.isEmpty(url)) return false;
        return url.startsWith("http://") || url.startsWith("https://");
    }

    private void playVideo(String videoUrl) {
        if (isValidVideoUrl(videoUrl)) {
            String finalUrl = DEFAULT_SOURCE + videoUrl;
            Intent intent = new Intent(this, PlaybackActivity.class);
            intent.putExtra("VIDEO_URL", finalUrl);
            startActivity(intent);
        } else {
            Toast.makeText(this, "请输入有效的视频链接", Toast.LENGTH_SHORT).show();
        }
    }

    private void openUrl(String url) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        startActivity(intent);
    }
}

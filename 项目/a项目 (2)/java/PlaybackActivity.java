package com.cdcas.paesehubforandroid;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class PlaybackActivity extends AppCompatActivity {

    private WebView webView;
    private ProgressBar progressBar;
    private View btnBack;
    private View controlLayout;
    private SeekBar seekBar;
    private TextView tvCurrentTime;
    private TextView tvTotalTime;
    
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final Runnable hideRunnable = () -> {
        btnBack.setVisibility(View.GONE);
        controlLayout.setVisibility(View.GONE);
    };

    private boolean isUserSeeking = false;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_playback);

        // Enable full screen
        hideSystemUI();

        webView = findViewById(R.id.webView);
        progressBar = findViewById(R.id.progressBar);
        btnBack = findViewById(R.id.btn_back);
        controlLayout = findViewById(R.id.control_layout);
        seekBar = findViewById(R.id.seekBar);
        tvCurrentTime = findViewById(R.id.tv_current_time);
        tvTotalTime = findViewById(R.id.tv_total_time);
        View touchOverlay = findViewById(R.id.touch_overlay);

        btnBack.setOnClickListener(v -> finish());
        touchOverlay.setOnClickListener(v -> toggleControls());

        setupSeekBar();

        String videoUrl = getIntent().getStringExtra("VIDEO_URL");

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setUserAgentString("Mozilla/5.0 (Linux; Android 10; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/80.0.3987.99 Mobile Safari/537.36");

        webView.addJavascriptInterface(new PlaybackInterface(), "AndroidPlayback");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                injectCleanPlayerJS();
                webView.setVisibility(View.VISIBLE);
                startProgressUpdateLoop();
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (newProgress == 100) {
                    progressBar.setVisibility(View.GONE);
                } else {
                    progressBar.setVisibility(View.VISIBLE);
                    progressBar.setProgress(newProgress);
                }
            }
        });

        if (videoUrl != null) {
            webView.loadUrl(videoUrl);
        }

        showControls();
    }

    private void hideSystemUI() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_FULLSCREEN);
        }
    }

    private void setupSeekBar() {
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    // Update current time text while dragging
                    // Note: total duration might not be available yet
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                isUserSeeking = true;
                uiHandler.removeCallbacks(hideRunnable);
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                isUserSeeking = false;
                seekTo(seekBar.getProgress());
                uiHandler.postDelayed(hideRunnable, 3000);
            }
        });
    }

    private void toggleControls() {
        if (btnBack.getVisibility() == View.VISIBLE) {
            hideControls();
        } else {
            showControls();
        }
    }

    private void showControls() {
        btnBack.setVisibility(View.VISIBLE);
        controlLayout.setVisibility(View.VISIBLE);
        uiHandler.removeCallbacks(hideRunnable);
        uiHandler.postDelayed(hideRunnable, 3000);
    }

    private void hideControls() {
        btnBack.setVisibility(View.GONE);
        controlLayout.setVisibility(View.GONE);
        uiHandler.removeCallbacks(hideRunnable);
    }

    private void injectCleanPlayerJS() {
        String js = "javascript:(function() {" +
                "var style = document.createElement('style');" +
                "style.innerHTML = '* { background: black !important; color: transparent !important; border: none !important; box-shadow: none !important; } " +
                "video, .video, .player, #player, .dplayer, .artplayer, iframe { visibility: visible !important; position: fixed !important; top: 0 !important; left: 0 !important; width: 100% !important; height: 100% !important; z-index: 999999 !important; }';" +
                "document.head.appendChild(style);" +
                "})()";
        webView.evaluateJavascript(js, null);
    }

    private void startProgressUpdateLoop() {
        uiHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!isUserSeeking && webView != null) {
                    updatePlaybackProgress();
                }
                uiHandler.postDelayed(this, 1000);
            }
        }, 1000);
    }

    private void updatePlaybackProgress() {
        String js = "(function() {" +
                "  var v = document.querySelector('video');" +
                "  if (v) {" +
                "    return JSON.stringify({current: v.currentTime, total: v.duration});" +
                "  }" +
                "  var iframes = document.querySelectorAll('iframe');" +
                "  for(var i=0; i<iframes.length; i++) {" +
                "    try {" +
                "      var iv = iframes[i].contentWindow.document.querySelector('video');" +
                "      if (iv) return JSON.stringify({current: iv.currentTime, total: iv.duration});" +
                "    } catch(e) {}" +
                "  }" +
                "  return null;" +
                "})()";
        webView.evaluateJavascript(js, value -> {
            if (value != null && !value.equals("null")) {
                try {
                    // Remove quotes from the JSON string returned by evaluateJavascript
                    String json = value.substring(1, value.length() - 1).replace("\\\"", "\"");
                    org.json.JSONObject data = new org.json.JSONObject(json);
                    double current = data.getDouble("current");
                    double total = data.getDouble("total");
                    updateUI(current, total);
                } catch (Exception e) {}
            }
        });
    }

    private void updateUI(double current, double total) {
        if (total > 0) {
            int progress = (int) (current * 100 / total);
            seekBar.setProgress(progress);
            tvCurrentTime.setText(formatTime((int) current));
            tvTotalTime.setText(formatTime((int) total));
        }
    }

    private void seekTo(int percent) {
        String js = "(function() {" +
                "  var v = document.querySelector('video');" +
                "  if (v) {" +
                "    v.currentTime = v.duration * " + percent + " / 100;" +
                "  }" +
                "  var iframes = document.querySelectorAll('iframe');" +
                "  for(var i=0; i<iframes.length; i++) {" +
                "    try {" +
                "      var iv = iframes[i].contentWindow.document.querySelector('video');" +
                "      if (iv) iv.currentTime = iv.duration * " + percent + " / 100;" +
                "    } catch(e) {}" +
                "  }" +
                "})()";
        webView.evaluateJavascript(js, null);
    }

    private String formatTime(int seconds) {
        int minutes = seconds / 60;
        int remainingSeconds = seconds % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, remainingSeconds);
    }

    public class PlaybackInterface {
        @JavascriptInterface
        public void onVideoEnd() {
            uiHandler.post(() -> finish());
        }
    }

    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
        }
        uiHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}

package com.cdcas.textbook;

import android.animation.ObjectAnimator;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.cdcas.textbook.db.DatabaseHelper;
import com.cdcas.textbook.model.MusicItem;
import com.cdcas.textbook.service.MusicService;
import com.cdcas.textbook.widget.LrcView;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class MusicActivity extends AppCompatActivity {

    private static final String API_BASE = "https://api.qijieya.cn/meting/?server=netease&type=playlist&id=";
    private static final int OVERLAY_PERMISSION_REQUEST = 1001;

    private ImageView ivAlbum, ivBack, ivPrevious, ivPlay, ivNext;
    private TextView tvTitle, tvArtist, tvCurrentTime, tvTotalTime;
    private TextView tvTabDisc, tvTabLrc;
    private SeekBar seekBar;
    private ProgressBar progressBar;
    private LinearLayout layoutPlaylist, layoutDisc;
    private EditText etPlaylistId;
    private TextView tvPlaylistHint;
    private LrcView lrcView;

    private ObjectAnimator discAnimator;
    private Handler handler = new Handler(Looper.getMainLooper());
    private ExecutorService executor = Executors.newSingleThreadExecutor();
    private OkHttpClient httpClient = new OkHttpClient();
    private Gson gson = new Gson();
    private DatabaseHelper dbHelper;

    private MusicService musicService;
    private boolean serviceBound = false;
    private boolean showLyrics = false;

    private ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            MusicService.MusicBinder binder = (MusicService.MusicBinder) service;
            musicService = binder.getService();
            serviceBound = true;

            musicService.setStateListener(new MusicService.OnMusicStateListener() {
                @Override
                public void onMusicChanged(MusicItem item, int index) {
                    if (item != null) {
                        updateUI(item);
                    }
                }

                @Override
                public void onPlayStateChanged(boolean playing) {
                    updatePlayButton(playing);
                }

                @Override
                public void onLrcLoaded(String lrcText) {
                    if (lrcView != null) {
                        lrcView.setLrcText(lrcText);
                    }
                }
            });

            musicService.setProgressListener((current, total) -> {
                seekBar.setMax(total);
                seekBar.setProgress(current);
                tvCurrentTime.setText(formatTime(current));
                tvTotalTime.setText(formatTime(total));
                if (lrcView != null) {
                    lrcView.updateTime(current);
                }
            });

            // 如果已有歌曲在播放，更新UI；否则加载歌单
            MusicItem currentItem = musicService.getCurrentItem();
            if (currentItem != null && musicService.getMusicList() != null && !musicService.getMusicList().isEmpty()) {
                updateUI(currentItem);
                updatePlayButton(musicService.isPlaying());
                seekBar.setMax(musicService.getDuration());
                seekBar.setProgress(musicService.getCurrentPosition());
                tvTotalTime.setText(formatTime(musicService.getDuration()));
                if (lrcView != null && musicService.getCurrentLrcText() != null) {
                    lrcView.setLrcText(musicService.getCurrentLrcText());
                }
            } else {
                loadPlaylist();
            }

            // 进入播放器时隐藏悬浮窗
            musicService.hideFloatingView();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            serviceBound = false;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_music);

        dbHelper = DatabaseHelper.getInstance(this);
        initViews();
        initDiscAnimation();
        checkOverlayPermission();
        bindMusicService();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (serviceBound && musicService != null) {
            musicService.hideFloatingView();
            // 同步状态
            MusicItem currentItem = musicService.getCurrentItem();
            if (currentItem != null) {
                updateUI(currentItem);
                updatePlayButton(musicService.isPlaying());
                seekBar.setMax(musicService.getDuration());
                seekBar.setProgress(musicService.getCurrentPosition());
                tvTotalTime.setText(formatTime(musicService.getDuration()));
                if (lrcView != null && musicService.getCurrentLrcText() != null) {
                    lrcView.setLrcText(musicService.getCurrentLrcText());
                }
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (serviceBound && musicService != null && musicService.isPlaying()) {
            musicService.showFloatingView();
        }
    }

    private void checkOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.canDrawOverlays(this)) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivityForResult(intent, OVERLAY_PERMISSION_REQUEST);
            }
        }
    }

    private void bindMusicService() {
        Intent intent = new Intent(this, MusicService.class);
        startService(intent);
        bindService(intent, serviceConnection, BIND_AUTO_CREATE);
    }

    private void initViews() {
        ivAlbum = findViewById(R.id.iv_album);
        ivBack = findViewById(R.id.iv_back);
        ivPrevious = findViewById(R.id.iv_previous);
        ivPlay = findViewById(R.id.iv_play);
        ivNext = findViewById(R.id.iv_next);
        tvTitle = findViewById(R.id.tv_music_title);
        tvArtist = findViewById(R.id.tv_music_artist);
        tvCurrentTime = findViewById(R.id.tv_current_time);
        tvTotalTime = findViewById(R.id.tv_total_time);
        seekBar = findViewById(R.id.seek_bar);
        progressBar = findViewById(R.id.progress_bar);
        layoutPlaylist = findViewById(R.id.layout_playlist);
        etPlaylistId = findViewById(R.id.et_playlist_id);
        tvPlaylistHint = findViewById(R.id.tv_playlist_hint);
        layoutDisc = findViewById(R.id.layout_disc);
        lrcView = findViewById(R.id.lrc_view);
        tvTabDisc = findViewById(R.id.tv_tab_disc);
        tvTabLrc = findViewById(R.id.tv_tab_lrc);

        ivBack.setOnClickListener(v -> finish());
        ivPlay.setOnClickListener(v -> {
            if (serviceBound && musicService != null) {
                musicService.togglePlay();
            }
        });
        ivPrevious.setOnClickListener(v -> {
            if (serviceBound && musicService != null) {
                musicService.playPrevious();
            }
        });
        ivNext.setOnClickListener(v -> {
            if (serviceBound && musicService != null) {
                musicService.playNext();
            }
        });

        tvTabDisc.setOnClickListener(v -> switchTab(false));
        tvTabLrc.setOnClickListener(v -> switchTab(true));

        tvPlaylistHint.setOnClickListener(v -> {
            if (layoutPlaylist.getVisibility() == View.VISIBLE) {
                layoutPlaylist.setVisibility(View.GONE);
            } else {
                layoutPlaylist.setVisibility(View.VISIBLE);
                String savedId = dbHelper.getSetting("playlist_id");
                if (savedId != null) {
                    etPlaylistId.setText(savedId);
                }
            }
        });

        findViewById(R.id.btn_load_playlist).setOnClickListener(v -> loadNewPlaylist());

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && serviceBound && musicService != null) {
                    musicService.seekTo(progress);
                    if (lrcView != null) {
                        lrcView.updateTime(progress);
                    }
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        // 歌单加载移到 onServiceConnected 中，避免每次进入都重新加载
    }

    private void switchTab(boolean lyrics) {
        showLyrics = lyrics;
        if (lyrics) {
            layoutDisc.setVisibility(View.GONE);
            lrcView.setVisibility(View.VISIBLE);
            tvTabLrc.setTextColor(getResources().getColor(R.color.text_primary));
            tvTabDisc.setTextColor(getResources().getColor(R.color.text_hint));
        } else {
            layoutDisc.setVisibility(View.VISIBLE);
            lrcView.setVisibility(View.GONE);
            tvTabDisc.setTextColor(getResources().getColor(R.color.text_primary));
            tvTabLrc.setTextColor(getResources().getColor(R.color.text_hint));
        }
    }

    private void initDiscAnimation() {
        discAnimator = ObjectAnimator.ofFloat(ivAlbum, "rotation", 0f, 360f);
        discAnimator.setDuration(20000);
        discAnimator.setRepeatCount(ObjectAnimator.INFINITE);
        discAnimator.setInterpolator(new LinearInterpolator());
    }

    private void loadPlaylist() {
        String savedId = dbHelper.getSetting("playlist_id");
        if (savedId == null || savedId.isEmpty()) {
            savedId = "13481188088";
        }
        fetchPlaylist(savedId);
    }

    private void loadNewPlaylist() {
        String playlistId = etPlaylistId.getText().toString().trim();
        if (playlistId.isEmpty()) {
            Toast.makeText(this, "请输入歌单号", Toast.LENGTH_SHORT).show();
            return;
        }
        dbHelper.updateSetting("playlist_id", playlistId);
        fetchPlaylist(playlistId);
        layoutPlaylist.setVisibility(View.GONE);
    }

    private void fetchPlaylist(String playlistId) {
        progressBar.setVisibility(View.VISIBLE);
        String url = API_BASE + playlistId;

        executor.execute(() -> {
            try {
                Request request = new Request.Builder().url(url).build();
                Response response = httpClient.newCall(request).execute();
                if (response.body() != null) {
                    String json = response.body().string();
                    List<MusicItem> items = gson.fromJson(json,
                            new TypeToken<List<MusicItem>>(){}.getType());

                    handler.post(() -> {
                        if (items != null && !items.isEmpty()) {
                            if (serviceBound && musicService != null) {
                                musicService.setMusicList(items);
                                musicService.playIndex(0);
                            }
                            Toast.makeText(this, "已加载 " + items.size() + " 首歌曲",
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            progressBar.setVisibility(View.GONE);
                            Toast.makeText(this, "歌单为空或加载失败", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            } catch (IOException e) {
                handler.post(() -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "网络错误: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void updateUI(MusicItem item) {
        tvTitle.setText(item.getTitle());
        tvArtist.setText(item.getArtist());
        progressBar.setVisibility(View.GONE);

        // 加载封面
        if (item.getPic() != null && !item.getPic().isEmpty()) {
            Glide.with(this)
                    .asBitmap()
                    .load(item.getPic())
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .into(new CustomTarget<Bitmap>() {
                        @Override
                        public void onResourceReady(Bitmap resource, Transition<? super Bitmap> transition) {
                            ivAlbum.setImageBitmap(resource);
                        }

                        @Override
                        public void onLoadCleared(Drawable placeholder) {}
                    });
        }
    }

    private void updatePlayButton(boolean playing) {
        ivPlay.setImageResource(playing ?
                android.R.drawable.ic_media_pause :
                android.R.drawable.ic_media_play);
        if (playing) {
            if (!discAnimator.isRunning()) discAnimator.start();
        } else {
            if (discAnimator.isRunning()) discAnimator.pause();
        }
    }

    private String formatTime(int millis) {
        int seconds = millis / 1000;
        int minutes = seconds / 60;
        seconds = seconds % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 先清除 Service 中的 listener，避免回调到已销毁的 Activity
        if (serviceBound && musicService != null) {
            musicService.setStateListener(null);
            musicService.setProgressListener(null);
        }
        if (serviceBound) {
            unbindService(serviceConnection);
            serviceBound = false;
        }
        if (discAnimator != null) {
            discAnimator.cancel();
        }
    }
}

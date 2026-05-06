package com.cdcas.textbook.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.Bitmap;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.core.app.NotificationCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.cdcas.textbook.MusicActivity;
import com.cdcas.textbook.R;
import com.cdcas.textbook.model.MusicItem;
import com.cdcas.textbook.widget.FloatingPlayerView;

import android.graphics.drawable.Drawable;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class MusicService extends Service {

    private static final String CHANNEL_ID = "music_channel";
    private static final int NOTIFICATION_ID = 1001;

    private final IBinder binder = new MusicBinder();
    private MediaPlayer mediaPlayer;
    private Handler handler = new Handler(Looper.getMainLooper());
    private ExecutorService executor = Executors.newSingleThreadExecutor();
    private OkHttpClient httpClient = new OkHttpClient();

    private List<MusicItem> musicList;
    private int currentIndex = 0;
    private boolean isPlaying = false;
    private boolean isPrepared = false;

    private FloatingPlayerView floatingView;
    private OnMusicStateListener stateListener;
    private OnProgressListener progressListener;
    private String currentLrcText = "";

    public class MusicBinder extends Binder {
        public MusicService getService() {
            return MusicService.this;
        }
    }

    public interface OnMusicStateListener {
        void onMusicChanged(MusicItem item, int index);
        void onPlayStateChanged(boolean playing);
        void onLrcLoaded(String lrcText);
    }

    public interface OnProgressListener {
        void onProgress(int current, int total);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        initMediaPlayer();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "音乐播放", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("音乐播放控制");
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    private void initMediaPlayer() {
        mediaPlayer = new MediaPlayer();
        mediaPlayer.setAudioStreamType(AudioManager.STREAM_MUSIC);

        mediaPlayer.setOnPreparedListener(mp -> {
            isPrepared = true;
            try {
                mp.start();
            } catch (IllegalStateException e) {
                e.printStackTrace();
                return;
            }
            isPlaying = true;
            notifyStateChanged();
            updateNotification();
            startProgressUpdate();
        });

        mediaPlayer.setOnCompletionListener(mp -> {
            // 延迟调用避免在回调中直接操作MediaPlayer导致崩溃
            handler.post(() -> playNext());
        });

        mediaPlayer.setOnErrorListener((mp, what, extra) -> {
            isPrepared = false;
            isPlaying = false;
            // 延迟调用避免在回调中直接操作MediaPlayer导致崩溃
            handler.post(() -> playNext());
            return true;
        });
    }

    public void setMusicList(List<MusicItem> list) {
        this.musicList = list;
    }

    public void playIndex(int index) {
        if (musicList == null || musicList.isEmpty()) return;
        if (index < 0 || index >= musicList.size()) return;
        currentIndex = index;
        MusicItem item = musicList.get(currentIndex);

        // 加载歌词
        if (item.getLrc() != null && !item.getLrc().isEmpty()) {
            fetchLrc(item.getLrc());
        } else {
            currentLrcText = "";
            if (stateListener != null) stateListener.onLrcLoaded("");
        }

        // 播放
        if (mediaPlayer == null) return;
        try {
            mediaPlayer.reset();
            isPrepared = false;
            isPlaying = false;
            if (item.getUrl() != null && !item.getUrl().isEmpty()) {
                mediaPlayer.setDataSource(item.getUrl());
                mediaPlayer.prepareAsync();
            }
        } catch (IOException | IllegalStateException e) {
            e.printStackTrace();
            // 延迟调用避免递归崩溃
            handler.postDelayed(() -> playNext(), 500);
        }

        notifyStateChanged();
        updateFloatingView();
    }

    public void togglePlay() {
        if (!isPrepared || mediaPlayer == null) return;
        try {
            if (isPlaying) {
                mediaPlayer.pause();
                isPlaying = false;
            } else {
                mediaPlayer.start();
                isPlaying = true;
                startProgressUpdate();
            }
        } catch (IllegalStateException e) {
            e.printStackTrace();
            isPrepared = false;
            isPlaying = false;
        }
        notifyStateChanged();
        updateFloatingView();
        updateNotification();
    }

    public void playNext() {
        if (musicList == null || musicList.isEmpty()) return;
        int nextIndex = (currentIndex + 1) % musicList.size();
        // 防止只有一个歌曲时无限循环
        if (nextIndex == currentIndex && !isPrepared) return;
        playIndex(nextIndex);
    }

    public void playPrevious() {
        if (musicList == null || musicList.isEmpty()) return;
        int prevIndex = (currentIndex - 1 + musicList.size()) % musicList.size();
        playIndex(prevIndex);
    }

    public void seekTo(int position) {
        if (isPrepared && mediaPlayer != null) {
            try {
                mediaPlayer.seekTo(position);
            } catch (IllegalStateException e) {
                e.printStackTrace();
            }
        }
    }

    public boolean isPlaying() { return isPlaying; }
    public boolean isPrepared() { return isPrepared; }
    public int getCurrentIndex() { return currentIndex; }
    public MusicItem getCurrentItem() {
        if (musicList != null && currentIndex >= 0 && currentIndex < musicList.size()) {
            return musicList.get(currentIndex);
        }
        return null;
    }
    public int getCurrentPosition() {
        try {
            return (isPrepared && mediaPlayer != null) ? mediaPlayer.getCurrentPosition() : 0;
        } catch (IllegalStateException e) {
            return 0;
        }
    }
    public int getDuration() {
        try {
            return (isPrepared && mediaPlayer != null) ? mediaPlayer.getDuration() : 0;
        } catch (IllegalStateException e) {
            return 0;
        }
    }
    public String getCurrentLrcText() { return currentLrcText; }
    public List<MusicItem> getMusicList() { return musicList; }

    public void setStateListener(OnMusicStateListener listener) {
        this.stateListener = listener;
    }

    public void setProgressListener(OnProgressListener listener) {
        this.progressListener = listener;
    }

    private void notifyStateChanged() {
        if (stateListener != null) {
            MusicItem item = getCurrentItem();
            try {
                stateListener.onMusicChanged(item, currentIndex);
                stateListener.onPlayStateChanged(isPlaying);
            } catch (Exception e) {
                // Activity 已销毁时回调可能抛异常，清除 listener
                e.printStackTrace();
                stateListener = null;
            }
        }
    }

    private void startProgressUpdate() {
        handler.removeCallbacksAndMessages(null);
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (isPlaying && isPrepared && mediaPlayer != null) {
                    try {
                        int pos = mediaPlayer.getCurrentPosition();
                        int dur = mediaPlayer.getDuration();
                        if (progressListener != null) {
                            progressListener.onProgress(pos, dur);
                        }
                    } catch (IllegalStateException e) {
                        e.printStackTrace();
                    }
                    handler.postDelayed(this, 300);
                }
            }
        }, 300);
    }

    private void fetchLrc(String lrcUrl) {
        executor.execute(() -> {
            try {
                Request request = new Request.Builder().url(lrcUrl).build();
                Response response = httpClient.newCall(request).execute();
                if (response.body() != null) {
                    String lrcText = response.body().string();
                    currentLrcText = lrcText;
                    handler.post(() -> {
                        if (stateListener != null) {
                            stateListener.onLrcLoaded(lrcText);
                        }
                    });
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    // ==================== 悬浮窗 ====================

    public void showFloatingView() {
        if (floatingView == null) {
            floatingView = new FloatingPlayerView(this);
            floatingView.setActionListener(new FloatingPlayerView.ActionListener() {
                @Override
                public void onTogglePlay() {
                    togglePlay();
                }

                @Override
                public void onNext() {
                    playNext();
                }

                @Override
                public void onExpand() {
                    // 打开完整播放器
                    Intent intent = new Intent(MusicService.this, MusicActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                }
            });
        }
        floatingView.show();
        updateFloatingView();
    }

    public void hideFloatingView() {
        if (floatingView != null) {
            floatingView.hide();
        }
    }

    private void updateFloatingView() {
        if (floatingView != null && floatingView.isShowing()) {
            MusicItem item = getCurrentItem();
            if (item != null) {
                floatingView.updateInfo(item.getTitle(), item.getArtist(), item.getPic(), isPlaying);
            }
        }
    }

    // ==================== 通知 ====================

    private void updateNotification() {
        MusicItem item = getCurrentItem();
        String title = item != null ? item.getTitle() : "音乐播放";
        String artist = item != null ? item.getArtist() : "未知歌手";

        Intent intent = new Intent(this, MusicActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle(title)
                .setContentText(artist)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build();

        startForeground(NOTIFICATION_ID, notification);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        if (floatingView != null) {
            floatingView.hide();
        }
        handler.removeCallbacksAndMessages(null);
    }
}

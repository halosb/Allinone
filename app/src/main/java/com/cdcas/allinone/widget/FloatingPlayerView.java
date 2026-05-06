package com.cdcas.allinone.widget;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.cdcas.allinone.R;

/**
 * 悬浮小窗音乐播放器
 */
public class FloatingPlayerView {

    private final Context context;
    private WindowManager windowManager;
    private WindowManager.LayoutParams params;

    private View collapsedView;
    private ImageView ivDisc;
    private TextView tvCollapsedTitle;
    private ImageView ivCollapsedPlay;

    private View expandedView;
    private ImageView ivExpandedAlbum;
    private TextView tvExpandedTitle;
    private TextView tvExpandedArtist;
    private ImageView ivExpandedPlay;
    private ImageView ivExpandedNext;

    private boolean isShowing = false;
    private boolean isExpanded = false;
    private ObjectAnimator discAnimator;
    private Handler handler = new Handler(Looper.getMainLooper());
    private Runnable collapseRunnable = () -> setExpanded(false);

    private ActionListener actionListener;

    public interface ActionListener {
        void onTogglePlay();
        void onNext();
        void onExpand();
    }

    public FloatingPlayerView(Context context) {
        this.context = context;
        windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        initViews();
    }

    public void setActionListener(ActionListener listener) {
        this.actionListener = listener;
    }

    private void initViews() {
        collapsedView = LayoutInflater.from(context).inflate(R.layout.floating_collapsed, null);
        ivDisc = collapsedView.findViewById(R.id.iv_floating_disc);
        tvCollapsedTitle = collapsedView.findViewById(R.id.tv_floating_title);
        ivCollapsedPlay = collapsedView.findViewById(R.id.iv_floating_play);

        expandedView = LayoutInflater.from(context).inflate(R.layout.floating_expanded, null);
        ivExpandedAlbum = expandedView.findViewById(R.id.iv_expanded_album);
        tvExpandedTitle = expandedView.findViewById(R.id.tv_expanded_title);
        tvExpandedArtist = expandedView.findViewById(R.id.tv_expanded_artist);
        ivExpandedPlay = expandedView.findViewById(R.id.iv_expanded_play);
        ivExpandedNext = expandedView.findViewById(R.id.iv_expanded_next);

        collapsedView.setOnClickListener(v -> setExpanded(true));

        ivCollapsedPlay.setOnClickListener(v -> {
            if (actionListener != null) actionListener.onTogglePlay();
        });

        ivExpandedPlay.setOnClickListener(v -> {
            if (actionListener != null) actionListener.onTogglePlay();
            resetCollapseTimer();
        });

        ivExpandedNext.setOnClickListener(v -> {
            if (actionListener != null) actionListener.onNext();
            resetCollapseTimer();
        });

        ivExpandedAlbum.setOnClickListener(v -> {
            if (actionListener != null) actionListener.onExpand();
        });

        discAnimator = ObjectAnimator.ofFloat(ivDisc, "rotation", 0f, 360f);
        discAnimator.setDuration(15000);
        discAnimator.setRepeatCount(ObjectAnimator.INFINITE);
        discAnimator.setInterpolator(new LinearInterpolator());

        setupDrag(collapsedView);
        setupDrag(expandedView);

        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 0;
        params.y = 200;
    }

    private void setupDrag(View view) {
        final int[] lastX = {0};
        final int[] lastY = {0};
        final int[] firstX = {0};
        final int[] firstY = {0};
        final boolean[] moved = {false};

        view.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    lastX[0] = (int) event.getRawX();
                    lastY[0] = (int) event.getRawY();
                    firstX[0] = lastX[0];
                    firstY[0] = lastY[0];
                    moved[0] = false;
                    return false;

                case MotionEvent.ACTION_MOVE:
                    int dx = (int) event.getRawX() - lastX[0];
                    int dy = (int) event.getRawY() - lastY[0];
                    if (Math.abs(event.getRawX() - firstX[0]) > 10 ||
                            Math.abs(event.getRawY() - firstY[0]) > 10) {
                        moved[0] = true;
                    }
                    if (moved[0]) {
                        params.x += dx;
                        params.y += dy;
                        try {
                            windowManager.updateViewLayout(getCurrentView(), params);
                        } catch (Exception ignored) {}
                    }
                    lastX[0] = (int) event.getRawX();
                    lastY[0] = (int) event.getRawY();
                    return moved[0];

                case MotionEvent.ACTION_UP:
                    if (moved[0]) {
                        // 检查是否拖动到底部，如果是则隐藏
                        DisplayMetrics dm = context.getResources().getDisplayMetrics();
                        int screenHeight = dm.heightPixels;
                        if (params.y > screenHeight * 0.75) {
                            hide();
                            return true;
                        }
                        snapToEdge();
                        return true;
                    }
                    return false;
            }
            return false;
        });
    }

    private void snapToEdge() {
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        int screenWidth = dm.widthPixels;
        int viewWidth = getCurrentView().getWidth();
        if (viewWidth == 0) viewWidth = dp2px(isExpanded ? 200 : 160);

        int targetX;
        if (params.x + viewWidth / 2 < screenWidth / 2) {
            targetX = dp2px(8);
        } else {
            targetX = screenWidth - viewWidth - dp2px(8);
        }

        ValueAnimator animator = ValueAnimator.ofInt(params.x, targetX);
        animator.setDuration(200);
        animator.addUpdateListener(animation -> {
            params.x = (int) animation.getAnimatedValue();
            try {
                windowManager.updateViewLayout(getCurrentView(), params);
            } catch (Exception ignored) {}
        });
        animator.start();
    }

    private View getCurrentView() {
        return isExpanded ? expandedView : collapsedView;
    }

    public void show() {
        if (isShowing) return;
        isShowing = true;
        isExpanded = false;
        try {
            windowManager.addView(collapsedView, params);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void hide() {
        if (!isShowing) return;
        isShowing = false;
        try {
            if (collapsedView.getParent() != null) {
                windowManager.removeView(collapsedView);
            }
            if (expandedView.getParent() != null) {
                windowManager.removeView(expandedView);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        handler.removeCallbacks(collapseRunnable);
        if (discAnimator.isRunning()) discAnimator.cancel();
    }

    public boolean isShowing() {
        return isShowing;
    }

    private void setExpanded(boolean expand) {
        if (!isShowing) return;
        isExpanded = expand;

        try {
            if (expand) {
                if (collapsedView.getParent() != null) {
                    windowManager.removeView(collapsedView);
                }
                if (expandedView.getParent() == null) {
                    windowManager.addView(expandedView, params);
                }
                resetCollapseTimer();
            } else {
                if (expandedView.getParent() != null) {
                    windowManager.removeView(expandedView);
                }
                if (collapsedView.getParent() == null) {
                    windowManager.addView(collapsedView, params);
                }
                handler.removeCallbacks(collapseRunnable);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void resetCollapseTimer() {
        handler.removeCallbacks(collapseRunnable);
        handler.postDelayed(collapseRunnable, 3000);
    }

    public void updateInfo(String title, String artist, String picUrl, boolean playing) {
        try {
            if (playing && !discAnimator.isRunning()) {
                discAnimator.start();
            } else if (!playing && discAnimator.isRunning()) {
                discAnimator.pause();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 更新 collapsed 视图
        if (tvCollapsedTitle != null) {
            tvCollapsedTitle.setText(title != null ? title : "暂无歌曲");
        }
        if (ivCollapsedPlay != null) {
            ivCollapsedPlay.setImageResource(playing ?
                    android.R.drawable.ic_media_pause :
                    android.R.drawable.ic_media_play);
        }

        // 更新 expanded 视图
        if (tvExpandedTitle != null) {
            tvExpandedTitle.setText(title != null ? title : "未知歌曲");
        }
        if (tvExpandedArtist != null) {
            tvExpandedArtist.setText(artist != null ? artist : "未知歌手");
        }
        if (ivExpandedPlay != null) {
            ivExpandedPlay.setImageResource(playing ?
                    android.R.drawable.ic_media_pause :
                    android.R.drawable.ic_media_play);
        }

        if (picUrl != null && !picUrl.isEmpty()) {
            try {
                Glide.with(context.getApplicationContext())
                        .asBitmap()
                        .load(picUrl)
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .into(new CustomTarget<Bitmap>() {
                            @Override
                            public void onResourceReady(Bitmap resource, Transition<? super Bitmap> transition) {
                                if (ivDisc != null) ivDisc.setImageBitmap(resource);
                                if (ivExpandedAlbum != null) ivExpandedAlbum.setImageBitmap(resource);
                            }

                            @Override
                            public void onLoadCleared(Drawable placeholder) {}
                        });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private int dp2px(float dp) {
        return (int) (dp * context.getResources().getDisplayMetrics().density);
    }
}

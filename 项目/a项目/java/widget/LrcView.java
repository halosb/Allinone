package com.cdcas.textbook.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import com.cdcas.textbook.R;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 自定义歌词显示控件
 * 支持 LRC 格式解析和高亮滚动
 */
public class LrcView extends View {

    private static final long TIMELINE_TOLERANCE = 500; // 时间容差 500ms

    private Paint mCurrentPaint;   // 当前行画笔
    private Paint mNormalPaint;    // 普通行画笔
    private Paint mDividerPaint;   // 分割线画笔

    private List<LrcLine> mLrcLines = new ArrayList<>();
    private int mCurrentLine = -1;
    private float mLineHeight;
    private float mOffsetY = 0;
    private ValueAnimator mAnimator;

    private static final Pattern PATTERN_TIME = Pattern.compile("\\[(\\d{2}):(\\d{2})\\.(\\d{2,3})\\]");
    private static final Pattern PATTERN_LINE = Pattern.compile("(\\[\\d{2}:\\d{2}\\.\\d{2,3}\\])(.*)");

    public LrcView(Context context) {
        super(context);
        init();
    }

    public LrcView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public LrcView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        mLineHeight = dp2px(48);

        mCurrentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mCurrentPaint.setColor(0xFF1A1A1A); // text_primary - 黑色高亮
        mCurrentPaint.setTextSize(sp2px(18));
        mCurrentPaint.setTextAlign(Paint.Align.CENTER);
        mCurrentPaint.setFakeBoldText(true);

        mNormalPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mNormalPaint.setColor(0xFFAAAAAA); // text_hint - 灰色
        mNormalPaint.setTextSize(sp2px(15));
        mNormalPaint.setTextAlign(Paint.Align.CENTER);

        mDividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mDividerPaint.setColor(0xFFEEEEEE); // divider
        mDividerPaint.setStrokeWidth(dp2px(0.5f));
    }

    /**
     * 设置 LRC 歌词文本
     */
    public void setLrcText(String lrcText) {
        mLrcLines.clear();
        mCurrentLine = -1;
        mOffsetY = 0;

        if (lrcText == null || lrcText.isEmpty()) {
            invalidate();
            return;
        }

        String[] lines = lrcText.split("\n");
        for (String line : lines) {
            LrcLine lrcLine = parseLine(line);
            if (lrcLine != null) {
                mLrcLines.add(lrcLine);
            }
        }

        // 按时间排序
        mLrcLines.sort((a, b) -> Long.compare(a.timeMs, b.timeMs));
        invalidate();
    }

    private LrcLine parseLine(String line) {
        Matcher timeMatcher = PATTERN_TIME.matcher(line);
        Matcher lineMatcher = PATTERN_LINE.matcher(line);

        if (lineMatcher.matches() && timeMatcher.find()) {
            long timeMs = parseTime(timeMatcher);
            String text = lineMatcher.group(2).trim();
            if (!text.isEmpty()) {
                return new LrcLine(timeMs, text);
            }
        }
        return null;
    }

    private long parseTime(Matcher matcher) {
        int minutes = Integer.parseInt(matcher.group(1));
        int seconds = Integer.parseInt(matcher.group(2));
        String msStr = matcher.group(3);
        int millis;
        if (msStr.length() == 2) {
            millis = Integer.parseInt(msStr) * 10;
        } else {
            millis = Integer.parseInt(msStr);
        }
        return minutes * 60_000L + seconds * 1000L + millis;
    }

    /**
     * 根据当前播放时间更新歌词高亮
     */
    public void updateTime(long timeMs) {
        if (mLrcLines.isEmpty()) return;

        int newLine = -1;
        for (int i = mLrcLines.size() - 1; i >= 0; i--) {
            if (timeMs >= mLrcLines.get(i).timeMs - TIMELINE_TOLERANCE) {
                newLine = i;
                break;
            }
        }

        if (newLine != mCurrentLine) {
            mCurrentLine = newLine;
            smoothScrollTo(newLine);
        }
    }

    private void smoothScrollTo(int line) {
        float targetY = -line * mLineHeight;

        if (mAnimator != null && mAnimator.isRunning()) {
            mAnimator.cancel();
        }

        mAnimator = ValueAnimator.ofFloat(mOffsetY, targetY);
        mAnimator.setDuration(300);
        mAnimator.addUpdateListener(animation -> {
            mOffsetY = (float) animation.getAnimatedValue();
            invalidate();
        });
        mAnimator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (mLrcLines.isEmpty()) {
            // 无歌词时显示提示
            String hint = "暂无歌词";
            float x = getWidth() / 2f;
            float y = getHeight() / 2f;
            canvas.drawText(hint, x, y, mNormalPaint);
            return;
        }

        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;

        for (int i = 0; i < mLrcLines.size(); i++) {
            float y = centerY + i * mLineHeight + mOffsetY;

            // 只绘制可见区域的歌词
            if (y < -mLineHeight || y > getHeight() + mLineHeight) {
                continue;
            }

            Paint paint = (i == mCurrentLine) ? mCurrentPaint : mNormalPaint;
            canvas.drawText(mLrcLines.get(i).text, centerX, y, paint);
        }
    }

    /**
     * 清空歌词
     */
    public void clear() {
        mLrcLines.clear();
        mCurrentLine = -1;
        mOffsetY = 0;
        invalidate();
    }

    /**
     * 歌词行数据
     */
    private static class LrcLine {
        long timeMs;
        String text;

        LrcLine(long timeMs, String text) {
            this.timeMs = timeMs;
            this.text = text;
        }
    }

    private float dp2px(float dp) {
        return dp * getResources().getDisplayMetrics().density;
    }

    private float sp2px(float sp) {
        return sp * getResources().getDisplayMetrics().scaledDensity;
    }
}

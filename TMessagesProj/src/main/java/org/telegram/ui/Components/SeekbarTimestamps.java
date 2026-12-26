package org.telegram.ui.Components;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Build;
import android.os.SystemClock;
import android.text.Layout;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Emoji;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.Utilities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Shared implementation of the timestamp-segmented progress bar used by
 * SeekBar, SeekBarView and VideoPlayerSeekBar. Host classes provide
 * geometry and callbacks through {@link Host} and delegate parsing,
 * segmented drawing, label rotation and animation state here.
 */
public class SeekbarTimestamps {

    public interface Host {
        /** Left edge of the progress line. */
        float barLeft();

        /** Right edge of the progress line, in the same coordinates as {@link #barLeft()}. */
        float barRight();

        /** Corner radius used for the segments. */
        float radius();

        /** Current progress of the bar in [0, 1]. */
        float progress();

        /** Width available for the timestamp label layout. */
        float labelWidth();

        /** Whether the host draws timestamp labels. */
        boolean usesLabels();

        /** Called when the host should schedule a redraw. */
        void invalidate();

        /**
         * Called when the current segment changes. May be called with a
         * negative index when the progress moves before the first segment.
         */
        void onTimestampChanged(int index, Object link, boolean pressed);
    }

    public static class Timestamp {
        public final float position;
        public final CharSequence label;
        public final Object link;

        Timestamp(float position, CharSequence label, Object link) {
            this.position = position;
            this.label = label;
            this.link = link;
        }
    }

    private final Host host;

    private List<Timestamp> timestamps;
    private CharSequence lastCaption;
    private long lastDuration;

    private float appearing = 0;
    private long lastUpdate;
    private static final float TIMESTAMP_GAP = 1f;
    private float[] tmpRadii;
    private static Path tmpPath;

    private int current = -1, last = -1;
    private StaticLayout[] label;
    private TextPaint labelPaint;
    private float changeT = 1;
    private int changeDirection;
    private float lastWidth = -1;

    public SeekbarTimestamps(Host host) {
        this.host = host;
    }

    public boolean hasTimestamps() {
        return timestamps != null && !timestamps.isEmpty();
    }

    public long getLastDuration() {
        return lastDuration;
    }

    public float getChangeT() {
        return CubicBezierInterpolator.DEFAULT.getInterpolation(changeT);
    }

    public float getChangeDirection() {
        return changeDirection;
    }

    public float getAppearing() {
        return appearing;
    }

    public TextPaint getLabelPaint() {
        if (labelPaint == null) {
            labelPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            labelPaint.setTextSize(AndroidUtilities.dp(12));
            labelPaint.setColor(0xffffffff);
        }
        return labelPaint;
    }

    public void clear() {
        timestamps = null;
        current = -1;
        appearing = 0;
        if (label != null) {
            label[0] = label[1] = null;
        }
        lastCaption = null;
        lastDuration = -1;
    }

    public void update(MessageObject messageObject, Long duration, String urlPrefix) {
        if (messageObject == null) {
            clear();
            return;
        }
        if (duration == null) {
            duration = (long) messageObject.getDuration() * 1000L;
        }
        if (duration == null || duration < 0) {
            clear();
            return;
        }
        CharSequence text = messageObject.caption;
        if (messageObject.isYouTubeVideo()) {
            if (messageObject.youtubeDescription == null && messageObject.messageOwner.media.webpage.description != null) {
                messageObject.youtubeDescription = SpannableString.valueOf(messageObject.messageOwner.media.webpage.description);
                MessageObject.addUrlsByPattern(messageObject.isOut(), messageObject.youtubeDescription, false, 3, (int) (long) duration, false);
            }
            text = messageObject.youtubeDescription;
        }
        if (text == lastCaption && lastDuration == duration) {
            return;
        }
        lastCaption = text;
        lastDuration = duration;
        if (!(text instanceof Spanned)) {
            clearLabels();
            return;
        }
        Spanned spanned = (Spanned) text;
        URLSpanNoUnderline[] links;
        try {
            links = spanned.getSpans(0, spanned.length(), URLSpanNoUnderline.class);
        } catch (Exception e) {
            FileLog.e(e);
            clearLabels();
            return;
        }
        timestamps = new ArrayList<>();
        appearing = 0;
        for (int i = 0; i < links.length; ++i) {
            try {
                URLSpanNoUnderline link = links[i];
                if (link != null && link.getURL() != null && link.label != null && link.getURL().startsWith(urlPrefix)) {
                    Integer seconds = Utilities.parseInt(link.getURL().substring(urlPrefix.length()));
                    if (seconds != null && seconds >= 0) {
                        float position = seconds * 1000L / (float) (long) duration;
                        CharSequence labelText = null;
                        if (host.usesLabels()) {
                            SpannableStringBuilder builder = new SpannableStringBuilder(link.label);
                            Emoji.replaceEmoji(builder, getLabelPaint().getFontMetricsInt(), AndroidUtilities.dp(14), false);
                            labelText = builder;
                        }
                        timestamps.add(new Timestamp(position, labelText, link));
                    }
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
        Collections.sort(timestamps, (a, b) -> {
            if (a.position > b.position) {
                return 1;
            } else if (b.position > a.position) {
                return -1;
            } else {
                return 0;
            }
        });
    }

    private void clearLabels() {
        timestamps = null;
        current = -1;
        appearing = 0;
        if (label != null) {
            label[0] = label[1] = null;
        }
    }

    /**
     * Draws the timestamp-segmented bar. Returns false when there are no
     * timestamps, in which case the caller should draw a plain rounded rect.
     */
    public boolean drawProgressBar(Canvas canvas, RectF rect, Paint paint) {
        if (timestamps == null || timestamps.isEmpty()) {
            return false;
        }
        float left = host.barLeft();
        float right = host.barRight();
        float radius = host.radius();
        AndroidUtilities.rectTmp.set(rect);
        float halfGap = AndroidUtilities.dp(TIMESTAMP_GAP * appearing) / 2f;
        if (tmpPath == null) {
            tmpPath = new Path();
        }
        tmpPath.reset();
        float minDur = AndroidUtilities.dp(4) / (right - left);
        int start = -1, end = -1;
        for (int i = 0; i < timestamps.size(); ++i) {
            if (timestamps.get(i).position >= minDur) {
                start = i;
                break;
            }
        }
        if (start < 0) {
            start = 0;
        }
        for (int i = timestamps.size() - 1; i >= 0; --i) {
            if (1f - timestamps.get(i).position >= minDur) {
                end = i + 1;
                break;
            }
        }
        if (end < 0) {
            end = timestamps.size();
        }
        for (int i = start; i <= end; ++i) {
            float from = i == start ? 0 : timestamps.get(i - 1).position;
            float to = i == end ? 1 : timestamps.get(i).position;
            while (i != end && i != 0 && i < timestamps.size() - 1 && timestamps.get(i).position - from <= minDur) {
                i++;
                to = timestamps.get(i).position;
            }

            AndroidUtilities.rectTmp.left = AndroidUtilities.lerp(left, right, from) + (i > 0 ? halfGap : 0);
            AndroidUtilities.rectTmp.right = AndroidUtilities.lerp(left, right, to) - (i < end ? halfGap : 0);

            boolean last;
            if (last = AndroidUtilities.rectTmp.right > rect.right) {
                AndroidUtilities.rectTmp.right = rect.right;
            }
            if (AndroidUtilities.rectTmp.right < rect.left) {
                continue;
            }
            if (AndroidUtilities.rectTmp.left < rect.left) {
                AndroidUtilities.rectTmp.left = rect.left;
            }

            if (tmpRadii == null) {
                tmpRadii = new float[8];
            }
            if (i == start || last && AndroidUtilities.rectTmp.left >= rect.left) {
                tmpRadii[0] = tmpRadii[1] = tmpRadii[6] = tmpRadii[7] = radius;
                tmpRadii[2] = tmpRadii[3] = tmpRadii[4] = tmpRadii[5] = radius * 0.7f * appearing;
            } else if (i >= end) {
                tmpRadii[0] = tmpRadii[1] = tmpRadii[6] = tmpRadii[7] = radius * 0.7f * appearing;
                tmpRadii[2] = tmpRadii[3] = tmpRadii[4] = tmpRadii[5] = radius;
            } else {
                tmpRadii[0] = tmpRadii[1] = tmpRadii[6] = tmpRadii[7] =
                        tmpRadii[2] = tmpRadii[3] = tmpRadii[4] = tmpRadii[5] = radius * 0.7f * appearing;
            }
            tmpPath.addRoundRect(AndroidUtilities.rectTmp, tmpRadii, Path.Direction.CW);

            if (last) {
                break;
            }
        }
        canvas.drawPath(tmpPath, paint);
        return true;
    }

    /**
     * Advances the current-segment tracking and animation state. Must be
     * called from the host's draw path.
     */
    public void updateCurrent(boolean pressed) {
        if (timestamps == null || timestamps.isEmpty()) {
            return;
        }

        float progress = host.progress();

        int index = -1;
        for (int i = timestamps.size() - 1; i >= 0; --i) {
            if (timestamps.get(i).position - 0.001f <= progress) {
                index = i;
                break;
            }
        }

        boolean usesLabels = host.usesLabels();
        if (usesLabels && label == null) {
            label = new StaticLayout[2];
        }

        float width = host.labelWidth();
        if (usesLabels) {
            if (lastWidth > 0 && Math.abs(lastWidth - width) > 0.01f) {
                if (label[0] != null) {
                    label[0] = makeLabel(label[0].getText(), (int) width);
                }
                if (label[1] != null) {
                    label[1] = makeLabel(label[1].getText(), (int) width);
                }
            }
        }
        lastWidth = width;

        if (index != current) {
            if (usesLabels) {
                label[1] = label[0];
            }
            host.onTimestampChanged(index, index >= 0 && index < timestamps.size() ? timestamps.get(index).link : null, pressed);
            if (usesLabels) {
                if (index >= 0 && index < timestamps.size()) {
                    CharSequence text = timestamps.get(index).label;
                    label[0] = text == null ? null : makeLabel(text, (int) width);
                } else {
                    label[0] = null;
                }
            }
            changeT = 0;
            if (index == -1) {
                changeDirection = -1;
            } else if (current == -1) {
                changeDirection = 1;
            } else if (index < current) {
                changeDirection = -1;
            } else if (index > current) {
                changeDirection = 1;
            }
            last = current;
            current = index;
        }
        if (changeT < 1f) {
            long tx = Math.min(17, Math.abs(SystemClock.elapsedRealtime() - lastUpdate));
            float duration = timestamps.size() > 8 ? 160f : 220f;
            changeT = Math.min(changeT + tx / duration, 1);
            host.invalidate();
            lastUpdate = SystemClock.elapsedRealtime();
        }
        if (appearing < 1f) {
            long tx = Math.min(17, Math.abs(SystemClock.elapsedRealtime() - lastUpdate));
            appearing = Math.min(appearing + tx / 200f, 1);
            host.invalidate();
        }
    }

    /**
     * Draws the pair of animating timestamp labels. The caller translates
     * the canvas to the label anchor position and sets the label paint color.
     *
     * @param alphaMul extra alpha multiplier applied to both labels.
     */
    public void drawLabel(Canvas canvas, float alphaMul) {
        float change = getChangeT();

        canvas.save();
        if (label[1] != null) {
            canvas.save();
            if (changeDirection != 0) {
                canvas.translate(AndroidUtilities.dp(8) + AndroidUtilities.dp(16) * -changeDirection * change, 0);
            }
            canvas.translate(0, -label[1].getHeight() / 2f);
            labelPaint.setAlpha((int) (255 * alphaMul * (1f - change) * appearing));
            label[1].draw(canvas);
            canvas.restore();
        }
        if (label[0] != null) {
            canvas.save();
            if (changeDirection != 0) {
                canvas.translate(AndroidUtilities.dp(8) + AndroidUtilities.dp(16) * changeDirection * (1f - change), 0);
            }
            canvas.translate(0, -label[0].getHeight() / 2f);
            labelPaint.setAlpha((int) (255 * alphaMul * change * appearing));
            label[0].draw(canvas);
            canvas.restore();
        }
        canvas.restore();
    }

    private StaticLayout makeLabel(CharSequence text, int width) {
        TextPaint paint = getLabelPaint();
        if (text == null) {
            text = "";
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return StaticLayout.Builder.obtain(text, 0, text.length(), paint, width)
                    .setMaxLines(1)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setEllipsize(TextUtils.TruncateAt.END)
                    .setEllipsizedWidth(Math.min(AndroidUtilities.dp(400), width))
                    .build();
        } else {
            return new StaticLayout(
                    text,
                    0,
                    text.length(),
                    paint,
                    width,
                    Layout.Alignment.ALIGN_CENTER,
                    1,
                    0,
                    false,
                    TextUtils.TruncateAt.END,
                    Math.min(AndroidUtilities.dp(400), (int) width)
            );
        }
    }
}

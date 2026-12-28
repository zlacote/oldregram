/*
 * This is the source code of Telegram for Android v. 5.x.x
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.ui.Components;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;

public class RecordStatusDrawable extends BaseProgressStatusDrawable {

    private RectF rect = new RectF();
    int alpha = 255;

    public RecordStatusDrawable(boolean createPaint) {
        super(createPaint);
    }

    @Override
    protected float getProgressDuration() {
        return 800.0f;
    }

    @Override
    public void draw(Canvas canvas) {
        Paint paint = currentPaint == null ? Theme.chat_statusRecordPaint : currentPaint;
        if (paint.getStrokeWidth() != AndroidUtilities.dp(2)) {
            paint.setStrokeWidth(AndroidUtilities.dp(2));
        }
        canvas.save();
        canvas.translate(0, getIntrinsicHeight() / 2 + AndroidUtilities.dp(isChat ? 1 : 2));
        for (int a = 0; a < 4; a++) {
            if (a == 0) {
                paint.setAlpha((int) (alpha * progress));
            } else if (a == 3) {
                paint.setAlpha((int) (alpha * (1.0f - progress)));
            } else {
                paint.setAlpha(alpha);
            }
            float side = AndroidUtilities.dp(4) * a + AndroidUtilities.dp(4) * progress;
            rect.set(-side, -side, side, side);
            canvas.drawArc(rect, -15, 30, false, paint);
        }
        canvas.restore();
        if (started) {
            update();
        }
    }

    @Override
    public void setAlpha(int alpha) {
        this.alpha = alpha;
    }
}

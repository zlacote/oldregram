/*
 * This is the source code of Telegram for Android v. 5.x.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.ui.Components;

import android.text.TextPaint;
import android.text.style.MetricAffectingSpan;

public class TextPaintMarkSpan extends MetricAffectingSpan {

    private TextPaint textPaint;

    public TextPaintMarkSpan(TextPaint paint) {
        textPaint = paint;
    }

    public TextPaint getTextPaint() {
        return textPaint;
    }

    static void applyTextPaint(TextPaint source, TextPaint target) {
        if (source != null) {
            target.setColor(source.getColor());
            target.setTypeface(source.getTypeface());
            target.setFlags(source.getFlags());
            target.setTextSize(source.getTextSize());
            target.baselineShift = source.baselineShift;
            target.bgColor = source.bgColor;
        }
    }

    @Override
    public void updateMeasureState(TextPaint p) {
        applyTextPaint(textPaint, p);
    }

    @Override
    public void updateDrawState(TextPaint p) {
        applyTextPaint(textPaint, p);
    }
}

/*
 * This is the source code of Telegram for Android v. 5.x.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.ui.Components;

import android.text.TextPaint;

public class TextPaintUrlSpan extends TextPaintSpan {

    private String currentUrl;

    public TextPaintUrlSpan(TextPaint paint, String url) {
        super(paint);
        currentUrl = url;
    }

    public String getUrl() {
        return currentUrl;
    }
}

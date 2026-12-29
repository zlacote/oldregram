/*
 * This is the source code of AyuGram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright @Radolyn, 2023
 */

package com.radolyn.ayugram.utils;

public class AyuStateVariable {
    private final Object sync = new Object();

    public boolean val;
    public int resetAfter;

    public void set(boolean val, int resetAfter) {
        synchronized (sync) {
            this.val = val;
            this.resetAfter = resetAfter;
        }
    }

    public boolean process() {
        synchronized (sync) {
            if (resetAfter < 0) {
                return val;
            }

            var currentVal = val;
            if (resetAfter <= 1) {
                resetAfter = 0;
                val = false;
            } else {
                resetAfter -= 1;
            }

            return currentVal;
        }
    }
}

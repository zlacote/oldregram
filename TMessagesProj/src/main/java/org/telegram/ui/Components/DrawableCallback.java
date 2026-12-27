package org.telegram.ui.Components;

import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

public class DrawableCallback implements Drawable.Callback {

    private final Drawable owner;

    public DrawableCallback(Drawable owner) {
        this.owner = owner;
    }

    @Override
    public void invalidateDrawable(@NonNull Drawable drawable) {
        owner.invalidateSelf();
    }

    @Override
    public void scheduleDrawable(@NonNull Drawable drawable, @NonNull Runnable what, long when) {
        owner.scheduleSelf(what, when);
    }

    @Override
    public void unscheduleDrawable(@NonNull Drawable drawable, @NonNull Runnable what) {
        owner.unscheduleSelf(what);
    }
}

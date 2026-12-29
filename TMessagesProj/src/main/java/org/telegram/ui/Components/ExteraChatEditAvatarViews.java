package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import com.exteragram.messenger.ExteraConfig;

import org.telegram.messenger.ImageReceiver;

public final class ExteraChatEditAvatarViews {

    private ExteraChatEditAvatarViews() {
    }

    public static class ImageView extends BackupImageView {

        private View overlayView;

        public ImageView(Context context) {
            super(context);
        }

        public void setOverlayView(View overlayView) {
            this.overlayView = overlayView;
        }

        @Override
        public void invalidate() {
            if (overlayView != null) {
                overlayView.invalidate();
            }
            super.invalidate();
        }

        @Override
        public void invalidate(int l, int t, int r, int b) {
            if (overlayView != null) {
                overlayView.invalidate();
            }
            super.invalidate(l, t, r, b);
        }
    }

    public static class OverlayView extends View {

        private final ImageView avatarImage;
        private final Paint paint;
        private View progressView;

        public OverlayView(Context context, ImageView avatarImage, Paint paint) {
            super(context);
            this.avatarImage = avatarImage;
            this.paint = paint;
        }

        public void setProgressView(View progressView) {
            this.progressView = progressView;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            ImageReceiver receiver = avatarImage != null ? avatarImage.getImageReceiver() : null;
            if (receiver != null && (progressView == null || progressView.getVisibility() == VISIBLE) && receiver.hasNotThumb()) {
                float alpha = 0x55 * receiver.getCurrentAlpha();
                if (progressView != null) {
                    alpha *= progressView.getAlpha();
                }
                paint.setAlpha((int) alpha);
                canvas.drawRoundRect(0, 0, getMeasuredWidth(), getMeasuredHeight(), ExteraConfig.getAvatarCorners(getMeasuredWidth(), true), ExteraConfig.getAvatarCorners(getMeasuredWidth(), true), paint);
            }
        }
    }
}

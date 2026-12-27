package org.telegram.ui.Components.Premium;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.CombinedDrawable;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.PremiumFeatureCell;
import org.telegram.ui.PremiumPreviewFragment;

import java.util.List;

public final class PremiumPreviewHelper {

    public interface FeatureGradientProvider {
        Paint prepareGradient(PremiumFeatureCell cell);
    }

    private interface ItemBinder<C, T> {
        void bind(C cell, T item);
    }

    private interface OffsetSetter<T> {
        void setYOffset(T item, int yOffset);
    }

    private PremiumPreviewHelper() {
    }

    public static int measureFeatureGradient(List<PremiumPreviewFragment.PremiumFeatureData> features, PremiumFeatureCell dummyCell, int width, int height) {
        return measureGradient(features, dummyCell, width, height,
                (cell, item) -> cell.setData(item, false),
                (item, yOffset) -> { item.yOffset = yOffset; });
    }

    public static int measureTierGradient(List<PremiumPreviewFragment.SubscriptionTier> tiers, PremiumTierCell dummyCell, int width, int height) {
        return measureGradient(tiers, dummyCell, width, height,
                (cell, item) -> cell.bind(item, false),
                (item, yOffset) -> { item.yOffset = yOffset; });
    }

    private static <T, C extends View> int measureGradient(List<T> items, C dummyCell, int width, int height, ItemBinder<C, T> binder, OffsetSetter<T> offsetSetter) {
        int widthMeasureSpec = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY);
        int heightMeasureSpec = View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.AT_MOST);
        int yOffset = 0;
        for (int i = 0; i < items.size(); i++) {
            T item = items.get(i);
            binder.bind(dummyCell, item);
            dummyCell.measure(widthMeasureSpec, heightMeasureSpec);
            offsetSetter.setYOffset(item, yOffset);
            yOffset += dummyCell.getMeasuredHeight();
        }
        return yOffset;
    }

    public static PremiumFeatureCell createFeatureCell(Context context, FeatureGradientProvider gradientProvider) {
        return new PremiumFeatureCell(context) {
            @Override
            protected void dispatchDraw(Canvas canvas) {
                AndroidUtilities.rectTmp.set(imageView.getLeft(), imageView.getTop(), imageView.getRight(), imageView.getBottom());
                Paint paint = gradientProvider.prepareGradient(this);
                canvas.drawRoundRect(AndroidUtilities.rectTmp, AndroidUtilities.dp(8), AndroidUtilities.dp(8), paint);
                super.dispatchDraw(canvas);
            }
        };
    }

    public static boolean bindFeatureViewHolder(RecyclerView.ViewHolder holder, int position, int featuresStartRow, int featuresEndRow, List<PremiumPreviewFragment.PremiumFeatureData> features) {
        if (position >= featuresStartRow && position < featuresEndRow) {
            ((PremiumFeatureCell) holder.itemView).setData(features.get(position - featuresStartRow), position != featuresEndRow - 1);
            return true;
        }
        return false;
    }

    public static View setupPremiumButtonContainer(FrameLayout container, PremiumButtonView buttonView, int dividerColor, int backgroundColor, boolean addButton) {
        View divider = new View(container.getContext());
        divider.setBackgroundColor(dividerColor);
        container.addView(divider, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 1));
        divider.getLayoutParams().height = 1;
        AndroidUtilities.updateViewVisibilityAnimated(divider, true, 1f, false);
        if (addButton) {
            container.addView(buttonView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 48, Gravity.CENTER_VERTICAL, 16, 0, 16, 0));
            container.setBackgroundColor(backgroundColor);
        }
        return divider;
    }

    public static Drawable createShadowBackground(Context context, int drawableRes) {
        Drawable shadowDrawable = Theme.getThemedDrawable(context, drawableRes, Theme.getColor(Theme.key_windowBackgroundGrayShadow));
        Drawable background = new ColorDrawable(Theme.getColor(Theme.key_windowBackgroundGray));
        CombinedDrawable combinedDrawable = new CombinedDrawable(background, shadowDrawable, 0, 0);
        combinedDrawable.setFullsize(true);
        return combinedDrawable;
    }

    public static PremiumGradient.PremiumGradientTools createVerticalGradientTools(int colorKey1, int colorKey2, int colorKey3, int colorKey4, boolean bottomUp) {
        PremiumGradient.PremiumGradientTools tools = new PremiumGradient.PremiumGradientTools(colorKey1, colorKey2, colorKey3, colorKey4);
        tools.exactly = true;
        tools.x1 = 0;
        tools.y1 = bottomUp ? 1f : 0f;
        tools.x2 = 0;
        tools.y2 = bottomUp ? 0f : 1f;
        tools.cx = 0;
        tools.cy = 0;
        return tools;
    }

    public static final class FeatureGradient {
        private final Matrix matrix = new Matrix();
        private final Shader shader;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public FeatureGradient() {
            shader = new LinearGradient(
                    0, 0, 0, 100,
                    new int[]{
                            Theme.getColor(Theme.key_premiumGradient4),
                            Theme.getColor(Theme.key_premiumGradient3),
                            Theme.getColor(Theme.key_premiumGradient2),
                            Theme.getColor(Theme.key_premiumGradient1),
                            Theme.getColor(Theme.key_premiumGradient0)
                    },
                    new float[]{0f, 0.32f, 0.5f, 0.7f, 1f},
                    Shader.TileMode.CLAMP
            );
            shader.setLocalMatrix(matrix);
            paint.setShader(shader);
        }

        public Paint prepareGradient(int totalGradientHeight, int yOffset) {
            matrix.reset();
            matrix.postScale(1f, totalGradientHeight / 100f, 0, 0);
            matrix.postTranslate(0, -yOffset);
            shader.setLocalMatrix(matrix);
            return paint;
        }
    }
}

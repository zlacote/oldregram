package org.telegram.ui.Components.voip;

import android.app.Dialog;
import android.content.Context;
import android.database.DataSetObserver;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.os.Build;
import android.os.Parcelable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

public class VoipPagerHelper {

    public static class GradientButton extends TextView {
        private final Paint[] gradientPaint;
        private final int[][] pageColors;
        private int currentPage;
        private float pageOffset;

        public GradientButton(Context context, int[][] pageColors) {
            super(context);
            this.pageColors = pageColors;
            gradientPaint = new Paint[pageColors.length];
            for (int a = 0; a < gradientPaint.length; a++) {
                gradientPaint[a] = new Paint(Paint.ANTI_ALIAS_FLAG);
            }
        }

        public void setPageState(int currentPage, float pageOffset) {
            this.currentPage = currentPage;
            this.pageOffset = pageOffset;
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            for (int a = 0; a < gradientPaint.length; a++) {
                int[] colors = pageColors[a];
                Shader gradient;
                if (colors.length > 2) {
                    gradient = new LinearGradient(0, 0, getMeasuredWidth(), 0, new int[]{colors[0], colors[1], colors[2]}, null, Shader.TileMode.CLAMP);
                } else {
                    gradient = new LinearGradient(0, 0, getMeasuredWidth(), 0, new int[]{colors[0], colors[1]}, null, Shader.TileMode.CLAMP);
                }
                gradientPaint[a].setShader(gradient);
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            AndroidUtilities.rectTmp.set(0, 0, getMeasuredWidth(), getMeasuredHeight());
            gradientPaint[currentPage].setAlpha(255);
            canvas.drawRoundRect(AndroidUtilities.rectTmp, AndroidUtilities.dp(6), AndroidUtilities.dp(6), gradientPaint[currentPage]);
            if (pageOffset > 0 && currentPage + 1 < gradientPaint.length) {
                gradientPaint[currentPage + 1].setAlpha((int) (255 * pageOffset));
                canvas.drawRoundRect(AndroidUtilities.rectTmp, AndroidUtilities.dp(6), AndroidUtilities.dp(6), gradientPaint[currentPage + 1]);
            }
            super.onDraw(canvas);
        }
    }

    public static class TitlesView extends LinearLayout {
        private final TextView[] titles;

        public TitlesView(Context context, String[] titleTexts, ViewPager viewPager) {
            super(context);
            titles = new TextView[titleTexts.length];
            for (int a = 0; a < titles.length; a++) {
                titles[a] = new TextView(context);
                titles[a].setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
                titles[a].setTextColor(0xffffffff);
                titles[a].setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
                titles[a].setPadding(AndroidUtilities.dp(10), 0, AndroidUtilities.dp(10), 0);
                titles[a].setGravity(Gravity.CENTER_VERTICAL);
                titles[a].setSingleLine(true);
                titles[a].setText(titleTexts[a]);
                addView(titles[a], LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.MATCH_PARENT));
                int num = a;
                titles[a].setOnClickListener(view -> viewPager.setCurrentItem(num, true));
            }
        }

        public int getCount() {
            return titles.length;
        }

        public void updateTitlesLayout(int containerWidth, int currentPage, float pageOffset) {
            View current = titles[currentPage];
            View next = currentPage < titles.length - 1 ? titles[currentPage + 1] : null;
            float currentCx = current.getLeft() + current.getMeasuredWidth() / 2;
            float tx = containerWidth / 2 - currentCx;
            if (next != null) {
                float nextCx = next.getLeft() + next.getMeasuredWidth() / 2;
                tx -= (nextCx - currentCx) * pageOffset;
            }
            for (int a = 0; a < titles.length; a++) {
                float alpha;
                float scale;
                if (a < currentPage || a > currentPage + 1) {
                    alpha = 0.7f;
                    scale = 0.9f;
                } else if (a == currentPage) {
                    alpha = 1.0f - 0.3f * pageOffset;
                    scale = 1.0f - 0.1f * pageOffset;
                } else {
                    alpha = 0.7f + 0.3f * pageOffset;
                    scale = 0.9f + 0.1f * pageOffset;
                }
                titles[a].setAlpha(alpha);
                titles[a].setScaleX(scale);
                titles[a].setScaleY(scale);
            }
            setTranslationX(tx);
        }
    }

    public static abstract class BasePagerAdapter extends PagerAdapter {
        protected abstract View createPageView(ViewGroup container, int position);

        @Override
        public Object instantiateItem(ViewGroup container, int position) {
            View view = createPageView(container, position);
            if (view.getParent() != null) {
                ViewGroup parent = (ViewGroup) view.getParent();
                parent.removeView(view);
            }
            container.addView(view, 0);
            return view;
        }

        @Override
        public void destroyItem(ViewGroup container, int position, Object object) {
            container.removeView((View) object);
        }

        @Override
        public void setPrimaryItem(ViewGroup container, int position, Object object) {
            super.setPrimaryItem(container, position, object);
        }

        @Override
        public boolean isViewFromObject(View view, Object object) {
            return view.equals(object);
        }

        @Override
        public void restoreState(Parcelable arg0, ClassLoader arg1) {
        }

        @Override
        public Parcelable saveState() {
            return null;
        }

        @Override
        public void unregisterDataSetObserver(DataSetObserver observer) {
            if (observer != null) {
                super.unregisterDataSetObserver(observer);
            }
        }
    }

    public static void stylePositiveButton(TextView positiveButton, CharSequence text) {
        positiveButton.setMinWidth(AndroidUtilities.dp(64));
        positiveButton.setTag(Dialog.BUTTON_POSITIVE);
        positiveButton.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        positiveButton.setTextColor(Theme.getColor(Theme.key_voipgroup_nameText));
        positiveButton.setGravity(Gravity.CENTER);
        positiveButton.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        positiveButton.setText(text);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            positiveButton.setForeground(Theme.createSimpleSelectorRoundRectDrawable(AndroidUtilities.dp(6), 0, ColorUtils.setAlphaComponent(Theme.getColor(Theme.key_voipgroup_nameText), (int) (255 * 0.3f))));
        }
        positiveButton.setPadding(0, AndroidUtilities.dp(12), 0, AndroidUtilities.dp(12));
    }

    public static void setHorizontalMargins(View view, int marginDp) {
        ViewGroup.MarginLayoutParams marginLayoutParams = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        marginLayoutParams.leftMargin = marginLayoutParams.rightMargin = AndroidUtilities.dp(marginDp);
    }
}

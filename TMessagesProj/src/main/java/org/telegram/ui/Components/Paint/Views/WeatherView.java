package org.telegram.ui.Components.Paint.Views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.view.Gravity;
import android.view.ViewGroup;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RectOld;
import org.telegram.ui.Stories.recorder.Weather;

public class WeatherView extends EntityView {

    public final LocationMarker marker;

    private boolean hasColor;
    private int currentColor;
    private int currentType;

    public Weather.State weather;

    @Override
    protected float getStickyPaddingLeft() {
        return marker.padx;
    }

    @Override
    protected float getStickyPaddingTop() {
        return marker.pady;
    }

    @Override
    protected float getStickyPaddingRight() {
        return marker.padx;
    }

    @Override
    protected float getStickyPaddingBottom() {
        return marker.pady;
    }

    public WeatherView(Context context, PointF position, int currentAccount, Weather.State weather, float density, int maxWidth) {
        super(context, position);

        marker = new LocationMarker(context, LocationMarker.VARIANT_WEATHER, density, 0);
        marker.setMaxWidth(maxWidth);
        marker.setType(0, currentColor);
        setWeather(currentAccount, weather);
        addView(marker, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP));

        setClipChildren(false);
        setClipToPadding(false);

        updatePosition();
    }

    public void setWeather(int currentAccount, Weather.State weather) {
        this.weather = weather;

        String countryCodeEmoji = weather.getEmoji();
        String title = weather.getTemperature();
        marker.setCodeEmoji(currentAccount, countryCodeEmoji);
        marker.setText(title);

        updateSelectionView();
    }

    public void setMaxWidth(int maxWidth) {
        marker.setMaxWidth(maxWidth);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        updatePosition();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        updatePosition();
    }

    public void setColor(int color) {
        hasColor = true;
        currentColor = color;
    }

    public boolean hasColor() {
        return hasColor;
    }

    public void setType(int type) {
        marker.setType(currentType = type, currentColor);
    }

    public int getTypesCount() {
        return marker.getTypesCount() - (hasColor ? 0 : 1);
    }

    public int getColor() {
        return currentColor;
    }

    @Override
    public void setIsVideo(boolean isVideo) {
        marker.setIsVideo(true);
    }

    public int getType() {
        return currentType;
    }

    @Override
    protected float getMaxScale() {
        return 1.5f;
    }

    @Override
    public RectOld getSelectionBounds() {
        return getDefaultSelectionBounds(64);
    }

    protected TextViewSelectionView createSelectionView() {
        return new TextViewSelectionView(getContext());
    }

    public class TextViewSelectionView extends SelectionView {

        private final Paint clearPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public TextViewSelectionView(Context context) {
            super(context);
            clearPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        }

        @Override
        protected int pointInsideHandle(float x, float y) {
            return pointInsideRectHandle(x, y, false);
        }

        private final Path path = new Path();

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            drawRectSelection(canvas, path, clearPaint);
        }
    }
}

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
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stories;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RectOld;

public class LocationView extends EntityView {

    public final LocationMarker marker;

    private boolean hasColor;
    private int currentColor;
    private int currentType;

    public TLRPC.MessageMedia location;
    public TL_stories.MediaArea mediaArea;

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

    private static String deg(double deg) {
        String s = "";

        deg = Math.abs(deg);

        double p = Math.floor(deg);
        s += (int) p + "°";
        deg -= p;

        p = Math.floor(deg * 60);
        s += (p <= 0 ? "0" : "") + (p < 10 ? "0" : "") + (int) p + "'";
        deg = Math.floor(p);

        p = Math.floor(deg * 60);
        s += (p <= 0 ? "0" : "") + (p < 10 ? "0" : "") + (int) p + "\"";

        return s;
    }

    public static String geo(double Lat, double Long) {
        return deg(Lat) + (Lat > 0 ? "N" : "S") + " " + deg(Long) + (Long > 0 ? "E" : "W");
    }

    public LocationView(Context context, PointF position, int currentAccount, TLRPC.MessageMedia location, TL_stories.MediaArea mediaArea, float density, int maxWidth) {
        super(context, position);

        marker = new LocationMarker(context, LocationMarker.VARIANT_LOCATION, density, 0);
        marker.setMaxWidth(maxWidth);
        setLocation(currentAccount, location, mediaArea);
        marker.setType(0, currentColor);
        addView(marker, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP));

        setClipChildren(false);
        setClipToPadding(false);

        updatePosition();
    }

    public void setLocation(int currentAccount, TLRPC.MessageMedia location, TL_stories.MediaArea area) {
        this.location = location;
        this.mediaArea = area;

        String countryCodeEmoji = null;
        String title;
        if (location instanceof TLRPC.TL_messageMediaGeo) {
            title = geo(location.geo.lat, location.geo._long);
        } else if (location instanceof TLRPC.TL_messageMediaVenue) {
            title = location.title.toUpperCase();
            countryCodeEmoji = ((TLRPC.TL_messageMediaVenue) location).emoji;
        } else {
            title = "";
        }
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

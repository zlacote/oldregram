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
import org.telegram.tgnet.tl.TL_stories;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RectOld;

public class LinkView extends EntityView {

    public final LinkPreview marker;
    private int currentColor;
    private int currentType;
    private boolean hasColor;

    public LinkPreview.WebPagePreview link;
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

    public LinkView(Context context, PointF position, int currentAccount, LinkPreview.WebPagePreview link, TL_stories.MediaArea mediaArea, float density, int maxWidth, int type) {
        super(context, position);

        marker = new LinkPreview(context, density);
        marker.setMaxWidth(maxWidth);
        setLink(currentAccount, link, mediaArea);
        marker.setType(currentType = type, currentColor);
        addView(marker, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP));

        setClipChildren(false);
        setClipToPadding(false);

        updatePosition();
    }

    public void setLink(int currentAccount, LinkPreview.WebPagePreview link, TL_stories.MediaArea area) {
        this.link = link;
        this.mediaArea = area;
        marker.set(currentAccount, link);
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

    public void setType(int type) {
        marker.setType(currentType = type, currentColor);
    }


    public void setColor(int color) {
        hasColor = true;
        currentColor = color;
    }

    public boolean hasColor() {
        return hasColor;
    }

    public int getColor() {
        return currentColor;
    }

    public int getType() {
        return currentType;
    }

    public int getNextType() {
        int nextType = currentType + 1;
        if (nextType == 4) {
            return hasColor ? 0 : 1;
        }
        return nextType;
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

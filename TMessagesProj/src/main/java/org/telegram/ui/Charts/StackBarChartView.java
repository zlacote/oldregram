package org.telegram.ui.Charts;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.SegmentTree;
import org.telegram.ui.Charts.data.ChartData;
import org.telegram.ui.Charts.data.StackBarChartData;
import org.telegram.ui.Charts.view_data.LineViewData;
import org.telegram.ui.Charts.view_data.StackBarViewData;

public class StackBarChartView extends BaseChartView<StackBarChartData, StackBarViewData> {

    private int[] yMaxPoints;

    public StackBarChartView(Context context) {
        super(context);
        superDraw = true;
        useAlphaSignature = true;
    }

    @Override
    public StackBarViewData createLineViewData(ChartData.Line line) {
        return new StackBarViewData(line);
    }

    @Override
    protected void drawChart(Canvas canvas) {
        if (chartData == null) return;
        float fullWidth = getChartFullWidth();
        float offset = getPickerOffset(fullWidth);

        float p;
        float lineWidth;
        if (chartData.xPercentage.length < 2) {
            p = 1f;
            lineWidth = 1f;
        } else {
            p = chartData.xPercentage[1] * fullWidth;
            lineWidth = chartData.xPercentage[1] * (fullWidth - p);
        }
        int additionalPoints = (int) (HORIZONTAL_PADDING / p) + 1;
        int localStart = Math.max(0, startXIndex - additionalPoints - 2);
        int localEnd = Math.min(chartData.xPercentage.length - 1, endXIndex + additionalPoints + 2);

        for (int k = 0; k < lines.size(); k++) {
            LineViewData line = lines.get(k);
            line.linesPathBottomSize = 0;
        }

        float transitionAlpha = getChartTransitionAlpha();
        canvas.save();
        if (transitionMode == TRANSITION_MODE_PARENT) {
            postTransition = true;
            selectionA = 0f;

            canvas.scale(
                    1 + 2 * transitionParams.progress, 1f,
                    transitionParams.pX, transitionParams.pY
            );

        } else if (transitionMode == TRANSITION_MODE_CHILD) {
            canvas.scale(
                    transitionParams.progress, 1f,
                    transitionParams.pX, transitionParams.pY
            );
        }

        boolean selected = selectedIndex >= 0 && legendShowing;
        int chartBottomY = getMeasuredHeight() - chartBottom;
        int chartHeight = chartBottomY - SIGNATURE_TEXT_HEIGHT;

        for (int i = localStart; i <= localEnd; i++) {
            float stackOffset = 0;
            if (selectedIndex == i && selected) continue;
            for (int k = 0; k < lines.size(); k++) {
                LineViewData line = lines.get(k);
                if (!line.enabled && line.alpha == 0) continue;


                int[] y = line.line.y;


                float xPoint = p / 2 + chartData.xPercentage[i] * (fullWidth - p) - offset;
                float height = ((float) y[i] / currentMaxHeight) * chartHeight * line.alpha;
                float yPoint = chartBottomY - height;

                line.linesPath[line.linesPathBottomSize++] = xPoint;
                line.linesPath[line.linesPathBottomSize++] = yPoint - stackOffset;

                line.linesPath[line.linesPathBottomSize++] = xPoint;
                line.linesPath[line.linesPathBottomSize++] = chartBottomY - stackOffset;

                stackOffset += height;
            }
        }

        for (int k = 0; k < lines.size(); k++) {
            StackBarViewData line = lines.get(k);

            Paint paint = selected || postTransition ? line.unselectedPaint : line.paint;
            if (selected) {
                line.unselectedPaint.setColor(ColorUtils.blendARGB(line.lineColor, line.blendColor, selectionA));
            }

            if (postTransition) {
                line.unselectedPaint.setColor(ColorUtils.blendARGB(line.lineColor, line.blendColor, 1f));
            }

            paint.setAlpha((int) (255 * transitionAlpha));
            paint.setStrokeWidth(lineWidth);
            canvas.drawLines(line.linesPath, 0, line.linesPathBottomSize, paint);
        }

        if (selected) {
            float stackOffset = 0;
            for (int k = 0; k < lines.size(); k++) {
                LineViewData line = lines.get(k);
                if (!line.enabled && line.alpha == 0) continue;


                int[] y = line.line.y;


                float xPoint = p / 2 + chartData.xPercentage[selectedIndex] * (fullWidth - p) - offset;
                float height = ((float) y[selectedIndex] / currentMaxHeight) * chartHeight * line.alpha;
                float yPoint = chartBottomY - height;

                line.paint.setStrokeWidth(lineWidth);
                line.paint.setAlpha((int) (255 * transitionAlpha));
                canvas.drawLine(xPoint, yPoint - stackOffset,
                        xPoint, chartBottomY - stackOffset, line.paint);

                stackOffset += height;
            }
        }
        canvas.restore();

    }

    @Override
    protected float getSelectionX(int x, float offset) {
        float p;
        if (chartData.xPercentage.length < 2) {
            p = 1f;
        } else {
            p = chartData.xPercentage[1] * chartFullWidth;
        }
        return (offset + x) / (chartFullWidth - p);
    }

    @Override
    protected void adjustSelectionIndex(float xP) {
    }

    @Override
    protected boolean clampSelectionOutOfRange() {
        return false;
    }

    @Override
    protected void drawPickerChart(Canvas canvas) {
        if (chartData != null) {

            int n = chartData.xPercentage.length;
            int nl = lines.size();
            for (int k = 0; k < lines.size(); k++) {
                LineViewData line = lines.get(k);
                line.linesPathBottomSize = 0;
            }

            int step = Math.max(1, Math.round(n / 200f));

            if (yMaxPoints == null || yMaxPoints.length < nl) {
                yMaxPoints = new int[nl];
            }

            for (int i = 0; i < n; i++) {
                float stackOffset = 0;
                float xPoint = chartData.xPercentage[i] * pickerWidth;

                for (int k = 0; k < nl; k++) {
                    LineViewData line = lines.get(k);
                    if (!line.enabled && line.alpha == 0) continue;
                    int y = line.line.y[i];
                    if (y > yMaxPoints[k]) yMaxPoints[k] = y;
                }

                if (i % step == 0) {
                    for (int k = 0; k < nl; k++) {
                        LineViewData line = lines.get(k);
                        if (!line.enabled && line.alpha == 0) continue;

                        float h = ANIMATE_PICKER_SIZES ? pickerMaxHeight : chartData.maxValue;
                        float yPercentage = (float) yMaxPoints[k] / h * line.alpha;
                        float yPoint = (yPercentage) * (pikerHeight);


                        line.linesPath[line.linesPathBottomSize++] = xPoint;
                        line.linesPath[line.linesPathBottomSize++] = pikerHeight - yPoint - stackOffset;

                        line.linesPath[line.linesPathBottomSize++] = xPoint;
                        line.linesPath[line.linesPathBottomSize++] = pikerHeight - stackOffset;

                        stackOffset += yPoint;

                        yMaxPoints[k] = 0;
                    }
                }
            }

            float p;
            if (chartData.xPercentage.length < 2) {
                p = 1f;
            } else {
                p = chartData.xPercentage[1] * pickerWidth;
            }

            for (int k = 0; k < nl; k++) {
                LineViewData line = lines.get(k);
                line.paint.setStrokeWidth(p * step);
                line.paint.setAlpha(255);
                canvas.drawLines(line.linesPath, 0, line.linesPathBottomSize, line.paint);
            }
        }
    }

    public void onCheckChanged() {
        int n = chartData.lines.get(0).y.length;
        int k = chartData.lines.size();

        chartData.ySum = new int[n];
        for (int i = 0; i < n; i++) {
            chartData.ySum[i] = 0;
            for (int j = 0; j < k; j++) {
                if (lines.get(j).enabled) chartData.ySum[i] += chartData.lines.get(j).y[i];
            }
        }

        chartData.ySumSegmentTree = new SegmentTree(chartData.ySum);
        super.onCheckChanged();
    }

    @Override
    protected void drawSelection(Canvas canvas) {

    }

    public int findMaxValue(int startXIndex, int endXIndex) {
        return chartData.findMax(startXIndex, endXIndex);
    }


    private int getMaxStackedHeight() {
        int max = 0;
        int n = chartData.x.length;
        int nl = lines.size();
        for (int i = 0; i < n; i++) {
            int h = 0;
            for (int k = 0; k < nl; k++) {
                StackBarViewData l = lines.get(k);
                if (l.enabled) h += l.line.y[i];
            }
            if (h > max) max = h;
        }
        return max;
    }

    @Override
    protected void updatePickerMinMaxHeight() {
        if (!ANIMATE_PICKER_SIZES) return;
        animatePickerMaxHeight(getMaxStackedHeight());
    }

    @Override
    protected void initPickerMaxHeight() {
        super.initPickerMaxHeight();
        pickerMaxHeight = getMaxStackedHeight();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        tick();
        drawChart(canvas);
        drawBottomLine(canvas);
        tmpN = horizontalLines.size();
        for (tmpI = 0; tmpI < tmpN; tmpI++) {
            drawHorizontalLines(canvas, horizontalLines.get(tmpI));
            drawSignaturesToHorizontalLines(canvas, horizontalLines.get(tmpI));
        }
        drawBottomSignature(canvas);
        drawPicker(canvas);
        drawSelection(canvas);

        super.onDraw(canvas);
    }

    protected float getMinDistance() {
        return 0.1f;
    }
}

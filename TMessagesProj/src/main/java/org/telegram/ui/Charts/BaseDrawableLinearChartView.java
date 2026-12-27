package org.telegram.ui.Charts;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;

import org.telegram.ui.Charts.data.ChartData;
import org.telegram.ui.Charts.view_data.ChartHorizontalLinesData;
import org.telegram.ui.Charts.view_data.LineViewData;

public abstract class BaseDrawableLinearChartView<T extends ChartData> extends BaseLinearChartView<T> {

    public BaseDrawableLinearChartView(Context context) {
        super(context);
    }

    /**
     * Returns the plotted value of a line point, applying any per-line scaling.
     */
    protected float getLineY(int lineIndex, int value) {
        return value;
    }

    /**
     * Value used as x-percentage step when the chart has fewer than two points.
     */
    protected float getSinglePointStep() {
        return 1f;
    }

    protected boolean shouldScaleYInChildTransition() {
        return true;
    }

    protected boolean usesPickerMinHeight() {
        return true;
    }

    /**
     * Factor passed to {@link ChartHorizontalLinesData} for the secondary signature column.
     * Zero means no secondary column.
     */
    protected float getHorizontalLinesK() {
        return 0f;
    }

    protected float getChartTransitionAlpha() {
        if (transitionMode == TRANSITION_MODE_PARENT) {
            return 1f - transitionParams.progress;
        } else if (transitionMode == TRANSITION_MODE_CHILD) {
            return transitionParams.progress;
        } else if (transitionMode == TRANSITION_MODE_ALPHA_ENTER) {
            return transitionParams.progress;
        }
        return 1f;
    }

    @Override
    protected void drawChart(Canvas canvas) {
        if (chartData == null) return;

        float fullWidth = (chartWidth / (pickerDelegate.pickerEnd - pickerDelegate.pickerStart));
        float offset = fullWidth * pickerDelegate.pickerStart - HORIZONTAL_PADDING;

        int saveCount = canvas.save();
        float transitionAlpha = 1f;
        if (transitionMode == TRANSITION_MODE_PARENT) {
            transitionAlpha = transitionParams.progress > 0.5f ? 0 : 1f - transitionParams.progress * 2f;
            canvas.scale(
                    1 + 2 * transitionParams.progress, 1f,
                    transitionParams.pX, transitionParams.pY
            );
        } else if (transitionMode == TRANSITION_MODE_CHILD) {
            transitionAlpha = transitionParams.progress < 0.3f ? 0 : transitionParams.progress;
            canvas.save();
            canvas.scale(
                    transitionParams.progress,
                    shouldScaleYInChildTransition() ? transitionParams.progress : 1f,
                    transitionParams.pX, transitionParams.pY
            );
        } else if (transitionMode == TRANSITION_MODE_ALPHA_ENTER) {
            transitionAlpha = transitionParams.progress;
        }

        int n = lines.size();
        for (int k = 0; k < n; k++) {
            LineViewData line = lines.get(k);
            if (!line.enabled && line.alpha == 0) continue;

            int j = 0;
            int[] y = line.line.y;

            line.chartPath.reset();
            boolean first = true;

            float p;
            if (chartData.xPercentage.length < 2) {
                p = getSinglePointStep();
            } else {
                p = chartData.xPercentage[1] * fullWidth;
            }
            int additionalPoints = (int) (HORIZONTAL_PADDING / p) + 1;

            int localStart = Math.max(0, startXIndex - additionalPoints);
            int localEnd = Math.min(chartData.xPercentage.length - 1, endXIndex + additionalPoints);
            for (int i = localStart; i <= localEnd; i++) {
                if (y[i] < 0) continue;
                float xPoint = chartData.xPercentage[i] * fullWidth - offset;
                float yPercentage = (getLineY(k, y[i]) - currentMinHeight) / (currentMaxHeight - currentMinHeight);
                float padding = line.paint.getStrokeWidth() / 2f;
                float yPoint = getMeasuredHeight() - chartBottom - padding - yPercentage * (getMeasuredHeight() - chartBottom - SIGNATURE_TEXT_HEIGHT - padding);

                if (USE_LINES) {
                    if (j == 0) {
                        line.linesPath[j++] = xPoint;
                        line.linesPath[j++] = yPoint;
                    } else {
                        line.linesPath[j++] = xPoint;
                        line.linesPath[j++] = yPoint;
                        line.linesPath[j++] = xPoint;
                        line.linesPath[j++] = yPoint;
                    }
                } else {
                    if (first) {
                        first = false;
                        line.chartPath.moveTo(xPoint, yPoint);
                    } else {
                        line.chartPath.lineTo(xPoint, yPoint);
                    }
                }
            }

            line.paint.setAlpha((int) (255 * line.alpha * transitionAlpha));
            if (endXIndex - startXIndex > 100) {
                line.paint.setStrokeCap(Paint.Cap.SQUARE);
            } else {
                line.paint.setStrokeCap(Paint.Cap.ROUND);
            }
            if (!USE_LINES) {
                canvas.drawPath(line.chartPath, line.paint);
            } else {
                canvas.drawLines(line.linesPath, 0, j, line.paint);
            }
        }
        canvas.restoreToCount(saveCount);
    }

    @Override
    protected void drawSelection(Canvas canvas) {
        if (selectedIndex < 0 || !legendShowing || chartData == null) return;
        if (selectedIndex >= chartData.xPercentage.length) return;

        int alpha = (int) (chartActiveLineAlpha * selectionA);

        float fullWidth = (chartWidth / (pickerDelegate.pickerEnd - pickerDelegate.pickerStart));
        float offset = fullWidth * pickerDelegate.pickerStart - HORIZONTAL_PADDING;
        float xPoint = chartData.xPercentage[selectedIndex] * fullWidth - offset;

        selectedLinePaint.setAlpha(alpha);
        canvas.drawLine(xPoint, 0, xPoint, chartArea.bottom, selectedLinePaint);

        if (drawPointOnSelection) {
            tmpN = lines.size();
            for (tmpI = 0; tmpI < tmpN; tmpI++) {
                LineViewData line = lines.get(tmpI);
                if (!line.enabled && line.alpha == 0) continue;
                float yPercentage = (getLineY(tmpI, line.line.y[selectedIndex]) - currentMinHeight) / (currentMaxHeight - currentMinHeight);
                float yPoint = getMeasuredHeight() - chartBottom - yPercentage * (getMeasuredHeight() - chartBottom - SIGNATURE_TEXT_HEIGHT);

                line.selectionPaint.setAlpha((int) (255 * line.alpha * selectionA));
                selectionBackgroundPaint.setAlpha((int) (255 * line.alpha * selectionA));

                canvas.drawPoint(xPoint, yPoint, line.selectionPaint);
                canvas.drawPoint(xPoint, yPoint, selectionBackgroundPaint);
            }
        }
    }

    @Override
    protected float getPickerY(int lineIndex, int value, int bottom, int top) {
        float h = ANIMATE_PICKER_SIZES ? pickerMaxHeight : chartData.maxValue;
        float lineValue = getLineY(lineIndex, value);
        if (usesPickerMinHeight()) {
            float hMin = ANIMATE_PICKER_SIZES ? pickerMinHeight : chartData.minValue;
            float yPercentage = (lineValue - hMin) / (h - hMin);
            return (1f - yPercentage) * pikerHeight;
        }
        float yPercentage = lineValue / h;
        return (1f - yPercentage) * (bottom - top);
    }

    @Override
    public int findMaxValue(int startXIndex, int endXIndex) {
        if (lines.isEmpty()) {
            return 0;
        }
        int max = 0;
        int n = lines.size();
        for (int i = 0; i < n; i++) {
            if (!lines.get(i).enabled) continue;
            int localMax = (int) getLineY(i, chartData.lines.get(i).segmentTree.rMaxQ(startXIndex, endXIndex));
            if (localMax > max) max = localMax;
        }
        return max;
    }

    @Override
    public int findMinValue(int startXIndex, int endXIndex) {
        if (lines.isEmpty()) {
            return 0;
        }
        int min = Integer.MAX_VALUE;
        int n = lines.size();
        for (int i = 0; i < n; i++) {
            if (!lines.get(i).enabled) continue;
            int localMin = (int) getLineY(i, chartData.lines.get(i).segmentTree.rMinQ(startXIndex, endXIndex));
            if (localMin < min) min = localMin;
        }
        return min;
    }

    @Override
    protected ChartHorizontalLinesData createHorizontalLinesData(int newMaxHeight, int newMinHeight) {
        return new ChartHorizontalLinesData(newMaxHeight, newMinHeight, useMinHeight, getHorizontalLinesK());
    }
}

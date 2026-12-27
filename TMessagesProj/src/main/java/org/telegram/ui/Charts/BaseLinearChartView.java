package org.telegram.ui.Charts;

import android.content.Context;
import android.graphics.Canvas;

import org.telegram.ui.Charts.data.ChartData;
import org.telegram.ui.Charts.view_data.LineViewData;

public abstract class BaseLinearChartView<T extends ChartData> extends BaseChartView<T, LineViewData> {

    public BaseLinearChartView(Context context) {
        super(context);
    }

    @Override
    protected void init() {
        useMinHeight = true;
        super.init();
    }

    @Override
    protected void drawPickerChart(Canvas canvas) {
        int bottom = getMeasuredHeight() - PICKER_PADDING;
        int top = getMeasuredHeight() - pikerHeight - PICKER_PADDING;

        int nl = lines.size();
        if (chartData != null) {
            for (int k = 0; k < nl; k++) {
                LineViewData line = lines.get(k);
                if (!line.enabled && line.alpha == 0) continue;

                line.bottomLinePath.reset();

                int n = chartData.xPercentage.length;
                int j = 0;

                int[] y = line.line.y;

                line.chartPath.reset();
                for (int i = 0; i < n; i++) {
                    if (y[i] < 0) continue;

                    float xPoint = chartData.xPercentage[i] * pickerWidth;
                    float yPoint = getPickerY(k, y[i], bottom, top);

                    if (USE_LINES) {
                        if (j == 0) {
                            line.linesPathBottom[j++] = xPoint;
                            line.linesPathBottom[j++] = yPoint;
                        } else {
                            line.linesPathBottom[j++] = xPoint;
                            line.linesPathBottom[j++] = yPoint;
                            line.linesPathBottom[j++] = xPoint;
                            line.linesPathBottom[j++] = yPoint;
                        }
                    } else {
                        if (i == 0) {
                            line.bottomLinePath.moveTo(xPoint, yPoint);
                        } else {
                            line.bottomLinePath.lineTo(xPoint, yPoint);
                        }
                    }
                }

                line.linesPathBottomSize = j;

                if (!line.enabled && line.alpha == 0) continue;
                line.bottomLinePaint.setAlpha((int) (255 * line.alpha));
                if (USE_LINES)
                    canvas.drawLines(line.linesPathBottom, 0, line.linesPathBottomSize, line.bottomLinePaint);
                else
                    canvas.drawPath(line.bottomLinePath, line.bottomLinePaint);
            }
        }
    }

    protected float getPickerY(int lineIndex, int value, int bottom, int top) {
        float h = ANIMATE_PICKER_SIZES ? pickerMaxHeight : chartData.maxValue;
        float hMin = ANIMATE_PICKER_SIZES ? pickerMinHeight : chartData.minValue;
        float yPercentage = (value - hMin) / (h - hMin);
        return (1f - yPercentage) * pikerHeight;
    }

    @Override
    public LineViewData createLineViewData(ChartData.Line line) {
        return new LineViewData(line);
    }
}

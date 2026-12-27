package org.telegram.ui.Charts;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;

import org.telegram.ui.Charts.data.ChartData;
import org.telegram.ui.Charts.view_data.LineViewData;

public class LinearChartView extends BaseLinearChartView<ChartData> {
    public LinearChartView(Context context) {
        super(context);
    }

    @Override
    protected void drawChart(Canvas canvas) {
        if (chartData != null) {
            float fullWidth = (chartWidth / (pickerDelegate.pickerEnd - pickerDelegate.pickerStart));
            float offset = fullWidth * (pickerDelegate.pickerStart) - HORIZONTAL_PADDING;


            for (int k = 0; k < lines.size(); k++) {
                LineViewData line = lines.get(k);
                if (!line.enabled && line.alpha == 0) continue;

                int j = 0;

                float p;
                if (chartData.xPercentage.length < 2) {
                    p = 0f;
                } else {
                    p = chartData.xPercentage[1] * fullWidth;
                }
                int[] y = line.line.y;
                int additionalPoints = (int) (HORIZONTAL_PADDING / p) + 1;

                line.chartPath.reset();
                boolean first = true;

                int localStart = Math.max(0, startXIndex - additionalPoints);
                int localEnd = Math.min(chartData.xPercentage.length - 1, endXIndex + additionalPoints);
                for (int i = localStart; i <= localEnd; i++) {
                    if (y[i] < 0) continue;
                    float xPoint = chartData.xPercentage[i] * fullWidth - offset;
                    float yPercentage = ((float) y[i] - currentMinHeight) / (currentMaxHeight - currentMinHeight);
                    float padding = line.paint.getStrokeWidth() / 2f;
                    float yPoint = getMeasuredHeight() - chartBottom - padding - (yPercentage) * (getMeasuredHeight() - chartBottom - SIGNATURE_TEXT_HEIGHT - padding);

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

                canvas.save();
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
                            transitionParams.progress, transitionParams.needScaleY ? transitionParams.progress : 1f,
                            transitionParams.pX, transitionParams.pY
                    );
                } else if (transitionMode == TRANSITION_MODE_ALPHA_ENTER) {
                    transitionAlpha = transitionParams.progress;
                }
                line.paint.setAlpha((int) (255 * line.alpha * transitionAlpha));
                if(endXIndex - startXIndex > 100){
                    line.paint.setStrokeCap(Paint.Cap.SQUARE);
                } else {
                    line.paint.setStrokeCap(Paint.Cap.ROUND);
                }
                if (!USE_LINES) canvas.drawPath(line.chartPath, line.paint);
                else canvas.drawLines(line.linesPath, 0, j, line.paint);

                canvas.restore();
            }
        }
    }

}

package org.telegram.ui.Charts;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Charts.data.DoubleLinearChartData;
import org.telegram.ui.Charts.view_data.ChartHorizontalLinesData;
import org.telegram.ui.Charts.view_data.LineViewData;

public class DoubleLinearChartView extends BaseDrawableLinearChartView<DoubleLinearChartData> {

    public DoubleLinearChartView(Context context) {
        super(context);
    }

    @Override
    protected float getLineY(int lineIndex, int value) {
        return value * chartData.linesK[lineIndex];
    }

    @Override
    protected boolean usesPickerMinHeight() {
        return false;
    }

    @Override
    protected float getHorizontalLinesK() {
        if (chartData.linesK.length < 2) {
            return 1;
        }
        int rightIndex = chartData.linesK[0] == 1 ? 1 : 0;
        return chartData.linesK[rightIndex];
    }

    @Override
    protected void drawSignaturesToHorizontalLines(Canvas canvas, ChartHorizontalLinesData a) {
        int n = a.values.length;
        int rightIndex = chartData.linesK[0] == 1 ? 1 : 0;
        int leftIndex = (rightIndex + 1) % 2;

        float additionalOutAlpha = 1f;
        if (n > 2) {
            float v = (a.values[1] - a.values[0]) / (float) (currentMaxHeight - currentMinHeight);
            if (v < 0.1) {
                additionalOutAlpha = v / 0.1f;
            }
        }

        float transitionAlpha = getChartTransitionAlpha();

        linePaint.setAlpha((int) (a.alpha * 0.1f * transitionAlpha));
        int chartHeight = getMeasuredHeight() - chartBottom - SIGNATURE_TEXT_HEIGHT;

        int textOffset = (int) (SIGNATURE_TEXT_HEIGHT - signaturePaint.getTextSize());
        for (int i = 0; i < n; i++) {
            int y = (int) ((getMeasuredHeight() - chartBottom) - chartHeight * ((a.values[i] - currentMinHeight) / (currentMaxHeight - currentMinHeight)));
            if (a.valuesStr != null && lines.size() > 0) {
                if (a.valuesStr2 == null || lines.size() < 2) {
                    signaturePaint.setColor(Theme.getColor(Theme.key_statisticChartSignature));
                    signaturePaint.setAlpha((int) (a.alpha * signaturePaintAlpha * transitionAlpha * additionalOutAlpha));
                } else {
                    signaturePaint.setColor(lines.get(leftIndex).lineColor);
                    signaturePaint.setAlpha((int) (a.alpha * lines.get(leftIndex).alpha * transitionAlpha * additionalOutAlpha));
                }

                canvas.drawText(a.valuesStr[i], HORIZONTAL_PADDING, y - textOffset, signaturePaint);
            }
            if (a.valuesStr2 != null && lines.size() > 1) {
                signaturePaint2.setColor(lines.get(rightIndex).lineColor);
                signaturePaint2.setAlpha((int) (a.alpha * lines.get(rightIndex).alpha * transitionAlpha * additionalOutAlpha));
                canvas.drawText(a.valuesStr2[i], getMeasuredWidth() - HORIZONTAL_PADDING, y - textOffset, signaturePaint2);
            }
        }
    }

    protected void updatePickerMinMaxHeight() {
        if (!ANIMATE_PICKER_SIZES) return;
        if (lines.get(0).enabled) {
            super.updatePickerMinMaxHeight();
            return;
        }

        int max = 0;
        for (LineViewData l : lines) {
            if (l.enabled && l.line.maxValue > max) max = l.line.maxValue;
        }
        if (lines.size() > 1) {
            max = (int) (max * chartData.linesK[1]);
        }

        if (max > 0 && max != animatedToPickerMaxHeight) {
            animatedToPickerMaxHeight = max;
            if (pickerAnimator != null) pickerAnimator.cancel();

            pickerAnimator = createAnimator(pickerMaxHeight, animatedToPickerMaxHeight, new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    pickerMaxHeight = (float) animation.getAnimatedValue();
                    invalidatePickerChart = true;
                    invalidate();
                }
            });
            pickerAnimator.start();
        }
    }
}

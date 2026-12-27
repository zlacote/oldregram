package org.telegram.ui.Charts;

import android.content.Context;

import org.telegram.ui.Charts.data.ChartData;

public class LinearChartView extends BaseDrawableLinearChartView<ChartData> {
    public LinearChartView(Context context) {
        super(context);
    }

    @Override
    protected float getSinglePointStep() {
        return 0f;
    }

    @Override
    protected boolean shouldScaleYInChildTransition() {
        return transitionParams.needScaleY;
    }

}

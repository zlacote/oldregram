package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityEvent;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.viewpager.widget.ViewPager;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.SvgHelper;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.voip.VoipPagerHelper;

public class GroupCallRecordAlert extends BottomSheet {

    private ViewPager viewPager;
    private VoipPagerHelper.GradientButton positiveButton;
    private VoipPagerHelper.TitlesView titlesLayout;

    private float pageOffset;
    private int currentPage;

    public GroupCallRecordAlert(Context context, TLRPC.Chat chat, boolean hasVideo) {
        super(context, false);

        int color = Theme.getColor(Theme.key_voipgroup_inviteMembersBackground);
        shadowDrawable.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.MULTIPLY));

        containerView = new FrameLayout(context) {

            boolean ignoreLayout;

            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                boolean isLandscape = View.MeasureSpec.getSize(widthMeasureSpec) > View.MeasureSpec.getSize(heightMeasureSpec);
                VoipPagerHelper.setHorizontalMargins(positiveButton, isLandscape ? 80 : 16);
                int width = MeasureSpec.getSize(widthMeasureSpec);
                int padding = (width - AndroidUtilities.dp(200)) / 2;
                viewPager.setPadding(padding, 0, padding, 0);
                super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(370), MeasureSpec.EXACTLY));
                measureChildWithMargins(titlesLayout, View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED), 0, View.MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(64), View.MeasureSpec.EXACTLY), 0);
            }

            @Override
            protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
                super.onLayout(changed, left, top, right, bottom);
                updateTitlesLayout();
            }

            @Override
            public void requestLayout() {
                if (ignoreLayout) {
                    return;
                }
                super.requestLayout();
            }
        };
        containerView.setWillNotDraw(false);
        containerView.setClipChildren(false);
        containerView.setBackgroundDrawable(shadowDrawable);
        containerView.setPadding(backgroundPaddingLeft, 0, backgroundPaddingLeft, 0);

        TextView titleTextView = new TextView(getContext());
        if (ChatObject.isChannelOrGiga(chat)) {
            titleTextView.setText(LocaleController.getString("VoipChannelRecordVoiceChat", R.string.VoipChannelRecordVoiceChat));
        } else {
            titleTextView.setText(LocaleController.getString("VoipRecordVoiceChat", R.string.VoipRecordVoiceChat));
        }
        titleTextView.setTextColor(0xffffffff);
        titleTextView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);
        titleTextView.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        titleTextView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);
        containerView.addView(titleTextView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP, 24, 29, 24, 0));

        TextView infoTextView = new TextView(getContext());
        infoTextView.setText(LocaleController.getString("VoipRecordVoiceChatInfo", R.string.VoipRecordVoiceChatInfo));
        infoTextView.setTextColor(0xffffffff);
        infoTextView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        infoTextView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);
        containerView.addView(infoTextView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP, 24, 62, 24, 0));

        viewPager = new ViewPager(context);
        viewPager.setClipChildren(false);
        viewPager.setOffscreenPageLimit(4);
        viewPager.setClipToPadding(false);
        AndroidUtilities.setViewPagerEdgeEffectColor(viewPager, 0x7f000000);
        titlesLayout = new VoipPagerHelper.TitlesView(context, new String[]{
                LocaleController.getString("VoipRecordAudio", R.string.VoipRecordAudio),
                LocaleController.getString("VoipRecordPortrait", R.string.VoipRecordPortrait),
                LocaleController.getString("VoipRecordLandscape", R.string.VoipRecordLandscape)
        }, viewPager);
        viewPager.setAdapter(new Adapter());
        viewPager.setPageMargin(0);
        containerView.addView(viewPager, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.CENTER_HORIZONTAL, 0, 100, 0, 130));
        viewPager.addOnPageChangeListener(new ViewPager.OnPageChangeListener() {

            @Override
            public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {
                currentPage = position;
                pageOffset = positionOffset;
                updateTitlesLayout();
            }

            @Override
            public void onPageSelected(int i) {

            }

            @Override
            public void onPageScrollStateChanged(int state) {

            }
        });

        View leftView = new View(getContext());
        leftView.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{color, 0}));
        containerView.addView(leftView, LayoutHelper.createFrame(120, LayoutHelper.MATCH_PARENT, Gravity.LEFT | Gravity.TOP, 0, 100, 0, 130));

        View rightView = new View(getContext());
        rightView.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0, color}));
        containerView.addView(rightView, LayoutHelper.createFrame(120, LayoutHelper.MATCH_PARENT, Gravity.RIGHT | Gravity.TOP, 0, 100, 0, 130));

        positiveButton = new VoipPagerHelper.GradientButton(context, new int[][]{
                {0xff57A4FE, 0xff766EE9},
                {0xff77E55C, 0xff56C7FE},
                {0xff766EE9, 0xffF05459, 0xffE4A756}
        });
        VoipPagerHelper.stylePositiveButton(positiveButton, LocaleController.getString("VoipRecordStart", R.string.VoipRecordStart));
        positiveButton.setOnClickListener(view -> {
            onStartRecord(currentPage);
            dismiss();
        });

        containerView.addView(positiveButton, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 48, Gravity.BOTTOM, 0, 0, 0, 64));

        containerView.addView(titlesLayout, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, 64, Gravity.BOTTOM));
        if (hasVideo) {
            viewPager.setCurrentItem(1);
        }
    }

    private void updateTitlesLayout() {
        titlesLayout.updateTitlesLayout(containerView.getMeasuredWidth(), currentPage, pageOffset);
        positiveButton.setPageState(currentPage, pageOffset);
        positiveButton.invalidate();
    }

    public void onStartRecord(@ChatObject.Call.RecordType int type) {

    }

    private class Adapter extends VoipPagerHelper.BasePagerAdapter {
        @Override
        public int getCount() {
            return titlesLayout.getCount();
        }

        @Override
        protected View createPageView(ViewGroup container, int position) {
            ImageView imageView = new ImageView(getContext()) {
                @Override
                public void onInitializeAccessibilityEvent(AccessibilityEvent event) {
                    super.onInitializeAccessibilityEvent(event);
                    if (event.getEventType() == AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED) {
                        viewPager.setCurrentItem(position, true);
                    }
                }
            };
            imageView.setOnClickListener((e) -> {
                onStartRecord(position);
                dismiss();
            });
            imageView.setFocusable(true);
            imageView.setTag(position);
            imageView.setPadding(AndroidUtilities.dp(18), 0, AndroidUtilities.dp(18), 0);
            imageView.setScaleType(ImageView.ScaleType.FIT_XY);
            imageView.setLayoutParams(new ViewGroup.LayoutParams(AndroidUtilities.dp(200), ViewGroup.LayoutParams.MATCH_PARENT));
            if (position == 0) {
                imageView.setContentDescription(LocaleController.getString("VoipRecordAudio", R.string.VoipRecordAudio));
            } else if (position == 1) {
                imageView.setContentDescription(LocaleController.getString("VoipRecordPortrait", R.string.VoipRecordPortrait));
            } else {
                imageView.setContentDescription(LocaleController.getString("VoipRecordLandscape", R.string.VoipRecordLandscape));
            }
            int res;
            if (position == 0) {
                res = R.raw.record_audio;
            } else if (position == 1) {
                res =  R.raw.record_video_p;
            } else {
                res =  R.raw.record_video_l;
            }
            String svg = RLottieDrawable.readRes(null, res);
            SvgHelper.SvgDrawable drawable = SvgHelper.getDrawable(svg);
            drawable.setAspectFill(false);
            imageView.setImageDrawable(drawable);
            return imageView;
        }
    }
}

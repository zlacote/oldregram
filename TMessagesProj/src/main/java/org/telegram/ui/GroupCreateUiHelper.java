package org.telegram.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.StateListAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Outline;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.ActionMode;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.inputmethod.EditorInfo;
import android.widget.ImageView;
import android.widget.ScrollView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.LocaleController;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeDescription;
import org.telegram.ui.Adapters.SearchAdapterHelper;
import org.telegram.ui.Cells.GroupCreateUserCell;
import org.telegram.ui.Cells.InviteUserCell;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.GroupCreateSpan;
import org.telegram.ui.Components.RecyclerListView;

import com.exteragram.messenger.ExteraConfig;
import com.exteragram.messenger.utils.CanvasUtils;

import java.util.ArrayList;

public class GroupCreateUiHelper {

    private static final ActionMode.Callback NO_ACTION_MODE_CALLBACK = new ActionMode.Callback() {
        @Override
        public boolean onPrepareActionMode(ActionMode mode, Menu menu) {
            return false;
        }

        @Override
        public void onDestroyActionMode(ActionMode mode) {

        }

        @Override
        public boolean onCreateActionMode(ActionMode mode, Menu menu) {
            return false;
        }

        @Override
        public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
            return false;
        }
    };

    public static ActionMode.Callback getNoActionModeCallback() {
        return NO_ACTION_MODE_CALLBACK;
    }

    public static void configureEditText(EditTextBoldCursor editText, int textSize) {
        editText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, textSize);
        editText.setHintColor(Theme.getColor(Theme.key_groupcreate_hintText));
        editText.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        editText.setCursorColor(Theme.getColor(Theme.key_groupcreate_cursor));
        editText.setCursorWidth(1.5f);
        editText.setInputType(InputType.TYPE_TEXT_VARIATION_FILTER | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        editText.setSingleLine(true);
        editText.setBackgroundDrawable(null);
        editText.setVerticalScrollBarEnabled(false);
        editText.setHorizontalScrollBarEnabled(false);
        editText.setTextIsSelectable(false);
        editText.setPadding(0, 0, 0, 0);
        editText.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        editText.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL);
    }

    public static ImageView createFloatingButton(Context context) {
        ImageView floatingButton = new ImageView(context);
        floatingButton.setScaleType(ImageView.ScaleType.CENTER);

        Drawable drawable = CanvasUtils.createFabBackground();
        floatingButton.setBackgroundDrawable(drawable);
        floatingButton.setColorFilter(new PorterDuffColorFilter(Theme.getColor(Theme.key_chats_actionIcon), PorterDuff.Mode.MULTIPLY));
        StateListAnimator animator = new StateListAnimator();
        animator.addState(new int[]{android.R.attr.state_pressed}, ObjectAnimator.ofFloat(floatingButton, "translationZ", AndroidUtilities.dp(2), AndroidUtilities.dp(4)).setDuration(200));
        animator.addState(new int[]{}, ObjectAnimator.ofFloat(floatingButton, "translationZ", AndroidUtilities.dp(4), AndroidUtilities.dp(2)).setDuration(200));
        floatingButton.setStateListAnimator(animator);
        floatingButton.setOutlineProvider(new ViewOutlineProvider() {
            @SuppressLint("NewApi")
            @Override
            public void getOutline(View view, Outline outline) {
                if (ExteraConfig.squareFab) {
                    outline.setRoundRect(0, 0, AndroidUtilities.dp(56), AndroidUtilities.dp(56), AndroidUtilities.dp(16));
                } else {
                    outline.setOval(0, 0, AndroidUtilities.dp(56), AndroidUtilities.dp(56));
                }
            }
        });
        return floatingButton;
    }

    public static long getObjectId(Object object) {
        if (object instanceof TLRPC.User) {
            return ((TLRPC.User) object).id;
        } else if (object instanceof TLRPC.Chat) {
            return -((TLRPC.Chat) object).id;
        }
        return 0;
    }

    public static String[] buildSearchQueries(String search1) {
        String search2 = LocaleController.getInstance().getTranslitString(search1);
        if (search1.equals(search2) || search2.length() == 0) {
            search2 = null;
        }
        String[] search = new String[1 + (search2 != null ? 1 : 0)];
        search[0] = search1;
        if (search2 != null) {
            search[1] = search2;
        }
        return search;
    }

    public static Object bindSearchResult(SearchAdapterHelper searchAdapterHelper, ArrayList<Object> searchResult, ArrayList<CharSequence> searchResultNames, int position, boolean sectionRowBeforeGlobal, CharSequence[] nameAndUsername) {
        int localCount = searchResult.size();
        int globalCount = searchAdapterHelper.getGlobalSearch().size();
        int localServerCount = searchAdapterHelper.getLocalServerSearch().size();
        Object object;
        if (position >= 0 && position < localCount) {
            object = searchResult.get(position);
        } else if (position >= localCount && position < localServerCount + localCount) {
            object = searchAdapterHelper.getLocalServerSearch().get(position - localCount);
        } else if (sectionRowBeforeGlobal) {
            if (position > localCount + localServerCount && position <= globalCount + localCount + localServerCount) {
                object = searchAdapterHelper.getGlobalSearch().get(position - localCount - localServerCount - 1);
            } else {
                object = null;
            }
        } else if (position > localCount + localServerCount && position < globalCount + localCount + localServerCount) {
            object = searchAdapterHelper.getGlobalSearch().get(position - localCount - localServerCount);
        } else {
            object = null;
        }
        CharSequence name = null;
        CharSequence username = null;
        if (object != null) {
            String objectUserName;
            if (object instanceof TLRPC.User) {
                objectUserName = ((TLRPC.User) object).username;
            } else {
                objectUserName = ChatObject.getPublicUsername((TLRPC.Chat) object);
            }
            if (position < localCount) {
                name = searchResultNames.get(position);
                if (name != null && !TextUtils.isEmpty(objectUserName)) {
                    if (name.toString().startsWith("@" + objectUserName)) {
                        username = name;
                        name = null;
                    }
                }
            } else if (position > localCount && !TextUtils.isEmpty(objectUserName)) {
                String foundUserName = searchAdapterHelper.getLastFoundUsername();
                if (foundUserName.startsWith("@")) {
                    foundUserName = foundUserName.substring(1);
                }
                try {
                    int index;
                    SpannableStringBuilder spannableStringBuilder = new SpannableStringBuilder();
                    spannableStringBuilder.append("@");
                    spannableStringBuilder.append(objectUserName);
                    if ((index = AndroidUtilities.indexOfIgnoreCase(objectUserName, foundUserName)) != -1) {
                        int len = foundUserName.length();
                        if (index == 0) {
                            len++;
                        } else {
                            index++;
                        }
                        spannableStringBuilder.setSpan(new ForegroundColorSpan(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4)), index, index + len, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    }
                    username = spannableStringBuilder;
                } catch (Exception e) {
                    username = objectUserName;
                }
            }
        }
        nameAndUsername[0] = name;
        nameAndUsername[1] = username;
        return object;
    }

    public static ThemeDescription.ThemeDescriptionDelegate createCellDelegate(RecyclerListView listView) {
        return () -> {
            if (listView != null) {
                int count = listView.getChildCount();
                for (int a = 0; a < count; a++) {
                    View child = listView.getChildAt(a);
                    if (child instanceof GroupCreateUserCell) {
                        ((GroupCreateUserCell) child).update(0);
                    } else if (child instanceof InviteUserCell) {
                        ((InviteUserCell) child).update(0);
                    }
                }
            }
        };
    }

    public static void addBaseThemeDescriptions(ArrayList<ThemeDescription> themeDescriptions, View fragmentView, ActionBar actionBar, RecyclerListView listView, ScrollView scrollView, View emptyView, View editText) {
        themeDescriptions.add(new ThemeDescription(fragmentView, ThemeDescription.FLAG_BACKGROUND, null, null, null, null, Theme.key_windowBackgroundWhite));

        themeDescriptions.add(new ThemeDescription(actionBar, ThemeDescription.FLAG_BACKGROUND, null, null, null, null, Theme.key_actionBarDefault));
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_LISTGLOWCOLOR, null, null, null, null, Theme.key_actionBarDefault));
        themeDescriptions.add(new ThemeDescription(actionBar, ThemeDescription.FLAG_AB_ITEMSCOLOR, null, null, null, null, Theme.key_actionBarDefaultIcon));
        themeDescriptions.add(new ThemeDescription(actionBar, ThemeDescription.FLAG_AB_TITLECOLOR, null, null, null, null, Theme.key_actionBarDefaultTitle));
        themeDescriptions.add(new ThemeDescription(actionBar, ThemeDescription.FLAG_AB_SELECTORCOLOR, null, null, null, null, Theme.key_actionBarDefaultSelector));

        themeDescriptions.add(new ThemeDescription(scrollView, ThemeDescription.FLAG_LISTGLOWCOLOR, null, null, null, null, Theme.key_windowBackgroundWhite));

        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_SELECTOR, null, null, null, null, Theme.key_listSelector));

        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_FASTSCROLL, null, null, null, null, Theme.key_fastScrollActive));
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_FASTSCROLL, null, null, null, null, Theme.key_fastScrollInactive));
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_FASTSCROLL, null, null, null, null, Theme.key_fastScrollText));

        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{View.class}, Theme.dividerPaint, null, null, Theme.key_divider));

        themeDescriptions.add(new ThemeDescription(emptyView, ThemeDescription.FLAG_TEXTCOLOR, null, null, null, null, Theme.key_emptyListPlaceholder));
        themeDescriptions.add(new ThemeDescription(emptyView, ThemeDescription.FLAG_PROGRESSBAR, null, null, null, null, Theme.key_progressCircle));

        themeDescriptions.add(new ThemeDescription(editText, ThemeDescription.FLAG_TEXTCOLOR, null, null, null, null, Theme.key_windowBackgroundWhiteBlackText));
        themeDescriptions.add(new ThemeDescription(editText, ThemeDescription.FLAG_HINTTEXTCOLOR, null, null, null, null, Theme.key_groupcreate_hintText));
        themeDescriptions.add(new ThemeDescription(editText, ThemeDescription.FLAG_CURSORCOLOR, null, null, null, null, Theme.key_groupcreate_cursor));
    }

    public static void addGroupCreateUserThemeDescriptions(ArrayList<ThemeDescription> themeDescriptions, RecyclerListView listView) {
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_TEXTCOLOR, new Class[]{GroupCreateUserCell.class}, new String[]{"textView"}, null, null, null, Theme.key_groupcreate_sectionText));
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_TEXTCOLOR, new Class[]{GroupCreateUserCell.class}, new String[]{"checkBox"}, null, null, null, Theme.key_checkbox));
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_TEXTCOLOR, new Class[]{GroupCreateUserCell.class}, new String[]{"checkBox"}, null, null, null, Theme.key_checkboxDisabled));
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_TEXTCOLOR, new Class[]{GroupCreateUserCell.class}, new String[]{"checkBox"}, null, null, null, Theme.key_checkboxCheck));
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_TEXTCOLOR | ThemeDescription.FLAG_CHECKTAG, new Class[]{GroupCreateUserCell.class}, new String[]{"statusTextView"}, null, null, null, Theme.key_windowBackgroundWhiteBlueText));
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_TEXTCOLOR | ThemeDescription.FLAG_CHECKTAG, new Class[]{GroupCreateUserCell.class}, new String[]{"statusTextView"}, null, null, null, Theme.key_windowBackgroundWhiteGrayText));
        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{GroupCreateUserCell.class}, null, Theme.avatarDrawables, null, Theme.key_avatar_text));
    }

    public static void addAvatarThemeDescriptions(ArrayList<ThemeDescription> themeDescriptions, ThemeDescription.ThemeDescriptionDelegate cellDelegate) {
        themeDescriptions.add(new ThemeDescription(null, 0, null, null, null, cellDelegate, Theme.key_avatar_backgroundRed));
        themeDescriptions.add(new ThemeDescription(null, 0, null, null, null, cellDelegate, Theme.key_avatar_backgroundOrange));
        themeDescriptions.add(new ThemeDescription(null, 0, null, null, null, cellDelegate, Theme.key_avatar_backgroundViolet));
        themeDescriptions.add(new ThemeDescription(null, 0, null, null, null, cellDelegate, Theme.key_avatar_backgroundGreen));
        themeDescriptions.add(new ThemeDescription(null, 0, null, null, null, cellDelegate, Theme.key_avatar_backgroundCyan));
        themeDescriptions.add(new ThemeDescription(null, 0, null, null, null, cellDelegate, Theme.key_avatar_backgroundBlue));
        themeDescriptions.add(new ThemeDescription(null, 0, null, null, null, cellDelegate, Theme.key_avatar_backgroundPink));
    }

    public static void addSpanThemeDescriptions(ArrayList<ThemeDescription> themeDescriptions, View spansContainer) {
        themeDescriptions.add(new ThemeDescription(spansContainer, 0, new Class[]{GroupCreateSpan.class}, null, null, null, Theme.key_groupcreate_spanBackground));
        themeDescriptions.add(new ThemeDescription(spansContainer, 0, new Class[]{GroupCreateSpan.class}, null, null, null, Theme.key_groupcreate_spanText));
        themeDescriptions.add(new ThemeDescription(spansContainer, 0, new Class[]{GroupCreateSpan.class}, null, null, null, Theme.key_groupcreate_spanDelete));
        themeDescriptions.add(new ThemeDescription(spansContainer, 0, new Class[]{GroupCreateSpan.class}, null, null, null, Theme.key_avatar_backgroundBlue));
    }

    public interface IgnoreScrollEventProvider {
        boolean consumeIgnoreScrollEvent();
    }

    public interface FieldYProvider {
        int getFieldY();
    }

    public static class SpansScrollView extends ScrollView {

        private final IgnoreScrollEventProvider ignoreScrollEventProvider;
        private final FieldYProvider fieldYProvider;

        public SpansScrollView(Context context, IgnoreScrollEventProvider ignoreScrollEventProvider, FieldYProvider fieldYProvider) {
            super(context);
            this.ignoreScrollEventProvider = ignoreScrollEventProvider;
            this.fieldYProvider = fieldYProvider;
        }

        @Override
        public boolean requestChildRectangleOnScreen(View child, Rect rectangle, boolean immediate) {
            if (ignoreScrollEventProvider.consumeIgnoreScrollEvent()) {
                return false;
            }
            rectangle.offset(child.getLeft() - child.getScrollX(), child.getTop() - child.getScrollY());
            int fieldY = fieldYProvider.getFieldY();
            rectangle.top += fieldY + AndroidUtilities.dp(20);
            rectangle.bottom += fieldY + AndroidUtilities.dp(50);
            return super.requestChildRectangleOnScreen(child, rectangle, immediate);
        }
    }

    public abstract static class SpansContainer extends ViewGroup {

        private final int horizontalPaddingDp;
        private final int spanLeftDp;
        private final int verticalPaddingDp;
        private final int lineGapDp;

        protected AnimatorSet currentAnimation;
        protected boolean animationStarted;
        protected ArrayList<Animator> animators = new ArrayList<>();
        protected View addingSpan;
        protected View removingSpan;

        public SpansContainer(Context context, int horizontalPaddingDp, int spanLeftDp, int verticalPaddingDp, int lineGapDp) {
            super(context);
            this.horizontalPaddingDp = horizontalPaddingDp;
            this.spanLeftDp = spanLeftDp;
            this.verticalPaddingDp = verticalPaddingDp;
            this.lineGapDp = lineGapDp;
        }

        protected abstract EditTextBoldCursor getEditText();

        protected abstract ArrayList<GroupCreateSpan> getAllSpans();

        protected abstract void putSelectedSpan(GroupCreateSpan span);

        protected abstract void removeSelectedSpan(GroupCreateSpan span);

        protected abstract int getOuterContainerHeight();

        protected abstract void setContainerHeightOnMeasure(int currentHeight);

        protected abstract Object getContainerHeightAnimationTarget();

        protected abstract void setFieldY(int value);

        protected abstract boolean isIgnoreScrollEvent();

        protected abstract void setIgnoreScrollEvent(boolean value);

        protected void onAnimatedContainerHeight(int resultHeight) {
        }

        protected int getMeasuredContainerHeight() {
            return getOuterContainerHeight();
        }

        protected void onAfterMeasure() {
        }

        protected void beforeAnimationStart(AnimatorSet animation) {
        }

        protected boolean isAddSpanCancelRequiresRunning() {
            return true;
        }

        protected boolean isRemoveSpanCancelRequiresRunning() {
            return false;
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int count = getChildCount();
            int width = MeasureSpec.getSize(widthMeasureSpec);
            int maxWidth = width - AndroidUtilities.dp(horizontalPaddingDp);
            int currentLineWidth = 0;
            int y = AndroidUtilities.dp(verticalPaddingDp);
            int allCurrentLineWidth = 0;
            int allY = AndroidUtilities.dp(verticalPaddingDp);
            int x;
            for (int a = 0; a < count; a++) {
                View child = getChildAt(a);
                if (!(child instanceof GroupCreateSpan)) {
                    continue;
                }
                child.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(32), MeasureSpec.EXACTLY));
                if (child != removingSpan && currentLineWidth + child.getMeasuredWidth() > maxWidth) {
                    y += child.getMeasuredHeight() + AndroidUtilities.dp(lineGapDp);
                    currentLineWidth = 0;
                }
                if (allCurrentLineWidth + child.getMeasuredWidth() > maxWidth) {
                    allY += child.getMeasuredHeight() + AndroidUtilities.dp(lineGapDp);
                    allCurrentLineWidth = 0;
                }
                x = AndroidUtilities.dp(spanLeftDp) + currentLineWidth;
                if (!animationStarted) {
                    if (child == removingSpan) {
                        child.setTranslationX(AndroidUtilities.dp(spanLeftDp) + allCurrentLineWidth);
                        child.setTranslationY(allY);
                    } else if (removingSpan != null) {
                        if (child.getTranslationX() != x) {
                            animators.add(ObjectAnimator.ofFloat(child, View.TRANSLATION_X, x));
                        }
                        if (child.getTranslationY() != y) {
                            animators.add(ObjectAnimator.ofFloat(child, View.TRANSLATION_Y, y));
                        }
                    } else {
                        child.setTranslationX(x);
                        child.setTranslationY(y);
                    }
                }
                if (child != removingSpan) {
                    currentLineWidth += child.getMeasuredWidth() + AndroidUtilities.dp(9);
                }
                allCurrentLineWidth += child.getMeasuredWidth() + AndroidUtilities.dp(9);
            }
            int minWidth;
            if (AndroidUtilities.isTablet()) {
                minWidth = AndroidUtilities.dp(530 - horizontalPaddingDp - 18 - 57 * 2) / 3;
            } else {
                minWidth = (Math.min(AndroidUtilities.displaySize.x, AndroidUtilities.displaySize.y) - AndroidUtilities.dp(horizontalPaddingDp + 18 + 57 * 2)) / 3;
            }
            if (maxWidth - currentLineWidth < minWidth) {
                currentLineWidth = 0;
                y += AndroidUtilities.dp(32 + lineGapDp);
            }
            if (maxWidth - allCurrentLineWidth < minWidth) {
                allY += AndroidUtilities.dp(32 + lineGapDp);
            }
            EditTextBoldCursor editText = getEditText();
            editText.measure(MeasureSpec.makeMeasureSpec(maxWidth - currentLineWidth, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(32), MeasureSpec.EXACTLY));
            if (!animationStarted) {
                int currentHeight = allY + AndroidUtilities.dp(32 + verticalPaddingDp);
                int fieldX = currentLineWidth + AndroidUtilities.dp(16);
                int fieldY = y;
                setFieldY(fieldY);
                if (currentAnimation != null) {
                    int resultHeight = y + AndroidUtilities.dp(32 + verticalPaddingDp);
                    if (getOuterContainerHeight() != resultHeight) {
                        animators.add(ObjectAnimator.ofInt(getContainerHeightAnimationTarget(), "containerHeight", resultHeight));
                    }
                    onAnimatedContainerHeight(resultHeight);
                    if (editText.getTranslationX() != fieldX) {
                        animators.add(ObjectAnimator.ofFloat(editText, View.TRANSLATION_X, fieldX));
                    }
                    if (editText.getTranslationY() != fieldY) {
                        animators.add(ObjectAnimator.ofFloat(editText, View.TRANSLATION_Y, fieldY));
                    }
                    editText.setAllowDrawCursor(false);
                    currentAnimation.playTogether(animators);
                    beforeAnimationStart(currentAnimation);
                    currentAnimation.start();
                    animationStarted = true;
                } else {
                    setContainerHeightOnMeasure(currentHeight);
                    editText.setTranslationX(fieldX);
                    editText.setTranslationY(fieldY);
                }
            } else if (currentAnimation != null) {
                if (!isIgnoreScrollEvent() && removingSpan == null) {
                    editText.bringPointIntoView(editText.getSelectionStart());
                }
            }
            setMeasuredDimension(width, getMeasuredContainerHeight());
            onAfterMeasure();
        }

        @Override
        protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
            int count = getChildCount();
            for (int a = 0; a < count; a++) {
                View child = getChildAt(a);
                child.layout(0, 0, child.getMeasuredWidth(), child.getMeasuredHeight());
            }
        }

        public void addSpan(final GroupCreateSpan span) {
            addSpan(span, true);
        }

        public void addSpan(final GroupCreateSpan span, boolean animated) {
            getAllSpans().add(span);
            putSelectedSpan(span);

            EditTextBoldCursor editText = getEditText();
            editText.setHintVisible(false, TextUtils.isEmpty(editText.getText()));
            if (currentAnimation != null && (!isAddSpanCancelRequiresRunning() || currentAnimation.isRunning())) {
                currentAnimation.setupEndValues();
                currentAnimation.cancel();
            }
            animationStarted = false;
            if (animated) {
                currentAnimation = new AnimatorSet();
                currentAnimation.addListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animator) {
                        addingSpan = null;
                        currentAnimation = null;
                        animationStarted = false;
                        getEditText().setAllowDrawCursor(true);
                    }
                });
                currentAnimation.setDuration(150);
                addingSpan = span;
                animators.clear();
                animators.add(ObjectAnimator.ofFloat(addingSpan, View.SCALE_X, 0.01f, 1.0f));
                animators.add(ObjectAnimator.ofFloat(addingSpan, View.SCALE_Y, 0.01f, 1.0f));
                animators.add(ObjectAnimator.ofFloat(addingSpan, View.ALPHA, 0.0f, 1.0f));
            }
            addView(span);
        }

        public void removeSpan(final GroupCreateSpan span) {
            setIgnoreScrollEvent(true);
            removeSelectedSpan(span);
            getAllSpans().remove(span);
            span.setOnClickListener(null);

            if (currentAnimation != null && (!isRemoveSpanCancelRequiresRunning() || currentAnimation.isRunning())) {
                currentAnimation.setupEndValues();
                currentAnimation.cancel();
            }
            animationStarted = false;
            currentAnimation = new AnimatorSet();
            currentAnimation.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animator) {
                    removeView(span);
                    removingSpan = null;
                    currentAnimation = null;
                    animationStarted = false;
                    getEditText().setAllowDrawCursor(true);
                    if (getAllSpans().isEmpty()) {
                        getEditText().setHintVisible(true, true);
                    }
                }
            });
            currentAnimation.setDuration(150);
            removingSpan = span;
            animators.clear();
            animators.add(ObjectAnimator.ofFloat(removingSpan, View.SCALE_X, 1.0f, 0.01f));
            animators.add(ObjectAnimator.ofFloat(removingSpan, View.SCALE_Y, 1.0f, 0.01f));
            animators.add(ObjectAnimator.ofFloat(removingSpan, View.ALPHA, 1.0f, 0.0f));
            requestLayout();
        }
    }
}

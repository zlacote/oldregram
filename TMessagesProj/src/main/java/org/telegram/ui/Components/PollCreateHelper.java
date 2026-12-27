package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.ActionMode;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.SerializedData;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.SimpleTextView;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeDescription;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.PollEditTextCell;
import org.telegram.ui.Cells.ShadowSectionCell;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.ChatActivity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;

import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

public class PollCreateHelper {

    public static final int MAX_QUESTION_LENGTH = 255;
    public static final int MAX_ANSWER_LENGTH = 100;
    public static final int MAX_SOLUTION_LENGTH = 200;

    public interface PollSender {
        void sendPoll(TLRPC.TL_messageMediaPoll poll, HashMap<String, String> params, boolean notify, int scheduleDate);
    }

    public static CharSequence getFixedString(CharSequence text) {
        if (TextUtils.isEmpty(text)) {
            return text;
        }
        text = AndroidUtilities.getTrimmedString(text);
        while (TextUtils.indexOf(text, "\n\n\n") >= 0) {
            text = TextUtils.replace(text, new String[]{"\n\n\n"}, new CharSequence[]{"\n\n"});
        }
        while (TextUtils.indexOf(text, "\n\n\n") == 0) {
            text = TextUtils.replace(text, new String[]{"\n\n\n"}, new CharSequence[]{"\n\n"});
        }
        return text;
    }

    public static AlertDialog.Builder createDiscardDialog(Context context, Runnable onDiscard) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(LocaleController.getString("CancelPollAlertTitle", R.string.CancelPollAlertTitle));
        builder.setMessage(LocaleController.getString("CancelPollAlertText", R.string.CancelPollAlertText));
        builder.setPositiveButton(LocaleController.getString("PassportDiscard", R.string.PassportDiscard), (dialogInterface, i) -> onDiscard.run());
        builder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
        return builder;
    }

    public static void sendPoll(State state, ChatActivity chatActivity, Context context, MediaDataController mediaDataController, PollSender sender, Runnable onDone) {
        HashMap<String, String> params = new HashMap<>();
        TLRPC.TL_messageMediaPoll poll = state.buildPoll(mediaDataController, params);
        if (chatActivity.isInScheduleMode()) {
            AlertsCreator.createScheduleDatePickerDialog(context, chatActivity.getDialogId(), (notify, scheduleDate) -> {
                sender.sendPoll(poll, params, notify, scheduleDate);
                onDone.run();
            });
        } else {
            sender.sendPoll(poll, params, true, 0);
            onDone.run();
        }
    }

    public static void addCommonThemeDescriptions(ArrayList<ThemeDescription> themeDescriptions, RecyclerListView listView) {
        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{HeaderCell.class}, new String[]{"textView"}, null, null, null, Theme.key_windowBackgroundWhiteBlueHeader));
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_CHECKTAG, new Class[]{HeaderCell.class}, new String[]{"textView2"}, null, null, null, Theme.key_text_RedRegular));
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_CHECKTAG, new Class[]{HeaderCell.class}, new String[]{"textView2"}, null, null, null, Theme.key_windowBackgroundWhiteGrayText3));

        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_TEXTCOLOR, new Class[]{PollEditTextCell.class}, new String[]{"textView"}, null, null, null, Theme.key_windowBackgroundWhiteBlackText));
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_HINTTEXTCOLOR, new Class[]{PollEditTextCell.class}, new String[]{"textView"}, null, null, null, Theme.key_windowBackgroundWhiteHintText));
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_HINTTEXTCOLOR, new Class[]{PollEditTextCell.class}, new String[]{"deleteImageView"}, null, null, null, Theme.key_windowBackgroundWhiteGrayIcon));
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_HINTTEXTCOLOR, new Class[]{PollEditTextCell.class}, new String[]{"moveImageView"}, null, null, null, Theme.key_windowBackgroundWhiteGrayIcon));
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_USEBACKGROUNDDRAWABLE | ThemeDescription.FLAG_DRAWABLESELECTEDSTATE, new Class[]{PollEditTextCell.class}, new String[]{"deleteImageView"}, null, null, null, Theme.key_stickers_menuSelector));
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_CHECKTAG, new Class[]{PollEditTextCell.class}, new String[]{"textView2"}, null, null, null, Theme.key_text_RedRegular));
        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{PollEditTextCell.class}, new String[]{"checkBox"}, null, null, null, Theme.key_windowBackgroundWhiteGrayIcon));
        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{PollEditTextCell.class}, new String[]{"checkBox"}, null, null, null, Theme.key_checkboxCheck));

        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{TextCheckCell.class}, new String[]{"textView"}, null, null, null, Theme.key_windowBackgroundWhiteBlackText));
        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{TextCheckCell.class}, new String[]{"valueTextView"}, null, null, null, Theme.key_windowBackgroundWhiteGrayText2));
        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{TextCheckCell.class}, new String[]{"checkBox"}, null, null, null, Theme.key_switchTrack));
        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{TextCheckCell.class}, new String[]{"checkBox"}, null, null, null, Theme.key_switchTrackChecked));

        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_SELECTOR, null, null, null, null, Theme.key_listSelector));

        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{View.class}, Theme.dividerPaint, null, null, Theme.key_divider));

        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{TextCell.class}, new String[]{"textView"}, null, null, null, Theme.key_windowBackgroundWhiteBlueText4));
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_BACKGROUNDFILTER, new Class[]{TextCell.class}, new String[]{"imageView"}, null, null, null, Theme.key_switchTrackChecked));
        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{TextCell.class}, new String[]{"imageView"}, null, null, null, Theme.key_checkboxCheck));
    }

    public static class Validation {
        public boolean enabled;
        public boolean doneEnabled;
        public int checksCount;
        public boolean hasAnswers;
        public boolean hasContent;
    }

    public static class State {

        public final String[] answers = new String[10];
        public final boolean[] answersChecks = new boolean[10];
        public int answersCount = 1;
        public String questionString;
        public CharSequence solutionString;
        public boolean anonymousPoll = true;
        public boolean multipleChoise;
        public boolean quizPoll;
        public boolean hintShowed;
        public int quizOnly;
        public int requestFieldFocusAtPosition = -1;

        public int paddingRow = -1;
        public int questionHeaderRow;
        public int questionRow;
        public int solutionRow;
        public int solutionInfoRow;
        public int questionSectionRow;
        public int answerHeaderRow;
        public int answerStartRow;
        public int addAnswerRow;
        public int answerSectionRow;
        public int settingsHeaderRow;
        public int anonymousRow;
        public int multipleRow;
        public int quizRow;
        public int settingsSectionRow;
        public int emptyRow = -1;
        public int rowCount;

        public void updateRows(TLRPC.Chat chat, boolean includePaddingRow, boolean includeEmptyRow) {
            rowCount = 0;
            paddingRow = includePaddingRow ? rowCount++ : -1;
            questionHeaderRow = rowCount++;
            questionRow = rowCount++;
            questionSectionRow = rowCount++;
            answerHeaderRow = rowCount++;
            if (answersCount != 0) {
                answerStartRow = rowCount;
                rowCount += answersCount;
            } else {
                answerStartRow = -1;
            }
            if (answersCount != answers.length) {
                addAnswerRow = rowCount++;
            } else {
                addAnswerRow = -1;
            }
            answerSectionRow = rowCount++;
            settingsHeaderRow = rowCount++;
            if (!ChatObject.isChannel(chat) || chat.megagroup) {
                anonymousRow = rowCount++;
            } else {
                anonymousRow = -1;
            }
            if (quizOnly != 1) {
                multipleRow = rowCount++;
            } else {
                multipleRow = -1;
            }
            if (quizOnly == 0) {
                quizRow = rowCount++;
            } else {
                quizRow = -1;
            }
            settingsSectionRow = rowCount++;
            if (quizPoll) {
                solutionRow = rowCount++;
                solutionInfoRow = rowCount++;
            } else {
                solutionRow = -1;
                solutionInfoRow = -1;
            }
            emptyRow = includeEmptyRow ? rowCount++ : -1;
        }

        public int countCheckedAnswers() {
            int checksCount = 0;
            for (int a = 0; a < answersChecks.length; a++) {
                if (!TextUtils.isEmpty(getFixedString(answers[a])) && answersChecks[a]) {
                    checksCount++;
                }
            }
            return checksCount;
        }

        public Validation validate() {
            Validation validation = new Validation();
            boolean enabled = true;
            int checksCount = quizPoll ? countCheckedAnswers() : 0;
            if (!TextUtils.isEmpty(getFixedString(solutionString)) && solutionString.length() > MAX_SOLUTION_LENGTH) {
                enabled = false;
            } else if (TextUtils.isEmpty(getFixedString(questionString)) || questionString.length() > MAX_QUESTION_LENGTH) {
                enabled = false;
            }
            int count = 0;
            boolean hasAnswers = false;
            for (int a = 0; a < answers.length; a++) {
                if (!TextUtils.isEmpty(getFixedString(answers[a]))) {
                    hasAnswers = true;
                    if (answers[a].length() > MAX_ANSWER_LENGTH) {
                        count = 0;
                        break;
                    }
                    count++;
                }
            }
            if (count < 2 || quizPoll && checksCount < 1) {
                enabled = false;
            }
            validation.enabled = enabled;
            validation.checksCount = checksCount;
            validation.hasAnswers = hasAnswers;
            validation.hasContent = !TextUtils.isEmpty(solutionString) || !TextUtils.isEmpty(questionString) || hasAnswers;
            validation.doneEnabled = quizPoll && checksCount == 0 || enabled;
            return validation;
        }

        public boolean canDiscard() {
            boolean allowDiscard = TextUtils.isEmpty(getFixedString(questionString));
            if (allowDiscard) {
                for (int a = 0; a < answersCount; a++) {
                    allowDiscard = TextUtils.isEmpty(getFixedString(answers[a]));
                    if (!allowDiscard) {
                        break;
                    }
                }
            }
            return allowDiscard;
        }

        public TLRPC.TL_messageMediaPoll buildPoll(MediaDataController mediaDataController, HashMap<String, String> params) {
            TLRPC.TL_messageMediaPoll poll = new TLRPC.TL_messageMediaPoll();
            poll.poll = new TLRPC.TL_poll();
            poll.poll.multiple_choice = multipleChoise;
            poll.poll.quiz = quizPoll;
            poll.poll.public_voters = !anonymousPoll;
            poll.poll.question = getFixedString(questionString).toString();
            SerializedData serializedData = new SerializedData(10);
            for (int a = 0; a < answers.length; a++) {
                if (TextUtils.isEmpty(getFixedString(answers[a]))) {
                    continue;
                }
                TLRPC.TL_pollAnswer answer = new TLRPC.TL_pollAnswer();
                answer.text = getFixedString(answers[a]).toString();
                answer.option = new byte[1];
                answer.option[0] = (byte) (48 + poll.poll.answers.size());
                poll.poll.answers.add(answer);
                if ((multipleChoise || quizPoll) && answersChecks[a]) {
                    serializedData.writeByte(answer.option[0]);
                }
            }
            params.put("answers", Utilities.bytesToHex(serializedData.toByteArray()));
            poll.results = new TLRPC.TL_pollResults();
            CharSequence solution = getFixedString(solutionString);
            if (solution != null) {
                poll.results.solution = solution.toString();
                CharSequence[] message = new CharSequence[]{solution};
                ArrayList<TLRPC.MessageEntity> entities = mediaDataController.getEntities(message, true);
                if (entities != null && !entities.isEmpty()) {
                    poll.results.solution_entities = entities;
                }
                if (!TextUtils.isEmpty(poll.results.solution)) {
                    poll.results.flags |= 16;
                }
            }
            return poll;
        }

        public void setTextLeft(View cell, int index, Theme.ResourcesProvider resourcesProvider) {
            if (!(cell instanceof PollEditTextCell)) {
                return;
            }
            PollEditTextCell textCell = (PollEditTextCell) cell;
            int max;
            int left;
            if (index == questionRow) {
                max = MAX_QUESTION_LENGTH;
                left = MAX_QUESTION_LENGTH - (questionString != null ? questionString.length() : 0);
            } else if (index == solutionRow) {
                max = MAX_SOLUTION_LENGTH;
                left = MAX_SOLUTION_LENGTH - (solutionString != null ? solutionString.length() : 0);
            } else if (index >= answerStartRow && index < answerStartRow + answersCount) {
                index -= answerStartRow;
                max = MAX_ANSWER_LENGTH;
                left = MAX_ANSWER_LENGTH - (answers[index] != null ? answers[index].length() : 0);
            } else {
                return;
            }
            if (left <= max - max * 0.7f) {
                textCell.setText2(String.format("%d", left));
                SimpleTextView textView = textCell.getTextView2();
                int key = left < 0 ? Theme.key_text_RedRegular : Theme.key_windowBackgroundWhiteGrayText3;
                textView.setTextColor(Theme.getColor(key, resourcesProvider));
                textView.setTag(key);
            } else {
                textCell.setText2("");
            }
        }

        public boolean swapAnswers(int fromIndex, int toIndex) {
            int idx1 = fromIndex - answerStartRow;
            int idx2 = toIndex - answerStartRow;
            if (idx1 < 0 || idx2 < 0 || idx1 >= answersCount || idx2 >= answersCount) {
                return false;
            }
            String from = answers[idx1];
            answers[idx1] = answers[idx2];
            answers[idx2] = from;
            boolean temp = answersChecks[idx1];
            answersChecks[idx1] = answersChecks[idx2];
            answersChecks[idx2] = temp;
            return true;
        }

        public boolean removeAnswer(int index) {
            System.arraycopy(answers, index + 1, answers, index, answers.length - 1 - index);
            System.arraycopy(answersChecks, index + 1, answersChecks, index, answersChecks.length - 1 - index);
            answers[answers.length - 1] = null;
            answersChecks[answersChecks.length - 1] = false;
            answersCount--;
            return answersCount == answers.length - 1;
        }
    }

    public static abstract class Adapter extends RecyclerListView.SelectionAdapter {

        protected final Context mContext;
        protected final State poll;
        protected final Theme.ResourcesProvider resourcesProvider;

        protected Adapter(Context context, State poll, Theme.ResourcesProvider resourcesProvider) {
            this.mContext = context;
            this.poll = poll;
            this.resourcesProvider = resourcesProvider;
        }

        protected abstract RecyclerListView getListView();
        protected abstract ChatActivity getChatActivity();
        protected abstract HintView getHintView();
        protected abstract void checkDoneButton();
        protected abstract void updateRows();

        protected void beforeItemAnimation() {
        }

        protected void onRowsChanged() {
        }

        protected void onFieldTouchUp(EditTextBoldCursor editText) {
        }

        protected void onBindHeaderCell(HeaderCell cell, int position) {
        }

        protected void configurePrivacyCell(TextInfoPrivacyCell cell, int position) {
            cell.setFixedSize(0);
            cell.setBackgroundDrawable(Theme.getThemedDrawableByKey(mContext, R.drawable.greydivider_bottom, Theme.key_windowBackgroundGrayShadow));
        }

        protected void onQuizOnlySettingsSection(TextInfoPrivacyCell cell) {
            cell.setFixedSize(12);
        }

        protected void applyCellBackground(View view) {
            view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        }

        protected View createShadowSectionCell() {
            return new ShadowSectionCell(mContext);
        }

        protected View createEmptyView() {
            return new View(mContext);
        }

        protected View createTopPaddingView() {
            return new View(mContext);
        }

        protected int getThemeColor(int key) {
            return Theme.getColor(key, resourcesProvider);
        }

        @Override
        public int getItemCount() {
            return poll.rowCount;
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            switch (holder.getItemViewType()) {
                case 0: {
                    HeaderCell cell = (HeaderCell) holder.itemView;
                    onBindHeaderCell(cell, position);
                    if (position == poll.questionHeaderRow) {
                        cell.setText(LocaleController.getString("PollQuestion", R.string.PollQuestion));
                    } else if (position == poll.answerHeaderRow) {
                        if (poll.quizOnly == 1) {
                            cell.setText(LocaleController.getString("QuizAnswers", R.string.QuizAnswers));
                        } else {
                            cell.setText(LocaleController.getString("AnswerOptions", R.string.AnswerOptions));
                        }
                    } else if (position == poll.settingsHeaderRow) {
                        cell.setText(LocaleController.getString("Settings", R.string.Settings));
                    }
                    break;
                }
                case 2: {
                    TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                    configurePrivacyCell(cell, position);
                    if (position == poll.solutionInfoRow) {
                        cell.setText(LocaleController.getString("AddAnExplanationInfo", R.string.AddAnExplanationInfo));
                    } else if (position == poll.settingsSectionRow) {
                        if (poll.quizOnly != 0) {
                            onQuizOnlySettingsSection(cell);
                            cell.setText(null);
                        } else {
                            cell.setText(LocaleController.getString("QuizInfo", R.string.QuizInfo));
                        }
                    } else if (10 - poll.answersCount <= 0) {
                        cell.setText(LocaleController.getString("AddAnOptionInfoMax", R.string.AddAnOptionInfoMax));
                    } else {
                        cell.setText(LocaleController.formatString("AddAnOptionInfo", R.string.AddAnOptionInfo, LocaleController.formatPluralString("Option", 10 - poll.answersCount)));
                    }
                    break;
                }
                case 3: {
                    TextCell textCell = (TextCell) holder.itemView;
                    textCell.setColors(-1, Theme.key_windowBackgroundWhiteBlueText4);
                    Drawable drawable1 = mContext.getResources().getDrawable(R.drawable.poll_add_circle);
                    Drawable drawable2 = mContext.getResources().getDrawable(R.drawable.poll_add_plus);
                    drawable1.setColorFilter(new PorterDuffColorFilter(getThemeColor(Theme.key_switchTrackChecked), PorterDuff.Mode.MULTIPLY));
                    drawable2.setColorFilter(new PorterDuffColorFilter(getThemeColor(Theme.key_checkboxCheck), PorterDuff.Mode.MULTIPLY));
                    CombinedDrawable combinedDrawable = new CombinedDrawable(drawable1, drawable2);
                    textCell.setTextAndIcon(LocaleController.getString("AddAnOption", R.string.AddAnOption), combinedDrawable, false);
                    break;
                }
                case 6: {
                    TextCheckCell checkCell = (TextCheckCell) holder.itemView;
                    if (position == poll.anonymousRow) {
                        checkCell.setTextAndCheck(LocaleController.getString("PollAnonymous", R.string.PollAnonymous), poll.anonymousPoll, poll.multipleRow != -1 || poll.quizRow != -1);
                        checkCell.setEnabled(true, null);
                    } else if (position == poll.multipleRow) {
                        checkCell.setTextAndCheck(LocaleController.getString("PollMultiple", R.string.PollMultiple), poll.multipleChoise, poll.quizRow != -1);
                        checkCell.setEnabled(true, null);
                    } else if (position == poll.quizRow) {
                        checkCell.setTextAndCheck(LocaleController.getString("PollQuiz", R.string.PollQuiz), poll.quizPoll, false);
                        checkCell.setEnabled(poll.quizOnly == 0, null);
                    }
                    break;
                }
                case 9: {
                    holder.itemView.requestLayout();
                    break;
                }
            }
        }

        @Override
        public void onViewAttachedToWindow(RecyclerView.ViewHolder holder) {
            int viewType = holder.getItemViewType();
            if (viewType == 4) {
                PollEditTextCell textCell = (PollEditTextCell) holder.itemView;
                textCell.setTag(1);
                textCell.setTextAndHint(poll.questionString != null ? poll.questionString : "", LocaleController.getString("QuestionHint", R.string.QuestionHint), false);
                textCell.setTag(null);
                poll.setTextLeft(holder.itemView, holder.getAdapterPosition(), resourcesProvider);
            } else if (viewType == 5) {
                int position = holder.getAdapterPosition();
                PollEditTextCell textCell = (PollEditTextCell) holder.itemView;
                textCell.setTag(1);
                int index = position - poll.answerStartRow;
                textCell.setTextAndHint(poll.answers[index], LocaleController.getString("OptionHint", R.string.OptionHint), true);
                textCell.setTag(null);
                if (poll.requestFieldFocusAtPosition == position) {
                    EditTextBoldCursor editText = textCell.getTextView();
                    editText.requestFocus();
                    AndroidUtilities.showKeyboard(editText);
                    poll.requestFieldFocusAtPosition = -1;
                }
                poll.setTextLeft(holder.itemView, position, resourcesProvider);
            } else if (viewType == 7) {
                PollEditTextCell textCell = (PollEditTextCell) holder.itemView;
                textCell.setTag(1);
                textCell.setTextAndHint(poll.solutionString != null ? poll.solutionString : "", LocaleController.getString("AddAnExplanation", R.string.AddAnExplanation), false);
                textCell.setTag(null);
                poll.setTextLeft(holder.itemView, holder.getAdapterPosition(), resourcesProvider);
            }
        }

        @Override
        public void onViewDetachedFromWindow(RecyclerView.ViewHolder holder) {
            if (holder.getItemViewType() == 4) {
                PollEditTextCell editTextCell = (PollEditTextCell) holder.itemView;
                EditTextBoldCursor editText = editTextCell.getTextView();
                if (editText.isFocused()) {
                    editText.clearFocus();
                    AndroidUtilities.hideKeyboard(editText);
                }
            }
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int position = holder.getAdapterPosition();
            return position == poll.addAnswerRow || position == poll.anonymousRow || position == poll.multipleRow || poll.quizOnly == 0 && position == poll.quizRow;
        }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view;
            switch (viewType) {
                case 0:
                    view = new HeaderCell(mContext, Theme.key_windowBackgroundWhiteBlueHeader, 21, 15, false);
                    applyCellBackground(view);
                    break;
                case 1:
                    view = createShadowSectionCell();
                    break;
                case 2:
                    view = new TextInfoPrivacyCell(mContext);
                    break;
                case 3:
                    view = new TextCell(mContext);
                    applyCellBackground(view);
                    break;
                case 4: {
                    PollEditTextCell cell = new PollEditTextCell(mContext, null) {
                        @Override
                        protected void onFieldTouchUp(EditTextBoldCursor editText) {
                            Adapter.this.onFieldTouchUp(editText);
                        }
                    };
                    cell.createErrorTextView();
                    applyCellBackground(cell);
                    cell.addTextWatcher(new TextWatcher() {
                        @Override
                        public void beforeTextChanged(CharSequence s, int start, int count, int after) {

                        }

                        @Override
                        public void onTextChanged(CharSequence s, int start, int before, int count) {

                        }

                        @Override
                        public void afterTextChanged(Editable s) {
                            if (cell.getTag() != null) {
                                return;
                            }
                            poll.questionString = s.toString();
                            RecyclerView.ViewHolder holder = getListView().findViewHolderForAdapterPosition(poll.questionRow);
                            if (holder != null) {
                                poll.setTextLeft(holder.itemView, poll.questionRow, resourcesProvider);
                            }
                            checkDoneButton();
                        }
                    });
                    view = cell;
                    break;
                }
                case 6:
                    view = new TextCheckCell(mContext);
                    applyCellBackground(view);
                    break;
                case 7: {
                    PollEditTextCell cell = new PollEditTextCell(mContext, true, null) {
                        @Override
                        protected void onFieldTouchUp(EditTextBoldCursor editText) {
                            Adapter.this.onFieldTouchUp(editText);
                        }

                        @Override
                        protected void onActionModeStart(EditTextBoldCursor editText, ActionMode actionMode) {
                            if (editText.isFocused() && editText.hasSelection()) {
                                Menu menu = actionMode.getMenu();
                                if (menu.findItem(android.R.id.copy) == null) {
                                    return;
                                }
                                Adapter.this.getChatActivity().fillActionModeMenu(menu);
                            }
                        }
                    };
                    cell.createErrorTextView();
                    applyCellBackground(cell);
                    cell.addTextWatcher(new TextWatcher() {
                        @Override
                        public void beforeTextChanged(CharSequence s, int start, int count, int after) {

                        }

                        @Override
                        public void onTextChanged(CharSequence s, int start, int before, int count) {

                        }

                        @Override
                        public void afterTextChanged(Editable s) {
                            if (cell.getTag() != null) {
                                return;
                            }
                            poll.solutionString = s;
                            RecyclerView.ViewHolder holder = getListView().findViewHolderForAdapterPosition(poll.solutionRow);
                            if (holder != null) {
                                poll.setTextLeft(holder.itemView, poll.solutionRow, resourcesProvider);
                            }
                            checkDoneButton();
                        }
                    });
                    view = cell;
                    break;
                }
                case 8:
                    view = createEmptyView();
                    break;
                case 9:
                    view = createTopPaddingView();
                    break;
                default: {
                    PollEditTextCell cell = new PollEditTextCell(mContext, v -> {
                        if (v.getTag() != null) {
                            return;
                        }
                        v.setTag(1);
                        PollEditTextCell p = (PollEditTextCell) v.getParent();
                        RecyclerView.ViewHolder holder = getListView().findContainingViewHolder(p);
                        if (holder != null) {
                            int position = holder.getAdapterPosition();
                            if (position != RecyclerView.NO_POSITION) {
                                beforeItemAnimation();
                                int index = position - poll.answerStartRow;
                                notifyItemRemoved(position);
                                boolean needInsertAddRow = poll.removeAnswer(index);
                                if (needInsertAddRow) {
                                    notifyItemInserted(poll.answerStartRow + poll.answers.length - 1);
                                }
                                holder = getListView().findViewHolderForAdapterPosition(position - 1);
                                EditTextBoldCursor editText = p.getTextView();
                                if (holder != null && holder.itemView instanceof PollEditTextCell) {
                                    PollEditTextCell editTextCell = (PollEditTextCell) holder.itemView;
                                    editTextCell.getTextView().requestFocus();
                                } else if (editText.isFocused()) {
                                    AndroidUtilities.hideKeyboard(editText);
                                }
                                editText.clearFocus();
                                checkDoneButton();
                                updateRows();
                                notifyItemChanged(poll.answerSectionRow);
                                onRowsChanged();
                            }
                        }
                    }) {
                        @Override
                        protected boolean drawDivider() {
                            RecyclerView.ViewHolder holder = getListView().findContainingViewHolder(this);
                            if (holder != null) {
                                int position = holder.getAdapterPosition();
                                if (poll.answersCount == 10 && position == poll.answerStartRow + poll.answersCount - 1) {
                                    return false;
                                }
                            }
                            return true;
                        }

                        @Override
                        protected boolean shouldShowCheckBox() {
                            return poll.quizPoll;
                        }

                        @Override
                        protected void onFieldTouchUp(EditTextBoldCursor editText) {
                            Adapter.this.onFieldTouchUp(editText);
                        }

                        @Override
                        protected void onCheckBoxClick(PollEditTextCell editText, boolean checked) {
                            if (checked && poll.quizPoll) {
                                Arrays.fill(poll.answersChecks, false);
                                for (int a = poll.answerStartRow; a < poll.answerStartRow + poll.answersCount; a++) {
                                    RecyclerView.ViewHolder holder = getListView().findViewHolderForAdapterPosition(a);
                                    if (holder != null && holder.itemView instanceof PollEditTextCell) {
                                        PollEditTextCell pollEditTextCell = (PollEditTextCell) holder.itemView;
                                        pollEditTextCell.setChecked(false, true);
                                    }
                                }
                            }
                            super.onCheckBoxClick(editText, checked);
                            RecyclerView.ViewHolder holder = getListView().findContainingViewHolder(editText);
                            if (holder != null) {
                                int position = holder.getAdapterPosition();
                                if (position != RecyclerView.NO_POSITION) {
                                    int index = position - poll.answerStartRow;
                                    poll.answersChecks[index] = checked;
                                }
                            }
                            checkDoneButton();
                        }

                        @Override
                        protected boolean isChecked(PollEditTextCell editText) {
                            RecyclerView.ViewHolder holder = getListView().findContainingViewHolder(editText);
                            if (holder != null) {
                                int position = holder.getAdapterPosition();
                                if (position != RecyclerView.NO_POSITION) {
                                    int index = position - poll.answerStartRow;
                                    return poll.answersChecks[index];
                                }
                            }
                            return false;
                        }
                    };
                    applyCellBackground(cell);
                    cell.addTextWatcher(new TextWatcher() {
                        @Override
                        public void beforeTextChanged(CharSequence s, int start, int count, int after) {

                        }

                        @Override
                        public void onTextChanged(CharSequence s, int start, int before, int count) {

                        }

                        @Override
                        public void afterTextChanged(Editable s) {
                            RecyclerView.ViewHolder holder = getListView().findContainingViewHolder(cell);
                            if (holder != null) {
                                int position = holder.getAdapterPosition();
                                int index = position - poll.answerStartRow;
                                if (index < 0 || index >= poll.answers.length) {
                                    return;
                                }
                                poll.answers[index] = s.toString();
                                poll.setTextLeft(cell, position, resourcesProvider);
                                checkDoneButton();
                            }
                        }
                    });
                    cell.setShowNextButton(true);
                    EditTextBoldCursor editText = cell.getTextView();
                    editText.setImeOptions(editText.getImeOptions() | EditorInfo.IME_ACTION_NEXT);
                    editText.setOnEditorActionListener((v, actionId, event) -> {
                        if (actionId == EditorInfo.IME_ACTION_NEXT) {
                            RecyclerView.ViewHolder holder = getListView().findContainingViewHolder(cell);
                            if (holder != null) {
                                int position = holder.getAdapterPosition();
                                if (position != RecyclerView.NO_POSITION) {
                                    int index = position - poll.answerStartRow;
                                    if (index == poll.answersCount - 1 && poll.answersCount < 10) {
                                        addNewField();
                                    } else {
                                        if (index == poll.answersCount - 1) {
                                            AndroidUtilities.hideKeyboard(cell.getTextView());
                                        } else {
                                            holder = getListView().findViewHolderForAdapterPosition(position + 1);
                                            if (holder != null && holder.itemView instanceof PollEditTextCell) {
                                                PollEditTextCell editTextCell = (PollEditTextCell) holder.itemView;
                                                editTextCell.getTextView().requestFocus();
                                            }
                                        }
                                    }
                                }
                            }
                            return true;
                        }
                        return false;
                    });
                    editText.setOnKeyListener((v, keyCode, event) -> {
                        EditTextBoldCursor field = (EditTextBoldCursor) v;
                        if (keyCode == KeyEvent.KEYCODE_DEL && event.getAction() == KeyEvent.ACTION_DOWN && field.length() == 0) {
                            cell.callOnDelete();
                            return true;
                        }
                        return false;
                    });
                    view = cell;
                    break;
                }
            }
            view.setLayoutParams(new RecyclerView.LayoutParams(RecyclerView.LayoutParams.MATCH_PARENT, RecyclerView.LayoutParams.WRAP_CONTENT));
            return new RecyclerListView.Holder(view);
        }

        @Override
        public int getItemViewType(int position) {
            if (position == poll.questionHeaderRow || position == poll.answerHeaderRow || position == poll.settingsHeaderRow) {
                return 0;
            } else if (position == poll.questionSectionRow) {
                return 1;
            } else if (position == poll.answerSectionRow || position == poll.settingsSectionRow || position == poll.solutionInfoRow) {
                return 2;
            } else if (position == poll.addAnswerRow) {
                return 3;
            } else if (position == poll.questionRow) {
                return 4;
            } else if (position == poll.solutionRow) {
                return 7;
            } else if (position == poll.anonymousRow || position == poll.multipleRow || position == poll.quizRow) {
                return 6;
            } else if (position == poll.emptyRow) {
                return 8;
            } else if (position == poll.paddingRow) {
                return 9;
            } else {
                return 5;
            }
        }

        public void onItemClick(View view, int position) {
            if (position == poll.addAnswerRow) {
                addNewField();
            } else if (view instanceof TextCheckCell) {
                TextCheckCell cell = (TextCheckCell) view;
                boolean checked;
                boolean wasChecksBefore = poll.quizPoll;
                if (position == poll.anonymousRow) {
                    checked = poll.anonymousPoll = !poll.anonymousPoll;
                } else if (position == poll.multipleRow) {
                    checked = poll.multipleChoise = !poll.multipleChoise;
                    if (poll.multipleChoise && poll.quizPoll) {
                        int prevSolutionRow = poll.solutionRow;
                        poll.quizPoll = false;
                        updateRows();
                        beforeItemAnimation();
                        RecyclerView.ViewHolder holder = getListView().findViewHolderForAdapterPosition(poll.quizRow);
                        if (holder != null) {
                            ((TextCheckCell) holder.itemView).setChecked(false);
                        } else {
                            notifyItemChanged(poll.quizRow);
                        }
                        notifyItemRangeRemoved(prevSolutionRow, 2);
                        onRowsChanged();
                    }
                } else {
                    if (poll.quizOnly != 0) {
                        return;
                    }
                    beforeItemAnimation();
                    checked = poll.quizPoll = !poll.quizPoll;
                    int prevSolutionRow = poll.solutionRow;
                    updateRows();
                    if (poll.quizPoll) {
                        notifyItemRangeInserted(poll.solutionRow, 2);
                    } else {
                        notifyItemRangeRemoved(prevSolutionRow, 2);
                    }
                    onRowsChanged();
                    if (poll.quizPoll && poll.multipleChoise) {
                        poll.multipleChoise = false;
                        RecyclerView.ViewHolder holder = getListView().findViewHolderForAdapterPosition(poll.multipleRow);
                        if (holder != null) {
                            ((TextCheckCell) holder.itemView).setChecked(false);
                        } else {
                            notifyItemChanged(poll.multipleRow);
                        }
                    }
                    if (poll.quizPoll) {
                        boolean was = false;
                        for (int a = 0; a < poll.answersChecks.length; a++) {
                            if (was) {
                                poll.answersChecks[a] = false;
                            } else if (poll.answersChecks[a]) {
                                was = true;
                            }
                        }
                    }
                }
                if (poll.hintShowed && !poll.quizPoll) {
                    getHintView().hide();
                }
                for (int a = poll.answerStartRow; a < poll.answerStartRow + poll.answersCount; a++) {
                    RecyclerView.ViewHolder holder = getListView().findViewHolderForAdapterPosition(a);
                    if (holder != null && holder.itemView instanceof PollEditTextCell) {
                        PollEditTextCell pollEditTextCell = (PollEditTextCell) holder.itemView;
                        pollEditTextCell.setShowCheckBox(poll.quizPoll, true);
                        pollEditTextCell.setChecked(poll.answersChecks[a - poll.answerStartRow], wasChecksBefore);
                        if (pollEditTextCell.getTop() > AndroidUtilities.dp(40) && position == poll.quizRow && !poll.hintShowed) {
                            getHintView().showForView(pollEditTextCell.getCheckBox(), true);
                            poll.hintShowed = true;
                        }
                    }
                }

                cell.setChecked(checked);
                checkDoneButton();
            }
        }

        public void showQuizHint() {
            for (int a = poll.answerStartRow; a < poll.answerStartRow + poll.answersCount; a++) {
                RecyclerView.ViewHolder holder = getListView().findViewHolderForAdapterPosition(a);
                if (holder != null && holder.itemView instanceof PollEditTextCell) {
                    PollEditTextCell pollEditTextCell = (PollEditTextCell) holder.itemView;
                    if (pollEditTextCell.getTop() > AndroidUtilities.dp(40)) {
                        getHintView().showForView(pollEditTextCell.getCheckBox(), true);
                        break;
                    }
                }
            }
        }

        public void addNewField() {
            beforeItemAnimation();
            poll.answersChecks[poll.answersCount] = false;
            poll.answersCount++;
            if (poll.answersCount == poll.answers.length) {
                notifyItemRemoved(poll.addAnswerRow);
            }
            notifyItemInserted(poll.addAnswerRow);
            updateRows();
            poll.requestFieldFocusAtPosition = poll.answerStartRow + poll.answersCount - 1;
            notifyItemChanged(poll.answerSectionRow);
            onRowsChanged();
        }

        public void swapElements(int fromIndex, int toIndex) {
            if (poll.swapAnswers(fromIndex, toIndex)) {
                notifyItemMoved(fromIndex, toIndex);
            }
        }
    }

    public static abstract class TouchHelperCallback extends ItemTouchHelper.Callback {

        protected abstract RecyclerListView getListView();
        protected abstract void swapElements(int fromIndex, int toIndex);

        protected void onBeforeDragStart(RecyclerView.ViewHolder viewHolder) {
        }

        protected void onAfterDragStart(RecyclerView.ViewHolder viewHolder) {
        }

        protected void onClearView(RecyclerView.ViewHolder viewHolder) {
        }

        @Override
        public boolean isLongPressDragEnabled() {
            return true;
        }

        @Override
        public int getMovementFlags(RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder) {
            if (viewHolder.getItemViewType() != 5) {
                return makeMovementFlags(0, 0);
            }
            return makeMovementFlags(ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0);
        }

        @Override
        public boolean onMove(RecyclerView recyclerView, RecyclerView.ViewHolder source, RecyclerView.ViewHolder target) {
            if (source.getItemViewType() != target.getItemViewType()) {
                return false;
            }
            swapElements(source.getAdapterPosition(), target.getAdapterPosition());
            return true;
        }

        @Override
        public void onSelectedChanged(RecyclerView.ViewHolder viewHolder, int actionState) {
            if (actionState != ItemTouchHelper.ACTION_STATE_IDLE) {
                onBeforeDragStart(viewHolder);
                getListView().cancelClickRunnables(false);
                viewHolder.itemView.setPressed(true);
                onAfterDragStart(viewHolder);
            }
            super.onSelectedChanged(viewHolder, actionState);
        }

        @Override
        public void onSwiped(RecyclerView.ViewHolder viewHolder, int direction) {

        }

        @Override
        public void clearView(RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder) {
            super.clearView(recyclerView, viewHolder);
            viewHolder.itemView.setPressed(false);
            onClearView(viewHolder);
        }
    }
}

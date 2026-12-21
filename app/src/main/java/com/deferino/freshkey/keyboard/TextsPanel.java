/*
 * Copyright (C) 2026 FreshKey Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.deferino.freshkey.keyboard;

import android.content.Context;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint.Align;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.MotionEvent;

import com.deferino.freshkey.R;
import com.deferino.freshkey.ime.AudioAndHapticFeedbackManager;
import com.deferino.freshkey.ime.common.Constants;
import com.deferino.freshkey.ime.settings.Settings;
import com.deferino.freshkey.ime.texts.TextStore;
import com.deferino.freshkey.ime.utils.FreshKeyFonts;

import java.util.ArrayList;
import java.util.List;

/**
 * The list that opens in the place of the keys: the saved texts on the left and the clipboard
 * history on the right. It is drawn by {@link MainKeyboardView} on the panel of the keyboard, so it
 * has the size and the colors of the keyboard and needs no window of its own.
 */
final class TextsPanel {
    // What a row does when it is chosen.
    private static final int ROW_TEXT = 0;
    private static final int ROW_SAVE_TYPED = 1;
    private static final int ROW_EDIT = 2;
    private static final int ROW_CLEAR = 3;

    // What can be done with a text after a long press.
    private static final int ACTION_SAVE = 0;
    private static final int ACTION_MOVE_TO_TOP = 1;
    private static final int ACTION_DELETE = 2;

    // Only the start of a long text is measured for its row.
    private static final int MAX_LABEL_LENGTH = 200;

    private static final class Row {
        final int mType;
        final String mText;
        String mLabel;
        /** The part of the label that fits in the row. */
        String mShownLabel;
        /** The label for the line under the rows, or null when it is all in the row. */
        String mLongLabel;

        Row(final int type, final String text, final String label) {
            mType = type;
            mText = text;
            mLabel = label;
        }
    }

    private static final class Column {
        final String mTitle;
        final List<Row> mRows = new ArrayList<>();
        int mSelected;
        int mFirstShown;
        int mLeft;
        /** The place in the list, when it is longer than the panel. */
        String mPlace;
        /** In the place of the rows when there are none. */
        String mNote;
        StaticLayout mNoteLayout;

        Column(final String title) {
            mTitle = title;
        }
    }

    private final MainKeyboardView mView;
    private final KeyboardActionListener mListener;
    private final Resources mRes;
    private final TextStore mStore;
    private final String mTypedText;
    private final String mHint;

    private final Column mSaved;
    private final Column mHistory;
    private final Column[] mColumns;
    private Column mColumn;

    private final List<Integer> mActions = new ArrayList<>();
    private final List<String> mActionLabels = new ArrayList<>();
    private int mSelectedAction;
    private boolean mClearAsked;

    private boolean mPressed;
    private boolean mLongPressed;
    private float mTouchY;
    private final Runnable mLongPress = this::onLongPress;

    private final TextPaint mPaint = new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
    private final int mTextColor;
    private final int mHintColor;
    private final int mActionColor;
    private final int mFocusTextColor;
    private final float mTextSize;
    private final float mTitleSize;
    private final float mHintSize;
    private final int mTitleHeight;
    private final int mHintHeight;
    private final int mRowGap;
    private final int mRowPadding;
    private final int mColumnGap;

    // The place of everything, for this size of the view.
    private int mWidth;
    private int mHeight;
    private int mColumnWidth;
    private int mTop;
    private int mBottom;
    private int mRowHeight = 1;
    private int mShownRows = 1;

    /**
     * @param typedText the text of the field, which can be saved, or null.
     */
    TextsPanel(final MainKeyboardView view, final KeyboardActionListener listener,
            final String typedText) {
        mView = view;
        mListener = listener;
        final Context context = view.getContext();
        mRes = view.getResources();
        mStore = TextStore.getInstance(context);
        mTypedText = typedText;
        mHint = mRes.getString(R.string.texts_hint);

        final TypedArray colors = context.obtainStyledAttributes(R.styleable.TextsPanelColors);
        mTextColor = colors.getColor(R.styleable.TextsPanelColors_fkTextColor, 0);
        mHintColor = colors.getColor(R.styleable.TextsPanelColors_fkHintColor, 0);
        mActionColor = colors.getColor(R.styleable.TextsPanelColors_functionalTextColor, 0);
        colors.recycle();
        mFocusTextColor = context.getColor(R.color.fk_on_mint);
        mTextSize = mRes.getDimension(R.dimen.fk_texts_text);
        mTitleSize = mRes.getDimension(R.dimen.fk_texts_title);
        mHintSize = mRes.getDimension(R.dimen.fk_texts_hint);
        mTitleHeight = mRes.getDimensionPixelSize(R.dimen.fk_texts_title_height);
        mHintHeight = mRes.getDimensionPixelSize(R.dimen.fk_texts_hint_height);
        mRowGap = mRes.getDimensionPixelSize(R.dimen.fk_texts_row_gap);
        mRowPadding = mRes.getDimensionPixelSize(R.dimen.fk_texts_row_padding);
        mColumnGap = mRes.getDimensionPixelSize(R.dimen.fk_texts_column_gap);

        mSaved = new Column(mRes.getString(R.string.saved_texts));
        mHistory = new Column(mRes.getString(R.string.clipboard_history));
        mColumns = new Column[] { mSaved, mHistory };
        mColumn = mSaved;
        readRows();
        if (mStore.getSaved().isEmpty() && !mHistory.mRows.isEmpty()) {
            mColumn = mHistory;
        }
    }

    private void readRows() {
        mClearAsked = false;
        final List<String> saved = mStore.getSaved();
        mSaved.mRows.clear();
        addTexts(mSaved, saved);
        if (TextStore.canStore(mTypedText) && !saved.contains(mTypedText)) {
            addRow(mSaved, ROW_SAVE_TYPED, R.string.save_typed_text);
        }
        addRow(mSaved, ROW_EDIT, R.string.edit_saved_texts);

        mHistory.mRows.clear();
        if (Settings.getInstance().getCurrent().mClipboardHistoryEnabled) {
            addTexts(mHistory, mStore.getHistory());
            mHistory.mNote = mRes.getString(R.string.clipboard_history_empty);
        } else {
            mHistory.mNote = mRes.getString(R.string.clipboard_history_off);
        }
        if (!mHistory.mRows.isEmpty()) {
            addRow(mHistory, ROW_CLEAR, R.string.clear_clipboard_history);
        } else if (mColumn == mHistory) {
            mColumn = mSaved;
        }
        // The rows get their place before the next drawing.
        mWidth = 0;
        mView.invalidate();
    }

    private static void addTexts(final Column column, final List<String> texts) {
        for (final String text : texts) {
            final String start = text.length() > MAX_LABEL_LENGTH
                    ? text.substring(0, MAX_LABEL_LENGTH) : text;
            column.mRows.add(new Row(ROW_TEXT, text, start.trim().replaceAll("\\s+", " ")));
        }
    }

    private void addRow(final Column column, final int type, final int labelId) {
        column.mRows.add(new Row(type, null /* text */, mRes.getString(labelId)));
    }

    private Row getSelectedRow() {
        return mColumn.mRows.get(mColumn.mSelected);
    }

    // Moving

    boolean onArrow(final int keyCode) {
        if (mPressed) {
            return true;
        }
        final int step = (keyCode == KeyEvent.KEYCODE_DPAD_UP
                || keyCode == KeyEvent.KEYCODE_DPAD_LEFT) ? -1 : 1;
        if (keyCode == KeyEvent.KEYCODE_DPAD_UP || keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
            closeActions();
            final int count = mColumn.mRows.size();
            select(mColumn, (mColumn.mSelected + step + count) % count);
        } else if (!mActions.isEmpty()) {
            mSelectedAction = (mSelectedAction + step + mActions.size()) % mActions.size();
        } else {
            final Column other = (mColumn == mSaved) ? mHistory : mSaved;
            if (!other.mRows.isEmpty()) {
                // The row next to this one.
                final int row = other.mFirstShown + mColumn.mSelected - mColumn.mFirstShown;
                select(other, Math.min(row, other.mRows.size() - 1));
            }
        }
        mView.invalidate();
        return true;
    }

    private void select(final Column column, final int row) {
        if (column != mColumn || row != column.mSelected) {
            forgetClear();
        }
        mColumn = column;
        column.mSelected = row;
        showSelected(column);
    }

    private void showSelected(final Column column) {
        final int count = column.mRows.size();
        column.mSelected = Math.max(0, Math.min(column.mSelected, count - 1));
        int first = Math.min(column.mFirstShown, column.mSelected);
        first = Math.max(first, column.mSelected - mShownRows + 1);
        column.mFirstShown = Math.max(0, Math.min(first, count - mShownRows));
        column.mPlace = (count > mShownRows) ? (column.mSelected + 1) + "/" + count : null;
    }

    // Pressing: a short press chooses the row, a long one offers what can be done with its text

    void onPress() {
        mPressed = true;
        mLongPressed = false;
        AudioAndHapticFeedbackManager.getInstance().performAudioFeedback(Constants.CODE_UNSPECIFIED);
        mView.postDelayed(mLongPress, Settings.getInstance().getCurrent().mKeyLongpressTimeout);
        mView.invalidate();
    }

    void onLongPress() {
        mView.removeCallbacks(mLongPress);
        if (!mPressed || mLongPressed || !mActions.isEmpty()) {
            return;
        }
        final Row row = getSelectedRow();
        if (row.mType != ROW_TEXT) {
            return;
        }
        mLongPressed = true;
        mPressed = false;
        mSelectedAction = 0;
        if (mColumn == mHistory && !mStore.getSaved().contains(row.mText)) {
            addAction(ACTION_SAVE, R.string.save_text);
        } else if (mColumn == mSaved && mColumn.mSelected > 0) {
            addAction(ACTION_MOVE_TO_TOP, R.string.move_text_to_top);
        }
        addAction(ACTION_DELETE, R.string.delete_text);
        mView.invalidate();
    }

    void onRelease() {
        final boolean isShortPress = mPressed;
        cancelPress();
        if (!isShortPress) {
            return;
        }
        final Row row = getSelectedRow();
        if (mActions.isEmpty()) {
            choose(row);
        } else {
            performAction(mActions.get(mSelectedAction), row.mText);
        }
    }

    void cancelPress() {
        mPressed = false;
        mLongPressed = false;
        mView.removeCallbacks(mLongPress);
        mView.invalidate();
    }

    /** Goes one step back. Returns false when the list itself is to be closed. */
    boolean onBack() {
        cancelPress();
        if (mActions.isEmpty()) {
            return false;
        }
        closeActions();
        return true;
    }

    private void choose(final Row row) {
        switch (row.mType) {
        case ROW_TEXT:
            mView.hideTexts();
            mListener.onTextInput(row.mText);
            break;
        case ROW_SAVE_TYPED:
            mStore.addSaved(mTypedText);
            readRows();
            break;
        case ROW_EDIT:
            mView.hideTexts();
            mListener.onCustomRequest(Constants.CUSTOM_CODE_EDIT_SAVED_TEXTS);
            break;
        case ROW_CLEAR:
            if (mClearAsked) {
                mStore.clearHistory();
                readRows();
            } else {
                mClearAsked = true;
                setLabel(row, R.string.clear_clipboard_history_again);
            }
            break;
        }
    }

    private void forgetClear() {
        if (mClearAsked) {
            mClearAsked = false;
            setLabel(mHistory.mRows.get(mHistory.mRows.size() - 1),
                    R.string.clear_clipboard_history);
        }
    }

    private void setLabel(final Row row, final int labelId) {
        row.mLabel = mRes.getString(labelId);
        row.mShownLabel = fitToRow(row.mLabel);
        mView.invalidate();
    }

    private void addAction(final int action, final int labelId) {
        mActions.add(action);
        mActionLabels.add(mRes.getString(labelId));
    }

    private void closeActions() {
        mActions.clear();
        mActionLabels.clear();
    }

    private void performAction(final int action, final String text) {
        closeActions();
        switch (action) {
        case ACTION_SAVE:
            mStore.addSaved(text);
            break;
        case ACTION_MOVE_TO_TOP:
            mStore.moveSavedToTop(text);
            mColumn.mSelected = 0;
            break;
        case ACTION_DELETE:
            if (mColumn == mHistory) {
                mStore.removeFromHistory(text);
            } else {
                mStore.replaceSaved(text, null);
            }
            break;
        }
        readRows();
    }

    // Touch, for the remotes with a pointer

    boolean onTouchEvent(final MotionEvent event) {
        final float x = event.getX();
        final float y = event.getY();
        switch (event.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
            mTouchY = y;
            if (selectAt(x, y)) {
                onPress();
            } else {
                closeActions();
                mView.invalidate();
            }
            break;
        case MotionEvent.ACTION_MOVE:
            final int rows = Math.round((mTouchY - y) / mRowHeight);
            if (rows != 0 && !mLongPressed) {
                cancelPress();
                closeActions();
                mTouchY = y;
                scroll(rows);
            }
            break;
        case MotionEvent.ACTION_UP:
            onRelease();
            break;
        case MotionEvent.ACTION_CANCEL:
            cancelPress();
            break;
        }
        return true;
    }

    private void scroll(final int rows) {
        final int lastFirst = Math.max(0, mColumn.mRows.size() - mShownRows);
        mColumn.mFirstShown = Math.max(0, Math.min(mColumn.mFirstShown + rows, lastFirst));
        select(mColumn, Math.max(mColumn.mFirstShown,
                Math.min(mColumn.mSelected, mColumn.mFirstShown + mShownRows - 1)));
        mView.invalidate();
    }

    private boolean selectAt(final float x, final float y) {
        final Column column = (x < mHistory.mLeft) ? mSaved : mHistory;
        final float shownRow = (y - mTop) / (mRowHeight + mRowGap);
        final int row = column.mFirstShown + (int) shownRow;
        if (shownRow < 0 || shownRow >= mShownRows || row >= column.mRows.size()
                || x < column.mLeft || x >= column.mLeft + mColumnWidth) {
            return false;
        }
        if (column == mColumn && row == column.mSelected && !mActions.isEmpty()) {
            mSelectedAction = Math.min(mActions.size() - 1,
                    (int) ((x - column.mLeft) * mActions.size() / mColumnWidth));
            return true;
        }
        closeActions();
        select(column, row);
        return true;
    }

    // Drawing

    /** Only does something when the size of the view or the rows have changed. */
    private void layOut() {
        final int width = mView.getWidth();
        final int height = mView.getHeight();
        if (width == mWidth && height == mHeight) {
            return;
        }
        mWidth = width;
        mHeight = height;
        // The full-width keyboard has no padding of its own.
        final int minPadding = mRes.getDimensionPixelSize(R.dimen.fk_panel_padding_vertical);
        final int contentWidth = Math.min(mRes.getDimensionPixelSize(R.dimen.fk_texts_max_width),
                width - 2 * Math.max(minPadding, mView.getPaddingLeft()));
        mColumnWidth = (contentWidth - mColumnGap) / 2;
        mSaved.mLeft = (width - contentWidth) / 2;
        mHistory.mLeft = mSaved.mLeft + mColumnWidth + mColumnGap;
        mTop = Math.max(minPadding, mView.getPaddingTop()) + mTitleHeight;
        mBottom = height - Math.max(minPadding, mView.getPaddingBottom());

        final int rowsHeight = mBottom - mHintHeight - mTop + mRowGap;
        final int minRowHeight = mRes.getDimensionPixelSize(R.dimen.fk_texts_row_height);
        mShownRows = Math.max(1, rowsHeight / (minRowHeight + mRowGap));
        mRowHeight = Math.max(1, rowsHeight / mShownRows - mRowGap);

        for (final Column column : mColumns) {
            for (final Row row : column.mRows) {
                row.mShownLabel = fitToRow(row.mLabel);
                row.mLongLabel = null;
                if (!row.mShownLabel.equals(row.mLabel)) {
                    setText(FreshKeyFonts.regular(), mHintSize, mTextColor);
                    row.mLongLabel = TextUtils.ellipsize(row.mLabel, mPaint, contentWidth,
                            TextUtils.TruncateAt.MIDDLE).toString();
                }
            }
            column.mNoteLayout = null;
            if (column.mRows.isEmpty()) {
                setText(FreshKeyFonts.regular(), mTitleSize, mHintColor);
                column.mNoteLayout = StaticLayout.Builder.obtain(column.mNote, 0,
                        column.mNote.length(), mPaint, mColumnWidth)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL).build();
            }
            showSelected(column);
        }
    }

    private String fitToRow(final String label) {
        // The selected row is bold.
        setText(FreshKeyFonts.bold(), mTextSize, mTextColor);
        return TextUtils.ellipsize(label, mPaint, mColumnWidth - 2 * mRowPadding,
                TextUtils.TruncateAt.END).toString();
    }

    private void setText(final Typeface typeface, final float size, final int color) {
        mPaint.setTypeface(typeface);
        mPaint.setTextSize(size);
        mPaint.setColor(color);
    }

    void draw(final Canvas canvas) {
        layOut();
        for (final Column column : mColumns) {
            drawTitle(canvas, column);
            final int end = Math.min(column.mRows.size(), column.mFirstShown + mShownRows);
            for (int row = column.mFirstShown; row < end; row++) {
                if (column != mColumn || row != column.mSelected) {
                    drawRow(canvas, column, row, false /* selected */);
                }
            }
            if (column.mNoteLayout != null) {
                setText(FreshKeyFonts.regular(), mTitleSize, mHintColor);
                mPaint.setTextAlign(Align.LEFT);
                canvas.translate(column.mLeft, mTop);
                column.mNoteLayout.draw(canvas);
                canvas.translate(-column.mLeft, -mTop);
            }
        }
        final String longLabel = getSelectedRow().mLongLabel;
        setText(FreshKeyFonts.regular(), mHintSize, longLabel == null ? mHintColor : mTextColor);
        mPaint.setTextAlign(Align.CENTER);
        canvas.drawText(longLabel == null ? mHint : longLabel, mWidth / 2f,
                mBottom - mPaint.descent(), mPaint);
        // The last one, because it is larger than the others.
        if (mActions.isEmpty()) {
            drawRow(canvas, mColumn, mColumn.mSelected, true /* selected */);
        } else {
            drawActions(canvas);
        }
    }

    private void drawTitle(final Canvas canvas, final Column column) {
        final float baseline = mTop - mTitleHeight + mTitleSize;
        setText(FreshKeyFonts.bold(), mTitleSize, mHintColor);
        mPaint.setTextAlign(Align.LEFT);
        canvas.drawText(column.mTitle, column.mLeft, baseline, mPaint);
        if (column.mPlace != null) {
            mPaint.setTextAlign(Align.RIGHT);
            canvas.drawText(column.mPlace, column.mLeft + mColumnWidth, baseline, mPaint);
        }
    }

    private int getRowTop(final Column column, final int row) {
        return mTop + (row - column.mFirstShown) * (mRowHeight + mRowGap);
    }

    private void drawRow(final Canvas canvas, final Column column, final int index,
            final boolean selected) {
        final Row row = column.mRows.get(index);
        final int top = getRowTop(column, index);
        canvas.translate(column.mLeft, top);
        drawBox(canvas, mColumnWidth, selected);
        setText(selected || row.mType != ROW_TEXT ? FreshKeyFonts.bold() : FreshKeyFonts.regular(),
                mTextSize, selected ? mFocusTextColor
                        : row.mType == ROW_TEXT ? mTextColor : mActionColor);
        mPaint.setTextAlign(Align.LEFT);
        canvas.drawText(row.mShownLabel, mRowPadding, getBaseline(), mPaint);
        canvas.translate(-column.mLeft, -top);
    }

    private void drawActions(final Canvas canvas) {
        final int top = getRowTop(mColumn, mColumn.mSelected);
        final int count = mActions.size();
        final int width = (mColumnWidth - (count - 1) * mRowGap) / count;
        // The selected one is the last, like the rows.
        for (int i = 1; i <= count; i++) {
            final int index = (mSelectedAction + i) % count;
            final boolean selected = index == mSelectedAction;
            final int left = mColumn.mLeft + index * (width + mRowGap);
            canvas.translate(left, top);
            drawBox(canvas, width, selected);
            setText(FreshKeyFonts.bold(), mTextSize, selected ? mFocusTextColor : mActionColor);
            mPaint.setTextAlign(Align.CENTER);
            canvas.drawText(mActionLabels.get(index), width / 2f, getBaseline(), mPaint);
            canvas.translate(-left, -top);
        }
    }

    private void drawBox(final Canvas canvas, final int width, final boolean selected) {
        if (selected) {
            mView.drawHighlight(canvas, width, mRowHeight, mPressed);
        } else {
            mView.drawTextBox(canvas, width, mRowHeight);
        }
    }

    private float getBaseline() {
        return (mRowHeight - mPaint.ascent() - mPaint.descent()) / 2;
    }
}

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

package com.deferino.freshkey.keyboard.internal;

import com.deferino.freshkey.ime.common.Constants;
import com.deferino.freshkey.keyboard.Key;
import com.deferino.freshkey.keyboard.KeyboardId;

import java.util.ArrayList;
import java.util.List;

/**
 * Arranges the keys of a loaded keyboard for the minimal TV style. The keys stand in an even grid in
 * the middle of a full-width panel and the confirm key is on the right of the grid. Delete goes to
 * the end of the first row and Shift to the bottom row; the cells that become free get punctuation.
 * It works on the keys of any layout, so the layout files of the languages stay as they are.
 */
public final class MinimalKeyLayout {
    /** The punctuation for the free cells, the most useful first... */
    private static final String PUNCTUATION_BY_USE = ".,-@/_?!':;";
    /** ...and the order in which it is put on the keyboard. */
    private static final String PUNCTUATION_IN_ORDER = "?!':;@_/,.-";

    /** Width of a cell in the proportion to the distance between two rows. */
    private static final float CELL_ASPECT = 1.12f;
    /** Distance from the grid to the confirm key and the width of that key, in cells. */
    private static final float CONFIRM_KEY_DISTANCE = 0.6f;
    private static final float CONFIRM_KEY_WIDTH = 2.6f;
    /** The smallest distance from the confirm key to the edge of the panel, in cells. */
    private static final float EDGE_DISTANCE = 0.4f;
    /** Width of the number and phone layouts, in cells. */
    private static final float NUMBER_LAYOUT_WIDTH = 7.5f;

    /** The place of the rows and columns. All the pages of a language have the same one. */
    public static final class Grid {
        final int mRowCount;
        final int mColumns;
        final int mFirstRowY;
        final float mRowDistance;
        final int mKeyHeight;
        final float mGap;

        Grid(final int rowCount, final int columns, final int firstRowY, final float rowDistance,
                final int keyHeight, final float gap) {
            mRowCount = rowCount;
            mColumns = columns;
            mFirstRowY = firstRowY;
            mRowDistance = rowDistance;
            mKeyHeight = keyHeight;
            mGap = gap;
        }
    }

    private final KeyboardParams mParams;
    private final Grid mBaseGrid;
    private final List<List<Key>> mRows = new ArrayList<>();
    private final List<Key> mKeys = new ArrayList<>();
    private float mGap;
    private int mRowCount;
    private float mRowDistance;
    private int mFirstRowY;
    private int mKeyHeight;
    private float mCellWidth;
    private float mGridLeft;

    private MinimalKeyLayout(final KeyboardParams params, final Grid baseGrid) {
        mParams = params;
        mBaseGrid = baseGrid;
    }

    /**
     * @param baseGrid the grid of the letters, so that the keys stay in place when the page is
     *     changed, or null when these are the letters.
     */
    public static void arrange(final KeyboardParams params, final Grid baseGrid) {
        final MinimalKeyLayout layout = new MinimalKeyLayout(params, baseGrid);
        if (!layout.readRows()) {
            return;
        }
        if (params.mId.mElementId >= KeyboardId.ELEMENT_PHONE) {
            layout.arrangeNumberLayout();
        } else {
            layout.arrangeLetterLayout();
        }
        layout.replaceKeys();
    }

    private boolean readRows() {
        List<Key> row = null;
        for (final Key key : mParams.mSortedKeys) {
            if (key.isSpacer()) {
                continue;
            }
            if (row == null || row.get(0).getY() != key.getY()) {
                row = new ArrayList<>();
                mRows.add(row);
            }
            row.add(key);
        }
        if (mRows.size() < 2) {
            return false;
        }
        final Key firstKey = mRows.get(0).get(0);
        final Key lastRowKey = mRows.get(mRows.size() - 1).get(0);
        mGap = mParams.mVerticalGap;
        mFirstRowY = firstKey.getY();
        mKeyHeight = firstKey.getHeight();
        mRowCount = mRows.size();
        mRowDistance = (float)(lastRowKey.getY() - mFirstRowY) / (mRowCount - 1);
        if (mBaseGrid != null && mBaseGrid.mRowCount >= mRowCount) {
            mRowCount = mBaseGrid.mRowCount;
            mFirstRowY = mBaseGrid.mFirstRowY;
            mRowDistance = mBaseGrid.mRowDistance;
            mKeyHeight = mBaseGrid.mKeyHeight;
            mGap = mBaseGrid.mGap;
        }
        return true;
    }

    /** The number and phone layouts keep their arrangement and only become narrower. */
    private void arrangeNumberLayout() {
        setGrid(0);
        final float width = Math.min(mCellWidth * NUMBER_LAYOUT_WIDTH, mParams.mOccupiedWidth);
        final float left = (mParams.mOccupiedWidth - width) / 2;
        final float scale = width / mParams.mOccupiedWidth;
        for (final List<Key> row : mRows) {
            for (final Key key : row) {
                mKeys.add(key.moveTo(left + key.getX() * scale, key.getY(),
                        key.getWidth() * scale, key.getHeight(),
                        mParams.mHorizontalGap * scale / 2, mGap / 2));
            }
        }
    }

    private void arrangeLetterLayout() {
        // Take the function keys out of the rows.
        final Key shift = take(Constants.CODE_SHIFT);
        final Key delete = take(Constants.CODE_DELETE);
        final Key symbols = take(Constants.CODE_SWITCH_ALPHA_SYMBOL);
        final Key language = take(Constants.CODE_LANGUAGE_SWITCH);
        final Key texts = take(Constants.CODE_TEXTS);
        final Key copy = take(Constants.CODE_COPY);
        final Key paste = take(Constants.CODE_PASTE);
        final Key space = take(Constants.CODE_SPACE);
        final Key left = take(Constants.CODE_CURSOR_LEFT);
        final Key right = take(Constants.CODE_CURSOR_RIGHT);
        final Key enter = take(Constants.CODE_ENTER);
        final Key shiftEnter = take(Constants.CODE_SHIFT_ENTER);
        final Key confirm = (enter != null) ? enter : shiftEnter;
        // What is left of the bottom row goes to the free cells of the other rows, or to its own
        // row when the letters have more rows than this page.
        final List<Key> bottomKeys = mRows.remove(mRows.size() - 1);
        final int lastRow = mRowCount - 1;
        while (mRows.size() < lastRow) {
            mRows.add(new ArrayList<Key>());
        }

        int letters = 0;
        int longestRow = 0;
        for (int row = 0; row < lastRow; row++) {
            letters += mRows.get(row).size();
            longestRow = Math.max(longestRow, mRows.get(row).size());
        }
        final int used = letters + (delete != null ? 1 : 0) + (paste != null ? 1 : 0)
                + bottomKeys.size();
        int columns = longestRow + 1;
        if (mBaseGrid != null) {
            columns = Math.max(columns, mBaseGrid.mColumns);
        }
        while (columns * lastRow < used) {
            columns++;
        }
        setGrid(columns);

        // The free cells are filled from the last one, so that the keys are close to the bottom row.
        final List<Key> fillers = mParams.mId.isAlphabetKeyboard()
                ? getPunctuation(columns * lastRow - used, bottomKeys) : new ArrayList<Key>();
        fillers.addAll(bottomKeys);
        for (int row = lastRow - 1; row >= 0; row--) {
            final Key last = (row == 0) ? delete : (row == lastRow - 1) ? paste : null;
            final List<Key> keys = mRows.get(row);
            final int freeCells = columns - (last != null ? 1 : 0) - keys.size();
            final int firstFiller = Math.max(0, fillers.size() - freeCells);
            keys.addAll(fillers.subList(firstFiller, fillers.size()));
            fillers.subList(firstFiller, fillers.size()).clear();
            for (int column = 0; column < keys.size(); column++) {
                place(keys.get(column), row, column, 1);
            }
            place(last, row, columns - 1, 1);
        }

        // Bottom row: the space bar takes the cells between the function keys.
        int startColumn = 0;
        int endColumn = columns;
        startColumn += place(symbols, lastRow, startColumn, 1);
        startColumn += place(shift, lastRow, startColumn, 1);
        startColumn += place(language, lastRow, startColumn, 1);
        startColumn += place(texts, lastRow, startColumn, 1);
        endColumn -= place(right, lastRow, endColumn - 1, 1);
        endColumn -= place(left, lastRow, endColumn - 1, 1);
        endColumn -= place(copy, lastRow, endColumn - 1, 1);
        place(space, lastRow, startColumn, endColumn - startColumn);

        if (confirm != null) {
            final Key sideKey = moveToRow(confirm, mRowCount / 2,
                    mGridLeft + (columns + CONFIRM_KEY_DISTANCE) * mCellWidth,
                    CONFIRM_KEY_WIDTH * mCellWidth).asConfirmKey(mParams.mId.mConfirmLabel);
            mKeys.add(sideKey);
            mParams.mSideKey = sideKey;
        }
        mParams.mMinimalGrid =
                new Grid(mRowCount, columns, mFirstRowY, mRowDistance, mKeyHeight, mGap);
    }

    private void setGrid(final int columns) {
        // The grid is in the middle of the panel: the space for the confirm key is on both sides.
        final float widthInCells = columns
                + 2 * (CONFIRM_KEY_DISTANCE + CONFIRM_KEY_WIDTH + EDGE_DISTANCE);
        mCellWidth = Math.min(mRowDistance * CELL_ASPECT * mParams.mId.mMinimalStyleScale,
                mParams.mOccupiedWidth / widthInCells);
        mGridLeft = (mParams.mOccupiedWidth - columns * mCellWidth) / 2;
    }

    /** Removes the keys with the code from the rows and returns the first one, or null. */
    private Key take(final int code) {
        Key found = null;
        for (final List<Key> row : mRows) {
            for (int i = row.size() - 1; i >= 0; i--) {
                if (row.get(i).getCode() == code) {
                    final Key key = row.remove(i);
                    if (found == null) {
                        found = key;
                    }
                }
            }
        }
        return found;
    }

    /** Returns keys for the most useful punctuation that is not on the keyboard yet. */
    private List<Key> getPunctuation(final int count, final List<Key> bottomKeys) {
        final List<Key> punctuation = new ArrayList<>();
        final StringBuilder chosen = new StringBuilder();
        for (int i = 0; i < PUNCTUATION_BY_USE.length() && chosen.length() < count; i++) {
            final char character = PUNCTUATION_BY_USE.charAt(i);
            final String label = getLocalLabel(character);
            if (!isInRow(label, bottomKeys) && !isInRows(label)) {
                chosen.append(character);
            }
        }
        for (int i = 0; i < PUNCTUATION_IN_ORDER.length(); i++) {
            final char character = PUNCTUATION_IN_ORDER.charAt(i);
            if (chosen.indexOf(String.valueOf(character)) >= 0) {
                final String label = getLocalLabel(character);
                punctuation.add(new Key(label, KeyboardIconsSet.ICON_UNDEFINED, label.codePointAt(0),
                        null /* outputText */, null /* hintLabel */, 0 /* labelFlags */,
                        Key.BACKGROUND_TYPE_NORMAL, 0, 0, 0, 0, 0, 0, 0, 0));
            }
        }
        return punctuation;
    }

    /** The comma and the period of the language, like the Arabic comma, and the others as they are. */
    private String getLocalLabel(final char character) {
        final String name = (character == ',') ? "keyspec_comma"
                : (character == '.') ? "keyspec_period" : null;
        final String text = (name == null) ? null : mParams.mTextsSet.getText(name);
        return (text != null && text.codePointCount(0, text.length()) == 1)
                ? text : String.valueOf(character);
    }

    private boolean isInRows(final String label) {
        for (final List<Key> row : mRows) {
            if (isInRow(label, row)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isInRow(final String label, final List<Key> row) {
        for (final Key key : row) {
            if (label.equals(key.getLabel())) {
                return true;
            }
        }
        return false;
    }

    /** Puts the key in the cell. Returns the number of the cells taken: 0 when there is no key. */
    private int place(final Key key, final int row, final int column, final int span) {
        if (key == null) {
            return 0;
        }
        mKeys.add(moveToRow(key, row, mGridLeft + column * mCellWidth, span * mCellWidth));
        return span;
    }

    private Key moveToRow(final Key key, final int row, final float x, final float width) {
        return key.moveTo(x + mGap / 2, mFirstRowY + row * mRowDistance, width - mGap, mKeyHeight,
                mGap / 2, mGap / 2);
    }

    private void replaceKeys() {
        mParams.mSortedKeys.clear();
        mParams.mShiftKeys.clear();
        mParams.mAltCodeKeysWhileTyping.clear();
        for (final Key key : mKeys) {
            mParams.onAddKey(key);
        }
        mParams.mMostCommonKeyWidth = Math.round(mCellWidth - mGap);
        mParams.mMostCommonKeyHeight = mKeyHeight;
    }
}

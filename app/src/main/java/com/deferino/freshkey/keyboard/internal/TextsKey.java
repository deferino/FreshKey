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

import java.util.ArrayList;
import java.util.List;

/**
 * Adds the key that opens the saved texts and the clipboard history to a loaded keyboard. It is on
 * the left of the space bar and takes its place from it, so the other keys stay where they are. It
 * works on the keys of any layout, so the layout files of the languages stay as they are.
 */
public final class TextsKey {
    /** The part of a wide space bar that the key can take at most. */
    private static final float MAX_PART_OF_SPACE = 1 / 3f;
    /** Below this width, in common keys, the space bar has nothing to give. */
    private static final float MIN_SPACE_WIDTH = 2.0f;
    /** Width of the key when the whole row makes place for it, in common keys. */
    private static final float WIDTH_IN_FULL_ROW = 0.8f;

    private TextsKey() {
        // This utility class is not publicly instantiable.
    }

    public static void addTo(final KeyboardParams params) {
        Key space = null;
        for (final Key key : params.mSortedKeys) {
            if (key.getCode() == Constants.CODE_SPACE) {
                space = key;
            }
        }
        if (space == null) {
            return;
        }
        final float gap = params.mHorizontalGap;
        final float commonWidth = params.mMostCommonKeyWidth;
        final float spaceWidth = space.getWidth();
        if (spaceWidth >= commonWidth * MIN_SPACE_WIDTH) {
            final float width = Math.min(commonWidth, spaceWidth * MAX_PART_OF_SPACE);
            params.mSortedKeys.remove(space);
            params.onAddKey(newKey(params, space, space.getX(), width));
            params.onAddKey(move(params, space, space.getX() + width + gap,
                    spaceWidth - width - gap));
            return;
        }

        // The languages with a short space bar: all the keys of the row become a little narrower.
        final List<Key> row = new ArrayList<>();
        for (final Key key : params.mSortedKeys) {
            if (key.getY() == space.getY() && !key.isSpacer()) {
                row.add(key);
            }
        }
        final Key last = row.get(row.size() - 1);
        final float left = row.get(0).getX();
        final float rowWidth = last.getX() + last.getWidth() - left + gap;
        final float newCell = commonWidth * WIDTH_IN_FULL_ROW + gap;
        final float scale = rowWidth / (rowWidth + newCell);
        params.mSortedKeys.removeAll(row);
        float x = left;
        for (final Key key : row) {
            if (key == space) {
                params.onAddKey(newKey(params, space, x, newCell * scale - gap));
                x += newCell * scale;
            }
            final float cell = (key.getWidth() + gap) * scale;
            params.onAddKey(move(params, key, x, cell - gap));
            x += cell;
        }
    }

    private static Key newKey(final KeyboardParams params, final Key space, final float x,
            final float width) {
        final float gap = params.mHorizontalGap / 2;
        final float verticalGap = params.mVerticalGap / 2;
        return new Key(null /* label */,
                KeyboardIconsSet.getIconId(KeyboardIconsSet.NAME_TEXTS_KEY), Constants.CODE_TEXTS,
                null /* outputText */, null /* hintLabel */, 0 /* labelFlags */,
                Key.BACKGROUND_TYPE_FUNCTIONAL, x, space.getY(), width, space.getHeight(),
                gap, gap, verticalGap, verticalGap);
    }

    private static Key move(final KeyboardParams params, final Key key, final float x,
            final float width) {
        return key.moveTo(x, key.getY(), width, key.getHeight(), params.mHorizontalGap / 2,
                params.mVerticalGap / 2);
    }
}

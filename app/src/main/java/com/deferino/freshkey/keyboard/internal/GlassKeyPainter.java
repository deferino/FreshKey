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

import android.content.Context;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Shader;

import com.deferino.freshkey.R;
import com.deferino.freshkey.keyboard.Key;

import java.util.List;

/**
 * Draws the keys of the glass and aurora themes, without their labels, with one drawing command. A
 * drawable per key can't be put together by the graphics library when it has a picture or a
 * gradient: a frame takes about 30% longer then. One command is not slower than the plain keys of
 * the other themes.
 *
 * Every key is a 3x3 grid, like a nine-patch, so that only the middle of the picture is stretched.
 * The picture is a white key that gets the colors of the theme, or three keys under each other that
 * have their own colors: a letter, a function key and the confirm key.
 */
public final class GlassKeyPainter {
    private static final int GRID = 4;
    private static final int VERTICES_PER_KEY = GRID * GRID;
    private static final int INDICES_PER_KEY = (GRID - 1) * (GRID - 1) * 6;
    /** The part of the picture that is never stretched, from each of its sides. */
    private static final float CORNER_RATIO = 0.35f;

    private final Paint mPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final int mSize;
    private final float mMargin;
    private final boolean mHasPictureForEveryKind;
    private final int mKeyColor;
    private final int mActionColor;
    private final int mDoneColor;

    private float[] mPositions;
    private float[] mTexturePositions;
    private int[] mColors;
    private short[] mIndices;
    private int mKeyCount;

    /** @param margin the place around the key in the picture, which is drawn outside of the key. */
    public GlassKeyPainter(final Context context, final int pictureId, final float margin) {
        final Resources res = context.getResources();
        final Bitmap picture = BitmapFactory.decodeResource(res, pictureId);
        mSize = picture.getWidth();
        mMargin = margin;
        mHasPictureForEveryKind = picture.getHeight() > mSize;
        mPaint.setShader(new BitmapShader(picture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        final TypedArray colors = context.obtainStyledAttributes(R.styleable.GlassKeyColors);
        mKeyColor = colors.getColor(R.styleable.GlassKeyColors_fkGlassKeyColor, 0);
        mActionColor = colors.getColor(R.styleable.GlassKeyColors_fkGlassActionColor, 0);
        mDoneColor = colors.getColor(R.styleable.GlassKeyColors_fkGlassDoneColor, 0);
        colors.recycle();
    }

    /** Prepares the drawing. To be called when the keyboard changes. */
    public void setKeys(final List<Key> keys) {
        final int size = keys.size();
        if (mPositions == null || mPositions.length < size * VERTICES_PER_KEY * 2) {
            mPositions = new float[size * VERTICES_PER_KEY * 2];
            mTexturePositions = new float[size * VERTICES_PER_KEY * 2];
            // The array of the colors has to be as long as the one of the positions.
            mColors = new int[size * VERTICES_PER_KEY * 2];
            mIndices = new short[size * INDICES_PER_KEY];
            setIndices(size);
        }
        mKeyCount = 0;
        for (final Key key : keys) {
            if (!key.isSpacer() && key.hasBackground()) {
                if (key.isActionKey() || key.isLocked()) {
                    addKey(key, mDoneColor, 2 /* kind */);
                } else if (key.isFunctionKey()) {
                    addKey(key, mActionColor, 1 /* kind */);
                } else {
                    addKey(key, mKeyColor, 0 /* kind */);
                }
            }
        }
    }

    private void setIndices(final int size) {
        int index = 0;
        for (int key = 0; key < size; key++) {
            for (int row = 0; row < GRID - 1; row++) {
                for (int column = 0; column < GRID - 1; column++) {
                    final int topLeft = key * VERTICES_PER_KEY + row * GRID + column;
                    mIndices[index++] = (short)topLeft;
                    mIndices[index++] = (short)(topLeft + 1);
                    mIndices[index++] = (short)(topLeft + GRID);
                    mIndices[index++] = (short)(topLeft + 1);
                    mIndices[index++] = (short)(topLeft + GRID + 1);
                    mIndices[index++] = (short)(topLeft + GRID);
                }
            }
        }
    }

    private void addKey(final Key key, final int color, final int kind) {
        // Corners in their own size, but smaller when the key is too small for them.
        final float textureCorner = mSize * CORNER_RATIO;
        final float width = key.getWidth() + 2 * mMargin;
        final float height = key.getHeight() + 2 * mMargin;
        final float corner = Math.min(textureCorner, Math.min(width, height) / 2.0f);
        final float textureTop = mHasPictureForEveryKind ? kind * mSize : 0;
        int vertex = mKeyCount * VERTICES_PER_KEY;
        for (int row = 0; row < GRID; row++) {
            for (int column = 0; column < GRID; column++) {
                mPositions[vertex * 2] =
                        key.getX() - mMargin + getGridPosition(column, width, corner);
                mPositions[vertex * 2 + 1] =
                        key.getY() - mMargin + getGridPosition(row, height, corner);
                mTexturePositions[vertex * 2] = getGridPosition(column, mSize, textureCorner);
                mTexturePositions[vertex * 2 + 1] =
                        textureTop + getGridPosition(row, mSize, textureCorner);
                mColors[vertex] = color;
                vertex++;
            }
        }
        mKeyCount++;
    }

    private static float getGridPosition(final int line, final float size, final float corner) {
        return line == 0 ? 0 : line == 1 ? corner : line == 2 ? size - corner : size;
    }

    public void draw(final Canvas canvas) {
        canvas.drawVertices(Canvas.VertexMode.TRIANGLES, mKeyCount * VERTICES_PER_KEY * 2,
                mPositions, 0, mTexturePositions, 0, mColors, 0,
                mIndices, 0, mKeyCount * INDICES_PER_KEY, mPaint);
    }
}

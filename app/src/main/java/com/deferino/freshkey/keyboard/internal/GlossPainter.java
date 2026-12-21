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
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import com.deferino.freshkey.R;

/**
 * Draws the shapes of the aurora theme that look like polished glass: the focused key, and without
 * key frames the space bar and the confirm key. They are a round rectangle of any size with a
 * gradient, a light on the edge, a reflection in one corner and a small shadow. There is only a
 * handful of them on the screen: the other keys are in the picture of the {@link GlassKeyPainter}.
 */
public final class GlossPainter {
    private static final int SHADOW_STEPS = 4;
    /** Width of the shadow on the sides, in the proportion to the one under the shape. */
    private static final float SIDE_SHADOW = 0.4f;
    // The reflections, in degrees from the right side, clockwise.
    private static final float CIRCLE_LIGHT_START = 28;
    private static final float CIRCLE_LIGHT_SWEEP = 100;
    private static final float CORNER_LIGHT_START = 8;
    private static final float CORNER_LIGHT_SWEEP = 82;
    private static final float BAR_LIGHT_START = 190;
    private static final float BAR_LIGHT_SWEEP = 80;

    // The middle and the radius of the gradient of the focused key, and the part of its height that
    // shines, in the proportion to its size.
    private static final float FOCUS_CENTER_X = 0.5f;
    private static final float FOCUS_CENTER_Y = 0.28f;
    private static final float FOCUS_RADIUS = 0.82f;
    private static final float SHINE_HEIGHT = 0.25f;

    /** The paints of one kind of shape. The gradients are for one pixel and get its size. */
    private static final class Glass {
        final Paint mFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint mRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint mShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Shader mFill;
        private final Shader mRim;
        private final Matrix mMatrix = new Matrix();
        private final RectF mShape = new RectF();

        Glass(final Context context, final Shader fill, final int rimId, final int shadowColorId) {
            final Resources res = context.getResources();
            mFill = fill;
            mRim = newVerticalGradient(res, rimId);
            mRimPaint.setStyle(Paint.Style.STROKE);
            mRimPaint.setStrokeWidth(res.getDimension(R.dimen.fk_aurora_rim));
            mShadowPaint.setColor(context.getColor(shadowColorId));
        }

        void fitTo(final RectF shape) {
            if (shape.equals(mShape)) {
                return;
            }
            mShape.set(shape);
            mMatrix.setScale(shape.width(), shape.height());
            mMatrix.postTranslate(shape.left, shape.top);
            mFill.setLocalMatrix(mMatrix);
            mRim.setLocalMatrix(mMatrix);
            mFillPaint.setShader(mFill);
            mRimPaint.setShader(mRim);
        }
    }

    private final Glass mFocus;
    private final Glass mBar;
    private final Glass mConfirm;
    private final Paint mLightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mShinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Shader mShine;
    private final Matrix mShineMatrix = new Matrix();
    private float mShineTop;
    private float mShineHeight;
    private final float mLightInset;
    private final float mShadowStep;
    private final RectF mRect = new RectF();

    public GlossPainter(final Context context) {
        final Resources res = context.getResources();
        mFocus = new Glass(context, new RadialGradient(FOCUS_CENTER_X, FOCUS_CENTER_Y, FOCUS_RADIUS,
                res.getIntArray(R.array.fk_aurora_focus_fill), null /* positions: even */,
                Shader.TileMode.CLAMP),
                R.array.fk_aurora_focus_rim, R.color.fk_aurora_focus_shadow);
        mBar = new Glass(context, newVerticalGradient(res, R.array.fk_aurora_bar_fill),
                R.array.fk_aurora_bar_rim, R.color.fk_aurora_shadow);
        mConfirm = new Glass(context, newVerticalGradient(res, R.array.fk_aurora_done_fill),
                R.array.fk_aurora_bar_rim, R.color.fk_aurora_shadow);
        mShine = newVerticalGradient(res, R.array.fk_aurora_focus_shine);
        mLightPaint.setStyle(Paint.Style.STROKE);
        mLightPaint.setStrokeCap(Paint.Cap.ROUND);
        mLightPaint.setStrokeWidth(res.getDimension(R.dimen.fk_aurora_rim));
        mLightPaint.setColor(context.getColor(R.color.fk_aurora_light));
        mLightInset = res.getDimension(R.dimen.fk_aurora_light_inset);
        mShadowStep = res.getDimension(R.dimen.fk_aurora_shadow_step);
    }

    private static Shader newVerticalGradient(final Resources res, final int colorsId) {
        return new LinearGradient(0, 0, 0, 1, res.getIntArray(colorsId),
                null /* positions: even */, Shader.TileMode.CLAMP);
    }

    /** Draws the focused key. While it is pressed it has no shadow. */
    public void drawFocus(final Canvas canvas, final RectF shape, final float radius,
            final boolean pressed) {
        if (!pressed) {
            drawShadow(canvas, shape, radius, mFocus.mShadowPaint);
        }
        drawGlass(canvas, shape, radius, mFocus);
        drawShine(canvas, shape, radius);
        mRect.set(shape);
        mRect.inset(mLightInset, mLightInset);
        if (shape.width() <= 2 * radius) {
            canvas.drawArc(mRect, CIRCLE_LIGHT_START, CIRCLE_LIGHT_SWEEP, false, mLightPaint);
            return;
        }
        final float lightRadius = radius - mLightInset;
        final float cornerLeft = mRect.right - lightRadius;
        final float bottom = mRect.bottom;
        canvas.drawLine(cornerLeft - lightRadius, bottom, cornerLeft, bottom, mLightPaint);
        mRect.left = mRect.right - 2 * lightRadius;
        mRect.top = bottom - 2 * lightRadius;
        canvas.drawArc(mRect, CORNER_LIGHT_START, CORNER_LIGHT_SWEEP, false, mLightPaint);
    }

    // The bright part at the top of the focused key: the upper end of a smaller shape in it.
    private void drawShine(final Canvas canvas, final RectF shape, final float radius) {
        final float inset = mLightInset / 2;
        final float height = shape.height() * SHINE_HEIGHT;
        if (shape.top != mShineTop || height != mShineHeight) {
            mShineTop = shape.top;
            mShineHeight = height;
            mShineMatrix.setScale(1, height);
            mShineMatrix.postTranslate(0, shape.top);
            mShine.setLocalMatrix(mShineMatrix);
            mShinePaint.setShader(mShine);
        }
        mRect.set(shape);
        mRect.inset(inset, inset);
        canvas.save();
        canvas.clipRect(shape.left, shape.top, shape.right, shape.top + height);
        canvas.drawRoundRect(mRect, radius - inset, radius - inset, mShinePaint);
        canvas.restore();
    }

    /** Draws the space bar or the confirm key of the styles without key frames. */
    public void drawBar(final Canvas canvas, final RectF shape, final float radius,
            final boolean isConfirm) {
        final Glass glass = isConfirm ? mConfirm : mBar;
        drawShadow(canvas, shape, radius, glass.mShadowPaint);
        drawGlass(canvas, shape, radius, glass);
        mRect.set(shape);
        mRect.inset(mLightInset, mLightInset);
        final float lightRadius = radius - mLightInset;
        mRect.right = mRect.left + 2 * lightRadius;
        mRect.bottom = mRect.top + 2 * lightRadius;
        canvas.drawArc(mRect, BAR_LIGHT_START, BAR_LIGHT_SWEEP, false, mLightPaint);
    }

    /** Draws the box behind a text of the list, of which there are many. */
    public void drawBox(final Canvas canvas, final RectF shape, final float radius) {
        drawGlass(canvas, shape, radius, mBar);
    }

    private void drawGlass(final Canvas canvas, final RectF shape, final float radius,
            final Glass glass) {
        glass.fitTo(shape);
        canvas.drawRoundRect(shape, radius, radius, glass.mFillPaint);
        final float inset = glass.mRimPaint.getStrokeWidth() / 2;
        mRect.set(shape);
        mRect.inset(inset, inset);
        canvas.drawRoundRect(mRect, radius - inset, radius - inset, glass.mRimPaint);
    }

    // Steps of different sizes on top of each other, so that the shadow fades outwards.
    private void drawShadow(final Canvas canvas, final RectF shape, final float radius,
            final Paint paint) {
        for (int step = SHADOW_STEPS; step > 0; step--) {
            final float extent = step * mShadowStep;
            final float side = extent * SIDE_SHADOW;
            canvas.drawRoundRect(shape.left - side, shape.top, shape.right + side,
                    shape.bottom + extent, radius + side, radius + side, paint);
        }
    }
}

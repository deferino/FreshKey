/*
 * Copyright (C) 2010 The Android Open Source Project
 * Modified for FreshKey. See NOTICE for the list of copyright holders.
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
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Paint.Align;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;

import java.util.HashSet;

import com.deferino.freshkey.R;
import com.deferino.freshkey.keyboard.internal.GlassKeyPainter;
import com.deferino.freshkey.keyboard.internal.GlossPainter;
import com.deferino.freshkey.keyboard.internal.KeyDrawParams;
import com.deferino.freshkey.keyboard.internal.KeyVisualAttributes;
import com.deferino.freshkey.ime.common.Constants;
import com.deferino.freshkey.ime.utils.FreshKeyFonts;
import com.deferino.freshkey.ime.utils.TypefaceUtils;

/**
 * A view that renders a virtual {@link Keyboard}.
 *
 * @attr ref R.styleable#KeyboardView_keyBackground
 * @attr ref R.styleable#KeyboardView_functionalKeyBackground
 * @attr ref R.styleable#KeyboardView_spacebarBackground
 * @attr ref R.styleable#KeyboardView_spacebarIconWidthRatio
 * @attr ref R.styleable#Keyboard_Key_keyLabelFlags
 * @attr ref R.styleable#KeyboardView_keyHintLetterPadding
 * @attr ref R.styleable#KeyboardView_keyShiftedLetterHintPadding
 * @attr ref R.styleable#KeyboardView_keyTextShadowRadius
 * @attr ref R.styleable#KeyboardView_verticalCorrection
 * @attr ref R.styleable#Keyboard_Key_keyTypeface
 * @attr ref R.styleable#Keyboard_Key_keyLetterSize
 * @attr ref R.styleable#Keyboard_Key_keyLabelSize
 * @attr ref R.styleable#Keyboard_Key_keyLargeLetterRatio
 * @attr ref R.styleable#Keyboard_Key_keyLargeLabelRatio
 * @attr ref R.styleable#Keyboard_Key_keyHintLetterRatio
 * @attr ref R.styleable#Keyboard_Key_keyShiftedLetterHintRatio
 * @attr ref R.styleable#Keyboard_Key_keyHintLabelRatio
 * @attr ref R.styleable#Keyboard_Key_keyLabelOffCenterRatio
 * @attr ref R.styleable#Keyboard_Key_keyHintLabelOffCenterRatio
 * @attr ref R.styleable#Keyboard_Key_keyPreviewTextRatio
 * @attr ref R.styleable#Keyboard_Key_keyTextColor
 * @attr ref R.styleable#Keyboard_Key_keyTextColorDisabled
 * @attr ref R.styleable#Keyboard_Key_keyTextShadowColor
 * @attr ref R.styleable#Keyboard_Key_keyHintLetterColor
 * @attr ref R.styleable#Keyboard_Key_keyHintLabelColor
 * @attr ref R.styleable#Keyboard_Key_keyShiftedLetterHintInactivatedColor
 * @attr ref R.styleable#Keyboard_Key_keyShiftedLetterHintActivatedColor
 * @attr ref R.styleable#Keyboard_Key_keyPreviewTextColor
 */
public class KeyboardView extends View {
    // XML attributes
    private final KeyVisualAttributes mKeyVisualAttributes;
    // Default keyLabelFlags from {@link KeyboardTheme}.
    // Currently only "alignHintLabelToBottom" is supported.
    private final int mDefaultKeyLabelFlags;
    private final float mKeyHintLetterPadding;
    private final float mKeyShiftedLetterHintPadding;
    private final float mKeyTextShadowRadius;
    private final float mVerticalCorrection;
    private final Drawable mKeyBackground;
    private final Drawable mFunctionalKeyBackground;
    private final Drawable mSpacebarBackground;
    private final Rect mKeyBackgroundPadding = new Rect();
    private static final float KET_TEXT_SHADOW_RADIUS_DISABLED = -1.0f;

    // The maximum key label width in the proportion to the key width.
    private static final float MAX_LABEL_RATIO = 0.90f;

    // Main keyboard
    // TODO: Consider having a dummy keyboard object to make this @NonNull
    private Keyboard mKeyboard;
    private final KeyDrawParams mKeyDrawParams = new KeyDrawParams();

    // Drawing
    /** True if all keys should be drawn */
    private boolean mInvalidateAllKeys;
    /** The keys that should be drawn */
    private final HashSet<Key> mInvalidatedKeys = new HashSet<>();
    /** The working rectangle for clipping */
    private final Rect mClipRect = new Rect();
    /** The keyboard bitmap buffer for faster updates */
    private Bitmap mOffscreenBuffer;
    /** The canvas for the above mutable keyboard bitmap */
    private final Canvas mOffscreenCanvas = new Canvas();
    private final Paint mPaint = new Paint();
    private final Paint.FontMetrics mFontMetrics = new Paint.FontMetrics();
    private Key mFocusedKey;
    private final Paint mFocusPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mFocusRect = new RectF();
    private final Drawable mFocusHalo;
    private final int mFocusHaloExtent;
    private final int mFocusGrowth;
    private final float mFocusRadius;
    private final float mFocusTextScale;
    protected final int mFocusTextColor;
    private final int mFocusHintColor;
    protected final ColorFilter mFocusIconFilter;
    // Colour of the confirm key icon, or null for the colour of the other function keys.
    private final ColorFilter mActionIconFilter;
    private boolean mCenteredMode = false;
    private boolean mFloatingMode = false;
    private final Paint mCardBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int mCardBorderColor;
    private final RectF mCardBorderRect = new RectF();
    private final float mCardRadius;
    // Glass theme: the light on the edges. The color is 0 in the other themes.
    private final int mGlossColor;
    private final int mFocusTopColor;
    private final Paint mFocusGlossPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int mGlossKeyHeight;
    // Draws all the keys of the glass theme at once, or null when they are drawn one by one.
    private final GlassKeyPainter mGlassKeyPainter;
    // Draws the focused key and the other shapes of the aurora theme, or null in the other themes.
    private final GlossPainter mGlossPainter;

    // Whether every key has a box behind it. Without the boxes the labels are right on the panel.
    private boolean mKeyFrames = true;

    // Panel of the glass theme for the labels that have no box behind them.
    private final Drawable mPanelBackground;
    private final Drawable mFlatPanelBackground;

    // Size of an icon in the proportion to the key height.
    private final float mKeyIconRatio;

    // Minimal TV style, and the other styles without key frames: only the space bar, the confirm
    // key and the highlighted key have a shape.
    private static final int GLOW_STEPS = 4;
    private static final float MAX_CIRCLE_ASPECT = 1.4f;
    private static final float MAX_LABEL_RATIO_IN_CIRCLE = 0.78f;
    private boolean mMinimalStyle = false;
    private final Paint mBarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mConfirmPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int mConfirmTextColor;
    private final float mGlowStepSize;
    private final float mBarHeightRatio;

    public KeyboardView(final Context context, final AttributeSet attrs) {
        this(context, attrs, R.attr.keyboardViewStyle);
    }

    public KeyboardView(final Context context, final AttributeSet attrs, final int defStyle) {
        super(context, attrs, defStyle);

        final TypedArray keyboardViewAttr = context.obtainStyledAttributes(attrs,
                R.styleable.KeyboardView, defStyle, R.style.KeyboardView);
        mKeyBackground = keyboardViewAttr.getDrawable(R.styleable.KeyboardView_keyBackground);
        mKeyBackground.getPadding(mKeyBackgroundPadding);
        final Drawable functionalKeyBackground = keyboardViewAttr.getDrawable(
                R.styleable.KeyboardView_functionalKeyBackground);
        mFunctionalKeyBackground = (functionalKeyBackground != null) ? functionalKeyBackground
                : mKeyBackground;
        final Drawable spacebarBackground = keyboardViewAttr.getDrawable(
                R.styleable.KeyboardView_spacebarBackground);
        mSpacebarBackground = (spacebarBackground != null) ? spacebarBackground : mKeyBackground;
        mKeyHintLetterPadding = keyboardViewAttr.getDimension(
                R.styleable.KeyboardView_keyHintLetterPadding, 0.0f);
        mKeyShiftedLetterHintPadding = keyboardViewAttr.getDimension(
                R.styleable.KeyboardView_keyShiftedLetterHintPadding, 0.0f);
        mKeyTextShadowRadius = keyboardViewAttr.getFloat(
                R.styleable.KeyboardView_keyTextShadowRadius, KET_TEXT_SHADOW_RADIUS_DISABLED);
        mVerticalCorrection = keyboardViewAttr.getDimension(
                R.styleable.KeyboardView_verticalCorrection, 0.0f);
        mCardBorderColor = keyboardViewAttr.getColor(R.styleable.KeyboardView_cardBorderColor, 0);
        mCardBorderPaint.setColor(mCardBorderColor);
        mActionIconFilter = keyboardViewAttr.hasValue(R.styleable.KeyboardView_actionKeyIconColor)
                ? new PorterDuffColorFilter(keyboardViewAttr.getColor(
                        R.styleable.KeyboardView_actionKeyIconColor, 0), PorterDuff.Mode.SRC_IN)
                : null;
        mGlossColor = keyboardViewAttr.getColor(R.styleable.KeyboardView_glossColor, 0);
        mFocusTopColor = keyboardViewAttr.getColor(R.styleable.KeyboardView_focusTopColor, 0);
        mPanelBackground = getBackground();
        mFlatPanelBackground = keyboardViewAttr.getDrawable(
                R.styleable.KeyboardView_flatPanelBackground);
        final int glassKeyPictureId = keyboardViewAttr.getResourceId(
                R.styleable.KeyboardView_glassKeyPicture, 0);
        // The hardware accelerated canvas has drawVertices() since Android 10.
        mGlassKeyPainter = (glassKeyPictureId != 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                ? new GlassKeyPainter(context, glassKeyPictureId, keyboardViewAttr.getDimension(
                        R.styleable.KeyboardView_glassKeyMargin, 0)) : null;
        mGlossPainter = keyboardViewAttr.getBoolean(R.styleable.KeyboardView_glossyShapes, false)
                ? new GlossPainter(context) : null;
        final Resources res = getResources();
        mCardRadius = keyboardViewAttr.getDimension(R.styleable.KeyboardView_panelRadius,
                res.getDimension(R.dimen.fk_panel_radius));
        mFocusRadius = keyboardViewAttr.getDimension(R.styleable.KeyboardView_focusRadius,
                res.getDimension(R.dimen.fk_key_radius));
        mConfirmTextColor = keyboardViewAttr.getColor(
                R.styleable.KeyboardView_actionKeyIconColor, 0);
        keyboardViewAttr.recycle();

        final TypedArray keyAttr = context.obtainStyledAttributes(attrs,
                R.styleable.Keyboard_Key, defStyle, R.style.KeyboardView);
        mDefaultKeyLabelFlags = keyAttr.getInt(R.styleable.Keyboard_Key_keyLabelFlags, 0);
        mKeyVisualAttributes = KeyVisualAttributes.newInstance(keyAttr);
        keyAttr.recycle();

        mPaint.setAntiAlias(true);

        mCardBorderPaint.setStyle(Paint.Style.STROKE);
        mCardBorderPaint.setStrokeWidth(res.getDimension(R.dimen.fk_panel_border));
        mFocusGlossPaint.setStyle(Paint.Style.STROKE);
        mFocusGlossPaint.setStrokeWidth(res.getDimension(R.dimen.fk_panel_border));
        mKeyIconRatio = res.getFraction(R.fraction.fk_key_icon_ratio, 1, 1);
        mFocusPaint.setColor(context.getColor(R.color.fk_mint));
        mFocusHalo = context.getDrawable(R.drawable.fk_halo);
        mFocusGrowth = res.getDimensionPixelSize(R.dimen.fk_focus_growth);
        mFocusHaloExtent = res.getDimensionPixelSize(R.dimen.fk_halo_extent);
        mFocusTextScale = res.getFraction(R.fraction.fk_focus_text_scale, 1, 1);
        mFocusTextColor = context.getColor(R.color.fk_on_mint);
        mFocusHintColor = context.getColor(R.color.fk_on_mint_secondary);
        mFocusIconFilter = new PorterDuffColorFilter(mFocusTextColor, PorterDuff.Mode.SRC_IN);

        final TypedArray themeAttr = context.obtainStyledAttributes(R.styleable.FreshKeyColors);
        mBarPaint.setColor(themeAttr.getColor(R.styleable.FreshKeyColors_fkKeyColor, 0));
        mConfirmPaint.setColor(themeAttr.getColor(R.styleable.FreshKeyColors_fkDoneColor, 0));
        themeAttr.recycle();
        mGlowPaint.setColor(context.getColor(R.color.fk_glow_step));
        mGlowStepSize = res.getDimension(R.dimen.fk_glow_step_size);
        mBarHeightRatio = res.getFraction(R.fraction.fk_minimal_bar_height, 1, 1);
    }

    private static void blendAlpha(final Paint paint, final int alpha) {
        final int color = paint.getColor();
        paint.setARGB((paint.getAlpha() * alpha) / Constants.Color.ALPHA_OPAQUE,
                Color.red(color), Color.green(color), Color.blue(color));
    }

    /**
     * Attaches a keyboard to this view. The keyboard can be switched at any time and the
     * view will re-layout itself to accommodate the keyboard.
     * @see Keyboard
     * @see #getKeyboard()
     * @param keyboard the keyboard to display in this view
     */
    public void setKeyboard(final Keyboard keyboard) {
        mKeyboard = keyboard;
        final int keyHeight = keyboard.mMostCommonKeyHeight;
        mKeyDrawParams.updateParams(keyHeight, mKeyVisualAttributes);
        mKeyDrawParams.updateParams(keyHeight, keyboard.mKeyVisualAttributes);
        updateFocusGloss(keyHeight);
        if (mGlassKeyPainter != null) {
            mGlassKeyPainter.setKeys(keyboard.getSortedKeys());
        }
        invalidateAllKeys();
        requestLayout();
    }

    // The shaders of the glass theme are only made again when the size changes. A key is drawn from
    // its own top left corner, so one shader is enough for all of them.
    private void updateFocusGloss(final int keyHeight) {
        if (mGlossColor == 0 || keyHeight == mGlossKeyHeight) {
            return;
        }
        mGlossKeyHeight = keyHeight;
        mFocusPaint.setShader(new LinearGradient(0, 0, 0, keyHeight,
                mFocusTopColor, mFocusPaint.getColor(), Shader.TileMode.CLAMP));
        mFocusGlossPaint.setShader(new LinearGradient(0, 0, 0, keyHeight,
                mGlossColor, Color.TRANSPARENT, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onSizeChanged(final int width, final int height, final int oldWidth,
            final int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        if (mGlossColor == 0 || width == 0 || height == 0) {
            return;
        }
        // Bright in the top left corner and in the opposite one. The paint has to be opaque for that.
        mCardBorderPaint.setAlpha(Constants.Color.ALPHA_OPAQUE);
        mCardBorderPaint.setShader(new LinearGradient(0, 0, width, height,
                new int[] { mGlossColor, mCardBorderColor, mGlossColor },
                null /* positions: even */, Shader.TileMode.CLAMP));
    }

    /**
     * Returns the current keyboard being displayed by this view.
     * @return the currently attached keyboard
     * @see #setKeyboard(Keyboard)
     */
    public Keyboard getKeyboard() {
        return mKeyboard;
    }

    public void setCenteredMode(final boolean centered, final boolean floating) {
        mCenteredMode = centered;
        mFloatingMode = centered && floating;
        if (centered) {
            final Resources res = getResources();
            final int padH = res.getDimensionPixelSize(R.dimen.fk_panel_padding_horizontal);
            final int padTop = res.getDimensionPixelSize(R.dimen.fk_panel_padding_vertical);
            final int padBottom = floating
                    ? res.getDimensionPixelSize(R.dimen.fk_panel_padding_bottom_floating) : padTop;
            final float cornerRadius = mCardRadius;
            setPadding(padH, padTop, padH, padBottom);
            if (getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                final ViewGroup.MarginLayoutParams lp =
                        (ViewGroup.MarginLayoutParams) getLayoutParams();
                lp.bottomMargin = floating
                        ? res.getDimensionPixelSize(R.dimen.fk_floating_margin) : 0;
                setLayoutParams(lp);
            }
            setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(final View view, final Outline outline) {
                    final int bottom = floating
                            ? view.getHeight()
                            : view.getHeight() + Math.round(cornerRadius);
                    outline.setRoundRect(0, 0, view.getWidth(), bottom, cornerRadius);
                }
            });
            setClipToOutline(true);
        } else {
            setPadding(0, 0, 0, 0);
            if (getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                final ViewGroup.MarginLayoutParams lp =
                        (ViewGroup.MarginLayoutParams) getLayoutParams();
                lp.bottomMargin = 0;
                setLayoutParams(lp);
            }
            setClipToOutline(false);
        }
        invalidateAllKeys();
        requestLayout();
    }

    /** Switches the minimal TV style. To be called after {@link #setCenteredMode}. */
    public void setMinimalStyle(final boolean enabled) {
        mMinimalStyle = enabled;
        updatePanelBackground();
        if (enabled) {
            final Resources res = getResources();
            setPadding(0, res.getDimensionPixelSize(R.dimen.fk_minimal_padding_top),
                    0, res.getDimensionPixelSize(R.dimen.fk_minimal_padding_bottom));
        }
    }

    /** Switches the boxes behind the keys. The minimal TV style never has them. */
    public void setKeyFrames(final boolean enabled) {
        if (mKeyFrames != enabled) {
            mKeyFrames = enabled;
            updatePanelBackground();
            invalidateAllKeys();
        }
    }

    private void updatePanelBackground() {
        if (mFlatPanelBackground == null) {
            return;
        }
        final Drawable background = mMinimalStyle || !mKeyFrames
                ? mFlatPanelBackground : mPanelBackground;
        if (getBackground() != background) {
            setBackground(background);
        }
    }

    public void setFocusedKey(final Key key) {
        if (mFocusedKey == key) {
            return;
        }
        final Key oldKey = mFocusedKey;
        mFocusedKey = key;
        if (!isHardwareAccelerated()) {
            // The glow of the focused key covers a part of the keys around it.
            invalidateAllKeys();
            return;
        }
        if (oldKey != null) {
            invalidateKey(oldKey);
        }
        if (mFocusedKey != null) {
            invalidateKey(mFocusedKey);
        }
    }

    public Key getFocusedKey() {
        return mFocusedKey;
    }

    protected float getVerticalCorrection() {
        return mVerticalCorrection;
    }

    protected KeyDrawParams getKeyDrawParams() {
        return mKeyDrawParams;
    }

    @Override
    protected void onMeasure(final int widthMeasureSpec, final int heightMeasureSpec) {
        final Keyboard keyboard = getKeyboard();
        if (keyboard == null) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            return;
        }
        // The main keyboard expands to the entire this {@link KeyboardView}.
        final int width = keyboard.mOccupiedWidth + getPaddingLeft() + getPaddingRight();
        final int height = keyboard.mOccupiedHeight + getPaddingTop() + getPaddingBottom();
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(final Canvas canvas) {
        super.onDraw(canvas);
        if (canvas.isHardwareAccelerated()) {
            onDrawKeyboard(canvas);
            drawPanelBorder(canvas);
            return;
        }

        final boolean bufferNeedsUpdates = mInvalidateAllKeys || !mInvalidatedKeys.isEmpty();
        if (bufferNeedsUpdates || mOffscreenBuffer == null) {
            if (maybeAllocateOffscreenBuffer()) {
                mInvalidateAllKeys = true;
                // TODO: Stop using the offscreen canvas even when in software rendering
                mOffscreenCanvas.setBitmap(mOffscreenBuffer);
            }
            onDrawKeyboard(mOffscreenCanvas);
        }
        canvas.drawBitmap(mOffscreenBuffer, 0.0f, 0.0f, null);
        drawPanelBorder(canvas);
    }

    protected final void drawPanelBorder(final Canvas canvas) {
        if (mCenteredMode) {
            drawCenteredCardBorder(canvas);
        } else if (mMinimalStyle) {
            final float y = mCardBorderPaint.getStrokeWidth() * 0.5f;
            canvas.drawLine(0, y, getWidth(), y, mCardBorderPaint);
        }
    }

    private void drawCenteredCardBorder(final Canvas canvas) {
        final float halfStroke = mCardBorderPaint.getStrokeWidth() * 0.5f;
        final float bottom = mFloatingMode
                ? getHeight() - halfStroke
                : getHeight() + mCardRadius;
        final float cornerRadius = mCardRadius - halfStroke;
        mCardBorderRect.set(
                halfStroke, halfStroke,
                getWidth() - halfStroke, bottom);
        canvas.drawRoundRect(mCardBorderRect, cornerRadius, cornerRadius, mCardBorderPaint);
    }

    private boolean maybeAllocateOffscreenBuffer() {
        final int width = getWidth();
        final int height = getHeight();
        if (width == 0 || height == 0) {
            return false;
        }
        if (mOffscreenBuffer != null && mOffscreenBuffer.getWidth() == width
                && mOffscreenBuffer.getHeight() == height) {
            return false;
        }
        freeOffscreenBuffer();
        mOffscreenBuffer = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        return true;
    }

    private void freeOffscreenBuffer() {
        mOffscreenCanvas.setBitmap(null);
        mOffscreenCanvas.setMatrix(null);
        if (mOffscreenBuffer != null) {
            mOffscreenBuffer.recycle();
            mOffscreenBuffer = null;
        }
    }

    private void onDrawKeyboard(final Canvas canvas) {
        final Keyboard keyboard = getKeyboard();
        if (keyboard == null) {
            return;
        }

        final Paint paint = mPaint;
        final Drawable background = getBackground();
        // Calculate clip region and set.
        final boolean drawAllKeys = mInvalidateAllKeys || mInvalidatedKeys.isEmpty();
        final boolean isHardwareAccelerated = canvas.isHardwareAccelerated();
        // TODO: Confirm if it's really required to draw all keys when hardware acceleration is on.
        if (drawAllKeys || isHardwareAccelerated) {
            if (!isHardwareAccelerated && background != null) {
                // Need to draw keyboard background on {@link #mOffscreenBuffer}.
                canvas.drawColor(Color.BLACK, PorterDuff.Mode.CLEAR);
                background.draw(canvas);
            }
            if (mGlassKeyPainter != null && mKeyFrames && !mMinimalStyle
                    && isHardwareAccelerated) {
                canvas.translate(getPaddingLeft(), getPaddingTop());
                mGlassKeyPainter.draw(canvas);
                canvas.translate(-getPaddingLeft(), -getPaddingTop());
            }
            // Draw all keys. The focused key is the last one: it is larger than the others.
            Key focusedKey = null;
            for (final Key key : keyboard.getSortedKeys()) {
                if (key == mFocusedKey) {
                    focusedKey = key;
                } else {
                    onDrawKey(key, canvas, paint);
                }
            }
            if (focusedKey != null) {
                onDrawKey(focusedKey, canvas, paint);
            }
        } else {
            for (final Key key : mInvalidatedKeys) {
                if (!keyboard.hasKey(key)) {
                    continue;
                }
                if (background != null) {
                    // Need to redraw key's background on {@link #mOffscreenBuffer}.
                    final int x = key.getX() + getPaddingLeft();
                    final int y = key.getY() + getPaddingTop();
                    mClipRect.set(x, y, x + key.getWidth(), y + key.getHeight());
                    canvas.save();
                    canvas.clipRect(mClipRect);
                    canvas.drawColor(Color.BLACK, PorterDuff.Mode.CLEAR);
                    background.draw(canvas);
                    canvas.restore();
                }
                onDrawKey(key, canvas, paint);
            }
        }

        mInvalidatedKeys.clear();
        mInvalidateAllKeys = false;
    }

    private void onDrawKey(final Key key, final Canvas canvas,
            final Paint paint) {
        final int keyDrawX = key.getX() + getPaddingLeft();
        final int keyDrawY = key.getY() + getPaddingTop();
        canvas.translate(keyDrawX, keyDrawY);

        final KeyVisualAttributes attr = key.getVisualAttributes();
        final KeyDrawParams params = mKeyDrawParams.mayCloneAndUpdateParams(key.getHeight(), attr);
        params.mAnimAlpha = Constants.Color.ALPHA_OPAQUE;

        if (!key.isSpacer()) {
            if (mMinimalStyle) {
                onDrawFlatKeyShape(key, canvas);
            } else if (isHighlighted(key) && (mKeyFrames || mGlossPainter == null)) {
                onDrawKeyHighlight(key, canvas);
            } else if (!mKeyFrames) {
                onDrawFlatKeyShape(key, canvas);
            } else if (mGlassKeyPainter == null || !canvas.isHardwareAccelerated()) {
                final Drawable background = key.selectBackgroundDrawable(
                        mKeyBackground, mFunctionalKeyBackground, mSpacebarBackground);
                if (background != null) {
                    onDrawKeyBackground(key, canvas, background);
                }
            }
        }
        onDrawKeyTopVisuals(key, canvas, paint, params);

        canvas.translate(-keyDrawX, -keyDrawY);
    }

    /** Whether the key is drawn as a bright key with dark text: the focused and the pressed key. */
    protected boolean isHighlighted(final Key key) {
        return key == mFocusedKey || key.isPressed();
    }

    // The focused key grows a little and glows. While it is pressed it goes back to its own size.
    private void onDrawKeyHighlight(final Key key, final Canvas canvas) {
        drawHighlight(canvas, key.getWidth(), key.getHeight(), key.isPressed());
    }

    /** Draws the bright box of the focus from the corner of the canvas. */
    protected final void drawHighlight(final Canvas canvas, final int width, final int height,
            final boolean pressed) {
        if (mGlossPainter != null) {
            final int growth = pressed ? 0 : mFocusGrowth;
            mFocusRect.set(-growth, -growth, width + growth, height + growth);
            mGlossPainter.drawFocus(canvas, mFocusRect, mFocusRadius, pressed);
            return;
        }
        int growth = 0;
        if (!pressed) {
            growth = mFocusGrowth;
            final int extent = mFocusHaloExtent;
            mFocusHalo.setBounds(-extent, -extent, width + extent, height + extent);
            mFocusHalo.draw(canvas);
        }
        mFocusRect.set(-growth, -growth, width + growth, height + growth);
        canvas.drawRoundRect(mFocusRect, mFocusRadius, mFocusRadius, mFocusPaint);
        drawFocusGloss(canvas, mFocusRadius);
    }

    /** Draws the box behind a text of the list, in the styles that have boxes. */
    protected final void drawTextBox(final Canvas canvas, final int width, final int height) {
        if (!mKeyFrames || mMinimalStyle) {
            return;
        }
        if (mGlossPainter != null) {
            mFocusRect.set(0, 0, width, height);
            mGlossPainter.drawBox(canvas, mFocusRect, mFocusRadius);
        } else {
            canvas.drawRoundRect(0, 0, width, height, mFocusRadius, mFocusRadius, mBarPaint);
        }
    }

    private boolean isSpaceBar(final Key key) {
        return key.getCode() == Constants.CODE_SPACE
                && mKeyboard.mIconsSet.getIconDrawable(key.getIconId()) == null;
    }

    // A circle, or a bar for the wide keys. Puts the shape of the key into mFocusRect, from the
    // corner of the key, and returns its radius.
    private float setFlatShape(final Key key) {
        final float keyWidth = key.getWidth();
        final float keyHeight = key.getHeight();
        final boolean isWide = keyWidth > keyHeight * MAX_CIRCLE_ASPECT;
        final boolean isBar = isWide && (isSpaceBar(key) || key.isActionKey());
        final float height = isBar ? keyHeight * mBarHeightRatio : Math.min(keyWidth, keyHeight);
        // The keys of the phone layout have the digit and its letters next to each other.
        // A label like ?123 is as wide as a circle, which only the minimal style makes smaller.
        final boolean hasWideLabel = key.isAlignLabelOffCenter()
                || (!mMinimalStyle && key.getLabel() != null && key.getLabel().length() > 1);
        final float width = isBar || (isWide && hasWideLabel) ? keyWidth : height;
        mFocusRect.set((keyWidth - width) / 2, (keyHeight - height) / 2,
                (keyWidth + width) / 2, (keyHeight + height) / 2);
        return height / 2;
    }

    private void onDrawFlatKeyShape(final Key key, final Canvas canvas) {
        final boolean highlighted = isHighlighted(key);
        final Paint paint;
        if (highlighted) {
            paint = mFocusPaint;
        } else if (key.isActionKey() || key.isLocked()) {
            paint = mConfirmPaint;
        } else if (isSpaceBar(key)) {
            paint = mBarPaint;
        } else {
            return;
        }
        final boolean glows = highlighted && !key.isPressed();
        final float growth = glows ? mFocusGrowth : 0;
        final float radius = setFlatShape(key) + growth;
        mFocusRect.inset(-growth, -growth);
        if (mGlossPainter != null) {
            if (highlighted) {
                mGlossPainter.drawFocus(canvas, mFocusRect, radius, key.isPressed());
            } else {
                mGlossPainter.drawBar(canvas, mFocusRect, radius, paint == mConfirmPaint);
            }
            return;
        }
        if (glows) {
            // Steps of different sizes on top of each other, so that the glow fades outwards.
            for (int step = GLOW_STEPS; step > 0; step--) {
                final float extent = step * mGlowStepSize;
                canvas.drawRoundRect(mFocusRect.left - extent, mFocusRect.top - extent,
                        mFocusRect.right + extent, mFocusRect.bottom + extent,
                        radius + extent, radius + extent, mGlowPaint);
            }
        }
        canvas.drawRoundRect(mFocusRect, radius, radius, paint);
        if (highlighted) {
            drawFocusGloss(canvas, radius);
        }
    }

    private void drawFocusGloss(final Canvas canvas, final float radius) {
        if (mGlossColor != 0) {
            final float inset = mFocusGlossPaint.getStrokeWidth() / 2;
            mFocusRect.inset(inset, inset);
            canvas.drawRoundRect(mFocusRect, radius - inset, radius - inset, mFocusGlossPaint);
        }
    }

    // Draw key background.
    protected void onDrawKeyBackground(final Key key, final Canvas canvas,
            final Drawable background) {
        final int keyWidth = key.getWidth();
        final int keyHeight = key.getHeight();
        final Rect padding = mKeyBackgroundPadding;
        final int bgWidth = keyWidth + padding.left + padding.right;
        final int bgHeight = keyHeight + padding.top + padding.bottom;
        final int bgX = -padding.left;
        final int bgY = -padding.top;
        final Rect bounds = background.getBounds();
        if (bgWidth != bounds.right || bgHeight != bounds.bottom) {
            background.setBounds(0, 0, bgWidth, bgHeight);
        }
        canvas.translate(bgX, bgY);
        background.draw(canvas);
        canvas.translate(-bgX, -bgY);
    }

    // Draw key top visuals.
    protected void onDrawKeyTopVisuals(final Key key,final Canvas canvas,
            final Paint paint, final KeyDrawParams params) {
        final int keyWidth = key.getWidth();
        final int keyHeight = key.getHeight();
        final float centerX = keyWidth * 0.5f;
        final float centerY = keyHeight * 0.5f;
        final boolean highlighted = isHighlighted(key);

        // Draw key label.
        final Keyboard keyboard = getKeyboard();
        final Drawable icon = (keyboard == null) ? null
                : key.getIcon(keyboard.mIconsSet, params.mAnimAlpha);
        float labelX = centerX;
        float labelBaseline = centerY;
        final String label = key.getLabel();
        if (label != null) {
            final Typeface typeface = key.selectTypeface(params);
            paint.setTypeface(highlighted && typeface == FreshKeyFonts.regular()
                    ? FreshKeyFonts.bold() : typeface);
            paint.setTextSize(key.selectTextSize(params) * (highlighted ? mFocusTextScale : 1.0f));
            if (!key.needsAutoXScale() && (label.length() > 1 || keyWidth < keyHeight)) {
                // Keep the label inside the key when the keyboard is set to be tall and narrow.
                final float maxWidth = mMinimalStyle
                        ? Math.min(keyWidth, keyHeight) * MAX_LABEL_RATIO_IN_CIRCLE
                        : keyWidth * MAX_LABEL_RATIO;
                final float textWidth = TypefaceUtils.getStringWidth(label, paint);
                if (textWidth > maxWidth) {
                    paint.setTextSize(paint.getTextSize() * maxWidth / textWidth);
                }
            }
            final float labelCharHeight = TypefaceUtils.getReferenceCharHeight(paint);
            final float labelCharWidth = TypefaceUtils.getReferenceCharWidth(paint);

            // Vertical label text alignment.
            labelBaseline = centerY + labelCharHeight / 2.0f;

            // Horizontal label text alignment
            if (key.isAlignLabelOffCenter()) {
                // The label is placed off center of the key. Used mainly on "phone number" layout.
                labelX = centerX + params.mLabelOffCenterRatio * labelCharWidth;
                paint.setTextAlign(Align.LEFT);
            } else {
                labelX = centerX;
                paint.setTextAlign(Align.CENTER);
            }
            if (key.needsAutoXScale()) {
                final float ratio = Math.min(1.0f, (keyWidth * MAX_LABEL_RATIO) /
                        TypefaceUtils.getStringWidth(label, paint));
                if (key.needsAutoScale()) {
                    final float autoSize = paint.getTextSize() * ratio;
                    paint.setTextSize(autoSize);
                } else {
                    paint.setTextScaleX(ratio);
                }
            }

            paint.setColor(highlighted ? mFocusTextColor
                    : mMinimalStyle && key.isActionKey() ? mConfirmTextColor
                    : key.selectTextColor(params));
            // Set a drop shadow for the text if the shadow radius is positive value.
            if (mKeyTextShadowRadius > 0.0f) {
                paint.setShadowLayer(mKeyTextShadowRadius, 0.0f, 0.0f, params.mTextShadowColor);
            } else {
                paint.clearShadowLayer();
            }

            blendAlpha(paint, params.mAnimAlpha);
            canvas.drawText(label, 0, label.length(), labelX, labelBaseline, paint);
            // Turn off drop shadow and reset x-scale.
            paint.clearShadowLayer();
            paint.setTextScaleX(1.0f);
        }

        // Draw hint label.
        final String hintLabel = key.getHintLabel();
        // The edge of the circle of the minimal style would run through a letter in the corner.
        if (hintLabel != null && !(mMinimalStyle && highlighted && !key.hasHintLabel())) {
            paint.setTextSize(key.selectHintTextSize(params));
            paint.setColor(highlighted ? mFocusHintColor : key.selectHintTextColor(params));
            // TODO: Should add a way to specify type face for hint letters
            paint.setTypeface(FreshKeyFonts.bold());
            blendAlpha(paint, params.mAnimAlpha);
            final float labelCharHeight = TypefaceUtils.getReferenceCharHeight(paint);
            final float labelCharWidth = TypefaceUtils.getReferenceCharWidth(paint);
            final float hintX, hintBaseline;
            if (key.hasHintLabel()) {
                // The hint label is placed just right of the key label. Used mainly on
                // "phone number" layout.
                hintX = labelX + params.mHintLabelOffCenterRatio * labelCharWidth;
                if (key.isAlignHintLabelToBottom(mDefaultKeyLabelFlags)) {
                    hintBaseline = labelBaseline;
                } else {
                    hintBaseline = centerY + labelCharHeight / 2.0f;
                }
                paint.setTextAlign(Align.LEFT);
            } else if (key.hasShiftedLetterHint()) {
                // The hint label is placed at top-right corner of the key. Used mainly on tablet.
                hintX = keyWidth - mKeyShiftedLetterHintPadding - labelCharWidth / 2.0f;
                paint.getFontMetrics(mFontMetrics);
                hintBaseline = -mFontMetrics.top;
                paint.setTextAlign(Align.CENTER);
            } else { // key.hasHintLetter()
                // The hint letter is placed at top-right corner of the key. Used mainly on phone.
                final float hintDigitWidth = TypefaceUtils.getReferenceDigitWidth(paint);
                final float hintLabelWidth = TypefaceUtils.getStringWidth(hintLabel, paint);
                hintX = keyWidth - mKeyHintLetterPadding
                        - Math.max(hintDigitWidth, hintLabelWidth) / 2.0f;
                hintBaseline = -paint.ascent();
                paint.setTextAlign(Align.CENTER);
            }
            final float adjustmentY = params.mHintLabelVerticalAdjustment * labelCharHeight;
            canvas.drawText(
                    hintLabel, 0, hintLabel.length(), hintX, hintBaseline + adjustmentY, paint);
        }

        // Draw key icon.
        if (label == null && icon != null) {
            final float iconScale = Math.min(
                    keyHeight * mKeyIconRatio / icon.getIntrinsicHeight(),
                    keyWidth * MAX_LABEL_RATIO / icon.getIntrinsicWidth());
            final int iconWidth = Math.round(icon.getIntrinsicWidth() * iconScale);
            final int iconHeight = Math.round(icon.getIntrinsicHeight() * iconScale);
            final int iconY;
            if (key.isAlignIconToBottom() && !mMinimalStyle) {
                iconY = keyHeight - iconHeight;
            } else {
                iconY = (keyHeight - iconHeight) / 2; // Align vertically center.
            }
            final int iconX = (keyWidth - iconWidth) / 2; // Align horizontally center.
            icon.setColorFilter(highlighted ? mFocusIconFilter
                    : key.isActionKey() ? mActionIconFilter : null);
            drawIcon(canvas, icon, iconX, iconY, iconWidth, iconHeight);
        }
    }

    protected static void drawIcon(final Canvas canvas, final Drawable icon,
            final int x, final int y, final int width, final int height) {
        canvas.translate(x, y);
        icon.setBounds(0, 0, width, height);
        icon.draw(canvas);
        canvas.translate(-x, -y);
    }

    public Paint newLabelPaint(final Key key) {
        final Paint paint = new Paint();
        paint.setAntiAlias(true);
        if (key == null) {
            paint.setTypeface(mKeyDrawParams.mTypeface);
            paint.setTextSize(mKeyDrawParams.mLabelSize);
        } else {
            paint.setColor(key.selectTextColor(mKeyDrawParams));
            paint.setTypeface(key.selectTypeface(mKeyDrawParams));
            paint.setTextSize(key.selectTextSize(mKeyDrawParams));
        }
        return paint;
    }

    /**
     * Requests a redraw of the entire keyboard. Calling {@link #invalidate} is not sufficient
     * because the keyboard renders the keys to an off-screen buffer and an invalidate() only
     * draws the cached buffer.
     * @see #invalidateKey(Key)
     */
    public void invalidateAllKeys() {
        mInvalidatedKeys.clear();
        mInvalidateAllKeys = true;
        invalidate();
    }

    /**
     * Invalidates a key so that it will be redrawn on the next repaint. Use this method if only
     * one key is changing it's content. Any changes that affect the position or size of the key
     * may not be honored.
     * @param key key in the attached {@link Keyboard}.
     * @see #invalidateAllKeys
     */
    public void invalidateKey(final Key key) {
        if (mInvalidateAllKeys || key == null) {
            return;
        }
        if (mFocusedKey != null && !isHardwareAccelerated()) {
            invalidateAllKeys();
            return;
        }
        mInvalidatedKeys.add(key);
        final int x = key.getX() + getPaddingLeft();
        final int y = key.getY() + getPaddingTop();
        invalidate(x, y, x + key.getWidth(), y + key.getHeight());
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        freeOffscreenBuffer();
    }

    public void deallocateMemory() {
        freeOffscreenBuffer();
    }
}

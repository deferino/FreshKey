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

package com.deferino.freshkey.ime.utils;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Typeface;
import android.os.Build;
import android.util.Log;

import com.deferino.freshkey.R;

/**
 * The two DM Sans typefaces, loaded once per process and shared by every view.
 *
 * Font resources need Android 8.0. Older versions keep the system typefaces. Characters that DM Sans
 * does not have (Cyrillic, Greek, Arabic...) are drawn with the system fonts by Android itself.
 */
public final class FreshKeyFonts {
    private static final String TAG = FreshKeyFonts.class.getSimpleName();

    private static Typeface sRegular = Typeface.DEFAULT;
    private static Typeface sBold = Typeface.DEFAULT_BOLD;
    private static boolean sLoaded;

    private FreshKeyFonts() {
        // This utility class is not publicly instantiable.
    }

    public static void init(final Context context) {
        if (sLoaded) {
            return;
        }
        sLoaded = true;
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        try {
            final Resources res = context.getResources();
            sRegular = res.getFont(R.font.fk_regular);
            sBold = res.getFont(R.font.fk_bold);
        } catch (final Resources.NotFoundException e) {
            Log.w(TAG, "Fonts not available, using the system fonts", e);
        }
    }

    public static Typeface regular() {
        return sRegular;
    }

    public static Typeface bold() {
        return sBold;
    }

    /** The typeface for a "keyTypeface" style value. */
    public static Typeface fromStyle(final int style) {
        switch (style) {
        case Typeface.NORMAL:
            return sRegular;
        case Typeface.BOLD:
            return sBold;
        default:
            return Typeface.defaultFromStyle(style);
        }
    }
}

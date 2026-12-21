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

package com.deferino.freshkey.ime.texts;

import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.PersistableBundle;

/**
 * Puts every text that is copied on the device into the clipboard history. The system calls it only
 * when something is copied, so there is nothing that runs in the background.
 */
public final class ClipboardRecorder implements ClipboardManager.OnPrimaryClipChangedListener {
    // ClipDescription.EXTRA_IS_SENSITIVE, which is only in the SDK since Android 13.
    private static final String EXTRA_IS_SENSITIVE = "android.content.extra.IS_SENSITIVE";

    private final Context mContext;
    private final ClipboardManager mClipboard;
    private boolean mEnabled;

    public ClipboardRecorder(final Context context) {
        mContext = context;
        mClipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
    }

    public void setEnabled(final boolean enabled) {
        if (mClipboard == null || mEnabled == enabled) {
            return;
        }
        mEnabled = enabled;
        if (enabled) {
            mClipboard.addPrimaryClipChangedListener(this);
        } else {
            mClipboard.removePrimaryClipChangedListener(this);
        }
    }

    @Override
    public void onPrimaryClipChanged() {
        final ClipDescription description = mClipboard.getPrimaryClipDescription();
        if (description == null || isSensitive(description)
                || !description.hasMimeType("text/*")) {
            return;
        }
        final ClipData clip = mClipboard.getPrimaryClip();
        final CharSequence text = (clip == null || clip.getItemCount() == 0) ? null
                : clip.getItemAt(0).getText();
        if (text != null) {
            TextStore.getInstance(mContext).addToHistory(text.toString());
        }
    }

    private static boolean isSensitive(final ClipDescription description) {
        final PersistableBundle extras = description.getExtras();
        return extras != null && extras.getBoolean(EXTRA_IS_SENSITIVE);
    }

    /** Marks a copy from a password field, so that it is in no clipboard history. */
    public static void markSensitive(final ClipData clip) {
        final PersistableBundle extras = new PersistableBundle();
        extras.putBoolean(EXTRA_IS_SENSITIVE, true);
        clip.getDescription().setExtras(extras);
    }
}

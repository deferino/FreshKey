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

import android.content.Context;
import android.content.SharedPreferences;
import android.os.UserManager;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The texts that the user saved and the last texts that were copied. They are only on this device:
 * the file is left out of the Android backup (see xml/backup_rules.xml). It is in the storage that
 * opens when the device is unlocked for the first time, so until then both lists are empty.
 */
public final class TextStore {
    private static final String TAG = TextStore.class.getSimpleName();

    // The name of the file is also in xml/backup_rules.xml and xml/data_extraction_rules.xml.
    private static final String FILE_NAME = "texts";
    private static final String KEY_SAVED = "saved";
    private static final String KEY_HISTORY = "history";

    public static final int MAX_LENGTH = 4000;
    private static final int MAX_SAVED = 100;
    private static final int MAX_HISTORY = 10;

    private static TextStore sInstance;

    private final Context mContext;
    private SharedPreferences mPrefs;
    private final List<String> mSaved = new ArrayList<>();
    private final List<String> mHistory = new ArrayList<>();

    public static TextStore getInstance(final Context context) {
        if (sInstance == null) {
            sInstance = new TextStore(context.getApplicationContext());
        }
        return sInstance;
    }

    private TextStore(final Context context) {
        mContext = context;
    }

    /** The texts in the order of the user. */
    public List<String> getSaved() {
        load();
        return Collections.unmodifiableList(mSaved);
    }

    /** The copied texts, the last one first. */
    public List<String> getHistory() {
        load();
        return Collections.unmodifiableList(mHistory);
    }

    public static boolean canStore(final String text) {
        return text != null && text.length() <= MAX_LENGTH && !text.trim().isEmpty();
    }

    /** Adds the text to the end of the saved ones. Returns false when it cannot be stored. */
    public boolean addSaved(final String text) {
        if (!load() || !canStore(text) || mSaved.size() >= MAX_SAVED) {
            return false;
        }
        if (!mSaved.contains(text)) {
            mSaved.add(text);
            write(KEY_SAVED, mSaved);
        }
        return true;
    }

    /** Puts the new text in the place of the old one, or removes the old one when it is null. */
    public void replaceSaved(final String oldText, final String newText) {
        final int index = load() ? mSaved.indexOf(oldText) : -1;
        if (index < 0 || oldText.equals(newText)) {
            return;
        }
        if (canStore(newText) && !mSaved.contains(newText)) {
            mSaved.set(index, newText);
        } else {
            mSaved.remove(index);
        }
        write(KEY_SAVED, mSaved);
    }

    public void moveSavedToTop(final String text) {
        if (load() && mSaved.remove(text)) {
            mSaved.add(0, text);
            write(KEY_SAVED, mSaved);
        }
    }

    public void addToHistory(final String text) {
        if (!load() || !canStore(text)) {
            return;
        }
        if (!mHistory.isEmpty() && mHistory.get(0).equals(text)) {
            return;
        }
        mHistory.remove(text);
        mHistory.add(0, text);
        while (mHistory.size() > MAX_HISTORY) {
            mHistory.remove(mHistory.size() - 1);
        }
        write(KEY_HISTORY, mHistory);
    }

    public void removeFromHistory(final String text) {
        if (load() && mHistory.remove(text)) {
            write(KEY_HISTORY, mHistory);
        }
    }

    public void clearHistory() {
        if (load() && !mHistory.isEmpty()) {
            mHistory.clear();
            write(KEY_HISTORY, mHistory);
        }
    }

    private boolean load() {
        if (mPrefs != null) {
            return true;
        }
        final UserManager userManager =
                (UserManager) mContext.getSystemService(Context.USER_SERVICE);
        if (userManager != null && !userManager.isUserUnlocked()) {
            return false;
        }
        mPrefs = mContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE);
        read(KEY_SAVED, mSaved);
        read(KEY_HISTORY, mHistory);
        return true;
    }

    // JSON escapes the control characters, which the XML of the preferences cannot have.
    private void read(final String key, final List<String> texts) {
        try {
            final JSONArray array = new JSONArray(mPrefs.getString(key, "[]"));
            for (int i = 0; i < array.length(); i++) {
                texts.add(array.getString(i));
            }
        } catch (final JSONException e) {
            Log.e(TAG, "The stored texts cannot be read: " + key);
        }
    }

    private void write(final String key, final List<String> texts) {
        mPrefs.edit().putString(key, new JSONArray(texts).toString()).apply();
    }
}

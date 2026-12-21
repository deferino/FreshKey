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

package com.deferino.freshkey.ime.settings;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.Preference;
import android.preference.PreferenceGroup;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;

import com.deferino.freshkey.R;
import com.deferino.freshkey.ime.texts.TextStore;

/**
 * "Saved texts and clipboard" settings sub screen: the key that opens the list, the clipboard
 * history, and the saved texts, which are added, changed and deleted here.
 */
public final class TextsSettingsFragment extends SubScreenFragment {
    private static final String PREF_CLEAR_HISTORY = "clear_clipboard_history";
    private static final String PREF_SAVED_TEXTS = "saved_texts";
    private static final String PREF_ADD_TEXT = "add_saved_text";

    private TextStore mStore;

    @Override
    int getDescriptionResId() {
        return R.string.tv_desc_texts;
    }

    @Override
    public void onCreate(final Bundle icicle) {
        super.onCreate(icicle);
        addPreferencesFromResource(R.xml.prefs_screen_texts);
        mStore = TextStore.getInstance(getActivity());
        findPreference(PREF_ADD_TEXT).setOnPreferenceClickListener(preference -> {
            showTextDialog(null /* text */);
            return true;
        });
        findPreference(PREF_CLEAR_HISTORY).setOnPreferenceClickListener(preference -> {
            mStore.clearHistory();
            updateClearHistory();
            return true;
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        updateClearHistory();
        updateSavedTexts();
    }

    @Override
    public void onSharedPreferenceChanged(final SharedPreferences prefs, final String key) {
        if (Settings.PREF_CLIPBOARD_HISTORY.equals(key)) {
            if (!Settings.readClipboardHistoryEnabled(prefs)) {
                mStore.clearHistory();
            }
            updateClearHistory();
        }
    }

    private void updateClearHistory() {
        setPreferenceEnabled(PREF_CLEAR_HISTORY, !mStore.getHistory().isEmpty());
    }

    private void updateSavedTexts() {
        final PreferenceGroup group = (PreferenceGroup) findPreference(PREF_SAVED_TEXTS);
        final Preference addText = findPreference(PREF_ADD_TEXT);
        group.removeAll();
        group.addPreference(addText);
        for (final String text : mStore.getSaved()) {
            final Preference preference = new Preference(getActivity());
            preference.setTitle(text);
            preference.setPersistent(false);
            preference.setOnPreferenceClickListener(clicked -> {
                showTextDialog(text);
                return true;
            });
            group.addPreference(preference);
        }
    }

    /** @param text the text to change, or null for a new one. */
    private void showTextDialog(final String text) {
        final Context context = getActivity();
        if (context == null) {
            return;
        }
        final AlertDialog.Builder builder = new AlertDialog.Builder(context);
        // The builder's context carries the dialog theme.
        final View content = LayoutInflater.from(builder.getContext())
                .inflate(R.layout.tv_text_dialog, null);
        ((TextView) content.findViewById(R.id.tv_text_title)).setText(
                text == null ? R.string.add_saved_text : R.string.edit_saved_text);
        final EditText editText = (EditText) content.findViewById(R.id.tv_text_input);
        editText.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_ACTION_DONE);
        editText.setFilters(new InputFilter[] {
                new InputFilter.LengthFilter(TextStore.MAX_LENGTH) });
        if (text != null) {
            editText.setText(text);
            editText.setSelection(editText.length());
        }
        final AlertDialog dialog = builder.setView(content).create();
        final Runnable save = () -> {
            final String newText = editText.getText().toString().trim();
            if (text == null) {
                mStore.addSaved(newText);
            } else {
                mStore.replaceSaved(text, newText);
            }
            updateSavedTexts();
            dialog.dismiss();
        };
        editText.setOnEditorActionListener((view, actionId, event) -> {
            save.run();
            return true;
        });
        content.findViewById(R.id.tv_text_save).setOnClickListener(view -> save.run());
        content.findViewById(R.id.tv_text_cancel).setOnClickListener(view -> dialog.dismiss());
        final View delete = content.findViewById(R.id.tv_text_delete);
        delete.setVisibility(text == null ? View.GONE : View.VISIBLE);
        delete.setOnClickListener(view -> {
            mStore.replaceSaved(text, null /* newText */);
            updateSavedTexts();
            dialog.dismiss();
        });
        if (dialog.getWindow() != null) {
            // Above the keyboard, so that the buttons can be seen while typing.
            final WindowManager.LayoutParams params = dialog.getWindow().getAttributes();
            params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            params.y = getResources().getDimensionPixelSize(R.dimen.fk_text_dialog_top);
            dialog.getWindow().setAttributes(params);
        }
        SettingsFragment.showWithKeyboard(dialog, editText);
    }
}

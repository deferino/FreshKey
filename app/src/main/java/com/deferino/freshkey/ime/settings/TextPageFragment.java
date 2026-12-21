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

import android.app.Fragment;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.deferino.freshkey.R;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * A page of the settings with a text to read: the privacy policy or a license. The text is in the
 * app because a TV often has no browser. Up and down scroll it.
 */
public final class TextPageFragment extends Fragment {
    private static final String TAG = TextPageFragment.class.getSimpleName();

    // The extras of the preference that opens the page. It has either a text or the name of an asset.
    private static final String EXTRA_TITLE = "title";
    private static final String EXTRA_TEXT = "text";
    private static final String EXTRA_ASSET = "asset";

    /** A shorter line was not broken because the page was full. */
    private static final int MIN_WRAPPED_LINE_LENGTH = 60;

    @Override
    public View onCreateView(final LayoutInflater inflater, final ViewGroup container,
            final Bundle savedInstanceState) {
        return inflater.inflate(R.layout.tv_text_page, container, false);
    }

    @Override
    public void onViewCreated(final View view, final Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        final Bundle extras = getArguments();
        final String asset = extras.getString(EXTRA_ASSET);
        ((TextView) view.findViewById(R.id.tv_text_page_text)).setText(
                asset == null ? extras.getCharSequence(EXTRA_TEXT) : readAsset(asset));
        SettingsActivity.setupScreen(this, view, extras.getCharSequence(EXTRA_TITLE),
                R.string.tv_desc_text_page);
        view.requestFocus();
    }

    /** Reads a text file and joins the lines of its paragraphs, which are broken for a wide page. */
    private String readAsset(final String name) {
        final StringBuilder text = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                getActivity().getAssets().open(name), StandardCharsets.UTF_8))) {
            int previousLength = 0;
            String line;
            while ((line = reader.readLine()) != null) {
                final String content = line.trim();
                // The name of a file has a line of its own.
                final boolean continues = previousLength >= MIN_WRAPPED_LINE_LENGTH
                        && content.indexOf(' ') > 0;
                if (text.length() > 0) {
                    text.append(continues ? ' ' : '\n');
                }
                text.append(content);
                previousLength = line.length();
            }
        } catch (final IOException e) {
            Log.e(TAG, "Text not found: " + name, e);
        }
        return text.toString();
    }
}

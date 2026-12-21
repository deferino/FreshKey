/*
 * Copyright (C) 2012 The Android Open Source Project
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

package com.deferino.freshkey.ime.settings;

import android.app.ActionBar;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.app.Fragment;
import android.content.Intent;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceActivity;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;

import com.deferino.freshkey.R;
import com.deferino.freshkey.ime.utils.FragmentUtils;
import com.deferino.freshkey.ime.utils.FreshKeyFonts;
import com.deferino.freshkey.keyboard.KeyboardTheme;

public class SettingsActivity extends PreferenceActivity {
    private static final String DEFAULT_FRAGMENT = SettingsFragment.class.getName();
    private static final String TAG = SettingsActivity.class.getSimpleName();

    private TextView mHeaderTitle;
    private TextView mHeaderDescription;
    private TextView mHeaderNote;
    private boolean mLightColors;

    private static boolean hasLightColors(final int keyboardThemeId) {
        return keyboardThemeId == KeyboardTheme.THEME_ID_FRESHKEY_LIGHT
                || keyboardThemeId == KeyboardTheme.THEME_ID_FRESHKEY_LIGHT_GLASS
                || keyboardThemeId == KeyboardTheme.THEME_ID_FRESHKEY_AURORA;
    }

    /**
     * Shows the settings in the colors that belong to a keyboard theme. FreshKey Light, FreshKey Light
     * Glass and FreshKey Aurora have a lighter background, the other themes use the dark one.
     */
    void showColorsOf(final int keyboardThemeId) {
        final boolean light = hasLightColors(keyboardThemeId);
        if (light == mLightColors) {
            return;
        }
        mLightColors = light;
        getTheme().applyStyle(light ? R.style.TvSettingsColors_Light : R.style.TvSettingsColors,
                true /* force */);
        final int color = light ? R.color.fk_light_panel : R.color.fk_screen;
        getWindow().setBackgroundDrawableResource(color);
        getWindow().setStatusBarColor(getColor(color));
        getWindow().setNavigationBarColor(getColor(color));
    }

    /**
     * Wraps the platform preference layout in the TV layout: a header panel on the left (logo,
     * description, version) and the screen title and the preference list on the right.
     */
    private void setupTvLayout() {
        final ViewGroup content = (ViewGroup) findViewById(android.R.id.content);
        if (content == null || content.getChildCount() == 0) {
            return;
        }
        final View prefs = content.getChildAt(0);
        content.removeView(prefs);
        final View root = getLayoutInflater().inflate(R.layout.tv_settings, content, false);
        ((ViewGroup) root.findViewById(R.id.tv_content)).addView(prefs,
                new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
        content.addView(root);
        if (getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_PORTRAIT) {
            // Not enough room for two panes on an upright screen.
            root.findViewById(R.id.tv_header).setVisibility(View.GONE);
        }
        mHeaderTitle = (TextView) root.findViewById(R.id.tv_header_title);
        mHeaderDescription = (TextView) root.findViewById(R.id.tv_header_description);
        mHeaderNote = (TextView) root.findViewById(R.id.tv_header_note);
        try {
            final String version = getPackageManager()
                    .getPackageInfo(getPackageName(), 0).versionName;
            ((TextView) root.findViewById(R.id.tv_header_version))
                    .setText(getString(R.string.tv_version, version));
        } catch (final Exception e) {
            Log.w(TAG, "Version name not available", e);
        }
    }

    /**
     * Called by each settings fragment when its view is ready: styles the preference list for the
     * D-pad and fills the header panel.
     */
    static void setupScreen(final Fragment fragment, final View view, final CharSequence title,
            final int descriptionResId) {
        final View listView = view.findViewById(android.R.id.list);
        if (listView instanceof ListView) {
            final ListView list = (ListView) listView;
            final Resources res = view.getResources();
            list.setSelector(R.drawable.fk_row_focus);
            list.setDrawSelectorOnTop(false);
            list.setDivider(null);
            list.setDividerHeight(res.getDimensionPixelSize(R.dimen.fk_row_gap));
            list.setPadding(0, 0, 0, res.getDimensionPixelSize(R.dimen.fk_list_bottom));
            list.setClipToPadding(false);
            list.setVerticalScrollBarEnabled(false);
            list.setOverScrollMode(View.OVER_SCROLL_NEVER);
        }
        view.setPadding(0, 0, 0, 0);
        if (fragment.getActivity() instanceof SettingsActivity) {
            final SettingsActivity activity = (SettingsActivity) fragment.getActivity();
            if (activity.mHeaderTitle != null) {
                activity.mHeaderTitle.setText(title);
                if (descriptionResId != 0) {
                    activity.mHeaderDescription.setText(descriptionResId);
                } else {
                    activity.mHeaderDescription.setText(null);
                }
                // The second line of the description is only for the main screen.
                activity.mHeaderNote.setText(descriptionResId == R.string.tv_desc_main
                        ? activity.getText(R.string.tv_desc_main_note) : null);
            }
        }
    }

    @Override
    protected void onStart() {
        super.onStart();

        if (hasLightColors(KeyboardTheme.getKeyboardTheme(this).mThemeId) != mLightColors) {
            // The theme was changed in another screen.
            recreate();
            return;
        }

        boolean enabled = false;
        try {
            enabled = isInputMethodOfThisImeEnabled();
        } catch (Exception e) {
            Log.e(TAG, "Exception in check if input method is enabled", e);
        }

        if (!enabled) {
            final Context context = this;
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setMessage(R.string.setup_message);
            builder.setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int id) {
                    Intent intent = new Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(intent);
                    dialog.dismiss();
                }
            });
            builder.setNegativeButton(android.R.string.cancel, new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int id) {
                    finish();
                }
            });
            builder.setCancelable(false);

            final AlertDialog dialog = builder.create();
            dialog.show();
            final TextView message = (TextView) dialog.findViewById(android.R.id.message);
            if (message != null) {
                message.setTypeface(FreshKeyFonts.regular());
                message.setPadding(message.getPaddingLeft(), message.getPaddingTop(),
                        message.getPaddingRight(), getResources().getDimensionPixelSize(
                                R.dimen.fk_dialog_content_margin));
            }
        }
    }

    /**
     * Check if this IME is enabled in the system.
     * @return whether this IME is enabled in the system.
     */
    private boolean isInputMethodOfThisImeEnabled() {
        final InputMethodManager imm =
                (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        final String imePackageName = getPackageName();
        for (final InputMethodInfo imi : imm.getEnabledInputMethodList()) {
            if (imi.getPackageName().equals(imePackageName)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void onCreate(final Bundle savedState) {
        FreshKeyFonts.init(this);
        mLightColors = hasLightColors(KeyboardTheme.getKeyboardTheme(this).mThemeId);
        if (mLightColors) {
            getTheme().applyStyle(R.style.TvSettingsColors_Light, true /* force */);
        }
        super.onCreate(savedState);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            final View container = (View) getListView().getParent().getParent();
            // com.android.internal.R.id.prefs_container in
            // https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/res/res/layout/preference_list_content.xml
            container.setOnApplyWindowInsetsListener((view, windowInsets) -> {
                android.graphics.Insets insets = windowInsets.getInsets(WindowInsets.Type.systemBars());
                ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
                mlp.topMargin = insets.top;
                mlp.leftMargin = insets.left;
                mlp.bottomMargin = insets.bottom;
                mlp.rightMargin = insets.right;
                view.setLayoutParams(mlp);
                return WindowInsets.CONSUMED;
            });
        }

        setupTvLayout();
        final ActionBar actionBar = getActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
            actionBar.setHomeButtonEnabled(true);
        }
    }

    @Override
    public boolean onOptionsItemSelected(final MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            super.onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public Intent getIntent() {
        final Intent intent = super.getIntent();
        final String fragment = intent.getStringExtra(EXTRA_SHOW_FRAGMENT);
        if (fragment == null) {
            intent.putExtra(EXTRA_SHOW_FRAGMENT, DEFAULT_FRAGMENT);
        }
        intent.putExtra(EXTRA_NO_HEADERS, true);
        return intent;
    }

    @Override
    public boolean isValidFragment(final String fragmentName) {
        return FragmentUtils.isValidFragment(fragmentName);
    }
}

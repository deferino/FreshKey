/*
 * Copyright (C) 2013 The Android Open Source Project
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

package com.deferino.freshkey.ime.utils;

import java.util.HashSet;

import com.deferino.freshkey.ime.settings.AppearanceSettingsFragment;
import com.deferino.freshkey.ime.settings.KeyPressSettingsFragment;
import com.deferino.freshkey.ime.settings.LanguagesSettingsFragment;
import com.deferino.freshkey.ime.settings.LicenseSettingsFragment;
import com.deferino.freshkey.ime.settings.PreferencesSettingsFragment;
import com.deferino.freshkey.ime.settings.SettingsFragment;
import com.deferino.freshkey.ime.settings.SingleLanguageSettingsFragment;
import com.deferino.freshkey.ime.settings.TextPageFragment;
import com.deferino.freshkey.ime.settings.TextsSettingsFragment;
import com.deferino.freshkey.ime.settings.ThemeSettingsFragment;

public class FragmentUtils {
    private static final HashSet<String> sSettingsFragments = new HashSet<>();
    static {
        sSettingsFragments.add(PreferencesSettingsFragment.class.getName());
        sSettingsFragments.add(KeyPressSettingsFragment.class.getName());
        sSettingsFragments.add(AppearanceSettingsFragment.class.getName());
        sSettingsFragments.add(ThemeSettingsFragment.class.getName());
        sSettingsFragments.add(TextsSettingsFragment.class.getName());
        sSettingsFragments.add(LicenseSettingsFragment.class.getName());
        sSettingsFragments.add(TextPageFragment.class.getName());
        sSettingsFragments.add(SettingsFragment.class.getName());
        sSettingsFragments.add(LanguagesSettingsFragment.class.getName());
        sSettingsFragments.add(SingleLanguageSettingsFragment.class.getName());
    }

    public static boolean isValidFragment(String fragmentName) {
        return sSettingsFragments.contains(fragmentName);
    }
}

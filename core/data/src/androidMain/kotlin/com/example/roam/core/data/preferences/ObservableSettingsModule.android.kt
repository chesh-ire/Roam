package com.example.roam.core.data.preferences

import android.content.Context
import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.SharedPreferencesSettings
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val observableSettingsModule: Module = module {
    single<ObservableSettings> {
        SharedPreferencesSettings(androidContext().getSharedPreferences("roam_preferences", Context.MODE_PRIVATE))
    }
}

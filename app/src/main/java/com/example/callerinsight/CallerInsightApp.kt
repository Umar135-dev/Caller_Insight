package com.example.callerinsight

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.example.callerinsight.data.AppPreferences


class CallerInsightApp : Application() {

    override fun onCreate() {
        super.onCreate()
        AppCompatDelegate.setDefaultNightMode(AppPreferences(this).themeMode.nightMode)
    }
}
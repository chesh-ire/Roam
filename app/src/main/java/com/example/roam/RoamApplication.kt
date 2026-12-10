package com.example.roam

import android.app.Application
import com.example.roam.di.initKoin
import org.koin.android.ext.koin.androidContext

class RoamApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidContext(this@RoamApplication)
        }
    }
}

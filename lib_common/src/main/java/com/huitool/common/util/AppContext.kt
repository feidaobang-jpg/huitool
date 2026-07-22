package com.huitool.common.util

import android.app.Application
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

class huitoolApp : Application() {
    override fun onCreate() {
        super.onCreate()
        appContext = this
    }

    companion object {
        @JvmStatic
        lateinit var appContext: Context
            private set
    }
}

@Composable
fun LocalAppContext(): Context {
    return LocalContext.current
}

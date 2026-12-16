package com.italeex.huiney

import android.app.Application
import com.italeex.huiney.di.AppContainer

class HuineyApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

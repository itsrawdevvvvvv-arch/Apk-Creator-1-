package app.voxa.dictation

import android.app.Application

class VoxaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        Dictation.init(this)
        Notify.channel(this)
    }
}

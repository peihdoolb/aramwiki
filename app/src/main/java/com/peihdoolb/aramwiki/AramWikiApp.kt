package com.peihdoolb.aramwiki

import android.app.Application
import com.peihdoolb.aramwiki.data.AramRepository
import com.peihdoolb.aramwiki.data.prefs.AppPreferences

class AramWikiApp : Application() {
    lateinit var repository: AramRepository
        private set
    lateinit var preferences: AppPreferences
        private set

    override fun onCreate() {
        super.onCreate()
        repository = AramRepository(this)
        preferences = AppPreferences(this)
    }
}

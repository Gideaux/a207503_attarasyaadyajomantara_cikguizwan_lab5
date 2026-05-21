package com.example.a207503_attarasyaadyajomantara_cikguizwan_lab5.data

import android.content.Context

/**
 * Manual dependency-injection container.
 *
 * Holds the single repository instance for the whole app. Built lazily so the
 * database isn't opened until something actually needs it.
 */
interface AppContainer {
    val kouleejRepository: KouleejRepository
}

class AppDataContainer(private val context: Context) : AppContainer {
    override val kouleejRepository: KouleejRepository by lazy {
        OfflineKouleejRepository(KouleejDatabase.getDatabase(context).kouleejDao())
    }
}

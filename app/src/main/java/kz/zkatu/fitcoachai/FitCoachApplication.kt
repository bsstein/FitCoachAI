package kz.zkatu.fitcoachai

import android.app.Application
import kz.zkatu.fitcoachai.data.local.AppDatabase

class FitCoachApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
}

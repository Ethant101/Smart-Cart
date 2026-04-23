package com.example.smartcart

import android.app.Application
import com.example.smartcart.data.db.SmartCartDatabase

class SmartCartApplication : Application() {
    val database: SmartCartDatabase by lazy { SmartCartDatabase.getInstance(this) }
}

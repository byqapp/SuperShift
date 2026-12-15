package com.example

import android.app.Application
import android.os.Handler
import android.os.Looper
import com.example.auth.GoogleAuthManager
import com.example.auth.StaffSessionManager
import com.example.billing.PlayBillingManager
import com.example.data.local.AppDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.DeveloperCenterRepository
import com.example.data.remote.FirestoreSyncRepository
import com.example.data.repository.ShiftRepository
import com.example.notifications.ReminderScheduler

class ShiftKaryaApp : Application() {
  val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
  val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
  val googleAuthManager: GoogleAuthManager by lazy { GoogleAuthManager(this) }
  val staffSessionManager: StaffSessionManager by lazy { StaffSessionManager(this) }

  val firestoreSyncRepository: FirestoreSyncRepository by lazy {
    FirestoreSyncRepository(
      appContext = this,
      shiftDao = database.shiftDao(),
      holidayDao = database.holidayDao(),
      reminderDao = database.reminderDao(),
      allowanceDao = database.allowanceDao(),
      prefsRepository = preferencesRepository,
      customShiftTypeDao = database.customShiftTypeDao(),
      manualOtDao = database.manualOtDao(),
      userCustomShiftPatternDao = database.userCustomShiftPatternDao(),
    )
  }

  val playBillingManager: PlayBillingManager by lazy {
    PlayBillingManager(this, preferencesRepository)
  }

  val shiftRepository: ShiftRepository by lazy {
    ShiftRepository(
      shiftDao = database.shiftDao(),
      holidayDao = database.holidayDao(),
      reminderDao = database.reminderDao(),
      allowanceDao = database.allowanceDao(),
      prefsRepository = preferencesRepository,
      customShiftTypeDao = database.customShiftTypeDao(),
      manualOtDao = database.manualOtDao(),
      developerCenterDao = database.developerCenterDao(),
      cloudSyncRepository = firestoreSyncRepository,
      userCustomShiftPatternDao = database.userCustomShiftPatternDao(),
    )
  }

  val devCenterRepository: DeveloperCenterRepository by lazy {
    DeveloperCenterRepository(
      appContext = this,
      dao = database.developerCenterDao(),
      prefsRepository = preferencesRepository,
    )
  }

  override fun onCreate() {
    super.onCreate()
    ReminderScheduler.createNotificationChannel(this)
    Handler(Looper.getMainLooper()).post {
      playBillingManager.startConnection()
    }
  }
}

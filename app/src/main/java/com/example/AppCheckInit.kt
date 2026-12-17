package com.example

import android.content.Context
import android.content.Intent
import com.google.firebase.FirebaseApp

fun configureAppCheck(context: Context, intent: Intent?) {
  try {
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }
    installVariantAppCheckProvider(context, intent)
  } catch (_: Exception) {
    // App Check failures are handled lazily when Firebase AI calls execute
  }
}

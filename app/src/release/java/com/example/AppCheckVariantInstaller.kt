package com.example

import android.content.Context
import android.content.Intent
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

internal fun installVariantAppCheckProvider(
  @Suppress("UNUSED_PARAMETER") context: Context,
  @Suppress("UNUSED_PARAMETER") intent: Intent?,
) {
  FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
    PlayIntegrityAppCheckProviderFactory.getInstance(),
  )
}

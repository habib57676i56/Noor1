package com.example.security

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

object NoorAppCheckState {
    @Volatile
    var isConfigured: Boolean = false
        internal set

    @Volatile
    var providerLabel: String = "STANDBY"
        internal set
}

/**
 * Configures Firebase App Check strictly in MainActivity.onCreate() before Compose UI or ViewModels.
 */
fun configureAppCheck(context: Context, intent: Intent?): Boolean {
    return try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val apps = FirebaseApp.getApps(context)
        if (apps.isEmpty()) {
            Log.w(TAG, "FirebaseApp unavailable in current environment; App Check standing by.")
            NoorAppCheckState.isConfigured = false
            NoorAppCheckState.providerLabel = "OFFLINE_STANDBY"
            return false
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            }
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            NoorAppCheckState.isConfigured = true
            NoorAppCheckState.providerLabel = "DEBUG_PROVIDER"
            true
        } else {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    NoorAppCheckState.isConfigured = true
                    NoorAppCheckState.providerLabel = "RECAPTCHA_ENTERPRISE"
                    true
                } else {
                    Log.w(TAG, "recaptcha_site_key resource string is blank.")
                    NoorAppCheckState.isConfigured = false
                    NoorAppCheckState.providerLabel = "MISSING_SITE_KEY"
                    false
                }
            } else {
                Log.w(TAG, "recaptcha_site_key string resource not found; App Check release provider skipped.")
                NoorAppCheckState.isConfigured = false
                NoorAppCheckState.providerLabel = "MISSING_SITE_KEY"
                false
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
        NoorAppCheckState.isConfigured = false
        NoorAppCheckState.providerLabel = "INIT_ERROR"
        false
    }
}

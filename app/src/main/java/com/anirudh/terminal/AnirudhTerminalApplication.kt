package com.anirudh.terminal

import android.app.Activity
import android.app.AlertDialog
import android.app.Application
import android.os.Bundle
import android.util.Log

/**
 * Recovers an interrupted local restore before screens load cached app preferences.
 */
class AnirudhTerminalApplication : Application() {
    @Volatile
    private var recoveryError: String? = null
    private var recoveryDialogShown = false

    override fun onCreate() {
        super.onCreate()
        try {
            BackupRestoreTransaction(this).recoverPending()
        } catch (error: Exception) {
            recoveryError = error.message ?: "The interrupted restore could not be recovered."
            Log.e(TAG, "Restore recovery failed; rollback data has been preserved.", error)
            registerActivityLifecycleCallbacks(recoveryWarningCallbacks)
        }
    }

    private val recoveryWarningCallbacks = object : ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityStarted(activity: Activity) = Unit

        override fun onActivityResumed(activity: Activity) {
            val message = recoveryError ?: return
            if (recoveryDialogShown || activity.isFinishing) return
            recoveryDialogShown = true
            activity.window.decorView.post {
                if (activity.isFinishing || activity.isDestroyed) return@post
                AlertDialog.Builder(activity)
                    .setTitle("Restore recovery needs attention")
                    .setMessage(
                        "$message\n\nThe recovery journal and rollback copies have been preserved. " +
                            "Do not uninstall the app, clear its data, or continue editing projects."
                    )
                    .setPositiveButton("Close app") { _, _ -> activity.finishAffinity() }
                    .setCancelable(false)
                    .show()
            }
        }

        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivityStopped(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }

    private companion object {
        const val TAG = "AnirudhRestoreRecovery"
    }
}

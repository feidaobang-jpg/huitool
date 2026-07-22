package com.huitool.picdoc

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * Central Firebase Analytics helpers. Event/param names stay short for GA4 limits.
 */
object AnalyticsManager {
    private var firebaseAnalytics: FirebaseAnalytics? = null

    object Screens {
        const val HOME = "home"
        const val OCR = "ocr"
        const val PDF = "pdf"
        const val ID_PHOTO = "id_photo"
    }

    fun init(context: Context) {
        if (firebaseAnalytics == null) {
            firebaseAnalytics = FirebaseAnalytics.getInstance(context.applicationContext)
        }
    }

    fun logEvent(eventName: String, params: Bundle? = null) {
        firebaseAnalytics?.logEvent(eventName, params)
    }

    fun logScreenView(screenName: String) {
        logEvent(
            FirebaseAnalytics.Event.SCREEN_VIEW,
            Bundle().apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
                putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenName)
            }
        )
    }

    fun logHomeToolTap(toolId: String) {
        logEvent(
            "home_tool_tap",
            Bundle().apply {
                putString("tool_id", toolId)
            }
        )
    }

    fun logScreenBack(fromScreen: String) {
        logEvent(
            "screen_back",
            Bundle().apply {
                putString("from_screen", fromScreen)
            }
        )
    }

    fun logFeedbackTap(feedbackType: String) {
        logEvent(
            "feedback_tap",
            Bundle().apply {
                putString("feedback_type", feedbackType)
            }
        )
    }

    /** Tab / pager: OCR, PHOTO, PDF */
    fun logToolSelected(toolId: String) {
        logEvent(
            "select_tool",
            Bundle().apply {
                putString("tool_id", toolId)
            }
        )
    }

    /**
     * Generic UI action. [action] uses stable snake_case ids for dashboards.
     * Optional [detail] (e.g. size key, color name) — max ~100 chars.
     */
    fun logUserAction(toolId: String, action: String, detail: String? = null) {
        logEvent(
            "user_action",
            Bundle().apply {
                putString("tool_id", toolId)
                putString("action", action)
                if (!detail.isNullOrBlank()) {
                    putString("detail", detail.take(100))
                }
            }
        )
    }

    fun logFeatureToggle(toolId: String, feature: String, enabled: Boolean) {
        logEvent(
            "feature_toggle",
            Bundle().apply {
                putString("tool_id", toolId)
                putString("feature", feature)
                putLong("enabled", if (enabled) 1L else 0L)
            }
        )
    }

    fun logFeatureUsed(featureName: String) {
        val bundle = Bundle().apply {
            putString("feature_name", featureName)
        }
        logEvent("feature_used", bundle)
    }

    fun logExport(format: String) {
        val bundle = Bundle().apply {
            putString("export_format", format)
        }
        logEvent("export_completed", bundle)
    }

    fun routeToScreenName(route: String?): String = when (route) {
        com.huitool.picdoc.navigation.NavRoutes.HOME -> Screens.HOME
        com.huitool.picdoc.navigation.NavRoutes.OCR -> Screens.OCR
        com.huitool.picdoc.navigation.NavRoutes.PDF -> Screens.PDF
        com.huitool.picdoc.navigation.NavRoutes.PHOTO -> Screens.ID_PHOTO
        else -> "unknown"
    }
}

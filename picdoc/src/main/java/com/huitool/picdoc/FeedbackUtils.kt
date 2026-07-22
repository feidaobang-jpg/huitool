package com.huitool.picdoc

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.google.android.play.core.review.ReviewManagerFactory

enum class FeedbackType(val analyticsId: String, val subjectPrefix: String) {
    SUPPORT("support", "[Support]")
}

object FeedbackUtils {
    const val SUPPORT_EMAIL = "feidaobang@gmail.com"

    private const val PREFS_NAME = "app_feedback_meta"
    private const val KEY_OPEN_COUNT = "open_count"

    fun markAppOpened(context: Context) {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val openCount = sp.getInt(KEY_OPEN_COUNT, 0)
        sp.edit().putInt(KEY_OPEN_COUNT, openCount + 1).apply()
    }

    fun sendSupportEmail(context: Context) {
        AnalyticsManager.logFeedbackTap(FeedbackType.SUPPORT.analyticsId)

        val appName = context.getString(R.string.app_name)
        val versionName = BuildConfig.VERSION_NAME
        val versionCode = BuildConfig.VERSION_CODE
        val manufacturer = android.os.Build.MANUFACTURER
        val brand = android.os.Build.BRAND
        val model = android.os.Build.MODEL
        val sdkInt = android.os.Build.VERSION.SDK_INT
        val release = android.os.Build.VERSION.RELEASE
        val languageTag = java.util.Locale.getDefault().toLanguageTag()
        val openCount = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_OPEN_COUNT, 0)
        val isFirstLaunch = openCount <= 1

        val body = buildString {
            appendLine("App: $appName")
            appendLine("Version: $versionName ($versionCode)")
            appendLine("Manufacturer: $manufacturer")
            appendLine("Brand: $brand")
            appendLine("Model: $model")
            appendLine("Android: $release (SDK $sdkInt)")
            appendLine("Language: $languageTag")
            appendLine("Open count: $openCount")
            appendLine("First launch: $isFirstLaunch")
            appendLine()
            appendLine(context.getString(R.string.feedback_email_prompt))
        }

        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, arrayOf(SUPPORT_EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, "${FeedbackType.SUPPORT.subjectPrefix} $appName (v$versionName)")
            putExtra(Intent.EXTRA_TEXT, body)
        }

        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            val clip = android.content.ClipData.newPlainText("Support Email", SUPPORT_EMAIL)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(context, context.getString(R.string.no_email_app_found), Toast.LENGTH_LONG).show()
        }
    }

    fun showInAppReview(activity: Activity) {
        val manager = ReviewManagerFactory.create(activity)
        val request = manager.requestReviewFlow()
        request.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val reviewInfo = task.result
                val flow = manager.launchReviewFlow(activity, reviewInfo)
                flow.addOnCompleteListener { _ ->
                    // The flow has finished. The API does not indicate whether the user
                    // reviewed or not, or even whether the review dialog was shown.
                }
            } else {
                Toast.makeText(
                    activity,
                    activity.getString(R.string.review_test_build_toast),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}

@Composable
fun RatingDialog(
    onDismiss: () -> Unit,
    onRate: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(R.string.feedback_dialog_title))
        },
        text = {
            Text(text = stringResource(R.string.feedback_dialog_desc))
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onRate()
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.feedback_dialog_like))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.feedback_dialog_not_now))
            }
        }
    )
}

@Composable
fun AboutDialog(onDismiss: () -> Unit, onPrivacyClick: () -> Unit) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = stringResource(R.string.version_code, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.app_slogan),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Divider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                SelectionContainer {
                    Text(
                        text = stringResource(R.string.contact_email, FeedbackUtils.SUPPORT_EMAIL),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { FeedbackUtils.sendSupportEmail(context) },
                        color = MaterialTheme.colorScheme.primary,
                        textDecoration = TextDecoration.Underline,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                TextButton(
                    onClick = onPrivacyClick,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.privacy_policy),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Start,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.close),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

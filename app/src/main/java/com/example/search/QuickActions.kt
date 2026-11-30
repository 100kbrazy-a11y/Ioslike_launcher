package com.example.search

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.telephony.PhoneNumberUtils
import android.telephony.SmsManager
import android.telephony.TelephonyManager
import android.widget.Toast
import java.util.Locale

enum class QuickKind { CALL, MESSAGE, CHAT, OPEN, SHARE, COPY, NAVIGATE, INFO, UNINSTALL, GOOGLE_PHOTOS }

/** One button in the panel that slides out when a result is held. */
data class QuickAction(val kind: QuickKind, val label: String)

object QuickActions {
    fun forResult(r: SearchResult): List<QuickAction> = when (r.type) {
        ResultType.CONTACT -> if (r.extra.isNullOrBlank()) listOf(QuickAction(QuickKind.OPEN, "Open"))
        else listOf(QuickAction(QuickKind.CALL, "Call"), QuickAction(QuickKind.MESSAGE, "Message"), QuickAction(QuickKind.CHAT, "Chat"))
        ResultType.PHOTO ->
            listOf(QuickAction(QuickKind.OPEN, "Open"), QuickAction(QuickKind.SHARE, "Share"), QuickAction(QuickKind.GOOGLE_PHOTOS, "Google Photos"))
        ResultType.FILE, ResultType.SCREENSHOT ->
            listOf(QuickAction(QuickKind.OPEN, "Open"), QuickAction(QuickKind.SHARE, "Share"), QuickAction(QuickKind.COPY, "Copy name"))
        ResultType.EVENT -> buildList {
            add(QuickAction(QuickKind.OPEN, "Open"))
            if (eventPlace(r).isNotBlank()) add(QuickAction(QuickKind.NAVIGATE, "Directions"))
            add(QuickAction(QuickKind.COPY, "Copy"))
        }
        ResultType.SHORTCUT -> listOf(QuickAction(QuickKind.OPEN, "Open"), QuickAction(QuickKind.INFO, "App info"))
        ResultType.APP -> listOf(QuickAction(QuickKind.OPEN, "Open"), QuickAction(QuickKind.INFO, "App info"), QuickAction(QuickKind.UNINSTALL, "Uninstall"))
        ResultType.SETTING, ResultType.BANG -> listOf(QuickAction(QuickKind.OPEN, "Open"), QuickAction(QuickKind.COPY, "Copy"))
        ResultType.WEB -> listOf(QuickAction(QuickKind.OPEN, "Open"), QuickAction(QuickKind.COPY, "Copy"), QuickAction(QuickKind.SHARE, "Share"))
        ResultType.INSTANT -> listOf(QuickAction(QuickKind.COPY, "Copy"), QuickAction(QuickKind.SHARE, "Share"))
    }

    fun eventStart(r: SearchResult): Long = r.extra?.substringBefore('|')?.toLongOrNull() ?: 0L
    fun eventPlace(r: SearchResult): String = r.extra?.substringAfter('|', "")?.trim().orEmpty()
}

enum class SmsOutcome { SENT, NEEDS_PERMISSION, FAILED }

/** Carries out the quick-action buttons. */
class QuickActionRunner(private val context: Context, private val executor: SearchActionExecutor) {

    fun run(r: SearchResult, kind: QuickKind, launchApp: (String) -> Unit) {
        try {
            when (kind) {
                QuickKind.OPEN -> executor.execute(r.action, launchApp)
                QuickKind.CALL -> start(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(r.extra.orEmpty()))))
                QuickKind.MESSAGE -> openMessages(r.extra.orEmpty(), null)
                QuickKind.CHAT -> openChat(r.extra.orEmpty())
                QuickKind.GOOGLE_PHOTOS -> openGooglePhotos()
                QuickKind.COPY -> copy(if (r.type == ResultType.INSTANT) r.title else r.title)
                QuickKind.SHARE -> share(r)
                QuickKind.NAVIGATE -> start(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(QuickActions.eventPlace(r)))))
                QuickKind.INFO -> packageOf(r)?.let {
                    start(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$it")))
                }
                QuickKind.UNINSTALL -> packageOf(r)?.let {
                    start(Intent(Intent.ACTION_DELETE, Uri.parse("package:$it")))
                }
            }
        } catch (_: Throwable) {
            toast("Couldn’t do that")
        }
    }

    fun hasSmsPermission(): Boolean =
        context.checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

    /** Sends a text straight from Spotlight. Needs the SEND_SMS permission (the caller asks for it). */
    fun sendSms(number: String, text: String): SmsOutcome {
        if (text.isBlank() || number.isBlank()) return SmsOutcome.FAILED
        if (!hasSmsPermission()) return SmsOutcome.NEEDS_PERMISSION
        return try {
            @Suppress("DEPRECATION")
            val sms = if (Build.VERSION.SDK_INT >= 31) context.getSystemService(SmsManager::class.java) else SmsManager.getDefault()
            val parts = sms.divideMessage(text)
            if (parts.size > 1) sms.sendMultipartTextMessage(number, null, parts, null, null)
            else sms.sendTextMessage(number, null, text, null, null)
            SmsOutcome.SENT
        } catch (_: Throwable) {
            SmsOutcome.FAILED
        }
    }

    /** Fallback: open the messaging app with the text already filled in. */
    fun openMessages(number: String, body: String?) {
        val i = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(number)))
        if (!body.isNullOrBlank()) i.putExtra("sms_body", body)
        start(i)
    }

    private fun openChat(number: String) {
        val digits = toInternational(number)
        val uri = Uri.parse("https://wa.me/$digits")
        for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: Exception) {
            }
        }
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/+$digits")).setPackage("org.telegram.messenger").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (_: Exception) {
        }
        openMessages(number, null)
    }

    private fun toInternational(number: String): String {
        val raw = number.trim()
        if (raw.startsWith("+")) return raw.filter { it.isDigit() }
        val country = try {
            (context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager)?.let {
                it.networkCountryIso.ifBlank { it.simCountryIso }
            }?.uppercase(Locale.ROOT)
        } catch (_: Throwable) { null } ?: Locale.getDefault().country
        val e164 = try { PhoneNumberUtils.formatNumberToE164(raw, country) } catch (_: Throwable) { null }
        return (e164 ?: raw).filter { it.isDigit() }
    }

    private fun share(r: SearchResult) {
        val a = r.action
        val send = Intent(Intent.ACTION_SEND)
        if (a is SearchAction.OpenUri && (r.type == ResultType.FILE || r.type == ResultType.SCREENSHOT || r.type == ResultType.PHOTO)) {
            send.type = a.mime ?: "*/*"
            send.putExtra(Intent.EXTRA_STREAM, Uri.parse(a.uri))
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            send.clipData = ClipData.newRawUri(r.title, Uri.parse(a.uri))
        } else {
            send.type = "text/plain"
            send.putExtra(Intent.EXTRA_TEXT, (a as? SearchAction.WebUrl)?.url ?: r.title)
        }
        start(Intent.createChooser(send, null))
    }

    private fun openGooglePhotos() {
        val launch = context.packageManager.getLaunchIntentForPackage("com.google.android.apps.photos")
        start(launch ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://photos.google.com")))
    }

    private fun packageOf(r: SearchResult): String? = when (val a = r.action) {
        is SearchAction.LaunchApp -> a.appKey.substringBefore('/')
        is SearchAction.LaunchShortcut -> a.packageName
        else -> null
    }

    private fun copy(text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Spotlight", text))
        toast("Copied")
    }

    private fun start(i: Intent) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { context.startActivity(i) } catch (_: Exception) { toast("No app can do that") }
    }

    private fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
}

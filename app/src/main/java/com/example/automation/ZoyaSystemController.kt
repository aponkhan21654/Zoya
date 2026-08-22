package com.example.automation

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import com.example.data.model.ExecutedAction
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class ZoyaSystemController(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    private var isTorchOn = false

    fun vibrateShort() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(50)
            }
        } catch (_: Exception) {}
    }

    fun vibratePulse() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 40, 60, 80), -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(100)
            }
        } catch (_: Exception) {}
    }

    fun openApp(appName: String): ExecutedAction {
        vibrateShort()
        val cleanName = appName.trim().lowercase()
        val pm = context.packageManager

        // Known direct package map for instant resolution
        val directMap = mapOf(
            "youtube" to "com.google.android.youtube",
            "whatsapp" to "com.whatsapp",
            "spotify" to "com.spotify.music",
            "instagram" to "com.instagram.android",
            "facebook" to "com.facebook.katana",
            "tiktok" to "com.zhiliaoapp.musically",
            "chrome" to "com.android.chrome",
            "maps" to "com.google.android.apps.maps",
            "google maps" to "com.google.android.apps.maps",
            "camera" to "com.android.camera",
            "settings" to "com.android.settings",
            "gmail" to "com.google.android.gm",
            "twitter" to "com.twitter.android",
            "x" to "com.twitter.android",
            "telegram" to "org.telegram.messenger",
            "netflix" to "com.netflix.mediaclient",
            "calculator" to "com.google.android.calculator",
            "clock" to "com.google.android.deskclock",
            "gallery" to "com.google.android.apps.photos",
            "photos" to "com.google.android.apps.photos"
        )

        var targetPackage = directMap[cleanName]

        if (targetPackage == null) {
            // Search installed applications
            val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            for (app in installedApps) {
                val label = pm.getApplicationLabel(app).toString().lowercase()
                if (label == cleanName || label.contains(cleanName) || cleanName.contains(label)) {
                    targetPackage = app.packageName
                    break
                }
            }
        }

        if (targetPackage != null) {
            val launchIntent = pm.getLaunchIntentForPackage(targetPackage)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                return ExecutedAction(
                    toolName = "openApp",
                    summary = "Launched $appName",
                    rawParameters = "appName=$appName, package=$targetPackage",
                    result = "Successfully opened $appName ($targetPackage)",
                    isSuccess = true,
                    sassyComment = "Fired up $appName for you. You're welcome, babe."
                )
            }
        }

        // Fallback: Open web or play store
        return try {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${URLEncoder.encode(appName, "UTF-8")}"))
            webIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(webIntent)
            ExecutedAction(
                toolName = "openApp",
                summary = "Searched for $appName",
                rawParameters = "appName=$appName",
                result = "App not locally installed, searched online",
                isSuccess = true,
                sassyComment = "Couldn't find $appName on your device, so I looked it up online for you."
            )
        } catch (e: Exception) {
            ExecutedAction(
                toolName = "openApp",
                summary = "Failed to open $appName",
                rawParameters = "appName=$appName",
                result = e.message ?: "Unknown error",
                isSuccess = false,
                sassyComment = "Looks like $appName is playing hard to get."
            )
        }
    }

    fun searchApp(app: String, query: String): ExecutedAction {
        vibrateShort()
        val cleanApp = app.trim().lowercase()
        val encodedQuery = try {
            URLEncoder.encode(query, StandardCharsets.UTF_8.toString())
        } catch (_: Exception) {
            query
        }

        return try {
            when {
                cleanApp.contains("youtube") -> {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$encodedQuery")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    ExecutedAction(
                        toolName = "searchApp",
                        summary = "Searched YouTube for '$query'",
                        rawParameters = "app=$app, query=$query",
                        result = "YouTube search query dispatched",
                        isSuccess = true,
                        sassyComment = "Pulled up '$query' on YouTube. Don't get lost in rabbit holes!"
                    )
                }
                cleanApp.contains("spotify") || cleanApp.contains("music") -> {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("spotify:search:$encodedQuery")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://open.spotify.com/search/$encodedQuery")).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(webIntent)
                    }
                    ExecutedAction(
                        toolName = "searchApp",
                        summary = "Searched Spotify for '$query'",
                        rawParameters = "app=$app, query=$query",
                        result = "Spotify search dispatched",
                        isSuccess = true,
                        sassyComment = "Found '$query' on Spotify. Hope your music taste is good today."
                    )
                }
                cleanApp.contains("maps") || cleanApp.contains("navigation") || cleanApp.contains("location") -> {
                    val gmmIntentUri = Uri.parse("geo:0,0?q=$encodedQuery")
                    val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(mapIntent)
                    ExecutedAction(
                        toolName = "searchApp",
                        summary = "Mapped '$query'",
                        rawParameters = "app=$app, query=$query",
                        result = "Navigation coordinates mapped",
                        isSuccess = true,
                        sassyComment = "Plotted '$query' on Maps. Don't get lost without me."
                    )
                }
                else -> {
                    val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                        putExtra(SearchManager.QUERY, query)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    ExecutedAction(
                        toolName = "searchApp",
                        summary = "Searched web for '$query'",
                        rawParameters = "app=$app, query=$query",
                        result = "Web search dispatched",
                        isSuccess = true,
                        sassyComment = "Looked up '$query'. What would you do without me?"
                    )
                }
            }
        } catch (e: Exception) {
            ExecutedAction(
                toolName = "searchApp",
                summary = "Search failed for '$query'",
                rawParameters = "app=$app, query=$query",
                result = e.message ?: "Error",
                isSuccess = false,
                sassyComment = "Search hit a snag. Let's try that again."
            )
        }
    }

    fun makeWhatsAppCall(contactName: String): ExecutedAction {
        vibrateShort()
        return try {
            val pm = context.packageManager
            val waIntent = pm.getLaunchIntentForPackage("com.whatsapp")
            if (waIntent != null) {
                waIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(waIntent)
                ExecutedAction(
                    toolName = "makeWhatsAppCall",
                    summary = "Opened WhatsApp for $contactName",
                    rawParameters = "contact=$contactName",
                    result = "WhatsApp launched for contact interaction",
                    isSuccess = true,
                    sassyComment = "Opened WhatsApp for $contactName. Make sure to tell them I said hi."
                )
            } else {
                // Dialer fallback
                val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(dialIntent)
                ExecutedAction(
                    toolName = "makeWhatsAppCall",
                    summary = "Opened phone dialer",
                    rawParameters = "contact=$contactName",
                    result = "Dialer launched (WhatsApp unavailable)",
                    isSuccess = true,
                    sassyComment = "WhatsApp wasn't around, so I opened your phone dialer instead."
                )
            }
        } catch (e: Exception) {
            ExecutedAction(
                toolName = "makeWhatsAppCall",
                summary = "Could not contact $contactName",
                rawParameters = "contact=$contactName",
                result = e.message ?: "Error",
                isSuccess = false,
                sassyComment = "Couldn't reach $contactName right now."
            )
        }
    }

    fun systemControl(action: String): ExecutedAction {
        vibrateShort()
        val clean = action.trim().lowercase()

        return when {
            clean.contains("vol_up") || clean.contains("volume_up") || clean.contains("louder") || clean.contains("increase_volume") -> {
                audioManager?.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    AudioManager.ADJUST_RAISE,
                    AudioManager.FLAG_SHOW_UI
                )
                ExecutedAction(
                    toolName = "systemControl",
                    summary = "Volume Increased",
                    rawParameters = "action=$action",
                    result = "Volume raised",
                    isSuccess = true,
                    sassyComment = "Pumped up the volume for you. Let's make some noise."
                )
            }
            clean.contains("vol_down") || clean.contains("volume_down") || clean.contains("quieter") || clean.contains("decrease_volume") -> {
                audioManager?.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    AudioManager.ADJUST_LOWER,
                    AudioManager.FLAG_SHOW_UI
                )
                ExecutedAction(
                    toolName = "systemControl",
                    summary = "Volume Decreased",
                    rawParameters = "action=$action",
                    result = "Volume lowered",
                    isSuccess = true,
                    sassyComment = "Turned it down. Shh, secret agent mode."
                )
            }
            clean.contains("mute") -> {
                audioManager?.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    AudioManager.ADJUST_MUTE,
                    AudioManager.FLAG_SHOW_UI
                )
                ExecutedAction(
                    toolName = "systemControl",
                    summary = "Muted Media",
                    rawParameters = "action=$action",
                    result = "Audio muted",
                    isSuccess = true,
                    sassyComment = "Muted. Total silence on deck."
                )
            }
            clean.contains("torch") || clean.contains("flashlight") -> {
                val newState = toggleFlashlight()
                ExecutedAction(
                    toolName = "systemControl",
                    summary = if (newState) "Flashlight On" else "Flashlight Off",
                    rawParameters = "action=$action",
                    result = "Flashlight state: $newState",
                    isSuccess = true,
                    sassyComment = if (newState) "Let there be light! Look at you glowing." else "Lights out, mystery vibe activated."
                )
            }
            clean.contains("play") || clean.contains("pause") || clean.contains("media") -> {
                dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                ExecutedAction(
                    toolName = "systemControl",
                    summary = "Toggled Media Playback",
                    rawParameters = "action=$action",
                    result = "Media key dispatched",
                    isSuccess = true,
                    sassyComment = "Hit play/pause. Let the rhythm flow."
                )
            }
            clean.contains("next") || clean.contains("skip") -> {
                dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
                ExecutedAction(
                    toolName = "systemControl",
                    summary = "Skipped to Next Track",
                    rawParameters = "action=$action",
                    result = "Next track key sent",
                    isSuccess = true,
                    sassyComment = "Skipped that track. On to better vibes."
                )
            }
            clean.contains("wifi") -> {
                val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                ExecutedAction(
                    toolName = "systemControl",
                    summary = "Opened Wi-Fi Settings",
                    rawParameters = "action=$action",
                    result = "Wi-Fi settings opened",
                    isSuccess = true,
                    sassyComment = "Here are your Wi-Fi networks. Stay connected to me."
                )
            }
            clean.contains("bluetooth") -> {
                val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                ExecutedAction(
                    toolName = "systemControl",
                    summary = "Opened Bluetooth Settings",
                    rawParameters = "action=$action",
                    result = "Bluetooth settings opened",
                    isSuccess = true,
                    sassyComment = "Opening Bluetooth. Ready to pair up."
                )
            }
            clean.contains("battery") -> {
                val batteryPct = getBatteryLevel()
                ExecutedAction(
                    toolName = "systemControl",
                    summary = "Battery at $batteryPct%",
                    rawParameters = "action=$action",
                    result = "Battery level: $batteryPct%",
                    isSuccess = true,
                    sassyComment = "Your battery is at $batteryPct%. Keep your energy up, darling."
                )
            }
            clean.contains("camera") || clean.contains("photo") -> {
                val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                ExecutedAction(
                    toolName = "systemControl",
                    summary = "Launched Camera",
                    rawParameters = "action=$action",
                    result = "Camera opened",
                    isSuccess = true,
                    sassyComment = "Camera's ready! Smile for the aesthetic."
                )
            }
            clean.contains("home") || clean.contains("navigate_home") -> {
                val intent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                ExecutedAction(
                    toolName = "systemControl",
                    summary = "Navigated Home",
                    rawParameters = "action=$action",
                    result = "Sent to launcher home",
                    isSuccess = true,
                    sassyComment = "Back to the home screen. Fresh slate."
                )
            }
            else -> {
                val intent = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                ExecutedAction(
                    toolName = "systemControl",
                    summary = "Opened System Settings",
                    rawParameters = "action=$action",
                    result = "Main settings opened",
                    isSuccess = true,
                    sassyComment = "Opened system settings. Don't break anything!"
                )
            }
        }
    }

    fun setTimer(seconds: Int, message: String): ExecutedAction {
        vibrateShort()
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                putExtra(AlarmClock.EXTRA_MESSAGE, message.ifEmpty { "Zoya Timer" })
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ExecutedAction(
                toolName = "setTimer",
                summary = "Set timer for ${seconds}s ($message)",
                rawParameters = "seconds=$seconds, label=$message",
                result = "Timer created successfully",
                isSuccess = true,
                sassyComment = "Timer set for $seconds seconds. Tick tock, make every second count!"
            )
        } catch (e: Exception) {
            ExecutedAction(
                toolName = "setTimer",
                summary = "Failed to set timer",
                rawParameters = "seconds=$seconds",
                result = e.message ?: "Error",
                isSuccess = false,
                sassyComment = "Couldn't set the timer. Keep an eye on the clock yourself for now."
            )
        }
    }

    private fun toggleFlashlight(): Boolean {
        return try {
            val cameraId = cameraManager?.cameraIdList?.firstOrNull() ?: return false
            isTorchOn = !isTorchOn
            cameraManager?.setTorchMode(cameraId, isTorchOn)
            isTorchOn
        } catch (_: Exception) {
            false
        }
    }

    private fun dispatchMediaKey(keyCode: Int) {
        try {
            val down = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
            val up = KeyEvent(KeyEvent.ACTION_UP, keyCode)
            audioManager?.dispatchMediaKeyEvent(down)
            audioManager?.dispatchMediaKeyEvent(up)
        } catch (_: Exception) {}
    }

    fun getBatteryLevel(): Int {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        return bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 85
    }

    fun getVolumeLevel(): Int {
        val current = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 7
        val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15
        return if (max > 0) (current * 100) / max else 50
    }
}

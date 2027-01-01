package com.example.jarvis

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.provider.AlarmClock

/** Returns a spoken reply, or null if this is not a phone command. */
fun runCommand(context: Context, input: String): String? {
    val text = input.lowercase().trim()

    if ("flashlight" in text || "torch" in text) {
        val on = "off" !in text
        val cameras = context.getSystemService(CameraManager::class.java)
        val id = cameras.cameraIdList.firstOrNull {
            cameras.getCameraCharacteristics(it)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return "This phone has no flashlight."
        cameras.setTorchMode(id, on)
        return if (on) "Flashlight on." else "Flashlight off."
    }

    Regex("timer for (\\d+) (second|minute)").find(text)?.let {
        val (amount, unit) = it.destructured
        val seconds = amount.toInt() * if (unit == "minute") 60 else 1
        context.startActivity(
            Intent(AlarmClock.ACTION_SET_TIMER)
                .putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        )
        return "Timer started."
    }

    if (text.startsWith("open ")) {
        val wanted = text.removePrefix("open ")
        val pm = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val app = pm.queryIntentActivities(launcher, 0)
            .firstOrNull { it.loadLabel(pm).toString().lowercase() == wanted }
            ?: return "I couldn't find $wanted."
        pm.getLaunchIntentForPackage(app.activityInfo.packageName)
            ?.let(context::startActivity)
        return "Opening $wanted."
    }

    return null
}

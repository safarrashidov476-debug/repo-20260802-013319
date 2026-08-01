package com.example.applockeye

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/**
 * Bu xizmat fonda ishlaydi va foydalanuvchi qaysi ilovani
 * ochganini kuzatib turadi. Agar bu "himoyalangan ilovalar"
 * ro'yxatida bo'lsa — LockScreenActivity ni ustiga chiqaradi.
 *
 * Hech qanday shaxsiy ma'lumot yig'ilmaydi yoki serverga
 * yuborilmaydi — bu faqat qurilma ichida ishlaydi.
 */
class AppWatcherService : AccessibilityService() {

    // Foydalanuvchi SelectAppsActivity orqali tanlagan ilovalar shu yerdan o'qiladi
    private val prefsName = "locked_apps_prefs"
    private val prefsKey = "locked_packages"

    private fun getLockedApps(): Set<String> {
        val prefs = getSharedPreferences(prefsName, MODE_PRIVATE)
        return prefs.getStringSet(prefsKey, emptySet()) ?: emptySet()
    }

    // Oxirgi qulfdan ochilgan ilova (qayta-qayta so'ramaslik uchun)
    private var lastUnlockedPackage: String? = null

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val packageName = event?.packageName?.toString() ?: return

        if (packageName == "com.example.applockeye") return // o'zimizni e'tiborsiz qoldiramiz

        val lockedApps = getLockedApps()

        if (lockedApps.contains(packageName) && packageName != lastUnlockedPackage) {
            // Himoyalangan ilova ochildi — qulf ekranini ko'rsatamiz
            val intent = Intent(this, LockScreenActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                putExtra("target_package", packageName)
            }
            startActivity(intent)
        } else if (!lockedApps.contains(packageName)) {
            // Boshqa ilovaga chiqib ketilsa, qayta so'ralishi kerak bo'ladi
            lastUnlockedPackage = null
        }
    }

    fun markUnlocked(packageName: String) {
        lastUnlockedPackage = packageName
    }

    override fun onInterrupt() {}
}

package com.example.applockeye

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.widget.BaseAdapter
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat

/**
 * Foydalanuvchi qurilmadagi barcha ilovalar ro'yxatidan
 * qaysilarini himoyalashni xohlasa, shu yerdan belgilaydi.
 * Tanlangan ilovalar SharedPreferences ichiga saqlanadi va
 * AppWatcherService o'shani o'qib, faqat shu ilovalarni kuzatadi.
 */
class SelectAppsActivity : AppCompatActivity() {

    data class AppItem(
        val packageName: String,
        val label: String,
        val icon: Drawable,
        var isLocked: Boolean
    )

    private lateinit var listView: ListView
    private lateinit var apps: MutableList<AppItem>
    private val prefsName = "locked_apps_prefs"
    private val prefsKey = "locked_packages"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        listView = ListView(this)
        setContentView(listView)

        apps = loadInstalledApps()
        listView.adapter = AppListAdapter()
    }

    /** Qurilmadagi o'rnatilgan (foydalanuvchi ilovalari) ro'yxatini o'qiydi */
    private fun loadInstalledApps(): MutableList<AppItem> {
        val pm = packageManager
        val lockedSet = getLockedPackages()

        val installedApps: List<ApplicationInfo> = pm.getInstalledApplications(PackageManager.GET_META_DATA)

        return installedApps
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null } // faqat ochiladigan ilovalar
            .filter { it.packageName != packageName } // o'zimizni ko'rsatmaymiz
            .map {
                AppItem(
                    packageName = it.packageName,
                    label = pm.getApplicationLabel(it).toString(),
                    icon = pm.getApplicationIcon(it),
                    isLocked = lockedSet.contains(it.packageName)
                )
            }
            .sortedBy { it.label.lowercase() }
            .toMutableList()
    }

    private fun getLockedPackages(): Set<String> {
        val prefs = getSharedPreferences(prefsName, MODE_PRIVATE)
        return prefs.getStringSet(prefsKey, emptySet()) ?: emptySet()
    }

    /**
     * Ilovani himoyalanganlar ro'yxatidan o'chirishdan oldin
     * Face ID/barmoq izi orqali tasdiqlashni talab qiladi.
     * Faqat tasdiqlangandan keyin onSuccess chaqiriladi.
     */
    private fun requireBiometricConfirmation(onSuccess: () -> Unit) {
        val executor = ContextCompat.getMainExecutor(this)

        val prompt = BiometricPrompt(this, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }
                // Tasdiqlanmasa yoki bekor qilinsa — hech narsa o'zgarmaydi,
                // ilova ro'yxatda "himoyalangan" bo'lib qoladi
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                }
                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                }
            })

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Himoyani o'chirish")
            .setSubtitle("Tasdiqlash uchun yuzingiz yoki barmoq izingizni ko'rsating")
            .setNegativeButtonText("Bekor qilish")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()

        prompt.authenticate(promptInfo)
    }

    private fun saveLockedPackages() {
        val locked = apps.filter { it.isLocked }.map { it.packageName }.toSet()
        val prefs = getSharedPreferences(prefsName, MODE_PRIVATE)
        prefs.edit().putStringSet(prefsKey, locked).apply()
    }

    /** Ro'yxatni chizadigan adapter */
    private inner class AppListAdapter : BaseAdapter() {
        override fun getCount() = apps.size
        override fun getItem(position: Int) = apps[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val view = convertView ?: LayoutInflater.from(this@SelectAppsActivity)
                .inflate(android.R.layout.simple_list_item_multiple_choice, parent, false)

            val item = apps[position]

            val icon = view.findViewById<ImageView>(android.R.id.icon) ?: ImageView(this@SelectAppsActivity)
            val text = view.findViewById<TextView>(android.R.id.text1)
            val checkBox = view.findViewById<CheckBox>(android.R.id.checkbox)

            text?.text = item.label
            checkBox?.isChecked = item.isLocked

            view.setOnClickListener {
                if (item.isLocked) {
                    // Ilovani himoyadan OLIB TASHLASH — bu xavfli amal,
                    // shuning uchun avval Face ID/barmoq izi so'raladi
                    requireBiometricConfirmation(
                        onSuccess = {
                            item.isLocked = false
                            checkBox?.isChecked = false
                            saveLockedPackages()
                        }
                    )
                } else {
                    // Ilovani himoyaga QO'SHISH — tasdiqlash shart emas
                    item.isLocked = true
                    checkBox?.isChecked = true
                    saveLockedPackages()
                }
            }

            return view
        }
    }
}

package com.example.applockeye

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat

/**
 * ASOSIY EKRAN
 * Bu yerda foydalanuvchi ilovaga kirganda
 * qurilmaning O'Z yuz/ko'z/barmoq tizimi orqali tekshiriladi.
 * Hech qanday tasvir saqlanmaydi, hech qanday "soxta" tanish yo'q —
 * bularning barchasi Android tizimining o'zi tomonidan xavfsiz bajariladi.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var biometricPrompt: BiometricPrompt
    private lateinit var promptInfo: BiometricPrompt.PromptInfo

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        checkBiometricSupport()
        setupBiometricPrompt()

        findViewById<Button>(R.id.btnSelectApps).setOnClickListener {
            startActivity(Intent(this, SelectAppsActivity::class.java))
        }

        // Ilova ochilishi bilan darhol tekshiruv boshlanadi
        biometricPrompt.authenticate(promptInfo)
    }

    override fun onResume() {
        super.onResume()
        // Har safar ilova ekranga qaytganda, Accessibility xizmati
        // hali ham yoqilganini tekshiramiz. Agar birov uni o'chirib
        // qo'ygan bo'lsa — darhol ogohlantiramiz.
        if (!isAccessibilityServiceEnabled()) {
            showServiceDisabledWarning()
        }
    }

    /** AppWatcherService qurilma sozlamalarida hali ham yoqilganini tekshiradi */
    private fun isAccessibilityServiceEnabled(): Boolean {
        val expectedComponentName = "$packageName/${AppWatcherService::class.java.canonicalName}"
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val colonSplitter = TextUtils.SimpleStringSplitter(':')
        colonSplitter.setString(enabledServices)
        while (colonSplitter.hasNext()) {
            if (colonSplitter.next().equals(expectedComponentName, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    /** Xizmat o'chirilgan bo'lsa, foydalanuvchini ogohlantirib, qayta yoqishga yo'naltiradi */
    private fun showServiceDisabledWarning() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("⚠️ Himoya o'chirilgan")
            .setMessage(
                "Ilova qulfi xizmati (Accessibility) o'chirilgan. " +
                "Himoyalangan ilovalaringiz endi qulflanmaydi. " +
                "Qayta yoqishni xohlaysizmi?"
            )
            .setCancelable(false)
            .setPositiveButton("Sozlamalarga o'tish") { _, _ ->
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
            .setNegativeButton("Keyinroq", null)
            .show()

    /** Qurilmada biometrik sensor bor-yo'qligini tekshirish */
    private fun checkBiometricSupport() {
        val biometricManager = BiometricManager.from(this)
        when (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS -> {
                // Hammasi tayyor
            }
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> {
                Toast.makeText(this, "Qurilmada biometrik sensor yo'q", Toast.LENGTH_LONG).show()
            }
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                Toast.makeText(
                    this,
                    "Sozlamalarda Face ID / Barmoq izini ro'yxatdan o'tkazing",
                    Toast.LENGTH_LONG
                ).show()
            }
            else -> {
                Toast.makeText(this, "Biometrik tizim mavjud emas", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Qulfni ochish uchun tizim oynasi (Android'ning o'zi ko'rsatadi) */
    private fun setupBiometricPrompt() {
        val executor = ContextCompat.getMainExecutor(this)

        biometricPrompt = BiometricPrompt(this, executor,
            object : BiometricPrompt.AuthenticationCallback() {

                override fun onAuthenticationSucceeded(
                    result: BiometricPrompt.AuthenticationResult
                ) {
                    super.onAuthenticationSucceeded(result)
                    // FAQAT shu joyda blok ochiladi — tizim tomonidan tasdiqlangach
                    onUnlockSuccess()
                }

                override fun onAuthenticationError(
                    errorCode: Int,
                    errString: CharSequence
                ) {
                    super.onAuthenticationError(errorCode, errString)
                    Toast.makeText(
                        applicationContext,
                        "Kirish rad etildi: $errString",
                        Toast.LENGTH_SHORT
                    ).show()
                    // Xato bo'lsa ilova QULFLANGAN holatda qoladi
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    Toast.makeText(
                        applicationContext,
                        "Tanib bo'lmadi. Qayta urinib ko'ring",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })

        promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Ilova qulfini ochish")
            .setSubtitle("Yuzingiz yoki barmoq izingiz orqali tasdiqlang")
            .setNegativeButtonText("Bekor qilish")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()
    }

    private fun onUnlockSuccess() {
        Toast.makeText(this, "✅ Ochildi", Toast.LENGTH_SHORT).show()
        // Bu yerga qulf ochilgandan keyingi asosiy ekranga o'tish kodi yoziladi
        // masalan: startActivity(Intent(this, HomeActivity::class.java))
    }
}

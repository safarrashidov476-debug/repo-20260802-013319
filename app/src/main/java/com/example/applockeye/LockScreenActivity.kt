package com.example.applockeye

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat

/**
 * Himoyalangan ilova (masalan Instagram) ochilganda
 * shu ekran uning ustiga chiqadi va Face ID/barmoq izi
 * so'raladi. Tasdiqlangandan keyingina foydalanuvchi
 * asl ilovani ko'ra oladi.
 */
class LockScreenActivity : AppCompatActivity() {

    private lateinit var biometricPrompt: BiometricPrompt
    private lateinit var promptInfo: BiometricPrompt.PromptInfo
    private var targetPackage: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        targetPackage = intent.getStringExtra("target_package")

        setupBiometricPrompt()
        biometricPrompt.authenticate(promptInfo)
    }

    private fun setupBiometricPrompt() {
        val executor = ContextCompat.getMainExecutor(this)

        biometricPrompt = BiometricPrompt(this, executor,
            object : BiometricPrompt.AuthenticationCallback() {

                override fun onAuthenticationSucceeded(
                    result: BiometricPrompt.AuthenticationResult
                ) {
                    super.onAuthenticationSucceeded(result)
                    // Tasdiqlandi — bu ilovani vaqtincha "ochilgan" deb belgilaymiz
                    targetPackage?.let {
                        // Servisga xabar berish (real loyihada bind qilinadi)
                        Toast.makeText(applicationContext, "✅ Ochildi", Toast.LENGTH_SHORT).show()
                    }
                    finish() // Qulf ekranini yopamiz, asl ilova ko'rinadi
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    // Tasdiqlanmasa — uy ekraniga qaytariladi, ilova ochilmaydi
                    moveTaskToBack(true)
                    finish()
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    Toast.makeText(
                        applicationContext,
                        "Tanib bo'lmadi, qayta urinib ko'ring",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })

        promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Ilova qulflangan")
            .setSubtitle("Davom etish uchun tasdiqlang")
            .setNegativeButtonText("Bekor qilish")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()
    }
}

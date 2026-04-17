package com.example.thesuerplus

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import java.util.concurrent.TimeUnit

class telefono_login : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var phoneEditText: EditText
    private lateinit var countryCodeLayout: LinearLayout
    private lateinit var countryCodeText: TextView
    private lateinit var flagText: TextView
    private lateinit var continueButton: TextView
    private lateinit var verificationLayout: LinearLayout
    private lateinit var codeEditText: EditText
    private lateinit var verifyButton: TextView
    private lateinit var resendText: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var backArrow: ImageView
    private lateinit var registerText: TextView

    private var storedVerificationId: String? = null
    private lateinit var resendToken: PhoneAuthProvider.ForceResendingToken
    private var isCodeSent = false

    private val countries = listOf(
        Country("🇲🇽", "México", "+52"),
        Country("🇺🇸", "Estados Unidos", "+1"),
        Country("🇨🇦", "Canadá", "+1"),
        Country("🇪🇸", "España", "+34"),
        Country("🇦🇷", "Argentina", "+54"),
        Country("🇨🇱", "Chile", "+56"),
        Country("🇨🇴", "Colombia", "+57"),
        Country("🇵🇪", "Perú", "+51"),
        Country("🇧🇷", "Brasil", "+55"),
        Country("🇫🇷", "Francia", "+33"),
        Country("🇩🇪", "Alemania", "+49"),
        Country("🇮🇹", "Italia", "+39"),
        Country("🇬🇧", "Reino Unido", "+44")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configurar status bar
        window.apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
                addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                statusBarColor = ContextCompat.getColor(this@telefono_login, R.color.primary_dark)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            }
        }
        setContentView(R.layout.activity_telefono_login)

        auth = Firebase.auth

        initViews()
        setupListeners()
    }

    private fun initViews() {
        backArrow = findViewById(R.id.backArrow)
        phoneEditText = findViewById(R.id.phoneEditText)
        countryCodeLayout = findViewById(R.id.countryCodeLayout)
        countryCodeText = findViewById(R.id.countryCodeText)
        flagText = findViewById(R.id.flagText)
        continueButton = findViewById(R.id.continueButton)
        verificationLayout = findViewById(R.id.verificationLayout)
        codeEditText = findViewById(R.id.codeEditText)
        verifyButton = findViewById(R.id.verifyButton)
        resendText = findViewById(R.id.resendText)
        progressBar = findViewById(R.id.progressBar)
        registerText = findViewById(R.id.registerText)
    }

    private fun setupListeners() {
        backArrow.setOnClickListener {
            finish()
        }

        countryCodeLayout.setOnClickListener {
            showCountryCodeDialog()
        }

        continueButton.setOnClickListener {
            val phoneNumber = phoneEditText.text.toString().trim()
            val countryCode = countryCodeText.text.toString()

            if (isValidPhoneNumber(phoneNumber)) {
                val fullPhoneNumber = countryCode + phoneNumber
                enviarCodigoVerificacion(fullPhoneNumber)
            } else {
                Toast.makeText(this, "Ingresa un número de teléfono válido (al menos 10 dígitos)", Toast.LENGTH_SHORT).show()
            }
        }

        verifyButton.setOnClickListener {
            val code = codeEditText.text.toString().trim()
            if (code.isNotEmpty() && storedVerificationId != null) {
                verificarCodigo(storedVerificationId!!, code)
            } else {
                Toast.makeText(this, "Ingresa el código de verificación", Toast.LENGTH_SHORT).show()
            }
        }

        resendText.setOnClickListener {
            reenviarCodigo()
        }

        registerText.setOnClickListener {
            startActivity(Intent(this, registro::class.java))
            finish()
        }
    }

    private fun showCountryCodeDialog() {
        val countryNames = countries.map { "${it.flag} ${it.name} (${it.code})" }
        AlertDialog.Builder(this)
            .setTitle("Selecciona tu país")
            .setItems(countryNames.toTypedArray()) { dialog, which ->
                val selectedCountry = countries[which]
                flagText.text = selectedCountry.flag
                countryCodeText.text = selectedCountry.code
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun isValidPhoneNumber(phoneNumber: String): Boolean {
        val cleanNumber = phoneNumber.replace("[^0-9]".toRegex(), "")
        return cleanNumber.length >= 10
    }

    // Enviar código de verificación
    private fun enviarCodigoVerificacion(phoneNumber: String) {
        showProgress(true)
        continueButton.isEnabled = false

        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(phoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(this)
            .setCallbacks(callbacks)
            .build()

        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    private val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            // Auto-resuelto en algunos dispositivos (como emuladores o números de prueba)
            Log.d("TelefonoLogin", "onVerificationCompleted")
            signInWithPhoneAuthCredential(credential)
        }

        override fun onVerificationFailed(e: FirebaseException) {
            showProgress(false)
            continueButton.isEnabled = true
            Log.w("TelefonoLogin", "onVerificationFailed", e)
            Toast.makeText(this@telefono_login, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            Log.d("TelefonoLogin", "onCodeSent")
            storedVerificationId = verificationId
            resendToken = token
            isCodeSent = true

            showProgress(false)
            // Mostrar la sección de código
            verificationLayout.visibility = View.VISIBLE
            continueButton.visibility = View.GONE
            Toast.makeText(this@telefono_login, "Código enviado", Toast.LENGTH_SHORT).show()
        }
    }

    private fun verificarCodigo(verificationId: String, code: String) {
        showProgress(true)
        val credential = PhoneAuthProvider.getCredential(verificationId, code)
        signInWithPhoneAuthCredential(credential)
    }

    private fun reenviarCodigo() {
        if (::resendToken.isInitialized) {
            val phoneNumber = countryCodeText.text.toString() + phoneEditText.text.toString().trim()
            val options = PhoneAuthOptions.newBuilder(auth)
                .setPhoneNumber(phoneNumber)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(this)
                .setCallbacks(callbacks)
                .setForceResendingToken(resendToken)
                .build()
            PhoneAuthProvider.verifyPhoneNumber(options)
        } else {
            Toast.makeText(this, "Primero debes solicitar un código", Toast.LENGTH_SHORT).show()
        }
    }

    private fun signInWithPhoneAuthCredential(credential: PhoneAuthCredential) {
        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->
                showProgress(false)
                if (task.isSuccessful) {
                    Log.d("TelefonoLogin", "signInWithCredential:success")
                    Toast.makeText(this, "Inicio de sesión exitoso", Toast.LENGTH_SHORT).show()
                    redirigirAHomeActivity()
                } else {
                    Log.w("TelefonoLogin", "signInWithCredential:failure", task.exception)
                    if (task.exception is FirebaseAuthInvalidCredentialsException) {
                        Toast.makeText(this, "Código inválido", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, "Error: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
    }

    private fun showProgress(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
        continueButton.isEnabled = !show
        verifyButton.isEnabled = !show
        resendText.isEnabled = !show
    }

    private fun redirigirAHomeActivity() {
        val intent = Intent(this, HomeActivity::class.java)
        startActivity(intent)
        finishAffinity()
    }

    data class Country(val flag: String, val name: String, val code: String)
}
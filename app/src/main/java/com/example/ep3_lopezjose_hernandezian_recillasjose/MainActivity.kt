package com.example.ep3_lopezjose_hernandezian_recillasjose

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.lifecycleScope
import com.facebook.AccessToken
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.auth.FacebookAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var etCorrero: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnIngresar: Button
    private lateinit var dbHelper: DatabaseHelper

    private lateinit var auth: FirebaseAuth
    private lateinit var credentialManager: CredentialManager
    private lateinit var btnGoogle: ImageButton
    private lateinit var btnFacebook: ImageButton
    private lateinit var callbackManager: CallbackManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        val tvCrearCuenta = findViewById<TextView>(R.id.tvCrearCuenta)
        etCorrero = findViewById(R.id.etCorreo)
        etPassword = findViewById(R.id.etPass)
        btnIngresar = findViewById(R.id.btnIngresar)
        btnGoogle = findViewById(R.id.btnGoogle)
        btnFacebook = findViewById(R.id.btnFacebook)

        dbHelper = DatabaseHelper(this)
        auth = FirebaseAuth.getInstance()
        credentialManager = CredentialManager.create(this)
        callbackManager = CallbackManager.Factory.create()

        LoginManager.getInstance().registerCallback(callbackManager, object : FacebookCallback<LoginResult> {
            override fun onSuccess(result: LoginResult) {
                autenticarConFacebook(result.accessToken)
            }

            override fun onCancel() {
                Toast.makeText(this@MainActivity, "Inicio con Facebook cancelado", Toast.LENGTH_SHORT).show()
            }

            override fun onError(error: FacebookException) {
                Toast.makeText(this@MainActivity, "Error en Facebook: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })

        btnIngresar.setOnClickListener { iniciarSesion() }
        btnGoogle.setOnClickListener { iniciarSesionGoogle() }
        btnFacebook.setOnClickListener {
            LoginManager.getInstance().logInWithReadPermissions(this, listOf("email", "public_profile"))
        }

        tvCrearCuenta.setOnClickListener {
            startActivity(Intent(this, RegistrarActivity::class.java))
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        callbackManager.onActivityResult(requestCode, resultCode, data)
        super.onActivityResult(requestCode, resultCode, data)
    }

    private fun iniciarSesion() {
        val correo = etCorrero.text.toString().trim()
        val pass = etPassword.text.toString().trim()

        if (correo.isEmpty() || pass.isEmpty()) {
            Toast.makeText(this, "Completa todos los campos",
                Toast.LENGTH_SHORT).show()
            return
        }

        if (dbHelper.iniciarSesion(correo, pass)) {
            //Guardar la sesión local activa
            val prefs = getSharedPreferences("SesionApp", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("sesion_local", true).apply()

            Toast.makeText(this, "Bienvenido", Toast.LENGTH_SHORT).show()
            irAHome()
        } else {
            Toast.makeText(this, "Credenciales incorrectas",
                Toast.LENGTH_SHORT).show()
        }
    }

    private fun autenticarConFacebook(token: AccessToken) {
        val credencial = FacebookAuthProvider.getCredential(token.token)
        auth.signInWithCredential(credencial).addOnCompleteListener(this) { task ->
            if (task.isSuccessful) {
                Toast.makeText(this, "Bienvenido ${auth.currentUser?.displayName}",
                    Toast.LENGTH_SHORT).show()
                irAHome()
            } else {
                Toast.makeText(this, "Error al autenticar con Firebase",
                    Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun autenticaFirebase(idToken: String) {
        val credencialFirebase = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credencialFirebase).addOnCompleteListener(this) { inicio ->
            if (inicio.isSuccessful) {
                Toast.makeText(this, "Bienvenido ${auth.currentUser?.displayName}",
                    Toast.LENGTH_SHORT).show()
                irAHome()
            } else {
                Toast.makeText(this, "Error al iniciar con Firebase",
                    Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun procesarCredencial(credential: Credential) {
        if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            try {
                val credencialGoogle = GoogleIdTokenCredential.createFrom(credential.data)
                autenticaFirebase(credencialGoogle.idToken)
            } catch (e: GoogleIdTokenParsingException) {
                Toast.makeText(this, "Credencial inválida", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun iniciarSesionGoogle() {
        val inicioGoogle = GetSignInWithGoogleOption.Builder(getString
            (R.string.default_web_client_id)).build()
        val solicitud = GetCredentialRequest.Builder().addCredentialOption(inicioGoogle).build()

        lifecycleScope.launch {
            try {
                val resultado = credentialManager.getCredential(context =
                    this@MainActivity, request = solicitud)
                procesarCredencial(resultado.credential)
            } catch (e: GetCredentialException) {
                Toast.makeText(this@MainActivity,
                    "Error al iniciar con Google", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun irAHome() {
        startActivity(Intent(this, HomeActivity::class.java))
        finish()
    }

    override fun onStart() {
        super.onStart()
        val prefs = getSharedPreferences("SesionApp", Context.MODE_PRIVATE)
        val sesionLocal = prefs.getBoolean("sesion_local", false)

        if (auth.currentUser != null || sesionLocal) {
            irAHome()
        }
    }
}
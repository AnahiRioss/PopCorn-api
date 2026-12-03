package com.example.popcornapp

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.lifecycleScope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult
import com.google.firebase.auth.FacebookAuthProvider


class MainActivity : AppCompatActivity() {

    private lateinit var etCorreo: EditText

    private lateinit var etPass: EditText
    private lateinit var btnInicio: Button
    private lateinit var dbHelper: DatabaseHelper

    private  lateinit var auth : FirebaseAuth
    private lateinit var credentialManager: CredentialManager
    private lateinit var btnGoogle: ImageButton
    private lateinit var btnFacebook: ImageButton
    private lateinit var callbackManager: CallbackManager






    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)


        val tvCrearCuenta = findViewById<TextView>(R.id.tvCrearCuenta)

        etCorreo = findViewById(R.id.etCorreo)
        etPass = findViewById(R.id.etPassword)
        btnInicio = findViewById(R.id.btnIngresar)
        dbHelper = DatabaseHelper(this)

        auth = FirebaseAuth.getInstance()
        credentialManager = CredentialManager.create(this)
        btnGoogle = findViewById<ImageButton>(R.id.btnGoogle)

        btnFacebook = findViewById(R.id.btnFacebook)
        callbackManager = CallbackManager.Factory.create()

        configurarFacebook()


        btnInicio.setOnClickListener {
            iniciarSesion();
        }

        btnGoogle.setOnClickListener {
            iniciarSesionGoogle()
        }

        btnFacebook.setOnClickListener {
            LoginManager.getInstance().logInWithReadPermissions(
                this,
                listOf("email", "public_profile")
            )
        }



        tvCrearCuenta.setOnClickListener {
            val intent = Intent(this, Registro_Activity::class.java)
            startActivity(intent)
        }


    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {

        super.onActivityResult(requestCode, resultCode, data)

        callbackManager.onActivityResult(
            requestCode,
            resultCode,
            data
        )

    }


    private fun iniciarSesion() {
        val  correo = etCorreo.text.toString().trim()
        val pass = etPass.text.toString().trim()

        if (correo.isEmpty() || pass.isEmpty()){
            Toast.makeText(this, "Usuario no registrado", Toast.LENGTH_SHORT).show()
            return
        }

        val resultado = dbHelper.iniciarSesion(correo, pass)
        if (resultado){
            Toast.makeText(this, "Bienvenido", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, HomeActivity::class.java)
            startActivity(intent)

            finish()
        }else{
            Toast.makeText(this, "Datos incorrectos", Toast.LENGTH_SHORT).show()
        }
    }


    // 3. MÉTODO PARA AUTENTICAR EN FIREBSAE
    private fun autenticarFirebase(idToken: String){

        val credencialFirebase = GoogleAuthProvider.getCredential(idToken, null)

        auth.signInWithCredential(credencialFirebase).addOnCompleteListener(this) {

                inicio ->
            ///validar si la autenticacion fue exitosa
            if(inicio.isSuccessful) {
                val usuario = auth.currentUser

                Toast.makeText(this, "Bienvenido ${usuario?.displayName}", Toast.LENGTH_SHORT).show()

                val intent = Intent(this, HomeActivity::class.java)
                startActivity(intent)
                finish()
            }else{
                Toast.makeText(this, "Error al validar con firebase", Toast.LENGTH_SHORT).show()
            }



        }

    }


    // 4. MÉTODO PARA PROCESAR LA CREDENCIAL
    private fun procesarCredencial(credential: Credential){

        if(credential is CustomCredential && credential.type ==
            GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL){

            try {

                //variable para obtener la credencial de google
                val credencialGoogle = GoogleIdTokenCredential.createFrom(
                    credential.data
                )

                autenticarFirebase(credencialGoogle.idToken)






            }catch (e : GoogleIdTokenParsingException){

                Toast.makeText(this, "Credencial invalida", Toast.LENGTH_SHORT).show()

            }
        }

    }


    // 5. MÉTODO PARA INICIAR SESIÓN
    private fun iniciarSesionGoogle(){

        val inicioGoogle = GetSignInWithGoogleOption.Builder(
            getString(R.string.default_web_client_id)).build()

        val solicitud = GetCredentialRequest.Builder()
            .addCredentialOption(inicioGoogle)
            .build()

        lifecycleScope.launch {
            try {
                //validar que el resultado del inicio de sesion sea correcto
                val resultado = credentialManager.getCredential(
                    context = this@MainActivity,
                    request = solicitud
                )

                procesarCredencial(resultado.credential)
            }catch (e: GetCredentialException){

                Toast.makeText(this@MainActivity, "Error al iniciar sesion", Toast.LENGTH_SHORT).show()

            }
        }


    }

    // MÉTODO PARA CONFIGURAR FACEBOOK
    private fun configurarFacebook() {

        LoginManager.getInstance().registerCallback(
            callbackManager,
            object : FacebookCallback<LoginResult> {

                override fun onSuccess(result: LoginResult) {

                    autenticarFacebook(result.accessToken.token)

                }

                override fun onCancel() {

                    Toast.makeText(
                        this@MainActivity,
                        "Inicio de sesión cancelado",
                        Toast.LENGTH_SHORT
                    ).show()

                }

                override fun onError(error: FacebookException) {

                    Toast.makeText(
                        this@MainActivity,
                        "Error al iniciar sesión con Facebook",
                        Toast.LENGTH_SHORT
                    ).show()

                }
            }
        )

        btnFacebook.setOnClickListener {

            LoginManager.getInstance().logInWithReadPermissions(
                this,
                listOf("email", "public_profile")
            )

        }
    }


    // MÉTODO PARA AUTENTICAR CON FACEBOOK EN FIREBASE
    private fun autenticarFacebook(token: String) {

        val credencialFirebase =
            FacebookAuthProvider.getCredential(token)

        auth.signInWithCredential(credencialFirebase)
            .addOnCompleteListener(this) { inicio ->

                if (inicio.isSuccessful) {

                    val usuario = auth.currentUser

                    Toast.makeText(
                        this,
                        "Bienvenido ${usuario?.displayName}",
                        Toast.LENGTH_SHORT
                    ).show()

                    val intent = Intent(this, HomeActivity::class.java)
                    startActivity(intent)

                    finish()

                } else {

                    Toast.makeText(
                        this,
                        "Error al validar con Facebook en Firebase",
                        Toast.LENGTH_SHORT
                    ).show()

                }

            }

    }



    override fun onStart() {
        super.onStart()

        val usuarioActual = auth.currentUser

        if (usuarioActual != null){
            val intent = Intent(this, HomeActivity::class.java)
            startActivity(intent)
            finish()
        }
    }


}
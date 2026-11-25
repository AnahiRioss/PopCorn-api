package com.example.popcornapp

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.popcornapp.modelo.PeliculaFavorito
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class FavoritesActivity : AppCompatActivity() {
    private lateinit var bottomNavigation: BottomNavigationView
    private lateinit var auth: FirebaseAuth
    private lateinit var credentialManager: CredentialManager

    private lateinit var gridFavoritos: GridLayout
    private lateinit var tvEstado: TextView
    private lateinit var  dbHelper: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_favorites)

        bottomNavigation = findViewById(R.id.bottomNavigation)
        auth = FirebaseAuth.getInstance()
        credentialManager = CredentialManager.create(this)

        gridFavoritos = findViewById(R.id.gridFavoritos)
        tvEstado = findViewById(R.id.tvEstado)
        dbHelper = DatabaseHelper(this)

        menuNavegacion()

        consultarFavoritos()


    }

    //metodo para mostrar los cambios en la BD en tiempo real
    override fun onResume() {
        super.onResume()
        consultarFavoritos()
    }

    private fun menuNavegacion() {

        // Activar la opción Favoritos
        bottomNavigation.selectedItemId = R.id.nav_favoritos

        bottomNavigation.setOnItemSelectedListener { item ->

            when (item.itemId) {

                R.id.nav_inicio -> {
                    val intent = Intent(this, MainActivity::class.java)
                    startActivity(intent)
                    true
                }

                R.id.nav_favoritos -> {
                    true
                }

                R.id.nav_salir -> {
                    cerrarSesionGoogle()
                    true
                }

                else -> false
            }
        }
    }



    // METODO PARA CERRAR SESION
    private fun cerrarSesionGoogle() {

        // Cerrar sesion de Firebase
        auth.signOut()

        lifecycleScope.launch {

            try {
                // Limpiar las credenciales guardadas
                credentialManager.clearCredentialState(
                    ClearCredentialStateRequest()
                )

            } catch (e: Exception) {
                Toast.makeText(
                    this@FavoritesActivity,
                    "Error: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }

            // Regresar a la pantalla de inicio de sesion
            val intent = Intent(
                this@FavoritesActivity,
                MainActivity::class.java
            )

            // Limpiar el historial de pantallas
            intent.flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK

            // Iniciar MainActivity
            startActivity(intent)
        }
    }



    //Metodo para consultar informacion


    private fun mostrarPeliculasFavoritas(favoritos: List<PeliculaFavorito>) {

        // Recorrer la lista de películas favoritas
        for (pelicula in favoritos) {

            // Crear la vista de cada película
            val vistaPelicula = layoutInflater.inflate(
                R.layout.item_pelicula_favorita,
                gridFavoritos,
                false
            )

            // Obtener el ImageView
            val imgPeliculas = vistaPelicula.findViewById<ImageView>(
                R.id.imgFavoritoPelicula
            )

            // Mostrar la imagen
            Glide.with(this)
                .load(pelicula.imagen)
                .centerCrop()
                .into(imgPeliculas)

            // Evento para abrir los detalles
            vistaPelicula.setOnClickListener {

                val intent = Intent(
                    this,
                    MovieDetailActivity::class.java
                )

                // Enviar los datos de la película
                intent.putExtra("NOMBRE_PELICULA", pelicula.nombrePelicula)
                intent.putExtra("CALIFICACION_PELICULA", pelicula.calificacion.toDoubleOrNull() ?: 0.0)
                intent.putExtra("FECHA_PELICULA", pelicula.fecha)
                intent.putExtra("SINOPSIS_PELICULA", pelicula.sinopsis)
                intent.putExtra("IMAGEN_PELICULA", pelicula.imagen)

                // Abrir pantalla de detalles
                startActivity(intent)
            }

            // Agregar la vista a GridLayout
            gridFavoritos.addView(vistaPelicula)
        }
    }



    private fun consultarFavoritos() {

        val favoritos = dbHelper.obtenerPeliculasFavorito()

        gridFavoritos.removeAllViews()

        if (favoritos.isEmpty()) {

            tvEstado.text = "No tienes ninguna película en favoritos."
            tvEstado.visibility = View.VISIBLE

        } else {

            tvEstado.visibility = View.GONE

            mostrarPeliculasFavoritas(favoritos)
        }
    }






}
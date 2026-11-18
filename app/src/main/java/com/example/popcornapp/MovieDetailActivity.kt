
package com.example.popcornapp

import android.os.Bundle
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide

class MovieDetailActivity : AppCompatActivity() {

    private lateinit var imgDetallePelicula: ImageView
    private lateinit var tvNombrePelicula: TextView
    private lateinit var tvCalificacionPelicula: TextView
    private lateinit var tvFechaPelicula: TextView
    private lateinit var tvSinopsisPelicula: TextView
    private lateinit var tvIdPelicula: TextView
    private lateinit var btnFavorito: ImageButton

    private lateinit var dbHelper: DatabaseHelper

    private var peliculaFavorita = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContentView(R.layout.activity_movie_detail)

        // Inicializar base de datos
        dbHelper = DatabaseHelper(this)

        // Inicializar componentes
        imgDetallePelicula = findViewById(R.id.imgDetallePelicula)
        tvNombrePelicula = findViewById(R.id.tvNombrePelicula)
        tvCalificacionPelicula = findViewById(R.id.tvCalificacionPelicula)
        tvFechaPelicula = findViewById(R.id.tvFechaPelicula)
        tvSinopsisPelicula = findViewById(R.id.tvSinopsisPelicula)
        tvIdPelicula = findViewById(R.id.tvIdPelicula)
        btnFavorito = findViewById(R.id.btnFavorito)

        mostrarInformacionPelicula()

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { v, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }
    }

    // Método para obtener la información de la película
    private fun mostrarInformacionPelicula() {

        val idPelicula = intent.getIntExtra("ID_PELICULA", 0)

        val nombrePelicula =
            intent.getStringExtra("NOMBRE_PELICULA") ?: "Película desconocida"

        val sinopsis =
            intent.getStringExtra("SINOPSIS_PELICULA") ?: "Sinopsis desconocida"

        val fecha =
            intent.getStringExtra("FECHA_PELICULA") ?: "Sin fecha"

        val calificacion =
            intent.getDoubleExtra("CALIFICACION_PELICULA", 0.0)

        val imagen =
            intent.getStringExtra("IMAGEN_PELICULA") ?: ""

        // Mostrar información
        tvNombrePelicula.text = nombrePelicula
        tvCalificacionPelicula.text = "⭐ Calificación: $calificacion"
        tvFechaPelicula.text = "Fecha de estreno: $fecha"
        tvSinopsisPelicula.text = sinopsis
        tvIdPelicula.text = "ID: $idPelicula"

        // Cargar imagen
        Glide.with(this)
            .load(imagen)
            .centerCrop()
            .into(imgDetallePelicula)

        // Verificar si la película ya es favorita
        if (idPelicula != 0) {

            peliculaFavorita = dbHelper.existePeliculaFavorito(
                idPelicula.toLong()
            )
        }

        // Actualizar icono
        actualizarIconoFavorito()

        // Configurar botón de favoritos
        btnFavorito.setOnClickListener {

            if (idPelicula == 0) {

                Toast.makeText(
                    this,
                    "No se encontró el ID de la película",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            if (peliculaFavorita) {

                // Eliminar película de favoritos
                val eliminado = dbHelper.eliminarPeliculaFavorito(
                    idPelicula.toLong()
                )

                if (eliminado) {

                    peliculaFavorita = false

                    actualizarIconoFavorito()

                    Toast.makeText(
                        this,
                        "Película eliminada de favoritos",
                        Toast.LENGTH_SHORT
                    ).show()

                } else {

                    Toast.makeText(
                        this,
                        "No se pudo eliminar la película",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } else {

                // Agregar película a favoritos
                val guardado = dbHelper.guardarAlbumFavorito(
                    peliculaID = idPelicula.toLong(),
                    nombrePelicula = nombrePelicula,
                    calificacion = calificacion.toString(),
                    fecha = fecha,
                    sinopsis = sinopsis,
                    imagen = imagen
                )

                if (guardado) {

                    peliculaFavorita = true

                    actualizarIconoFavorito()

                    Toast.makeText(
                        this,
                        "Película agregada a favoritos",
                        Toast.LENGTH_SHORT
                    ).show()

                } else {

                    Toast.makeText(
                        this,
                        "No se pudo agregar la película",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    // Método para actualizar el icono del botón
    private fun actualizarIconoFavorito() {

        if (peliculaFavorita) {

            btnFavorito.setImageResource(R.drawable.favoritos)

        } else {

            btnFavorito.setImageResource(R.drawable.no_favorito)
        }
    }

    override fun onDestroy() {
        super.onDestroy()

        if (::dbHelper.isInitialized) {
            dbHelper.close()
        }
    }
}


package com.example.popcornapp

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.graphics.Color
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide

class MovieDetailActivity : AppCompatActivity(), SensorEventListener {

    // Notificaciones
    companion object {

        private const val CANAL_ID = "canal_general"
        private const val NOTIFICACION_ID = 1
        private const val CODIGO_PERMISO = 100

    }

    private lateinit var imgDetallePelicula: ImageView
    private lateinit var tvNombrePelicula: TextView
    private lateinit var tvCalificacionPelicula: TextView
    private lateinit var tvFechaPelicula: TextView
    private lateinit var tvTituloSinopsis: TextView
    private lateinit var tvSinopsisPelicula: TextView
    private lateinit var tvIdPelicula: TextView
    private lateinit var btnFavorito: ImageButton

    private lateinit var dbHelper: DatabaseHelper

    private var peliculaFavorita = false

    // Sensor de luz
    private lateinit var sensorManager: SensorManager
    private var sensorLuz: Sensor? = null
    private lateinit var layoutPrincipal: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContentView(R.layout.activity_movie_detail)

        // Hacer transparente la barra de estado
        window.statusBarColor = Color.TRANSPARENT

        // Inicializar base de datos
        dbHelper = DatabaseHelper(this)

        // Inicializar componentes
        imgDetallePelicula = findViewById(R.id.imgDetallePelicula)
        tvNombrePelicula = findViewById(R.id.tvNombrePelicula)
        tvCalificacionPelicula = findViewById(R.id.tvCalificacionPelicula)
        tvFechaPelicula = findViewById(R.id.tvFechaPelicula)
        tvTituloSinopsis = findViewById(R.id.tvTituloSinopsis)
        tvSinopsisPelicula = findViewById(R.id.tvSinopsisPelicula)
        tvIdPelicula = findViewById(R.id.tvIdPelicula)
        btnFavorito = findViewById(R.id.btnFavorito)

        // Inicializar sensor de luz
        layoutPrincipal = findViewById(R.id.main)
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        sensorLuz = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

        if (sensorLuz == null) {
            Toast.makeText(
                this,
                "El dispositivo no cuenta con sensor de luz",
                Toast.LENGTH_SHORT
            ).show()
        }

        mostrarInformacionPelicula()
        crearCanalNoti()

        // Ajustar los espacios de la pantalla
        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { v, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            v.setPadding(
                systemBars.left,
                0,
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

                    mostrarNotificaciones()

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

    // Detectar cambios en el sensor de luz
    override fun onSensorChanged(event: SensorEvent) {

        if (event.sensor.type == Sensor.TYPE_LIGHT) {

            val luz = event.values[0]

            if (luz < 50) {

                // Modo oscuro
                layoutPrincipal.setBackgroundColor(Color.BLACK)

                tvNombrePelicula.setTextColor(Color.WHITE)
                tvCalificacionPelicula.setTextColor(Color.WHITE)
                tvFechaPelicula.setTextColor(Color.WHITE)
                tvTituloSinopsis.setTextColor(Color.WHITE)
                tvSinopsisPelicula.setTextColor(Color.WHITE)
                tvIdPelicula.setTextColor(Color.WHITE)

            } else if (luz > 500) {

                // Modo claro
                layoutPrincipal.setBackgroundColor(Color.WHITE)

                tvNombrePelicula.setTextColor(Color.BLACK)
                tvCalificacionPelicula.setTextColor(Color.BLACK)
                tvFechaPelicula.setTextColor(Color.BLACK)
                tvTituloSinopsis.setTextColor(Color.BLACK)
                tvSinopsisPelicula.setTextColor(Color.BLACK)
                tvIdPelicula.setTextColor(Color.BLACK)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
    }

    // Activar sensor
    override fun onResume() {
        super.onResume()

        sensorLuz?.let {
            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_NORMAL
            )
        }
    }

    // Desactivar sensor
    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onDestroy() {
        super.onDestroy()

        if (::dbHelper.isInitialized) {
            dbHelper.close()
        }
    }

    // Método para crear el canal
    private fun crearCanalNoti() {

        // Verificar el SDK actual
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            // Crear el canal
            val canal = NotificationChannel(
                CANAL_ID,
                "Notificaciones generales",
                NotificationManager.IMPORTANCE_DEFAULT
            )

            canal.description = "Canal para Notificaciones de Pelicula"

            // Crear administrador de notificaciones
            val adminNotificaciones =
                getSystemService(NotificationManager::class.java)

            adminNotificaciones.createNotificationChannel(canal)
        }
    }

    // Método para crear la notificación
    private fun mostrarNotificaciones() {

        // Verificar el SDK que el usuario está ocupando
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {

            // Preguntar al usuario por el permiso de notificación
            ActivityCompat.requestPermissions(
                this,
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                CODIGO_PERMISO
            )

            Toast.makeText(
                this,
                "Autoriza el permiso y vuelve a intentar",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        // Crear la notificación
        val notificacion = NotificationCompat.Builder(this, CANAL_ID)
            .setSmallIcon(R.drawable.notificaciones)
            .setContentTitle("PopCorn")
            .setContentText("Una pelicula fue agregada a la BD")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(this)
            .notify(NOTIFICACION_ID, notificacion)

    }
}


package com.example.popcornapp

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.popcornapp.modelo.PeliculaFavorito

class DatabaseHelper(context: Context) : SQLiteOpenHelper(
    context,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {

    companion object {

        const val DATABASE_NAME = "popcornapp.db"
        const val DATABASE_VERSION = 4

        // Tabla de usuarios
        private const val TABLE_USUARIOS = "usuarios"
        private const val COL_ID = "id"
        private const val COL_NOMBRE = "nombre"
        private const val COL_CORREO = "correo"
        private const val COL_PASSWORD = "password"

        // Tabla de favoritos
        const val TABLE_FAVORITOS = "favoritos"

        const val COL_FAVORITO_ID = "id"
        const val COL_PELICULA_ID = "pelicula_id"
        const val COL_NOMBRE_PELICULA = "nombre_pelicula"
        const val COL_CALIFICACION = "calificacion"
        const val COL_FECHA_PELICULA = "fecha_pelicula"
        const val COL_SINOPSIS = "sinopsis"
        const val IMAGEN_PELICULA = "imagen_pelicula"

        // Crear tabla de usuarios
        private const val CREATE_TABLE_USUARIOS = """
            CREATE TABLE $TABLE_USUARIOS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_NOMBRE TEXT NOT NULL,
                $COL_CORREO TEXT NOT NULL UNIQUE,
                $COL_PASSWORD TEXT NOT NULL
            )
        """

        // Crear tabla de favoritos
        private const val CREATE_TABLE_FAVORITOS = """
            CREATE TABLE $TABLE_FAVORITOS (
                $COL_FAVORITO_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_PELICULA_ID INTEGER UNIQUE NOT NULL,
                $IMAGEN_PELICULA TEXT,
                $COL_NOMBRE_PELICULA TEXT NOT NULL,
                $COL_CALIFICACION TEXT NOT NULL,
                $COL_FECHA_PELICULA TEXT,
                $COL_SINOPSIS TEXT NOT NULL
            )
        """
    }

    // Método para crear la base de datos
    override fun onCreate(db: SQLiteDatabase) {

        db.execSQL(CREATE_TABLE_USUARIOS)
        db.execSQL(CREATE_TABLE_FAVORITOS)
    }

    // Método para actualizar la base de datos
    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {

        if (oldVersion < 4) {

            // Recrear la tabla de favoritos
            db.execSQL("DROP TABLE IF EXISTS $TABLE_FAVORITOS")
            db.execSQL(CREATE_TABLE_FAVORITOS)
        }
    }

    // Registrar usuario
    fun registrarUsuario(
        nombre: String,
        correo: String,
        password: String
    ): Boolean {

        val db = writableDatabase

        return try {

            val datos = ContentValues().apply {
                put(COL_NOMBRE, nombre)
                put(COL_CORREO, correo)
                put(COL_PASSWORD, password)
            }

            val resultado = db.insert(
                TABLE_USUARIOS,
                null,
                datos
            )

            resultado != -1L

        } finally {
            db.close()
        }
    }

    // Consultar usuario e iniciar sesión
    fun iniciarSesion(
        correo: String,
        password: String
    ): Boolean {

        val db = readableDatabase

        return try {

            val consulta = """
                SELECT * FROM $TABLE_USUARIOS
                WHERE $COL_CORREO = ?
                AND $COL_PASSWORD = ?
            """.trimIndent()

            val cursor = db.rawQuery(
                consulta,
                arrayOf(correo, password)
            )

            cursor.use {
                it.count > 0
            }

        } finally {
            db.close()
        }
    }

    // Guardar película favorita
    fun guardarAlbumFavorito(
        peliculaID: Long,
        nombrePelicula: String,
        calificacion: String,
        fecha: String,
        sinopsis: String,
        imagen: String
    ): Boolean {

        val db = writableDatabase

        return try {

            val datos = ContentValues().apply {
                put(COL_PELICULA_ID, peliculaID)
                put(COL_NOMBRE_PELICULA, nombrePelicula)
                put(COL_CALIFICACION, calificacion)
                put(COL_FECHA_PELICULA, fecha)
                put(COL_SINOPSIS, sinopsis)
                put(IMAGEN_PELICULA, imagen)
            }

            val resultado = db.insertWithOnConflict(
                TABLE_FAVORITOS,
                null,
                datos,
                SQLiteDatabase.CONFLICT_IGNORE
            )

            resultado != -1L

        } finally {
            db.close()
        }
    }

    // Eliminar película favorita
    fun eliminarPeliculaFavorito(
        peliculaID: Long
    ): Boolean {

        val db = writableDatabase

        return try {

            val filasAfectadas = db.delete(
                TABLE_FAVORITOS,
                "$COL_PELICULA_ID = ?",
                arrayOf(peliculaID.toString())
            )

            filasAfectadas > 0

        } finally {
            db.close()
        }
    }

    // Verificar si una película ya es favorita
    fun existePeliculaFavorito(
        peliculaID: Long
    ): Boolean {

        val db = readableDatabase

        return try {

            val cursor = db.rawQuery(
                """
                SELECT $COL_FAVORITO_ID
                FROM $TABLE_FAVORITOS
                WHERE $COL_PELICULA_ID = ?
                """.trimIndent(),
                arrayOf(peliculaID.toString())
            )

            cursor.use {
                it.moveToFirst()
            }

        } finally {
            db.close()
        }
    }


    //metodo pra acceder a la tabla favoritos

    fun obtenerPeliculasFavorito(): List<PeliculaFavorito> {

        val listaFavorito = mutableListOf<PeliculaFavorito>()

        val db = readableDatabase

        val query_sql = """
        SELECT
            $COL_PELICULA_ID,
            $COL_NOMBRE_PELICULA,
            $COL_CALIFICACION,
            $COL_FECHA_PELICULA,
            $COL_SINOPSIS,
            $IMAGEN_PELICULA
        FROM $TABLE_FAVORITOS
        ORDER BY $COL_FAVORITO_ID DESC
    """.trimIndent()

        val cursor = db.rawQuery(query_sql, null)

        // Verificar si existen registros
        if (cursor.moveToFirst()) {

            do {

                // Obtener la información de cada película
                val pelicula = PeliculaFavorito(
                    peliculaId = cursor.getLong(0),
                    nombrePelicula = cursor.getString(1) ?: "Película desconocida",
                    calificacion = cursor.getString(2) ?: "Calificación desconocida",
                    fecha = cursor.getString(3) ?: "Sin fecha",
                    sinopsis = cursor.getString(4) ?: "Sinopsis desconocida",
                    imagen = cursor.getString(5) ?: ""
                )

                // Agregar película a la lista
                listaFavorito.add(pelicula)

            } while (cursor.moveToNext())

        }

        cursor.close()
        db.close()

        return listaFavorito
    }

}

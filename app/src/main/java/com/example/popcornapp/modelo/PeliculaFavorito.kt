package com.example.popcornapp.modelo

data class PeliculaFavorito(
    val peliculaId: Long,
    val nombrePelicula: String,
    val calificacion: String,
    val fecha : String,
    val sinopsis : String,
    val imagen : String
)

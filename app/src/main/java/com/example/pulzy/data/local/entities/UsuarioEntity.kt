package com.example.pulzy.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "usuarios",
    indices = [
        Index(value = ["correo"], unique = true)
    ]
)
data class UsuarioEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "correo", collate = ColumnInfo.NOCASE) val correo: String,
    @ColumnInfo(name = "nombre") val nombre: String,
    @ColumnInfo(name = "universidad") val universidad: String,
    @ColumnInfo(name = "foto_uri") val fotoUri: String? = null,
    @ColumnInfo(name = "correo_universitario") val correoUniversitario: String? = null
)

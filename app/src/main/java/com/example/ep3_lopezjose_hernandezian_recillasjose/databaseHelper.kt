package com.example.ep3_lopezjose_hernandezian_recillasjose

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.ep3_lopezjose_hernandezian_recillasjose.mode.Empanada

class DatabaseHelper(context: Context) : SQLiteOpenHelper(
    context,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {
    companion object {
        private const val DATABASE_NAME = "Musica.db"
        private const val DATABASE_VERSION = 2
        // Tabla Usuarios
        private const val TABLE_USUARIOS = "usuarios"
        private const val COL_ID = "id"
        private const val COL_NOMBRE = "nombre"
        private const val COL_CORREO = "correo"
        private const val COL_PASSWORD = "password"
        // Tabla Favoritos
        private const val TABLE_FAVORITOS = "favoritos"
        private const val COL_FAV_ID = "id_receta"
        private const val COL_FAV_NOMBRE = "nombre"
        private const val COL_FAV_PAIS = "pais"
        private const val COL_FAV_IMAGEN = "imagen"
    }

    override fun onCreate(db: SQLiteDatabase?) {
        val crearTablaUsuarios = """
            CREATE TABLE $TABLE_USUARIOS(
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_NOMBRE TEXT NOT NULL,
                $COL_CORREO TEXT NOT NULL,
                $COL_PASSWORD TEXT NOT NULL
            )
        """.trimIndent()

        val crearTablaFavoritos = """
            CREATE TABLE $TABLE_FAVORITOS(
                $COL_FAV_ID TEXT PRIMARY KEY,
                $COL_FAV_NOMBRE TEXT NOT NULL,
                $COL_FAV_PAIS TEXT NOT NULL,
                $COL_FAV_IMAGEN TEXT NOT NULL
            )
        """.trimIndent()

        db?.execSQL(crearTablaUsuarios)
        db?.execSQL(crearTablaFavoritos)
    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {
        db?.execSQL("DROP TABLE IF EXISTS $TABLE_USUARIOS")
        db?.execSQL("DROP TABLE IF EXISTS $TABLE_FAVORITOS")
        onCreate(db)
    }

    // --- MÉTODOS DE USUARIOS ---
    fun registrarUsuario(nombre: String, correo: String, password: String): Boolean {
        val db = writableDatabase
        val datos = ContentValues().apply {
            put(COL_NOMBRE, nombre)
            put(COL_CORREO, correo)
            put(COL_PASSWORD, password)
        }
        val resultado = db.insert(TABLE_USUARIOS, null, datos)
        db.close()
        return resultado != -1L
    }

    fun iniciarSesion(correo: String, password: String): Boolean {
        val db = readableDatabase
        val querySql = "SELECT * FROM $TABLE_USUARIOS WHERE $COL_CORREO = ? AND $COL_PASSWORD = ?"
        val cursor = db.rawQuery(querySql, arrayOf(correo, password))
        val usuarioEncontrado = cursor.count > 0
        cursor.close()
        db.close()
        return usuarioEncontrado
    }

    //Metodo crud de favoritos
    fun agregarFavorito(idReceta: String, nombre: String, pais: String, imagen: String): Boolean {
        val db = writableDatabase
        val datos = ContentValues().apply {
            put(COL_FAV_ID, idReceta)
            put(COL_FAV_NOMBRE, nombre)
            put(COL_FAV_PAIS, pais)
            put(COL_FAV_IMAGEN, imagen)
        }
        val resultado = db.insertWithOnConflict(TABLE_FAVORITOS,
            null, datos, SQLiteDatabase.CONFLICT_REPLACE)
        db.close()
        return resultado != -1L
    }

    fun eliminarFavorito(idReceta: String): Boolean {
        val db = writableDatabase
        val filasEliminadas = db.delete(TABLE_FAVORITOS, "$COL_FAV_ID = ?",
            arrayOf(idReceta))
        db.close()
        return filasEliminadas > 0
    }

    fun esFavorito(idReceta: String): Boolean {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT 1 FROM $TABLE_FAVORITOS WHERE $COL_FAV_ID = ?",
            arrayOf(idReceta))
        val existe = cursor.count > 0
        cursor.close()
        db.close()
        return existe
    }

    fun obtenerFavoritos(): List<Map<String, String>> {
        val lista = mutableListOf<Map<String, String>>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_FAVORITOS", null)

        if (cursor.moveToFirst()) {
            do {
                val item = mapOf(
                    "id" to cursor.getString(cursor.
                    getColumnIndexOrThrow(COL_FAV_ID)),
                    "nombre" to cursor.getString(cursor.
                    getColumnIndexOrThrow(COL_FAV_NOMBRE)),
                    "pais" to cursor.getString(cursor.
                    getColumnIndexOrThrow(COL_FAV_PAIS)),
                    "imagen" to cursor.getString(cursor.
                    getColumnIndexOrThrow(COL_FAV_IMAGEN))
                )
                lista.add(item)
            } while (cursor.moveToNext())
        }
        cursor.close()
        db.close()
        return lista
    }
}
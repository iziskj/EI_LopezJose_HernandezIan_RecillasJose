package com.example.ep3_lopezjose_hernandezian_recillasjose

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.bumptech.glide.Glide
import com.facebook.login.LoginManager
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth

class FavoritesActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var contenedorFavoritos: LinearLayout
    private lateinit var tvSinFavoritos: TextView
    private lateinit var bottomNavigation: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_favorites)

        dbHelper = DatabaseHelper(this)
        contenedorFavoritos = findViewById(R.id.contenedorFavoritos)
        tvSinFavoritos = findViewById(R.id.tvSinFavoritos)
        bottomNavigation = findViewById(R.id.bottomNavigation)

        menuNavegacion()
    }

    override fun onResume() {
        super.onResume()
        bottomNavigation.selectedItemId = R.id.nav_favoritos
        cargarFavoritos()
    }

    private fun cargarFavoritos() {
        contenedorFavoritos.removeAllViews()
        val listaFavoritos = dbHelper.obtenerFavoritos()

        if (listaFavoritos.isEmpty()) {
            tvSinFavoritos.visibility = View.VISIBLE
            return
        }

        tvSinFavoritos.visibility = View.GONE

        for (receta in listaFavoritos) {
            val id = receta["id"] ?: ""
            val nombre = receta["nombre"] ?: ""
            val pais = receta["pais"] ?: ""
            val imagen = receta["imagen"] ?: ""

            // Tarjeta contenedora
            val card = CardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 24) }
                radius = 25f
                setCardBackgroundColor(Color.parseColor("#1E2A2A"))
            }

            val fila = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(20, 20, 20, 20)
                gravity = Gravity.CENTER_VERTICAL
            }

            val img = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(160, 160)
                scaleType = ImageView.ScaleType.CENTER_CROP
            }
            Glide.with(this).load(imagen).into(img)

            val columnaTexto = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(25, 0, 15, 0)
                }
            }

            val tvNombre = TextView(this).apply {
                text = nombre
                setTextColor(Color.WHITE)
                textSize = 16f
                setTypeface(null, android.graphics.Typeface.BOLD)
            }

            val tvPais = TextView(this).apply {
                text = pais
                setTextColor(Color.parseColor("#FF9800"))
                textSize = 14f
            }

            val btnQuitar = Button(this).apply {
                text = "Quitar"
                setBackgroundColor(Color.parseColor("#FF6347"))
                setTextColor(Color.WHITE)
                setOnClickListener {
                    if (dbHelper.eliminarFavorito(id)) {
                        Toast.makeText(this@FavoritesActivity, "Quitado de favoritos", Toast.LENGTH_SHORT).show()
                        cargarFavoritos()
                    }
                }
            }

            // Al dar clic en la receta, abrir activity_details
            fila.setOnClickListener {
                val intent = Intent(this, DetailsActivity::class.java)
                intent.putExtra("ID_RECETA", id)
                intent.putExtra("NOMBRE_RECETA", nombre)
                intent.putExtra("PAIS_RECETA", pais)
                intent.putExtra("IMAGEN_RECETA", imagen)
                startActivity(intent)
            }

            columnaTexto.addView(tvNombre)
            columnaTexto.addView(tvPais)
            fila.addView(img)
            fila.addView(columnaTexto)
            fila.addView(btnQuitar)
            card.addView(fila)
            contenedorFavoritos.addView(card)
        }
    }

    private fun menuNavegacion() {
        bottomNavigation.selectedItemId = R.id.nav_favoritos
        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_inicio -> {
                    startActivity(Intent(this, HomeActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_favoritos -> true
                R.id.nav_cerrarsesion -> { // Verifica que este ID coincida con tu menu_botton.xml
                    FirebaseAuth.getInstance().signOut()
                    LoginManager.getInstance().logOut()
                    getSharedPreferences("SesionApp", Context.MODE_PRIVATE).edit().clear().apply()

                    val intent = Intent(this, MainActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                    true
                }
                else -> false
            }
        }
    }
}
package com.example.ep3_lopezjose_hernandezian_recillasjose

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import com.bumptech.glide.Glide
import com.example.ep3_lopezjose_hernandezian_recillasjose.mode.Empanada
import com.example.ep3_lopezjose_hernandezian_recillasjose.mode.RecetasResponse
import com.example.ep3_lopezjose_hernandezian_recillasjose.network.RetrofitClient
import com.facebook.login.LoginManager
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class HomeActivity : AppCompatActivity(), SensorEventListener {
    private lateinit var mainLayout: ConstraintLayout
    private lateinit var tvResultado: TextView
    private lateinit var tvTituloMexico: TextView
    private lateinit var tvTituloEspana: TextView
    private lateinit var tvTituloColombia: TextView
    private lateinit var tvTituloArgentina: TextView

    private lateinit var contenedorMexico: LinearLayout
    private lateinit var contenedorEspana: LinearLayout
    private lateinit var contenedorColombia: LinearLayout
    private lateinit var contenedorArgentina: LinearLayout
    private lateinit var bottomNavigation: BottomNavigationView

    // Sensor de luz
    private lateinit var sensorManager: SensorManager
    private var sensorLuz: Sensor? = null
    private var esModoOscuro = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_home)

        mainLayout = findViewById(R.id.main)
        bottomNavigation = findViewById(R.id.bottomNavigation)
        tvResultado = findViewById(R.id.tvResultado)
        tvTituloMexico = findViewById(R.id.tvTituloMexico)
        tvTituloEspana = findViewById(R.id.tvTituloEspana)
        tvTituloColombia = findViewById(R.id.tvTituloColombia)
        tvTituloArgentina = findViewById(R.id.tvTituloArgentina)

        contenedorMexico = findViewById(R.id.contenedorMexico)
        contenedorEspana = findViewById(R.id.contenedorEspana)
        contenedorColombia = findViewById(R.id.contenedorColombia)
        contenedorArgentina = findViewById(R.id.contenedorArgentina)

        // Inicializar sensor de luz
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        sensorLuz = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

        menuNavegacion()

        obtenerEmpanadasPorPais("Mexican", "México", contenedorMexico)
        obtenerEmpanadasPorPais("Spanish", "España", contenedorEspana)
        obtenerEmpanadasPorPais("Colombian", "Colombia", contenedorColombia)
        obtenerEmpanadasPorPais("Argentinian", "Argentina", contenedorArgentina)
    }

    override fun onResume() {
        super.onResume()
        bottomNavigation.selectedItemId = R.id.nav_inicio
        sensorLuz?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_LIGHT) {
            val lux = event.values[0]
            // Si la luz ambiental es muy baja (< 20 lux), activa modo oscuro
            val activarOscuro = lux < 20f
            if (activarOscuro != esModoOscuro) {
                esModoOscuro = activarOscuro
                aplicarTemaVisual(esModoOscuro)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun aplicarTemaVisual(oscuro: Boolean) {
        val colorFondo = if (oscuro) Color.parseColor("#101818") else Color.parseColor("#F5F5F5")
        val colorTexto = if (oscuro) Color.WHITE else Color.parseColor("#101818")

        mainLayout.setBackgroundColor(colorFondo)
        tvResultado.setTextColor(colorTexto)
        tvTituloMexico.setTextColor(colorTexto)
        tvTituloEspana.setTextColor(colorTexto)
        tvTituloColombia.setTextColor(colorTexto)
        tvTituloArgentina.setTextColor(colorTexto)
    }

    private fun obtenerEmpanadasPorPais(codigoArea: String, nombrePais: String, contenedor: LinearLayout) {
        RetrofitClient.api.obtenerPorPais(codigoArea).enqueue(object : Callback<RecetasResponse> {
            override fun onResponse(call: Call<RecetasResponse>, response: Response<RecetasResponse>) {
                val recetas = response.body()?.results
                if (!recetas.isNullOrEmpty()) {
                    tvResultado.visibility = View.GONE
                    mostrarEmpanadas(recetas, nombrePais, contenedor)
                } else {
                    obtenerEmpanadasPorBusqueda(nombrePais, contenedor)
                }
            }

            override fun onFailure(call: Call<RecetasResponse>, t: Throwable) {
                obtenerEmpanadasPorBusqueda(nombrePais, contenedor)
            }
        })
    }

    private fun obtenerEmpanadasPorBusqueda(nombrePais: String, contenedor: LinearLayout) {
        RetrofitClient.api.buscarRecetas("empanada").enqueue(object : Callback<RecetasResponse> {
            override fun onResponse(call: Call<RecetasResponse>, response: Response<RecetasResponse>) {
                val recetas = response.body()?.results ?: emptyList()
                if (recetas.isNotEmpty()) {
                    tvResultado.visibility = View.GONE
                    mostrarEmpanadas(recetas, nombrePais, contenedor)
                }
            }

            override fun onFailure(call: Call<RecetasResponse>, t: Throwable) {
                Toast.makeText(this@HomeActivity, "Error al conectar con el API", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun mostrarEmpanadas(empanadas: List<Empanada>, nombrePais: String, contenedor: LinearLayout) {
        contenedor.removeAllViews()
        val empanadasLimitadas = empanadas.take(5)
        for (empanada in empanadasLimitadas) {
            val vistaEmpanada = layoutInflater.inflate(R.layout.item_album, contenedor, false)
            val imgPortada = vistaEmpanada.findViewById<ImageView>(R.id.imgPortadaAlbum)
            val tvNombre = vistaEmpanada.findViewById<TextView>(R.id.tvNombreAlbum)

            tvNombre.text = empanada.nombre ?: "Empanada Tradicional"
            tvNombre.setTextColor(if (esModoOscuro) Color.WHITE else Color.BLACK)

            Glide.with(this@HomeActivity).load(empanada.imagen).into(imgPortada)

            vistaEmpanada.setOnClickListener {
                val intent = Intent(this@HomeActivity, DetailsActivity::class.java)
                intent.putExtra("ID_RECETA", empanada.id.toString())
                intent.putExtra("NOMBRE_RECETA", empanada.nombre)
                intent.putExtra("PAIS_RECETA", nombrePais)
                intent.putExtra("IMAGEN_RECETA", empanada.imagen)
                startActivity(intent)
            }
            contenedor.addView(vistaEmpanada)
        }
    }

    private fun menuNavegacion() {
        bottomNavigation.selectedItemId = R.id.nav_inicio
        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_inicio -> true // No hace nada porque ya estás en Inicio
                R.id.nav_favoritos -> {
                    startActivity(Intent(this, FavoritesActivity::class.java))
                    true
                }
                R.id.nav_cerrarsesion -> { // Verifica que este ID coincida con tu menu_botton.xml
                    cerrarSesion()
                    true
                }
                else -> false
            }
        }
    }

    private fun cerrarSesion() {
        FirebaseAuth.getInstance().signOut()
        LoginManager.getInstance().logOut()
        getSharedPreferences("SesionApp", Context.MODE_PRIVATE).edit().clear().apply()

        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
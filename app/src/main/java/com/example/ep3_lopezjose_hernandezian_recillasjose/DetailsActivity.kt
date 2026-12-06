package com.example.ep3_lopezjose_hernandezian_recillasjose

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bumptech.glide.Glide
import com.example.ep3_lopezjose_hernandezian_recillasjose.mode.RecetasResponse
import com.example.ep3_lopezjose_hernandezian_recillasjose.network.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class DetailsActivity : AppCompatActivity() {
    private lateinit var imgPortadaDetalle: ImageView
    private lateinit var btnFavorito: ImageButton
    private lateinit var tvNombreEmpanadaDetalle: TextView
    private lateinit var tvPaisDetalle: TextView
    private lateinit var tvIngredientesDetalle: TextView
    private lateinit var tvInstruccionesDetalle: TextView

    private lateinit var dbHelper: DatabaseHelper
    private var esFavorito = false

    companion object {
        private const val CHANNEL_ID = "canal_favoritos_empanadas"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_details)

        dbHelper = DatabaseHelper(this)
        crearCanalNotificacion()

        imgPortadaDetalle = findViewById(R.id.imgPortadaDetalle)
        btnFavorito = findViewById(R.id.btnFavorito)
        tvNombreEmpanadaDetalle = findViewById(R.id.tvNombreEmpanadaDetalle)
        tvPaisDetalle = findViewById(R.id.tvPaisDetalle)
        tvIngredientesDetalle = findViewById(R.id.tvIngredientesDetalle)
        tvInstruccionesDetalle = findViewById(R.id.tvInstruccionesDetalle)

        mostrarInformacionInicial()
    }

    private fun mostrarInformacionInicial() {
        val idReceta = intent.getStringExtra("ID_RECETA") ?: ""
        val nombre = intent.getStringExtra("NOMBRE_RECETA") ?: "Empanada"
        val pais = intent.getStringExtra("PAIS_RECETA") ?: "Origen"
        val imagen = intent.getStringExtra("IMAGEN_RECETA") ?: ""

        tvNombreEmpanadaDetalle.text = nombre
        tvPaisDetalle.text = "País: $pais"
        Glide.with(this)
            .load(imagen)
            .into(imgPortadaDetalle)

        // Consultar en SQLite si la receta ya está guardada en favoritos
        esFavorito = dbHelper.esFavorito(idReceta)
        actualizarIconoFavorito()

        btnFavorito.setOnClickListener {
            if (esFavorito) {
                // Eliminar de SQLite
                if (dbHelper.eliminarFavorito(idReceta)) {
                    esFavorito = false
                    actualizarIconoFavorito()
                    Toast.makeText(this, "Eliminado de favoritos", Toast.LENGTH_SHORT).show()
                }
            } else {
                // Guardar en SQLite
                if (dbHelper.agregarFavorito(idReceta, nombre, pais, imagen)) {
                    esFavorito = true
                    actualizarIconoFavorito()
                    Toast.makeText(this, "Guardado en recetas favoritas", Toast.LENGTH_SHORT).show()

                    // Mostrar notificación local únicamente al guardar
                    mostrarNotificacionFavorito(nombre)
                }
            }
        }

        if (idReceta.isNotEmpty()) {
            obtenerDetallesCompletos(idReceta)
        }
    }

    private fun actualizarIconoFavorito() {
        if (esFavorito) {
            btnFavorito.setImageResource(R.drawable.quitarfavorito)
        } else {
            btnFavorito.setImageResource(R.drawable.agregarfavorito)
        }
    }

    private fun crearCanalNotificacion() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nombre = "Favoritos Empanadas"
            val descripcion = "Notificaciones al guardar recetas en favoritos"
            val importancia = NotificationManager.IMPORTANCE_DEFAULT
            val canal = NotificationChannel(CHANNEL_ID, nombre, importancia).apply {
                description = descripcion
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(canal)
        }
    }

    private fun mostrarNotificacionFavorito(nombreReceta: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
                return
            }
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.agregarfavorito)
            .setContentTitle("¡Nueva empanada favorita!")
            .setContentText("Has guardado \"$nombreReceta\" en tu lista de favoritos.")
            .setColor(Color.parseColor("#FF6347"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)

        NotificationManagerCompat.from(this).notify(System.currentTimeMillis().toInt(), builder.build())
    }

    private fun obtenerDetallesCompletos(idReceta: String) {
        RetrofitClient.api.obtenerDetalleReceta(idReceta).enqueue(object : Callback<RecetasResponse> {
            override fun onResponse(call: Call<RecetasResponse>, response: Response<RecetasResponse>) {
                val receta = response.body()?.results?.firstOrNull()
                if (receta != null) {
                    tvIngredientesDetalle.text = receta.obtenerIngredientesFormateados()
                    tvInstruccionesDetalle.text = receta.instrucciones ?: "Mezclar los ingredientes del relleno, rellenar la masa en forma " + "de media luna y hornear o freír a fuego medio hasta dorar."
                } else {
                    cargarRecetaPorDefecto()
                }
            }

            override fun onFailure(call: Call<RecetasResponse>, t: Throwable) {
                cargarRecetaPorDefecto()
            }
        })
    }

    private fun cargarRecetaPorDefecto() {
        tvIngredientesDetalle.text = "• Masa para empanadas\n• Carne molida o guisado tradicional\n• " + "Cebolla y especias al gusto\n• Aceite para freír"
        tvInstruccionesDetalle.text = "1. Preparar el relleno sazonando con las especias.\n2. " + "Colocar una porción de relleno en el centro del disco de masa.\n" + "3. Doblar a la mitad y cerrar los bordes (repulgue).\n" + "4. Freír en abundante aceite caliente o hornear a 180°C durante 20 minutos."
    }
}

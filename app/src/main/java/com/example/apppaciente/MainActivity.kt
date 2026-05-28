package com.example.apppaciente

import android.app.AlertDialog
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.apppaciente.databinding.ActivityMainBinding
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.utils.ColorTemplate
import com.google.android.material.tabs.TabLayout
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var db: DatabaseReference

    private var glucosaList: MutableList<Medicion> = mutableListOf()
    private var frecuenciaList: MutableList<Medicion> = mutableListOf()
    private var presionList: MutableList<Medicion> = mutableListOf()
    private var pesoList: MutableList<Medicion> = mutableListOf()

    private lateinit var adapter: MedicionAdapter
    private var listaActual: MutableList<Medicion> = mutableListOf()

    private lateinit var userId: String
    private lateinit var nombre: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        userId = intent.getStringExtra("userId") ?: return
        nombre = intent.getStringExtra("nombre") ?: ""

        binding.tvBienvenida.text = "Mi Estado de Salud"
        binding.tvNombreDrawer.text = nombre

        // Drawer
        binding.tvMenu.setOnClickListener {
            binding.drawerLayout.openDrawer(androidx.core.view.GravityCompat.START)
        }
        binding.menuNotas.setOnClickListener {
            binding.drawerLayout.closeDrawers()
            Toast.makeText(this, "Próximamente: Notas del doctor", Toast.LENGTH_SHORT).show()
        }
        binding.menuCerrarSesion.setOnClickListener {
            binding.drawerLayout.closeDrawers()
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
        }
        binding.menuSalir.setOnClickListener {
            finishAffinity()
        }

        binding.menuNotas.setOnClickListener {
            binding.drawerLayout.closeDrawers()
            val intent = Intent(this, NotasActivity::class.java)
            intent.putExtra("userId", userId)
            startActivity(intent)
        }

        adapter = MedicionAdapter(listaActual)
        binding.rvMediciones.adapter = adapter
        binding.rvMediciones.layoutManager = LinearLayoutManager(this)

        val tabs = listOf("Glucosa", "Frecuencia", "Presión", "⚖Peso")
        tabs.forEach { binding.tabMediciones.addTab(binding.tabMediciones.newTab().setText(it)) }

        binding.tabMediciones.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                mostrarLista(tab.position)
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })

        binding.btnNuevosDatos.setOnClickListener {
            mostrarDialogoNuevosDatos()
        }

        binding.btnPdf.setOnClickListener {
            generarPdf()
        }

        db = FirebaseDatabase.getInstance().reference
        cargarTodasLasMediciones()

        programarRecordatorio()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 100)
            }
        }
    }


    private fun mostrarLista(pestana: Int) {
        listaActual.clear()
        listaActual.addAll(when (pestana) {
            0 -> glucosaList
            1 -> frecuenciaList
            2 -> presionList
            3 -> pesoList
            else -> glucosaList
        })
        adapter.notifyDataSetChanged()
    }

    private fun mostrarDialogoNuevosDatos() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_datos, null)

        val tabLayout       = dialogView.findViewById<TabLayout>(R.id.tabLayout)
        val panelGlucosa    = dialogView.findViewById<android.view.View>(R.id.panelGlucosa)
        val panelFrecuencia = dialogView.findViewById<android.view.View>(R.id.panelFrecuencia)
        val panelPresion    = dialogView.findViewById<android.view.View>(R.id.panelPresion)
        val panelPeso       = dialogView.findViewById<android.view.View>(R.id.panelPeso)

        val paneles = listOf(panelGlucosa, panelFrecuencia, panelPresion, panelPeso)
        val tabsNombres = listOf("Glucosa", "Frecuencia", "Presión", "Peso")

        tabsNombres.forEach { tabLayout.addTab(tabLayout.newTab().setText(it)) }

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                paneles.forEachIndexed { i, panel ->
                    panel.visibility = if (i == tab.position) android.view.View.VISIBLE else android.view.View.GONE
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })

        val dialog = AlertDialog.Builder(this)
            .setTitle("Nuevos datos")
            .setView(dialogView)
            .setPositiveButton("Guardar") { _, _ ->
                guardarSegunPestana(tabLayout.selectedTabPosition, dialogView)
            }
            .setNegativeButton("Cancelar") { d, _ -> d.dismiss() }
            .create()

        dialog.window?.setSoftInputMode(
            android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or
                    android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        )

        dialog.show()
    }

    private fun guardarSegunPestana(pestana: Int, dialogView: android.view.View) {
        val fecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val hora  = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val id    = db.push().key ?: return

        when (pestana) {
            0 -> {
                val valor = dialogView.findViewById<EditText>(R.id.etGlucosa)?.text.toString().toDoubleOrNull() ?: return
                val datos = mapOf("glucose" to valor, "date" to fecha, "time" to hora, "userId" to userId, "id" to id)
                db.child("metrics").child("glucose").child(id).setValue(datos)
                    .addOnSuccessListener { Toast.makeText(this, "Glucosa guardada", Toast.LENGTH_SHORT).show() }
            }
            1 -> {
                val valor = dialogView.findViewById<EditText>(R.id.etFrecuencia)?.text.toString().toIntOrNull() ?: return
                val datos = mapOf("heartRate" to valor, "date" to fecha, "time" to hora, "userId" to userId, "id" to id)
                db.child("metrics").child("heartRate").child(id).setValue(datos)
                    .addOnSuccessListener { Toast.makeText(this, "Frecuencia guardada", Toast.LENGTH_SHORT).show() }
            }
            2 -> {
                val sistolica  = dialogView.findViewById<EditText>(R.id.etSistolica)?.text.toString().toIntOrNull() ?: return
                val diastolica = dialogView.findViewById<EditText>(R.id.etDiastolica)?.text.toString().toIntOrNull() ?: return
                val datos = mapOf("systolic" to sistolica, "diastolic" to diastolica, "date" to fecha, "time" to hora, "userId" to userId, "id" to id)
                db.child("metrics").child("pressure").child(id).setValue(datos)
                    .addOnSuccessListener { Toast.makeText(this, "Presión guardada", Toast.LENGTH_SHORT).show() }
            }
            3 -> {
                val peso     = dialogView.findViewById<EditText>(R.id.etPeso)?.text.toString().toDoubleOrNull() ?: return
                val estatura = dialogView.findViewById<EditText>(R.id.etEstatura)?.text.toString().toDoubleOrNull() ?: return
                val bmi      = peso / ((estatura / 100) * (estatura / 100))
                val datos    = mapOf("weight" to peso, "height" to estatura, "bmi" to bmi, "date" to fecha, "time" to hora, "userId" to userId, "id" to id)
                db.child("metrics").child("weight").child(id).setValue(datos)
                    .addOnSuccessListener { Toast.makeText(this, "Peso guardado", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    private fun configurarGraficas() {
        val sets1 = mutableListOf<com.github.mikephil.charting.interfaces.datasets.ILineDataSet>()

        if (glucosaList.isNotEmpty()) {
            val entries = glucosaList.mapIndexed { i, m ->
                Entry(i.toFloat(), m.valor.substringAfter("Glucosa: ").substringBefore(" mg").toFloatOrNull() ?: 0f)
            }
            sets1.add(LineDataSet(entries, "Glucosa").apply {
                color = android.graphics.Color.parseColor("#7BC4D4")
                setCircleColor(android.graphics.Color.parseColor("#7BC4D4"))
                lineWidth = 2f; circleRadius = 4f; setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
            })
        }

        if (frecuenciaList.isNotEmpty()) {
            val entries = frecuenciaList.mapIndexed { i, m ->
                Entry(i.toFloat(), m.valor.substringAfter("Heart Rate: ").substringBefore(" bpm").toFloatOrNull() ?: 0f)
            }
            sets1.add(LineDataSet(entries, "Frecuencia").apply {
                color = android.graphics.Color.parseColor("#E53935")
                setCircleColor(android.graphics.Color.parseColor("#E53935"))
                lineWidth = 2f; circleRadius = 4f; setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
            })
        }

        if (presionList.isNotEmpty()) {
            val entries = presionList.mapIndexed { i, m ->
                Entry(i.toFloat(), m.valor.substringAfter("Sistólica: ").substringBefore(" /").toFloatOrNull() ?: 0f)
            }
            sets1.add(LineDataSet(entries, "Presión").apply {
                color = android.graphics.Color.parseColor("#43A047")
                setCircleColor(android.graphics.Color.parseColor("#43A047"))
                lineWidth = 2f; circleRadius = 4f; setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
            })
        }

        binding.cardLineChart1.visibility = if (sets1.isNotEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        if (sets1.isNotEmpty()) {
            binding.lineChart1.apply {
                data = LineData(sets1)
                description.isEnabled = false
                setBackgroundColor(android.graphics.Color.parseColor("#F0F4FF"))
                legend.isEnabled = true
                invalidate()
            }
        }

        binding.cardLineChart2.visibility = if (pesoList.isNotEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        if (pesoList.isNotEmpty()) {
            val pesoEntries = pesoList.mapIndexed { i, m ->
                Entry(i.toFloat(), m.valor.substringAfter("Peso:").substringBefore(" ").toFloatOrNull() ?: 0f)
            }
            val tallaEntries = pesoList.mapIndexed { i, m ->
                Entry(i.toFloat(), m.valor.substringAfter("Talla:").substringBefore(" ").toFloatOrNull() ?: 0f)
            }

            val setPeso = LineDataSet(pesoEntries, "Peso (kg)").apply {
                color = android.graphics.Color.parseColor("#7B61FF")
                setCircleColor(android.graphics.Color.parseColor("#7B61FF"))
                lineWidth = 2f; circleRadius = 4f; setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
                axisDependency = com.github.mikephil.charting.components.YAxis.AxisDependency.LEFT
            }

            val setTalla = LineDataSet(tallaEntries, "Talla (cm)").apply {
                color = android.graphics.Color.parseColor("#FF9800")
                setCircleColor(android.graphics.Color.parseColor("#FF9800"))
                lineWidth = 2f; circleRadius = 4f; setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
                axisDependency = com.github.mikephil.charting.components.YAxis.AxisDependency.RIGHT
            }

            binding.lineChart2.apply {
                data = LineData(listOf(setPeso as com.github.mikephil.charting.interfaces.datasets.ILineDataSet, setTalla))
                description.isEnabled = false
                setBackgroundColor(android.graphics.Color.parseColor("#F0F4FF"))
                legend.isEnabled = true
                axisRight.isEnabled = true
                invalidate()
            }
        }

        val hayDatos = glucosaList.isNotEmpty() || frecuenciaList.isNotEmpty() || presionList.isNotEmpty() || pesoList.isNotEmpty()
        binding.cardPdf.visibility = if (hayDatos) android.view.View.VISIBLE else android.view.View.GONE
    }

    private fun cargarTodasLasMediciones() {
        cargarGlucosa()
        cargarFrecuencia()
        cargarPresion()
        cargarPeso()
    }

    private fun cargarGlucosa() {
        db.child("metrics").child("glucose")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    glucosaList.clear()
                    for (item in snapshot.children) {
                        if (item.child("userId").getValue(String::class.java) == userId) {
                            glucosaList.add(Medicion(
                                tipo  = "Glucosa",
                                valor = "Glucosa: ${item.child("glucose").getValue(Double::class.java)} mg/dL",
                                fecha = item.child("date").getValue(String::class.java) ?: "",
                                hora  = (item.child("time").getValue(String::class.java) ?: "").take(8)
                            ))
                        }
                    }
                    if (binding.tabMediciones.selectedTabPosition == 0) mostrarLista(0)
                    configurarGraficas()
                }
                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(this@MainActivity, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun cargarFrecuencia() {
        db.child("metrics").child("heartRate")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    frecuenciaList.clear()
                    for (item in snapshot.children) {
                        if (item.child("userId").getValue(String::class.java) == userId) {
                            frecuenciaList.add(Medicion(
                                tipo  = "Frecuencia Cardíaca",
                                valor = "Heart Rate: ${item.child("heartRate").getValue(Long::class.java)} bpm",
                                fecha = item.child("date").getValue(String::class.java) ?: "",
                                hora  = (item.child("time").getValue(String::class.java) ?: "").take(8)
                            ))
                        }
                    }
                    if (binding.tabMediciones.selectedTabPosition == 1) mostrarLista(1)
                    configurarGraficas()
                }
                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(this@MainActivity, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun cargarPresion() {
        db.child("metrics").child("pressure")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    presionList.clear()
                    for (item in snapshot.children) {
                        if (item.child("userId").getValue(String::class.java) == userId) {
                            val s = item.child("systolic").getValue(Long::class.java)
                            val d = item.child("diastolic").getValue(Long::class.java)
                            presionList.add(Medicion(
                                tipo  = "Presión Arterial",
                                valor = "Sistólica: $s / Diastólica: $d mmHg",
                                fecha = item.child("date").getValue(String::class.java) ?: "",
                                hora  = (item.child("time").getValue(String::class.java) ?: "").take(8)
                            ))
                        }
                    }
                    if (binding.tabMediciones.selectedTabPosition == 2) mostrarLista(2)
                    configurarGraficas()
                }
                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(this@MainActivity, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun cargarPeso() {
        db.child("metrics").child("weight")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    pesoList.clear()
                    for (item in snapshot.children) {
                        if (item.child("userId").getValue(String::class.java) == userId) {
                            val peso  = item.child("weight").getValue(Long::class.java) ?: 0L
                            val talla = item.child("height").getValue(Long::class.java) ?: 0L
                            val bmi   = item.child("bmi").getValue(Double::class.java) ?: 0.0
                            pesoList.add(Medicion(
                                tipo  = "Peso",
                                valor = "Peso:$peso Talla:$talla IMC:${"%.2f".format(bmi)}",
                                fecha = item.child("date").getValue(String::class.java) ?: "",
                                hora  = (item.child("time").getValue(String::class.java) ?: "").take(8)
                            ))
                        }
                    }
                    if (binding.tabMediciones.selectedTabPosition == 3) mostrarLista(3)
                    configurarGraficas()
                }
                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(this@MainActivity, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun generarPdf() {
        try {
            android.util.Log.d("PDF_DEBUG", "glucosa: ${glucosaList.size}, frecuencia: ${frecuenciaList.size}, presion: ${presionList.size}, peso: ${pesoList.size}")
            val nombreArchivo = "reporte_${nombre}_${SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())}.pdf"
            val archivo = java.io.File(getExternalFilesDir(null), nombreArchivo)

            val writer = com.itextpdf.kernel.pdf.PdfWriter(archivo)
            val pdfDoc = com.itextpdf.kernel.pdf.PdfDocument(writer)
            val doc    = com.itextpdf.layout.Document(pdfDoc)

            doc.add(com.itextpdf.layout.element.Paragraph("Reporte de Salud - $nombre").setFontSize(18f).setBold())
            doc.add(com.itextpdf.layout.element.Paragraph("Fecha: ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())}").setFontSize(12f))
            doc.add(com.itextpdf.layout.element.Paragraph(" "))

            if (glucosaList.isNotEmpty()) {
                doc.add(com.itextpdf.layout.element.Paragraph("Glucosa").setFontSize(14f).setBold())
                glucosaList.forEach { doc.add(com.itextpdf.layout.element.Paragraph("  ${it.valor}  -  ${it.fecha} ${it.hora}").setFontSize(11f)) }
                doc.add(com.itextpdf.layout.element.Paragraph(" "))
            }
            if (frecuenciaList.isNotEmpty()) {
                doc.add(com.itextpdf.layout.element.Paragraph("Frecuencia Cardiaca").setFontSize(14f).setBold())
                frecuenciaList.forEach { doc.add(com.itextpdf.layout.element.Paragraph("  ${it.valor}  -  ${it.fecha} ${it.hora}").setFontSize(11f)) }
                doc.add(com.itextpdf.layout.element.Paragraph(" "))
            }
            if (presionList.isNotEmpty()) {
                doc.add(com.itextpdf.layout.element.Paragraph("Presion Arterial").setFontSize(14f).setBold())
                presionList.forEach { doc.add(com.itextpdf.layout.element.Paragraph("  ${it.valor}  -  ${it.fecha} ${it.hora}").setFontSize(11f)) }
                doc.add(com.itextpdf.layout.element.Paragraph(" "))
            }
            if (pesoList.isNotEmpty()) {
                doc.add(com.itextpdf.layout.element.Paragraph("Peso y Talla").setFontSize(14f).setBold())
                pesoList.forEach {
                    val peso  = it.valor.substringAfter("Peso:").substringBefore(" ")
                    val talla = it.valor.substringAfter("Talla:").substringBefore(" ")
                    doc.add(com.itextpdf.layout.element.Paragraph("  Peso: ${peso}kg  Talla: ${talla}cm  -  ${it.fecha} ${it.hora}").setFontSize(11f))
                }
            }

            doc.close()

            val uri = androidx.core.content.FileProvider.getUriForFile(this, "${packageName}.provider", archivo)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Abrir PDF con..."))

        } catch (e: Exception) {
            Toast.makeText(this, "Error al generar PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun programarRecordatorio() {
        val horaDeseada = 21
        val minutoDeseado = 0

        val ahora = java.util.Calendar.getInstance()
        val objetivo = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, horaDeseada)
            set(java.util.Calendar.MINUTE, minutoDeseado)
            set(java.util.Calendar.SECOND, 0)
            if (before(ahora)) add(java.util.Calendar.DAY_OF_YEAR, 1)
        }

        val delayMs = objetivo.timeInMillis - ahora.timeInMillis

        val solicitud = androidx.work.PeriodicWorkRequestBuilder<RecordatorioWorker>(
            1, java.util.concurrent.TimeUnit.DAYS
        )
            .setInitialDelay(delayMs, java.util.concurrent.TimeUnit.MILLISECONDS)
            .build()

        androidx.work.WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "recordatorio_diario",
            androidx.work.ExistingPeriodicWorkPolicy.KEEP,
            solicitud
        )
    }
}
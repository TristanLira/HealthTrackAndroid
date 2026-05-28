package com.example.apppaciente

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.apppaciente.databinding.ActivityNotasBinding
import com.google.firebase.database.*

class NotasActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNotasBinding
    private lateinit var db: DatabaseReference
    private val notas: MutableList<Nota> = mutableListOf()
    private lateinit var adapter: NotaAdapter
    private lateinit var userId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNotasBinding.inflate(layoutInflater)
        setContentView(binding.root)

        userId = intent.getStringExtra("userId") ?: return

        binding.btnRegresar.setOnClickListener { finish() }

        adapter = NotaAdapter(notas)
        binding.rvNotas.adapter = adapter
        binding.rvNotas.layoutManager = LinearLayoutManager(this)

        db = FirebaseDatabase.getInstance().reference
        cargarNotas()
    }

    private fun cargarNotas() {
        db.child("comments")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    notas.clear()
                    for (item in snapshot.children) {
                        val patientId = item.child("patientId").getValue(String::class.java)
                        if (patientId == userId) {
                            notas.add(Nota(
                                title   = item.child("title").getValue(String::class.java) ?: "",
                                content = item.child("content").getValue(String::class.java) ?: "",
                                date    = item.child("date").getValue(String::class.java) ?: "",
                                hora    = (item.child("time").getValue(String::class.java) ?: "").take(8)
                            ))
                        }
                    }
                    adapter.notifyDataSetChanged()

                    binding.tvSinNotas.visibility = if (notas.isEmpty())
                        android.view.View.VISIBLE else android.view.View.GONE
                }
                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(this@NotasActivity, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }
}
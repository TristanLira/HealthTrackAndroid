package com.example.apppaciente

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.apppaciente.databinding.ActivityLoginBinding
import com.google.firebase.database.*
import kotlinx.coroutines.launch
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

class LoginActivity : AppCompatActivity() {

    val aboutUsStr = "HealthTrack Community es una plataforma colaborativa enfocada en el monitoreo y seguimiento" +
            " de enfermedades crónicas como la hipertensión, diabetes y obesidad."

    private lateinit var binding: ActivityLoginBinding
    private lateinit var db: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseDatabase.getInstance().reference

        binding.aboutUsView.text = aboutUsStr

        binding.btnLogin.setOnClickListener {
            val email    = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Completa todos los campos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                loginPaciente(email, password)
            }
        }
    }

    private suspend fun loginPaciente(email: String, password: String) {
        val resultado = buscarPaciente(email, password)

        if (resultado != null) {
            val intent = Intent(this, MainActivity::class.java)
            intent.putExtra("userId", resultado.first)
            intent.putExtra("nombre", resultado.second)
            startActivity(intent)
            finish()
        } else {
            Toast.makeText(this, "Credenciales incorrectas", Toast.LENGTH_SHORT).show()
        }
    }

    private suspend fun buscarPaciente(email: String, password: String): Pair<String, String>? =
        suspendCoroutine { cont ->
            db.child("patients")
                .addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        for (paciente in snapshot.children) {
                            val emailDB    = paciente.child("email").getValue(String::class.java)
                            val passwordDB = paciente.child("password").getValue(String::class.java)
                            val userId     = paciente.child("id").getValue(String::class.java)
                            val nombre     = paciente.child("name").getValue(String::class.java)

                            if (emailDB == email && passwordDB == password) {
                                cont.resume(Pair(userId ?: "", nombre ?: ""))
                                return
                            }
                        }
                        cont.resume(null)
                    }

                    override fun onCancelled(error: DatabaseError) {
                        cont.resume(null)
                    }
                })
        }
}
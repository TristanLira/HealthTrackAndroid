package com.example.apppaciente

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class NotaAdapter(private val notas: List<Nota>) : RecyclerView.Adapter<NotaAdapter.NotaViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotaViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_nota, parent, false)
        return NotaViewHolder(view)
    }

    override fun onBindViewHolder(holder: NotaViewHolder, position: Int) {
        val nota = notas[position]
        holder.tvTitulo.text = nota.title
        holder.tvContenido.text = nota.content
        holder.tvFechaHora.text = "${nota.date}  ${nota.hora}"
    }

    override fun getItemCount() = notas.size

    inner class NotaViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTitulo: TextView   = itemView.findViewById(R.id.tvTitulo)
        val tvContenido: TextView = itemView.findViewById(R.id.tvContenido)
        val tvFechaHora: TextView = itemView.findViewById(R.id.tvFechaHora)
    }
}
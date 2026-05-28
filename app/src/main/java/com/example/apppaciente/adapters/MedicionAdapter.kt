package com.example.apppaciente

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class MedicionAdapter(var mediciones: List<Medicion>) : RecyclerView.Adapter<MedicionAdapter.MedicionViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MedicionViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_medicion, parent, false)
        return MedicionViewHolder(view)
    }

    override fun onBindViewHolder(holder: MedicionViewHolder, position: Int) {
        val item = mediciones[position]
        holder.tvTipo.text = item.tipo
        holder.tvFechaHora.text = "${item.fecha}  ${item.hora}"

        holder.tvValor.text = if (item.tipo == "Peso") {
            val peso  = item.valor.substringAfter("Peso:").substringBefore(" ")
            val talla = item.valor.substringAfter("Talla:").substringBefore(" ")
            val imc   = item.valor.substringAfter("IMC:")
            "Peso: ${peso}kg  Talla: ${talla}cm  IMC: $imc"
        } else {
            item.valor
        }
    }

    override fun getItemCount() = mediciones.size

    inner class MedicionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTipo: TextView = itemView.findViewById(R.id.tvTipo)
        val tvValor: TextView = itemView.findViewById(R.id.tvValor)
        val tvFechaHora: TextView = itemView.findViewById(R.id.tvFechaHora)
    }
}
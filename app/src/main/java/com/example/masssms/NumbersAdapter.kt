package com.example.masssms

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class NumbersAdapter(
    private val numbersList: List<ContactItem>,
    private val onEditClick: (position: Int, contact: ContactItem) -> Unit,
    private val onDeleteClick: (position: Int) -> Unit
) : RecyclerView.Adapter<NumbersAdapter.NumberViewHolder>() {

    class NumberViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvContactNameItem: TextView = view.findViewById(R.id.tvContactNameItem)
        val tvPhoneNumberItem: TextView = view.findViewById(R.id.tvPhoneNumberItem)
        val btnEditItem: ImageButton = view.findViewById(R.id.btnEditItem)
        val btnDeleteItem: ImageButton = view.findViewById(R.id.btnDeleteItem)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NumberViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_number, parent, false)
        return NumberViewHolder(view)
    }

    override fun onBindViewHolder(holder: NumberViewHolder, position: Int) {
        val contact = numbersList[position]

        if (contact.name.isEmpty()) {
            // ⌨️ حالت اول: ورود دستی (فقط شماره تلفن به صورت بزرگ نشان داده می‌شود)
            holder.tvContactNameItem.text = "${position + 1}. ${contact.phoneNumber}"
            holder.tvContactNameItem.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 16f)
            holder.tvContactNameItem.setTypeface(null, android.graphics.Typeface.NORMAL)

            // کادر زیرین را مخفی می‌کنیم چون نیازی به نام نیست
            holder.tvPhoneNumberItem.visibility = View.GONE
        } else {
            // 👤 حالت دوم: انتخاب از مخاطبین (نام بزرگ در بالا و شماره تلفن در زیر آن)
            holder.tvContactNameItem.text = "${position + 1}. ${contact.name}"
            holder.tvContactNameItem.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 16f)
            holder.tvContactNameItem.setTypeface(null, android.graphics.Typeface.BOLD)

            holder.tvPhoneNumberItem.text = contact.phoneNumber
            holder.tvPhoneNumberItem.visibility = View.VISIBLE
        }

        holder.btnEditItem.setOnClickListener { onEditClick(position, contact) }
        holder.btnDeleteItem.setOnClickListener { onDeleteClick(position) }
    }

    override fun getItemCount(): Int = numbersList.size
}
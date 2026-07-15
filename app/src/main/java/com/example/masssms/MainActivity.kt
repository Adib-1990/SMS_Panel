package com.example.masssms

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class ContactItem(val name: String, val phoneNumber: String)
data class Group(val name: String, val numbers: List<ContactItem>)

class MainActivity : AppCompatActivity() {

    private lateinit var btnCreateGroup: Button
    private lateinit var lvGroups: ListView

    private val groupsList = mutableListOf<Group>()
    private lateinit var adapter: ArrayAdapter<String>
    private val groupNamesForDisplay = mutableListOf<String>()

    private val CREATE_GROUP_REQUEST_CODE = 102
    private val EDIT_GROUP_REQUEST_CODE = 104
    private var editingPosition: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        btnCreateGroup = findViewById(R.id.btnCreateGroup)
        lvGroups = findViewById(R.id.lvGroups)

        // 🌟 ابتدا آداپتر را می‌سازیم و به لیست متصل می‌کنیم تا جلوی کرش‌های ناشی از لود زودهنگام گرفته شود
        adapter = ArrayAdapter(this, android.R.layout.simple_selectable_list_item, groupNamesForDisplay)
        lvGroups.adapter = adapter

        // 🌟 حالا با خیال راحت داده‌ها را از حافظه لود می‌کنیم
        loadGroupsFromStorage()

        // کلیک معمولی: رفتن به صفحه ارسال پیامک
        lvGroups.setOnItemClickListener { _, _, position, _ ->
            val selectedGroup = groupsList[position]
            val intent = Intent(this, SendSmsActivity::class.java)
            intent.putExtra("CLICKED_GROUP_NAME", selectedGroup.name)

            val gson = Gson()
            val jsonContacts = gson.toJson(selectedGroup.numbers)
            intent.putExtra("CLICKED_GROUP_CONTACTS_JSON", jsonContacts)

            startActivity(intent)
        }

        // کلیک طولانی: مدیریت گروه
        lvGroups.setOnItemLongClickListener { _, _, position, _ ->
            val selectedGroup = groupsList[position]

            val builder = AlertDialog.Builder(this)
            builder.setTitle("مدیریت گروه: ${selectedGroup.name}")
            builder.setMessage("کدام عملیات را می‌خواهید روی این گروه انجام دهید؟")

            builder.setPositiveButton("✏️ ویرایش") { dialog, _ ->
                editingPosition = position
                val intent = Intent(this, ManageGroupsActivity::class.java)
                intent.putExtra("EDIT_GROUP_NAME", selectedGroup.name)

                val gson = Gson()
                val jsonContacts = gson.toJson(selectedGroup.numbers)
                intent.putExtra("EDIT_GROUP_CONTACTS_JSON", jsonContacts)

                val phoneLines = ArrayList(selectedGroup.numbers.map { it.phoneNumber })
                intent.putStringArrayListExtra("EDIT_GROUP_NUMBERS", phoneLines)

                startActivityForResult(intent, EDIT_GROUP_REQUEST_CODE)
                dialog.dismiss()
            }

            builder.setNegativeButton("❌ حذف") { dialog, _ ->
                showDeleteConfirmationDialog(position)
                dialog.dismiss()
            }

            builder.setNeutralButton("انصراف") { dialog, _ -> dialog.dismiss() }
            builder.show()
            true
        }

        btnCreateGroup.setOnClickListener {
            val intent = Intent(this, ManageGroupsActivity::class.java)
            startActivityForResult(intent, CREATE_GROUP_REQUEST_CODE)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode == Activity.RESULT_OK && data != null) {
            val groupName = data.getStringExtra("GROUP_NAME") ?: ""
            val jsonContacts = data.getStringExtra("GROUP_CONTACTS_JSON")

            if (groupName.isNotEmpty()) {
                val contactItemsList = mutableListOf<ContactItem>()

                if (!jsonContacts.isNullOrEmpty()) {
                    val gson = Gson()
                    val type = object : TypeToken<MutableList<ContactItem>>() {}.type
                    val decodedContacts: MutableList<ContactItem> = gson.fromJson(jsonContacts, type)
                    contactItemsList.addAll(decodedContacts)
                } else {
                    val groupNumbers = data.getStringArrayListExtra("GROUP_NUMBERS") ?: arrayListOf()
                    for (number in groupNumbers) {
                        contactItemsList.add(ContactItem("", number))
                    }
                }

                if (requestCode == CREATE_GROUP_REQUEST_CODE) {
                    val newGroup = Group(groupName, contactItemsList)
                    groupsList.add(newGroup)
                } else if (requestCode == EDIT_GROUP_REQUEST_CODE && editingPosition != -1) {
                    val updatedGroup = Group(groupName, contactItemsList)
                    groupsList[editingPosition] = updatedGroup
                    editingPosition = -1
                }

                saveGroupsToStorage()
                refreshListView()
            }
        }
    }

    private fun showDeleteConfirmationDialog(position: Int) {
        AlertDialog.Builder(this)
            .setTitle("حذف گروه")
            .setMessage("آیا از حذف این گروه مطمئن هستید؟")
            .setPositiveButton("بله") { _, _ ->
                groupsList.removeAt(position)
                saveGroupsToStorage()
                refreshListView()
            }
            .setNegativeButton("خیر") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun refreshListView() {
        groupNamesForDisplay.clear()
        for (group in groupsList) {
            groupNamesForDisplay.add("${group.name} (${group.numbers.size} عضو)")
        }
        adapter.notifyDataSetChanged()
    }

    private fun saveGroupsToStorage() {
        val sharedPreferences = getSharedPreferences("MassSMSPrefs", Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        val gson = Gson()
        val jsonString = gson.toJson(groupsList)
        editor.putString("SAVED_GROUPS", jsonString)
        editor.apply()
    }

    private fun loadGroupsFromStorage() {
        val sharedPreferences = getSharedPreferences("MassSMSPrefs", Context.MODE_PRIVATE)
        val jsonString = sharedPreferences.getString("SAVED_GROUPS", null)

        if (jsonString != null) {
            try {
                val gson = Gson()
                val type = object : TypeToken<MutableList<Group>>() {}.type
                val savedList: MutableList<Group> = gson.fromJson(jsonString, type)

                groupsList.clear()
                groupsList.addAll(savedList)
                refreshListView()
            } catch (e: Exception) {
                // 🌟 اصلاح کلیدی: در صورت بروز خطای خواندن، دیتابیس را پاک نمی‌کنیم تا شانس لود دوباره در دفعات بعد باقی بماند
                Toast.makeText(this, "خطا در بارگذاری برخی گروه‌ها", Toast.LENGTH_SHORT).show()
                e.printStackTrace()
            }
        }
    }
}
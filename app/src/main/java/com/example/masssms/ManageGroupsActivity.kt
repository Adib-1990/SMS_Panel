package com.example.masssms

import android.app.Activity
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class ManageGroupsActivity : AppCompatActivity() {

    private lateinit var etGroupName: EditText
    private lateinit var etPhoneNumber: EditText
    private lateinit var btnAddNumber: Button
    private lateinit var btnPickContact: Button
    private lateinit var btnManualInput: Button
    private lateinit var layoutManualInput: LinearLayout
    private lateinit var tvCountHeader: TextView
        private lateinit var rvNumbers: RecyclerView

    private lateinit var numbersAdapter: NumbersAdapter
    private val tempNumbersList = mutableListOf<ContactItem>()

    private val PICK_CONTACT_REQUEST_CODE = 103

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_manage_groups)
        supportActionBar?.hide()
        etGroupName = findViewById(R.id.etGroupName)
        etPhoneNumber = findViewById(R.id.etPhoneNumber)
        btnAddNumber = findViewById(R.id.btnAddNumber)
        btnPickContact = findViewById(R.id.btnPickContact)
        btnManualInput = findViewById(R.id.btnManualInput)
        layoutManualInput = findViewById(R.id.layoutManualInput)
        tvCountHeader = findViewById(R.id.tvCountHeader)
        rvNumbers = findViewById(R.id.rvNumbers)

        numbersAdapter = NumbersAdapter(
            tempNumbersList,
            onEditClick = { position, contact ->
                etPhoneNumber.setText(contact.phoneNumber)
                layoutManualInput.visibility = View.VISIBLE
                tempNumbersList.removeAt(position)
                updateListAndHeader()
            },
            onDeleteClick = { position ->
                tempNumbersList.removeAt(position)
                updateListAndHeader()
            }
        )

        rvNumbers.layoutManager = LinearLayoutManager(this)
        rvNumbers.adapter = numbersAdapter

        btnManualInput.setOnClickListener {
            layoutManualInput.visibility = View.VISIBLE
            etPhoneNumber.requestFocus()
        }

        btnPickContact.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            startActivityForResult(intent, PICK_CONTACT_REQUEST_CODE)
        }

        btnAddNumber.setOnClickListener {
            val number = etPhoneNumber.text.toString().trim()
            if (number.isEmpty()) {
                Toast.makeText(this, "لطفاً شماره‌ای وارد کنید", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (addNumberToGroup("", number)) {
                etPhoneNumber.text.clear()
            }
        }

        findViewById<Button>(R.id.btnSaveGroup).setOnClickListener {
            val groupName = etGroupName.text.toString().trim()

            if (groupName.isEmpty()) {
                Toast.makeText(this, "خطا: نام گروه خالی است", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (tempNumbersList.size < 2) {
                Toast.makeText(this, "خطا: حداقل ۲ شماره نیاز است", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 🌟 تغییر بسیار مهم ۱: فرستادن اطلاعات کامل مخاطبین (نام + شماره) به صورت جی‌سان
            // این کار باعث می‌شود نام‌ها برای همیشه ماندگار شوند و برنامه هم بعد از آپدیت کرش نکند
            val gson = Gson()
            val jsonContacts = gson.toJson(tempNumbersList)

            // لیست شماره‌های خام (فقط برای سازگاری با متدهای قدیمی اینتنت در MainActivity)
            val pureNumbers = ArrayList(tempNumbersList.map { it.phoneNumber })

            val resultIntent = Intent()
            resultIntent.putExtra("GROUP_NAME", groupName)
            resultIntent.putStringArrayListExtra("GROUP_NUMBERS", pureNumbers)
            resultIntent.putExtra("GROUP_CONTACTS_JSON", jsonContacts) // 🌟 ارسال ساختار جدید

            setResult(Activity.RESULT_OK, resultIntent)
            finish()
        }

        val editGroupName = intent.getStringExtra("EDIT_GROUP_NAME")

        // 🌟 تغییر بسیار مهم ۲: لود کردن اطلاعات با نام در حالت ویرایش گروه
        val editGroupContactsJson = intent.getStringExtra("EDIT_GROUP_CONTACTS_JSON")
        val editGroupNumbers = intent.getStringArrayListExtra("EDIT_GROUP_NUMBERS")

        if (editGroupName != null) {
            etGroupName.setText(editGroupName)

            if (!editGroupContactsJson.isNullOrEmpty()) {
                // الف) اگر اطلاعات نام‌دار موجود بود، آن را لود کن
                val gson = Gson()
                val type = object : TypeToken<MutableList<ContactItem>>() {}.type
                val decodedContacts: MutableList<ContactItem> = gson.fromJson(editGroupContactsJson, type)
                tempNumbersList.clear()
                tempNumbersList.addAll(decodedContacts)
            } else if (editGroupNumbers != null) {
                // ب) حالت زاپاس برای دیتای بسیار قدیمی (بدون اسم)
                for (number in editGroupNumbers) {
                    tempNumbersList.add(ContactItem("", number))
                }
            }
            updateListAndHeader()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_CONTACT_REQUEST_CODE && resultCode == Activity.RESULT_OK && data != null) {
            val contactUri: Uri? = data.data
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
            )

            if (contactUri != null) {
                val cursor: Cursor? = contentResolver.query(contactUri, projection, null, null, null)
                if (cursor != null && cursor.moveToFirst()) {
                    val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)

                    var phoneNumber = cursor.getString(numberIndex)
                    val contactName = cursor.getString(nameIndex) ?: "بدون نام"

                    cursor.close()

                    phoneNumber = phoneNumber.replace(" ", "").replace("-", "")
                    addNumberToGroup(contactName, phoneNumber)
                }
            }
        }
    }

    private fun addNumberToGroup(name: String, number: String): Boolean {
        val cleanNumber = number.replace(" ", "")

        if (tempNumbersList.any { it.phoneNumber == cleanNumber }) {
            Toast.makeText(this, "⚠️ این شماره قبلاً اضافه شده است!", Toast.LENGTH_SHORT).show()
            return false
        }

        tempNumbersList.add(ContactItem(name, cleanNumber))
        updateListAndHeader()
        return true
    }

    private fun updateListAndHeader() {
        numbersAdapter.notifyDataSetChanged()
        tvCountHeader.text = "اعضای اضافه شده (${tempNumbersList.size} نفر):"
    }
    override fun onSupportNavigateUp(): Boolean {
        finish() // بستن صفحه فعلی و بازگشت به صفحه قبلی
        return true
    }
}
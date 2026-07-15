package com.example.masssms

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.telephony.SmsManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class SendSmsActivity : AppCompatActivity() {

    private lateinit var tvSelectedGroupName: TextView
    private lateinit var tvSelectedGroupCount: TextView
    private lateinit var rvGroupNumbersPreview: RecyclerView
    private lateinit var etSmsMessage: EditText
    private lateinit var btnSendSmsFinal: Button

    private val contactsToDisplay = mutableListOf<ContactItem>()

    companion object {
        const val SMS_PERMISSION_CODE = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_send_sms)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "ارسال پیامک انبوه"

        tvSelectedGroupName = findViewById(R.id.tvSelectedGroupName)
        tvSelectedGroupCount = findViewById(R.id.tvSelectedGroupCount)
        rvGroupNumbersPreview = findViewById(R.id.rvGroupNumbersPreview)
        etSmsMessage = findViewById(R.id.etSmsMessage)
        btnSendSmsFinal = findViewById(R.id.btnSendSmsFinal)

        val groupName = intent.getStringExtra("CLICKED_GROUP_NAME") ?: ""
        val jsonContacts = intent.getStringExtra("CLICKED_GROUP_CONTACTS_JSON")
        val backupNumbers = intent.getStringArrayListExtra("CLICKED_GROUP_NUMBERS")

        contactsToDisplay.clear()

        if (!jsonContacts.isNullOrEmpty()) {
            val gson = Gson()
            val type = object : TypeToken<MutableList<ContactItem>>() {}.type
            val decodedContacts: MutableList<ContactItem> =
                gson.fromJson(jsonContacts, type)
            contactsToDisplay.addAll(decodedContacts)
        } else if (backupNumbers != null) {
            for (number in backupNumbers) {
                contactsToDisplay.add(ContactItem("", number))
            }
        }

        tvSelectedGroupName.text = "ارسال پیامک به گروه: $groupName"
        tvSelectedGroupCount.text = "تعداد گیرندگان: ${contactsToDisplay.size} نفر"

        rvGroupNumbersPreview.layoutManager = LinearLayoutManager(this)

        val adapter = NumbersAdapter(
            numbersList = contactsToDisplay,
            onEditClick = { _, _ -> },
            onDeleteClick = { _ -> }
        )
        rvGroupNumbersPreview.adapter = adapter

        btnSendSmsFinal.setOnClickListener {

            val message = etSmsMessage.text.toString().trim()

            if (message.isEmpty()) {
                Toast.makeText(this, "لطفاً متن پیامک را وارد کنید!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.SEND_SMS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.SEND_SMS),
                    SMS_PERMISSION_CODE
                )
                return@setOnClickListener
            }

            sendSmsToAll(message)
        }
    }

    private fun sendSmsToAll(message: String) {
        try {

            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                getSystemService(SmsManager::class.java)
            } else {
                SmsManager.getDefault()
            }

            for (contact in contactsToDisplay) {
                smsManager.sendTextMessage(
                    contact.phoneNumber,
                    null,
                    message,
                    null,
                    null
                )
            }

            Toast.makeText(
                this,
                "پیامک‌ها با موفقیت ارسال شدند",
                Toast.LENGTH_LONG
            ).show()

            finish()

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "خطا: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == SMS_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Permission تایید شد، دوباره ارسال کنید", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Permission رد شد", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
package net.neighborhoodclub.swimcheckin

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.TimePicker
import android.widget.Toast
import java.util.Calendar

class MainActivity : Activity() {
    private lateinit var signupUrl: EditText
    private lateinit var weekday: Spinner
    private lateinit var timePicker: TimePicker
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        loadSavedSettings()
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized &&
            getSharedPreferences("reminder", MODE_PRIVATE).getBoolean("enabled", false)
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                status.text = "Allow notifications to receive the signup reminder."
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                !getSystemService(android.app.AlarmManager::class.java).canScheduleExactAlarms()
            ) {
                status.text = "Allow exact alarms to keep the reminder on schedule."
            } else if (ReminderScheduler.scheduleNext(this)) {
                status.text = "Weekly reminder is scheduled."
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == NOTIFICATION_PERMISSION_REQUEST) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                continueSaving()
            } else {
                status.text = "Allow notifications to receive the signup reminder."
            }
        }
    }

    private fun buildScreen() {
        val padding = (20 * resources.displayMetrics.density).toInt()
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, padding)
        }

        layout.addView(TextView(this).apply {
            text = "Lap lane signup reminder"
            textSize = 24f
        })
        layout.addView(TextView(this).apply {
            text = "Set a weekly reminder. The signup page opens only after you tap its notification."
            textSize = 16f
            setPadding(0, padding / 2, 0, padding)
        })

        layout.addView(label("SignUpGenius link"))
        signupUrl = EditText(this).apply {
            hint = "https://www.signupgenius.com/go/..."
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_URI
            maxLines = 2
        }
        layout.addView(signupUrl, matchWidth())

        layout.addView(label("Reminder day"))
        weekday = Spinner(this)
        weekday.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        layout.addView(weekday, matchWidth())

        layout.addView(label("Reminder time (phone local time)"))
        timePicker = TimePicker(this).apply { setIs24HourView(false) }
        layout.addView(timePicker, matchWidth())

        layout.addView(Button(this).apply {
            text = "Save weekly reminder"
            setOnClickListener { saveReminder() }
        }, matchWidth())
        layout.addView(Button(this).apply {
            text = "Turn off reminder"
            setOnClickListener {
                ReminderScheduler.cancel(this@MainActivity)
                getSystemService(android.app.NotificationManager::class.java).cancel(1003)
                status.text = "Weekly reminder is off."
            }
        }, matchWidth())
        status = TextView(this).apply {
            textSize = 14f
            setPadding(0, padding, 0, 0)
        }
        layout.addView(status, matchWidth())

        setContentView(android.widget.ScrollView(this).apply { addView(layout) })
    }

    private fun loadSavedSettings() {
        val prefs = getSharedPreferences("reminder", MODE_PRIVATE)
        signupUrl.setText(
            prefs.getString(
                "url",
                "https://www.signupgenius.com/go/9040B4BAEA923A0FC1-67094618-december#/"
            )
        )
        val day = prefs.getInt("day", Calendar.SUNDAY)
        weekday.setSelection(day - Calendar.SUNDAY)
        timePicker.hour = prefs.getInt("hour", 7)
        timePicker.minute = prefs.getInt("minute", 0)
        status.text = if (prefs.getBoolean("enabled", false)) {
            "Reminder saved. Update the link when the new weekly signup is posted."
        } else {
            "Choose when you want to be reminded."
        }
    }

    private fun saveReminder() {
        val uri = Uri.parse(signupUrl.text.toString().trim())
        val host = uri.host?.lowercase()
        if (uri.scheme != "https" || host !in setOf("signupgenius.com", "www.signupgenius.com")) {
            signupUrl.error = "Enter a valid HTTPS SignUpGenius link."
            return
        }

        val prefs = getSharedPreferences("reminder", MODE_PRIVATE)
        prefs.edit()
            .putString("url", uri.toString())
            .putInt("day", Calendar.SUNDAY + weekday.selectedItemPosition)
            .putInt("hour", timePicker.hour)
            .putInt("minute", timePicker.minute)
            .putBoolean("enabled", true)
            .apply()
        continueSaving()
    }

    private fun continueSaving() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                NOTIFICATION_PERMISSION_REQUEST
            )
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !getSystemService(android.app.AlarmManager::class.java).canScheduleExactAlarms()
        ) {
            status.text = "Allow exact alarms in the next screen, then return to the app."
            startActivity(
                Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:$packageName")
                )
            )
            return
        }

        if (ReminderScheduler.scheduleNext(this)) {
            status.text = "Weekly reminder is scheduled. You can update the signup link any time."
            Toast.makeText(this, "Reminder saved", Toast.LENGTH_SHORT).show()
        } else {
            status.text = "Could not schedule the reminder. Check notification and alarm permissions."
        }
    }

    private fun label(text: String) = TextView(this).apply {
        this.text = text
        textSize = 16f
        setPadding(0, 8, 0, 4)
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )

    companion object {
        private const val NOTIFICATION_PERMISSION_REQUEST = 2001
    }
}

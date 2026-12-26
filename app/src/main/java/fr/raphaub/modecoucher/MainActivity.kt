package fr.raphaub.modecoucher

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var accessibilityStatus: TextView
    private lateinit var pauseStatus: TextView
    private lateinit var pauseDiagnostic: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        accessibilityStatus = findViewById(R.id.accessibility_status)
        pauseStatus = findViewById(R.id.pause_status)
        pauseDiagnostic = findViewById(R.id.pause_diagnostic)
        findViewById<Button>(R.id.open_settings).setOnClickListener {
            startActivity(settingsIntent(packageManager))
        }
        findViewById<Button>(R.id.accessibility_settings_button).setOnClickListener {
            openAccessibilitySettings()
        }
        findViewById<Button>(R.id.pause_30_button).setOnClickListener {
            requestPause()
        }
        findViewById<Button>(R.id.copy_pause_diagnostic).setOnClickListener {
            val diagnostic = Pause30Store.diagnostic(this)
            pauseDiagnostic.text = diagnostic
            val clipboard = getSystemService(ClipboardManager::class.java)
            clipboard.setPrimaryClip(ClipData.newPlainText("Diagnostic pause", diagnostic))
            Toast.makeText(this, R.string.diagnostic_copied, Toast.LENGTH_SHORT).show()
        }
        populateDestinations()
        val diagnosticOutput = findViewById<TextView>(R.id.diagnostic_output)
        findViewById<Button>(R.id.copy_diagnostic).setOnClickListener {
            val diagnostic = colorOsDiagnostic(packageManager)
            diagnosticOutput.text = diagnostic
            val clipboard = getSystemService(ClipboardManager::class.java)
            clipboard.setPrimaryClip(ClipData.newPlainText("Diagnostic ColorOS", diagnostic))
            Toast.makeText(this, R.string.diagnostic_copied, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPauseStatus()
    }

    private fun requestPause() {
        if (!Pause30Store.isServiceEnabled(this)) {
            Toast.makeText(this, R.string.pause_service_required, Toast.LENGTH_LONG).show()
            openAccessibilitySettings()
            return
        }
        val request = Pause30Store.newRequest(this)
        refreshPauseStatus()
        try {
            startActivity(settingsIntent(packageManager))
        } catch (_: ActivityNotFoundException) {
            Pause30Store.fail(this, request.id)
            refreshPauseStatus()
        } catch (_: SecurityException) {
            Pause30Store.fail(this, request.id)
            refreshPauseStatus()
        }
    }

    private fun openAccessibilitySettings() {
        try {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.accessibility_settings_error, Toast.LENGTH_LONG).show()
        }
    }

    private fun refreshPauseStatus() {
        val serviceEnabled = Pause30Store.isServiceEnabled(this)
        accessibilityStatus.text = getString(
            if (serviceEnabled) R.string.accessibility_enabled else R.string.accessibility_disabled
        )
        pauseStatus.text = when (Pause30Store.status(this)) {
            PauseStatus.IDLE -> getString(R.string.pause_status_idle)
            PauseStatus.PENDING, PauseStatus.CLICKING -> getString(R.string.pause_status_pending)
            PauseStatus.CLICKED -> getString(R.string.pause_status_clicked)
            PauseStatus.ERROR -> getString(R.string.pause_status_error)
            PauseStatus.EXPIRED -> getString(R.string.pause_status_expired)
        }
        pauseDiagnostic.text = Pause30Store.diagnostic(this)
    }

    private fun populateDestinations() {
        val destinationList = findViewById<LinearLayout>(R.id.destination_list)
        val lastDestination = findViewById<TextView>(R.id.last_tested_destination)
        val destinations = wellbeingDestinations(packageManager)
        if (destinations.isEmpty()) {
            destinationList.addView(TextView(this).apply {
                text = getString(R.string.destinations_empty)
            })
            return
        }
        destinations.forEach { destination ->
            destinationList.addView(Button(this).apply {
                text = destination.simpleName
                contentDescription = destination.activityName
                setOnClickListener {
                    lastDestination.text = getString(
                        R.string.last_tested_destination,
                        destination.activityName
                    )
                    val intent = Intent().setComponent(
                        ComponentName(WELLBEING_PACKAGE, destination.activityName)
                    )
                    try {
                        startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        showDestinationError(destination)
                    } catch (_: SecurityException) {
                        showDestinationError(destination)
                    }
                }
            })
        }
    }

    private fun showDestinationError(destination: WellbeingDestination) {
        Toast.makeText(
            this,
            getString(R.string.destination_open_error, destination.simpleName),
            Toast.LENGTH_SHORT
        ).show()
    }
}

package fr.raphaub.modecoucher

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<Button>(R.id.open_settings).setOnClickListener {
            startActivity(settingsIntent(packageManager))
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

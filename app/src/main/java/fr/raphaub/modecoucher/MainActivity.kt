package fr.raphaub.modecoucher

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<Button>(R.id.open_settings).setOnClickListener {
            startActivity(settingsIntent(packageManager))
        }
        val diagnosticOutput = findViewById<TextView>(R.id.diagnostic_output)
        findViewById<Button>(R.id.copy_diagnostic).setOnClickListener {
            val diagnostic = colorOsDiagnostic(packageManager)
            diagnosticOutput.text = diagnostic
            val clipboard = getSystemService(ClipboardManager::class.java)
            clipboard.setPrimaryClip(ClipData.newPlainText("Diagnostic ColorOS", diagnostic))
            Toast.makeText(this, R.string.diagnostic_copied, Toast.LENGTH_SHORT).show()
        }
    }
}

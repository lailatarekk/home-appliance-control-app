package com.example.tivahc05controller

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvTempAlert: TextView
    private lateinit var tvDoorStatus: TextView
    private lateinit var tvTemperature: TextView
    private lateinit var etTempLimit: EditText
    private lateinit var tvDoorLog: TextView
    private lateinit var tvSerialLog: TextView

    private lateinit var hc05Manager: Hc05Manager
    private var lastDoorState: String? = null
    private val doorEvents = mutableListOf<String>()
    private val serialLines = mutableListOf<String>()

    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        val manager = getSystemService(BluetoothManager::class.java)
        manager?.adapter ?: @Suppress("DEPRECATION") BluetoothAdapter.getDefaultAdapter()
    }

    private val bluetoothPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.values.all { it }
        if (granted) {
            hc05Manager.connectToPairedHc05(bluetoothAdapter)
        } else {
            updateStatus("Bluetooth permission denied")
            appendSerialLog("[SYS] Bluetooth permission denied")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        tvTempAlert = findViewById(R.id.tvTempAlert)
        tvDoorStatus = findViewById(R.id.tvDoorStatus)
        tvTemperature = findViewById(R.id.tvTemperature)
        etTempLimit = findViewById(R.id.etTempLimit)
        tvDoorLog = findViewById(R.id.tvDoorLog)
        tvSerialLog = findViewById(R.id.tvSerialLog)

        hc05Manager = Hc05Manager(
            onLineReceived = { line ->
                runOnUiThread {
                    appendSerialLog("RX <- $line")
                    handleIncomingTelemetry(line)
                }
            },
            onStatusChanged = { status ->
                runOnUiThread {
                    updateStatus(status)
                    appendSerialLog("[SYS] $status")
                }
            }
        )

        findViewById<Button>(R.id.btnConnect).setOnClickListener {
            ensureBluetoothPermissionsAndConnect()
        }
        findViewById<Button>(R.id.btnDisconnect).setOnClickListener {
            hc05Manager.disconnect()
        }

        // R1: Lamp buttons (active-low relay: 0 = ON, 1 = OFF)
        findViewById<Button>(R.id.btnLampOn).setOnClickListener { sendCommand("LAMP:0") }
        findViewById<Button>(R.id.btnLampOff).setOnClickListener { sendCommand("LAMP1") }

        // R2: Plug buttons
        findViewById<Button>(R.id.btnPlugOn).setOnClickListener { sendCommand("PLUG:0") }
        findViewById<Button>(R.id.btnPlugOff).setOnClickListener { sendCommand("PLUG:1") }

        // Status request button
        findViewById<Button>(R.id.btnStatus).setOnClickListener { sendCommand("STATUS") }

        // R5: Temperature limit button
        findViewById<Button>(R.id.btnSetLimit).setOnClickListener {
            val limit = etTempLimit.text.toString().trim()
            if (limit.isNotEmpty()) {
                sendCommand("LIMIT:$limit")
            }
        }

        // Log clear buttons
        findViewById<Button>(R.id.btnClearDoorLog).setOnClickListener {
            doorEvents.clear()
            tvDoorLog.text = "No door events yet."
        }
        findViewById<Button>(R.id.btnClearSerial).setOnClickListener {
            serialLines.clear()
            tvSerialLog.text = ""
        }
    }

    private fun sendCommand(command: String) {
        appendSerialLog("TX -> $command")
        hc05Manager.sendLine(command)
    }

    private fun handleIncomingTelemetry(rawLine: String) {
        val line = rawLine.trim()
        when {
            // R3 & R6: DOOR:OPEN or DOOR:CLOSED
            line.startsWith("DOOR:") -> {
                val state = line.removePrefix("DOOR:").trim()
                tvDoorStatus.text = "Door: $state"
                if (state != lastDoorState) {
                    lastDoorState = state
                    val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                    doorEvents.add(0, "[$time] DOOR:$state")
                    tvDoorLog.text = doorEvents.joinToString("\n")
                }
            }

            // R4: TEMP:27.5
            line.startsWith("TEMP:") -> {
                val value = line.removePrefix("TEMP:").trim()
                tvTemperature.text = "Room Temp: $value °C"
            }

            // R5: ALARM:1 or ALARM:0
            line.startsWith("ALARM:") -> {
                val active = line.removePrefix("ALARM:").trim() == "1"
                tvTempAlert.visibility = if (active) View.VISIBLE else View.GONE
            }
        }
    }

    private fun ensureBluetoothPermissionsAndConnect() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val needed = arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
            val missing = needed.filter {
                ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
            }
            if (missing.isNotEmpty()) {
                bluetoothPermissionLauncher.launch(missing.toTypedArray())
                return
            }
        }
        hc05Manager.connectToPairedHc05(bluetoothAdapter)
    }

    private fun updateStatus(text: String) {
        tvStatus.text = "Status: $text"
    }

    private fun appendSerialLog(entry: String) {
        serialLines.add(entry)
        if (serialLines.size > 40) {
            serialLines.removeAt(0)
        }
        tvSerialLog.text = serialLines.joinToString("\n")
    }

    override fun onDestroy() {
        super.onDestroy()
        hc05Manager.disconnect()
    }
}
package com.example.tivahc05controller

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.TextUtils
import android.view.View
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.SwitchCompat
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var hc05Manager: Hc05Manager

    private lateinit var pageApp: View
    private lateinit var pageSerial: View
    private lateinit var tvConnectionStatus: TextView
    private lateinit var tvLampSub: TextView
    private lateinit var tvPlugSub: TextView
    private lateinit var tvDoorStatus: TextView
    private lateinit var tvRoomTemp: TextView
    private lateinit var tvTempLimitValue: TextView
    private lateinit var tvAlarmBanner: TextView
    private lateinit var tvDoorLog: TextView
    private lateinit var scrollDoorLog: ScrollView
    private lateinit var tvSerialLog: TextView
    private lateinit var scrollSerialLog: ScrollView

    private var isUpdatingSwitches = false
    private var showingTerminalPage = false
    private var tempLimit = 30

    private val doorEvents = ArrayList<String>()
    private val serialLines = ArrayList<String>()

    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        val manager = getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        manager?.adapter
    }

    private val btPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.all { it }) {
            hc05Manager.connectToPairedHc05(bluetoothAdapter)
        } else {
            Toast.makeText(
                this,
                "Bluetooth permission is required to connect to HC-05",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val prefs = getSharedPreferences("tiva_hc05_prefs", Context.MODE_PRIVATE)
        val savedDark = prefs.getBoolean("dark_mode", true)
        AppCompatDelegate.setDefaultNightMode(
            if (savedDark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        pageApp = findViewById(R.id.pageApp)
        pageSerial = findViewById(R.id.pageSerial)
        tvConnectionStatus = findViewById(R.id.tvConnectionStatus)
        tvLampSub = findViewById(R.id.tvLampSub)
        tvPlugSub = findViewById(R.id.tvPlugSub)
        tvDoorStatus = findViewById(R.id.tvDoorStatus)
        tvRoomTemp = findViewById(R.id.tvRoomTemp)
        tvTempLimitValue = findViewById(R.id.tvTempLimitValue)
        tvAlarmBanner = findViewById(R.id.tvAlarmBanner)
        tvDoorLog = findViewById(R.id.tvDoorLog)
        scrollDoorLog = findViewById(R.id.scrollDoorLog)
        tvSerialLog = findViewById(R.id.tvSerialLog)
        scrollSerialLog = findViewById(R.id.scrollSerialLog)

        tvTempLimitValue.text = "$tempLimit °C"

        // Theme toggle
        val switchTheme = findViewById<SwitchCompat>(R.id.switchTheme)
        isUpdatingSwitches = true
        switchTheme.isChecked = savedDark
        isUpdatingSwitches = false
        switchTheme.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingSwitches) return@setOnCheckedChangeListener
            prefs.edit().putBoolean("dark_mode", isChecked).apply()
            AppCompatDelegate.setDefaultNightMode(
                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }

        hc05Manager = Hc05Manager(
            onLineReceived = { line ->
                runOnUiThread {
                    val trimmed = line.trim()
                    if (trimmed.isNotEmpty()) {
                        appendSerial("RX <- $trimmed")
                        handleIncomingMessage(trimmed)
                    }
                }
            },
            onStatusChanged = { status ->
                runOnUiThread {
                    appendSerial("[SYS] $status")
                    when {
                        status.startsWith("Connected", ignoreCase = true) -> {
                            tvConnectionStatus.text = "● Connected"
                        }

                        status.startsWith("Connecting", ignoreCase = true) -> {
                            tvConnectionStatus.text = "● Connecting"
                        }

                        status.startsWith("Disconnected", ignoreCase = true) ||
                                status.contains("not found", ignoreCase = true) ||
                                status.contains("failed", ignoreCase = true) -> {
                            tvConnectionStatus.text = "● Disconnected"
                        }
                    }
                }
            }
        )

        // Page switcher: Main Controls <-> Serial Terminal
        val btnSwitchPage = findViewById<MaterialButton>(R.id.btnSwitchPage)
        btnSwitchPage.setOnClickListener {
            showingTerminalPage = !showingTerminalPage
            pageApp.visibility = if (showingTerminalPage) View.GONE else View.VISIBLE
            pageSerial.visibility = if (showingTerminalPage) View.VISIBLE else View.GONE
            btnSwitchPage.text = if (showingTerminalPage) "App" else "Terminal"
        }

        // Bluetooth Connect / Disconnect
        findViewById<MaterialButton>(R.id.btnConnect).setOnClickListener { connectWithPermissions() }
        findViewById<MaterialButton>(R.id.btnDisconnect).setOnClickListener { hc05Manager.disconnect() }

        // Lamp (R1) & Plug (R2) switches + whole-card click (hardware-free friendly)
        val cardLamp = findViewById<View>(R.id.cardLamp)
        val cardPlug = findViewById<View>(R.id.cardPlug)
        val switchLamp = findViewById<SwitchCompat>(R.id.switchLamp)
        val switchPlug = findViewById<SwitchCompat>(R.id.switchPlug)

        switchLamp.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingSwitches) return@setOnCheckedChangeListener
            val cmd = if (isChecked) "LAMP:0" else "LAMP:1"
            tvLampSub.text = if (isChecked) "Relay R1 · On" else "Relay R1 · Off"
            if (!sendCommand(cmd)) {
                appendSerial("[SIM] $cmd (no hardware connected)")
            }
        }

        switchPlug.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingSwitches) return@setOnCheckedChangeListener
            val cmd = if (isChecked) "PLUG:0" else "PLUG:1"
            tvPlugSub.text = if (isChecked) "Relay R2 · On" else "Relay R2 · Off"
            if (!sendCommand(cmd)) {
                appendSerial("[SIM] $cmd (no hardware connected)")
            }
        }

        cardLamp.isClickable = true
        cardLamp.isFocusable = true
        cardLamp.setOnClickListener { switchLamp.toggle() }

        cardPlug.isClickable = true
        cardPlug.isFocusable = true
        cardPlug.setOnClickListener { switchPlug.toggle() }

        // Live Status Refresh
        findViewById<MaterialButton>(R.id.btnRefreshStatus).setOnClickListener {
            if (!sendCommand("STATUS")) {
                appendSerial("[SIM] STATUS requested")
            }
        }

        // Temperature Limit (- / + / Set limit)
        findViewById<TextView>(R.id.btnTempMinus).setOnClickListener {
            if (tempLimit > 0) {
                tempLimit--
                tvTempLimitValue.text = "$tempLimit °C"
            }
        }
        findViewById<TextView>(R.id.btnTempPlus).setOnClickListener {
            if (tempLimit < 100) {
                tempLimit++
                tvTempLimitValue.text = "$tempLimit °C"
            }
        }
        findViewById<MaterialButton>(R.id.btnSetLimit).setOnClickListener {
            if (!sendCommand("LIMIT:$tempLimit")) {
                appendSerial("[SIM] LIMIT:$tempLimit")
            }
        }

        // Door Status & Door Log Clear
        findViewById<MaterialButton>(R.id.btnDoorStatus).setOnClickListener {
            if (!sendCommand("STATUS")) {
                appendSerial("[SIM] Door STATUS requested")
            }
        }
        findViewById<MaterialButton>(R.id.btnClearDoorLog).setOnClickListener {
            doorEvents.clear()
            tvDoorLog.text = "No door events yet."
        }

        // Serial Log Clear
        findViewById<MaterialButton>(R.id.btnClearSerialLog).setOnClickListener {
            serialLines.clear()
            tvSerialLog.text = ""
        }
    }

    private fun connectWithPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val missing = arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            ).filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
            if (missing.isNotEmpty()) {
                btPermissionsLauncher.launch(missing.toTypedArray())
                return
            }
        }
        hc05Manager.connectToPairedHc05(bluetoothAdapter)
    }

    private fun sendCommand(cmd: String): Boolean {
        val sent = hc05Manager.sendLine(cmd)
        if (sent) {
            appendSerial("TX -> $cmd")
        }
        return sent
    }

    private fun handleIncomingMessage(msg: String) {
        val upper = msg.uppercase(Locale.US)
        when {
            upper.startsWith("TEMP:") -> {
                msg.substringAfter(":").trim().toFloatOrNull()?.let { tempC ->
                    tvRoomTemp.text = String.format(Locale.US, "%.1f °C", tempC)
                }
            }

            upper.startsWith("DOOR:") -> {
                recordDoorEvent(msg.substringAfter(":").trim())
            }

            upper.startsWith("ALARM:") -> {
                val active = msg.substringAfter(":").trim() == "1" ||
                        msg.substringAfter(":").trim().equals("ON", ignoreCase = true)
                tvAlarmBanner.visibility = if (active) View.VISIBLE else View.GONE
            }

            upper.contains("TEMP=") || upper.contains("DOOR=") -> {
                msg.split(",", ";", " ").forEach { part ->
                    val token = part.trim()
                    if (token.startsWith("TEMP=", true)) {
                        token.substringAfter("=").toFloatOrNull()?.let { tempC ->
                            tvRoomTemp.text = String.format(Locale.US, "%.1f °C", tempC)
                        }
                    } else if (token.startsWith("DOOR=", true)) {
                        recordDoorEvent(token.substringAfter("=").trim())
                    }
                }
            }
        }
    }

    private fun recordDoorEvent(rawState: String) {
        val isOpen = rawState.equals("OPEN", ignoreCase = true) || rawState == "1"
        val label = if (isOpen) "OPEN" else "CLOSED"
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

        tvDoorStatus.text = label
        doorEvents.add(0, "$time  $label")
        tvDoorLog.text = doorEvents.joinToString("\n")
        scrollDoorLog.post { scrollDoorLog.fullScroll(View.FOCUS_UP) }
    }

    private fun appendSerial(line: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        serialLines.add("[$time] $line")
        if (serialLines.size > 200) {
            serialLines.removeAt(0)
        }
        tvSerialLog.text = TextUtils.join("\n", serialLines)
        scrollSerialLog.post { scrollSerialLog.fullScroll(View.FOCUS_DOWN) }
    }

    override fun onDestroy() {
        hc05Manager.disconnect()
        super.onDestroy()
    }
}
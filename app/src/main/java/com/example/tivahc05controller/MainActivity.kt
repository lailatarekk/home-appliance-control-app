package com.example.tivahc05controller

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var hc05Manager: Hc05Manager

    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        val manager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        manager.adapter
    }

    private lateinit var rootScrollView: ScrollView
    private lateinit var tvConnectionStatus: TextView
    private lateinit var tvLampSub: TextView
    private lateinit var tvPlugSub: TextView
    private lateinit var tvDoorStatus: TextView
    private lateinit var tvRoomTemp: TextView
    private lateinit var tvTempLimitValue: TextView
    private lateinit var tvAlarmBanner: TextView
    private lateinit var tvDoorLog: TextView
    private lateinit var tvSerialLog: TextView
    private lateinit var scrollDoorLog: ScrollView
    private lateinit var scrollSerialLog: ScrollView

    private val prefs by lazy {
        getSharedPreferences("tiva_hc05_prefs", Context.MODE_PRIVATE)
    }
    private var isUpdatingSwitches = false
    private var isDarkMode = false
    private var isBtConnected = false

    private var tempLimit = 30
    private val doorEvents = mutableListOf<String>()
    private val serialLines = mutableListOf<String>()
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private val btPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val allGranted = grants.values.all { it }
        if (allGranted) {
            hc05Manager.connectToPairedHc05(bluetoothAdapter)
        } else {
            appendSerial("[SYS] Bluetooth permissions denied")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        rootScrollView = findViewById(R.id.rootScrollView)
        tvConnectionStatus = findViewById(R.id.tvConnectionStatus)
        tvLampSub = findViewById(R.id.tvLampSub)
        tvPlugSub = findViewById(R.id.tvPlugSub)
        tvDoorStatus = findViewById(R.id.tvDoorStatus)
        tvRoomTemp = findViewById(R.id.tvRoomTemp)
        tvTempLimitValue = findViewById(R.id.tvTempLimitValue)
        tvAlarmBanner = findViewById(R.id.tvAlarmBanner)
        tvDoorLog = findViewById(R.id.tvDoorLog)
        tvSerialLog = findViewById(R.id.tvSerialLog)
        scrollDoorLog = findViewById(R.id.scrollDoorLog)
        scrollSerialLog = findViewById(R.id.scrollSerialLog)

        isDarkMode = prefs.getBoolean("dark_mode", false)

        hc05Manager = Hc05Manager(
            onLineReceived = { line ->
                runOnUiThread {
                    appendSerial("RX <- $line")
                    handleIncomingMessage(line.trim())
                }
            },
            onStatusChanged = { status ->
                runOnUiThread {
                    updateConnectionBadge(status)
                    appendSerial("[SYS] $status")
                }
            }
        )

        // Theme Switch (Instant Light / Dark without recreating activity or clearing logs)
        val switchTheme = findViewById<SwitchCompat>(R.id.switchTheme)
        isUpdatingSwitches = true
        switchTheme.isChecked = isDarkMode
        styleSwitch(switchTheme, isDarkMode)
        isUpdatingSwitches = false
        applyThemePalette(isDarkMode)

        switchTheme.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingSwitches) return@setOnCheckedChangeListener
            isDarkMode = isChecked
            styleSwitch(switchTheme, isChecked)
            prefs.edit().putBoolean("dark_mode", isChecked).apply()
            applyThemePalette(isChecked)
        }

        // Connection Controls
        findViewById<MaterialButton>(R.id.btnConnect).setOnClickListener {
            connectWithPermissions()
        }
        findViewById<MaterialButton>(R.id.btnDisconnect).setOnClickListener {
            hc05Manager.disconnect()
        }

        // R1: Lamp Switch (Active-low relay: ON -> LAMP:0, OFF -> LAMP:1)
        val switchLamp = findViewById<SwitchCompat>(R.id.switchLamp)
        styleSwitch(switchLamp, false)
        switchLamp.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingSwitches) return@setOnCheckedChangeListener
            styleSwitch(switchLamp, isChecked)
            tvLampSub.text = if (isChecked) "Relay R1 · On" else "Relay R1 · Off"
            sendCommand(if (isChecked) "LAMP:0" else "LAMP:1")
        }

        // R2: Plug Switch (Active-low relay: ON -> PLUG:0, OFF -> PLUG:1)
        val switchPlug = findViewById<SwitchCompat>(R.id.switchPlug)
        styleSwitch(switchPlug, false)
        switchPlug.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingSwitches) return@setOnCheckedChangeListener
            styleSwitch(switchPlug, isChecked)
            tvPlugSub.text = if (isChecked) "Relay R2 · On" else "Relay R2 · Off"
            sendCommand(if (isChecked) "PLUG:0" else "PLUG:1")
        }

        // Optional: Tap anywhere on Lamp or Plug card to toggle its switch
        findViewById<View>(R.id.cardLamp).setOnClickListener {
            switchLamp.toggle()
        }
        findViewById<View>(R.id.cardPlug).setOnClickListener {
            switchPlug.toggle()
        }

        // R3 / R4: Refresh Live Status
        findViewById<MaterialButton>(R.id.btnRefreshStatus).setOnClickListener {
            sendCommand("STATUS")
        }

        // R5: Temperature Limit Stepper & Set Button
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
            sendCommand("LIMIT:$tempLimit")
        }

        // Clear Buttons
        findViewById<MaterialButton>(R.id.btnClearDoorLog).setOnClickListener {
            doorEvents.clear()
            tvDoorLog.text = "No door events yet."
        }
        findViewById<MaterialButton>(R.id.btnClearSerialLog).setOnClickListener {
            serialLines.clear()
            tvSerialLog.text = ""
        }
    }

    private fun applyThemePalette(dark: Boolean) {
        val bgScreen = Color.parseColor(if (dark) "#161024" else "#F3F5F9")
        val bgCard = Color.parseColor(if (dark) "#211836" else "#FFFFFF")
        val strokeCard = Color.parseColor(if (dark) "#352854" else "#E5E7EB")
        val bgSub = Color.parseColor(if (dark) "#2C2147" else "#F1F4FA")
        val textPrimary = Color.parseColor(if (dark) "#F8FAFC" else "#111827")
        val textSecondary = Color.parseColor(if (dark) "#B8B0CC" else "#6B7280")
        val accentBlue = Color.parseColor(if (dark) "#7C5CFF" else "#3B5BDB")
        val accentBlueSoft = Color.parseColor(if (dark) "#322654" else "#E8EDFF")

        rootScrollView.setBackgroundColor(bgScreen)

        val dp = resources.displayMetrics.density
        fun makeRounded(fill: Int, radiusDp: Float, stroke: Int? = null): GradientDrawable {
            return GradientDrawable().apply {
                setColor(fill)
                cornerRadius = radiusDp * dp
                if (stroke != null) setStroke((1 * dp).toInt(), stroke)
            }
        }

        fun styleTree(view: View) {
            if (view.id == R.id.scrollDoorLog || view.id == R.id.scrollSerialLog ||
                view.id == R.id.tvDoorLog || view.id == R.id.tvSerialLog ||
                view.id == R.id.tvConnectionStatus || view.id == R.id.tvAlarmBanner
            ) return

            if (view is MaterialButton) {
                val isPrimaryBtn = view.id == R.id.btnConnect || view.id == R.id.btnSetLimit
                view.backgroundTintList = ColorStateList.valueOf(if (isPrimaryBtn) accentBlue else accentBlueSoft)
                view.setTextColor(if (isPrimaryBtn) Color.WHITE else accentBlue)
                return
            }

            if (view is TextView && view !is SwitchCompat) {
                val isPrimaryText = view.id == R.id.tvDoorStatus || view.id == R.id.tvRoomTemp ||
                        view.id == R.id.tvTempLimitValue || view.text == "Living Room" ||
                        view.text == "Lamp" || view.text == "Plug"
                val isStepperBtn = view.id == R.id.btnTempMinus || view.id == R.id.btnTempPlus
                view.setTextColor(
                    when {
                        isStepperBtn -> accentBlue
                        isPrimaryText -> textPrimary
                        else -> textSecondary
                    }
                )
            }

            if (view is ViewGroup) {
                // Card containers have padding 12dp-14dp on bg_card; sub-cards have padding 6dp-12dp on bg_sub_card
                val bg = view.background
                if (bg is GradientDrawable) {
                    val isSub = view.id == R.id.btnTempMinus.let { -1 } ||
                            view.findViewById<TextView>(R.id.tvDoorStatus) != null && view.childCount == 2 && view.getChildAt(0) is TextView ||
                            view.findViewById<TextView>(R.id.tvRoomTemp) != null && view.childCount == 2 && view.getChildAt(0) is TextView ||
                            view.findViewById<TextView>(R.id.tvTempLimitValue) != null && view.childCount == 3
                    view.background = if (isSub) makeRounded(bgSub, 14f) else makeRounded(bgCard, 18f, strokeCard)
                }
                for (i in 0 until view.childCount) {
                    styleTree(view.getChildAt(i))
                }
            }
        }

        styleTree(rootScrollView)
        refreshBadgeColors()
    }

    private fun styleSwitch(sw: SwitchCompat, isChecked: Boolean) {
        val trackColor = ContextCompat.getColor(
            this,
            if (isChecked) R.color.switch_green else R.color.switch_gray
        )
        sw.trackTintList = ColorStateList.valueOf(trackColor)
        sw.thumbTintList = ColorStateList.valueOf(Color.WHITE)
    }

    private fun updateConnectionBadge(status: String) {
        when {
            status.startsWith("Connected to", ignoreCase = true) -> {
                isBtConnected = true
                tvConnectionStatus.text = "● Connected"
            }
            status.startsWith("Connecting", ignoreCase = true) -> {
                isBtConnected = false
                tvConnectionStatus.text = "● Connecting..."
            }
            else -> {
                isBtConnected = false
                tvConnectionStatus.text = "● Disconnected"
            }
        }
        refreshBadgeColors()
    }

    private fun refreshBadgeColors() {
        val bgColor = when {
            isBtConnected && isDarkMode -> Color.parseColor("#143824")
            isBtConnected && !isDarkMode -> Color.parseColor("#DCFCE7")
            !isBtConnected && isDarkMode -> Color.parseColor("#3E1922")
            else -> Color.parseColor("#FEE2E2")
        }
        val textColor = when {
            isBtConnected && isDarkMode -> Color.parseColor("#4ADE80")
            isBtConnected && !isDarkMode -> Color.parseColor("#15803D")
            !isBtConnected && isDarkMode -> Color.parseColor("#FCA5A5")
            else -> Color.parseColor("#DC2626")
        }
        tvConnectionStatus.backgroundTintList = ColorStateList.valueOf(bgColor)
        tvConnectionStatus.setTextColor(textColor)
    }

    private fun connectWithPermissions() {
        val required = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN
            )
        }

        val missing = required.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isEmpty()) {
            hc05Manager.connectToPairedHc05(bluetoothAdapter)
        } else {
            btPermissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun sendCommand(cmd: String) {
        val sent = hc05Manager.sendLine(cmd)
        if (sent) {
            appendSerial("TX -> $cmd")
        }
    }

    private fun handleIncomingMessage(msg: String) {
        when {
            msg.startsWith("DOOR:", ignoreCase = true) -> {
                val state = msg.substringAfter(":").trim().uppercase(Locale.getDefault())
                val formatted = state.lowercase(Locale.getDefault())
                    .replaceFirstChar { it.titlecase(Locale.getDefault()) }
                tvDoorStatus.text = formatted
                appendDoorLog("DOOR: $state")
            }
            msg.startsWith("TEMP:", ignoreCase = true) -> {
                val value = msg.substringAfter(":").trim()
                tvRoomTemp.text = "$value °C"
            }
            msg.equals("ALARM:1", ignoreCase = true) -> {
                tvAlarmBanner.visibility = View.VISIBLE
            }
            msg.equals("ALARM:0", ignoreCase = true) -> {
                tvAlarmBanner.visibility = View.GONE
            }
        }
    }

    private fun appendDoorLog(event: String) {
        val stamp = timeFormat.format(Date())
        doorEvents.add("[$stamp] $event")
        if (doorEvents.size > 30) doorEvents.removeAt(0)
        tvDoorLog.text = doorEvents.joinToString("\n")
        scrollDoorLog.post { scrollDoorLog.fullScroll(View.FOCUS_DOWN) }
    }

    private fun appendSerial(line: String) {
        serialLines.add(line)
        if (serialLines.size > 40) serialLines.removeAt(0)
        tvSerialLog.text = serialLines.joinToString("\n")
        scrollSerialLog.post { scrollSerialLog.fullScroll(View.FOCUS_DOWN) }
    }

    override fun onDestroy() {
        super.onDestroy()
        hc05Manager.disconnect()
    }
}
package com.example.tivahc05controller

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStream
import java.util.UUID

class Hc05Manager (
    private val onLineReceived: (String) -> Unit,
    private val onStatusChanged: (String) -> Unit
) { // Standard Serial Port Profile (SPP) UUID for HC-05
    private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private var socket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null
    private val writeLock = Any()
    private var readThread: Thread? = null

    @Volatile
    private var isConnected = false

    @SuppressLint("MissingPermission")
    fun connectToPairedHc05(adapter: BluetoothAdapter?, targetNamePrefix: String = "HC-05") {
        if (adapter == null || !adapter.isEnabled) {
            onStatusChanged("Bluetooth is turned off")
            return
        }

        val device: BluetoothDevice? = adapter.bondedDevices.firstOrNull {
            it.name?.contains(targetNamePrefix, ignoreCase = true) == true
        }

        if (device == null) {
            onStatusChanged("HC-05 not found in paired devices. Pair it in phone Settings first.")
            return
        }

        disconnect()
        onStatusChanged("Connecting to ${device.name}...")

        Thread {
            try {
                val tmpSocket = device.createRfcommSocketToServiceRecord(sppUuid)
                adapter.cancelDiscovery()
                tmpSocket.connect()

                socket = tmpSocket
                outputStream = tmpSocket.outputStream
                isConnected = true
                onStatusChanged("Connected to ${device.name}")

                startReading(tmpSocket)
            } catch (e: IOException) {
                isConnected = false
                onStatusChanged("Connection failed: ${e.message}")
                try {
                    socket?.close()
                } catch (_: IOException) {
                }
            }
        }.start()
    }

    private fun startReading(activeSocket: BluetoothSocket) {
        readThread = Thread {
            try {
                val reader = BufferedReader(InputStreamReader(activeSocket.inputStream))
                while (isConnected) {
                    val line = reader.readLine() ?: break
                    onLineReceived(line)
                }
            } catch (e: IOException) {
                if (isConnected) {
                    onStatusChanged("Disconnected: ${e.message}")
                }
            } finally {
                isConnected = false
            }
        }.apply { start() }
    }

    fun sendLine(command: String): Boolean {
        val stream = outputStream
        if (!isConnected || stream == null) {
            onStatusChanged("Not connected — cannot send: $command")
            return false
        }
        Thread {
            synchronized(writeLock) {
                try {
                    val payload = if (command.endsWith("\n")) command else "$command\n"
                    stream.write(payload.toByteArray(Charsets.UTF_8))
                    stream.flush()
                } catch (e: IOException) {
                    isConnected = false
                    onStatusChanged("Send error: ${e.message}")
                }
            }
        }.start()
        return true
    }

    fun disconnect() {
        isConnected = false
        try {
            readThread?.interrupt()
            socket?.close()
        } catch (_: IOException) {
        }
        socket = null
        outputStream = null
        onStatusChanged("Disconnected")
    }
}

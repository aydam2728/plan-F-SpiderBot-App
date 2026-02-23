package com.example.spiderbot // Garde bien cette ligne !

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import java.io.IOException
import java.io.OutputStream
import java.util.UUID

class MainActivity : Activity() {

    private val macAddress = "98:D3:71:F6:ED:E0"
    private val myUUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private var btSocket: BluetoothSocket? = null
    private var outStream: OutputStream? = null
    private var isConnected = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Demande la permission Bluetooth pour les téléphones récents (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 1)
            }
        }

        // Récupération des éléments de l'interface
        val btnConnect = findViewById<Button>(R.id.btnConnect)
        val btnAvancer = findViewById<Button>(R.id.btnAvancer)
        val btnReculer = findViewById<Button>(R.id.btnReculer)
        val btnStop = findViewById<Button>(R.id.btnStop)
        val btnGauche = findViewById<Button>(R.id.btnGauche)
        val btnDroite = findViewById<Button>(R.id.btnDroite)

        // Action de connexion
        btnConnect.setOnClickListener {
            if (!isConnected) connectToBluetooth() else disconnectBluetooth()
        }

        // Actions des boutons
        btnAvancer.setOnClickListener { sendCommand(1) } // 0x01
        btnReculer.setOnClickListener { sendCommand(2) } // 0x02
        btnStop.setOnClickListener { sendCommand(0) }    // 0x00
        btnGauche.setOnClickListener { sendCommand(3) }  // 0x04
        btnDroite.setOnClickListener { sendCommand(4) }  // 0x03
    }

    private fun connectToBluetooth() {
        // Sécurité supplémentaire : on vérifie qu'on a bien la permission avant de connecter
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Permission Bluetooth manquante", Toast.LENGTH_SHORT).show()
            return
        }

        val bluetoothManager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val bluetoothAdapter = bluetoothManager.adapter

        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) {
            Toast.makeText(this, "Veuillez activer le Bluetooth sur votre téléphone", Toast.LENGTH_LONG).show()
            return
        }

        val txtStatus = findViewById<TextView>(R.id.txtStatus)
        val txtLog = findViewById<TextView>(R.id.txtLog)

        try {
            val device = bluetoothAdapter.getRemoteDevice(macAddress)
            btSocket = device.createRfcommSocketToServiceRecord(myUUID)
            btSocket?.connect()
            outStream = btSocket?.outputStream

            isConnected = true
            txtStatus.text = "CONNECTÉ ✓"
            txtStatus.setTextColor(android.graphics.Color.parseColor("#2ecc71"))
            txtLog.text = "> Connexion réussie à $macAddress"
            Toast.makeText(this, "Connecté au Robot !", Toast.LENGTH_SHORT).show()

        } catch (e: IOException) {
            e.printStackTrace()
            txtLog.text = "! Erreur : Vérifiez que le robot est allumé et appairé."
            Toast.makeText(this, "Échec de connexion", Toast.LENGTH_SHORT).show()
            try { btSocket?.close() } catch (closeException: IOException) { }
        }
    }

    private fun sendCommand(cmd: Int) {
        val txtLog = findViewById<TextView>(R.id.txtLog)
        if (!isConnected || outStream == null) {
            Toast.makeText(this, "Connectez-vous d'abord !", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            outStream?.write(cmd)
            txtLog.text = "> Commande envoyée : 0x0$cmd"
        } catch (e: IOException) {
            e.printStackTrace()
            txtLog.text = "! Perte de la connexion."
            disconnectBluetooth()
        }
    }

    private fun disconnectBluetooth() {
        try {
            btSocket?.close()
            isConnected = false
            val txtStatus = findViewById<TextView>(R.id.txtStatus)
            txtStatus.text = "DÉCONNECTÉ ✕"
            txtStatus.setTextColor(android.graphics.Color.parseColor("#e74c3c"))
            Toast.makeText(this, "Déconnecté", Toast.LENGTH_SHORT).show()
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }
}
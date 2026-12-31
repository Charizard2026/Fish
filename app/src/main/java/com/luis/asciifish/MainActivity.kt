package com.luis.asciifish

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import java.util.UUID

class MainActivity : Activity() {
    private lateinit var aquarium: AquariumView
    private lateinit var connections: ConnectionsClient
    private val serviceId = "com.luis.asciifish.nearby"
    private val localEndpointName = "Fish-" + UUID.randomUUID().toString().take(6)
    private val connected = mutableSetOf<String>()
    private val sentTo = mutableSetOf<String>()
    private var nearbyStarted = false
    private var menuDialog: AlertDialog? = null

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            val bytes = payload.asBytes() ?: return
            val message = String(bytes, Charsets.UTF_8)
            if (message.startsWith("FISH1,")) {
                runOnUiThread {
                    val added = aquarium.importFish(message)
                    if (added) Toast.makeText(this@MainActivity, "¡Un pez está nadando hacia tu acuario!", Toast.LENGTH_LONG).show()
                }
            }
        }
        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) = Unit
    }

    private val lifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            connections.acceptConnection(endpointId, payloadCallback)
        }
        override fun onConnectionResult(endpointId: String, resolution: ConnectionResolution) {
            if (resolution.status.isSuccess) {
                connected.add(endpointId)
                if (sentTo.add(endpointId)) {
                    val fishData = aquarium.exportFish()
                    if (fishData != null) {
                        connections.sendPayload(endpointId, Payload.fromBytes(fishData.toByteArray(Charsets.UTF_8)))
                            .addOnSuccessListener { aquarium.beginOutgoingTransfer() }
                    }
                }
            } else {
                connected.remove(endpointId)
            }
        }
        override fun onDisconnected(endpointId: String) {
            connected.remove(endpointId)
            sentTo.remove(endpointId)
        }
    }

    private val discoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            // Deterministic initiator prevents both phones requesting at the same time.
            if (localEndpointName < info.endpointName && endpointId !in connected) {
                connections.requestConnection(localEndpointName, endpointId, lifecycleCallback)
            }
        }
        override fun onEndpointLost(endpointId: String) { connected.remove(endpointId) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        connections = Nearby.getConnectionsClient(this)
        window.statusBarColor = Color.rgb(8, 15, 31)
        window.navigationBarColor = Color.rgb(8, 15, 31)

        val root = FrameLayout(this).apply { setBackgroundColor(Color.rgb(8, 15, 31)) }
        aquarium = AquariumView(this)
        root.addView(aquarium, FrameLayout.LayoutParams(-1, -1))

        val brand = TextView(this).apply {
            text = "F I S H"
            textSize = 17f
            letterSpacing = 0.12f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.rgb(220, 244, 249))
            gravity = Gravity.CENTER_VERTICAL
            setShadowLayer(12f, 0f, 0f, Color.rgb(40, 190, 210))
        }
        val brandLp = FrameLayout.LayoutParams(-2, dp(54), Gravity.TOP or Gravity.START)
        brandLp.topMargin = dp(18)
        brandLp.marginStart = dp(23)
        root.addView(brand, brandLp)

        val menuButton = TextView(this).apply {
            text = "☰"
            textSize = 23f
            setTextColor(Color.rgb(216, 247, 248))
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(20, 38, 59))
                setStroke(dp(1), Color.rgb(48, 91, 112))
            }
            elevation = dp(5).toFloat()
            contentDescription = "Abrir menú"
            isClickable = true
            isFocusable = true
            setOnClickListener { showMenu() }
        }
        val menuLp = FrameLayout.LayoutParams(dp(50), dp(50), Gravity.TOP or Gravity.END)
        menuLp.topMargin = dp(16)
        menuLp.marginEnd = dp(18)
        root.addView(menuButton, menuLp)

        val loading = FrameLayout(this).apply {
            setBackgroundColor(Color.rgb(8, 15, 31))
            elevation = dp(20).toFloat()
        }
        val loadingContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(32), dp(24), dp(32), dp(24))
        }
        val logo = TextView(this).apply {
            text = "><)))°>"
            textSize = 38f
            typeface = Typeface.create("monospace", Typeface.BOLD)
            setTextColor(Color.rgb(143, 247, 239))
            gravity = Gravity.CENTER
            setShadowLayer(dp(18).toFloat(), 0f, 0f, Color.rgb(44, 225, 220))
        }
        val loadingTitle = TextView(this).apply {
            text = "F I S H"
            textSize = 22f
            letterSpacing = 0.18f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.rgb(220, 244, 249))
            gravity = Gravity.CENTER
        }
        val loadingSubtitle = TextView(this).apply {
            text = "Preparando tu acuario..."
            textSize = 13f
            setTextColor(Color.rgb(126, 164, 184))
            gravity = Gravity.CENTER
        }
        val progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            isIndeterminate = true
            progressTintList = android.content.res.ColorStateList.valueOf(Color.rgb(74, 222, 214))
            indeterminateTintList = android.content.res.ColorStateList.valueOf(Color.rgb(74, 222, 214))
        }
        loadingContent.addView(logo, LinearLayout.LayoutParams(-1, dp(76)))
        loadingContent.addView(loadingTitle, LinearLayout.LayoutParams(-1, dp(48)))
        loadingContent.addView(loadingSubtitle, LinearLayout.LayoutParams(-1, dp(34)))
        val progressLp = LinearLayout.LayoutParams(dp(190), dp(4))
        progressLp.topMargin = dp(22)
        loadingContent.addView(progress, progressLp)
        loading.addView(loadingContent, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
        root.addView(loading, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
        loading.postDelayed({
            loading.animate().alpha(0f).setDuration(350).withEndAction { root.removeView(loading) }.start()
        }, 1150)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun showMenu() {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(16))
            background = GradientDrawable().apply {
                setColor(Color.rgb(12, 29, 49))
                cornerRadius = dp(24).toFloat()
                setStroke(dp(1), Color.rgb(42, 91, 111))
            }
        }
        val title = TextView(this).apply {
            text = "TU ACUARIO"
            textSize = 19f
            letterSpacing = 0.12f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(Color.rgb(143, 247, 239))
            setPadding(dp(4), dp(4), dp(4), dp(8))
        }
        panel.addView(title)
        val subtitle = TextView(this).apply {
            text = "Cuida, descubre y conoce otros peces."
            textSize = 13f
            setTextColor(Color.rgb(153, 181, 198))
            setPadding(dp(4), 0, dp(4), dp(12))
        }
        panel.addView(subtitle)

        fun addAction(label: String, detail: String, action: () -> Unit) {
            val button = Button(this).apply {
                text = "$label\n$detail"
                textSize = 14f
                isAllCaps = false
                gravity = Gravity.CENTER_VERTICAL
                setTextColor(Color.rgb(224, 245, 248))
                background = GradientDrawable().apply {
                    setColor(Color.rgb(23, 49, 70))
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), Color.rgb(42, 83, 101))
                }
                setPadding(dp(14), dp(8), dp(14), dp(8))
                setOnClickListener { menuDialog?.dismiss(); action() }
            }
            val lp = LinearLayout.LayoutParams(-1, dp(62))
            lp.bottomMargin = dp(8)
            panel.addView(button, lp)
        }

        addAction("＋  Añadir pez", "Invita a otro habitante al acuario") {
            val added = aquarium.addFish()
            Toast.makeText(this, if (added) "¡Nuevo pez!" else "Acuario lleno (8 peces).", Toast.LENGTH_SHORT).show()
        }
        addAction("✦  Alimentar", "Haz caer comida desde la superficie") { aquarium.feed() }
        addAction("≈  Limpiar acuario", "Devuelve el agua a su estado cristalino") { aquarium.clean() }
        addAction("⇄  Intercambio cercano", "Los peces llegan automáticamente desde otros móviles") {
            Toast.makeText(this, "Fish busca otros acuarios cercanos mientras está abierta.", Toast.LENGTH_LONG).show()
        }
        addAction("◉  Estado del acuario", "Consulta los habitantes y el agua") {
            AlertDialog.Builder(this).setTitle("Estado de Fish").setMessage(aquarium.status())
                .setPositiveButton("Cerrar", null).show()
        }
        menuDialog = AlertDialog.Builder(this).setView(panel).create()
        menuDialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)
        menuDialog?.show()
        menuDialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)
    }

    private fun startNearby() {
        if (nearbyStarted) return
        val needed = if (android.os.Build.VERSION.SDK_INT >= 31) {
            arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (needed.any { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }) {
            requestPermissions(needed, 71)
            return
        }
        nearbyStarted = true
        val strategy = Strategy.P2P_CLUSTER
        connections.startAdvertising(
            localEndpointName, serviceId, lifecycleCallback,
            AdvertisingOptions.Builder().setStrategy(strategy).build()
        )
        connections.startDiscovery(
            serviceId, discoveryCallback,
            DiscoveryOptions.Builder().setStrategy(strategy).build()
        )
    }

    private fun stopNearby() {
        if (!nearbyStarted) return
        nearbyStarted = false
        connections.stopAdvertising()
        connections.stopDiscovery()
        connections.stopAllEndpoints()
        connected.clear()
        sentTo.clear()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 71 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) startNearby()
    }

    override fun onResume() {
        super.onResume()
        aquarium.start()
        startNearby()
    }

    override fun onPause() {
        stopNearby()
        aquarium.stop()
        super.onPause()
    }
}

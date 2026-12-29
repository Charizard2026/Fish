package com.luis.asciifish

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var aquarium: AquariumView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(13, 15, 20)
        window.navigationBarColor = Color.rgb(13, 15, 20)
        val root = FrameLayout(this)
        aquarium = AquariumView(this)
        root.addView(aquarium, FrameLayout.LayoutParams(-1, -1))
        val menuButton = TextView(this).apply {
            text = "☰"; textSize = 29f; setTextColor(Color.WHITE)
            gravity = Gravity.CENTER; setPadding(20, 12, 20, 12)
            contentDescription = "Abrir menú"
            setOnClickListener { showMenu(it) }
        }
        val lp = FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END)
        lp.topMargin = 10; lp.marginEnd = 10
        root.addView(menuButton, lp)
        setContentView(root)
    }
    private fun showMenu(anchor: View) {
        PopupMenu(this, anchor).apply {
            menu.add("Dar de comer").setOnMenuItemClickListener { aquarium.feed(); Toast.makeText(this@MainActivity, "Ñam ñam", Toast.LENGTH_SHORT).show(); true }
            menu.add("Jugar").setOnMenuItemClickListener { aquarium.play(); Toast.makeText(this@MainActivity, "¡A nadar!", Toast.LENGTH_SHORT).show(); true }
            menu.add("Limpiar acuario").setOnMenuItemClickListener { aquarium.clean(); Toast.makeText(this@MainActivity, "Agua limpia", Toast.LENGTH_SHORT).show(); true }
            menu.add("Estado").setOnMenuItemClickListener { Toast.makeText(this@MainActivity, aquarium.status(), Toast.LENGTH_LONG).show(); true }
            show()
        }
    }
    override fun onResume() { super.onResume(); aquarium.start() }
    override fun onPause() { aquarium.stop(); super.onPause() }
}

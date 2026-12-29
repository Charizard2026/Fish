package com.luis.asciifish

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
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
            contentDescription = "Fish"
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
            setOnClickListener { showMenu(it) }
        }
        val menuLp = FrameLayout.LayoutParams(dp(50), dp(50), Gravity.TOP or Gravity.END)
        menuLp.topMargin = dp(16)
        menuLp.marginEnd = dp(18)
        root.addView(menuButton, menuLp)
        setContentView(root)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun showMenu(anchor: View) {
        PopupMenu(this, anchor).apply {
            menu.add("Alimentar").setOnMenuItemClickListener {
                aquarium.feed()
                Toast.makeText(this@MainActivity, "Fish ha comido.", Toast.LENGTH_SHORT).show()
                true
            }
            menu.add("Jugar").setOnMenuItemClickListener {
                aquarium.play()
                Toast.makeText(this@MainActivity, "¡Hora de nadar!", Toast.LENGTH_SHORT).show()
                true
            }
            menu.add("Limpiar acuario").setOnMenuItemClickListener {
                aquarium.clean()
                Toast.makeText(this@MainActivity, "Agua cristalina.", Toast.LENGTH_SHORT).show()
                true
            }
            menu.add("Estado de Fish").setOnMenuItemClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Estado del acuario")
                    .setMessage(aquarium.status())
                    .setPositiveButton("Perfecto", null)
                    .show()
                true
            }
            show()
        }
    }

    override fun onResume() { super.onResume(); aquarium.start() }
    override fun onPause() { aquarium.stop(); super.onPause() }
}

package com.luis.asciifish

import android.app.Activity
import android.content.Intent
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.EditText
import android.widget.PopupMenu
import android.widget.ProgressBar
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
            loading.animate().alpha(0f).setDuration(350).withEndAction {
                root.removeView(loading)
            }.start()
        }, 1150)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun showMenu(anchor: View) {
        PopupMenu(this, anchor).apply {
            menu.add("Añadir pez").setOnMenuItemClickListener {
                if (aquarium.addFish()) {
                    Toast.makeText(this@MainActivity, "¡Nuevo pez en el acuario!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@MainActivity, "El acuario está lleno (máximo 8 peces).", Toast.LENGTH_SHORT).show()
                }
                true
            }
            menu.add("Enviar un pez").setOnMenuItemClickListener {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, aquarium.exportFish())
                }
                startActivity(Intent.createChooser(send, "Enviar pez de Fish"))
                true
            }
            menu.add("Recibir un pez").setOnMenuItemClickListener {
                val input = EditText(this@MainActivity).apply {
                    hint = "Pega aquí el código FISH1..."
                    setSingleLine(true)
                }
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Recibir pez")
                    .setMessage("Pega el código que te han enviado desde otro móvil.")
                    .setView(input)
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Añadir") { _, _ ->
                        val added = aquarium.importFish(input.text.toString())
                        Toast.makeText(this@MainActivity,
                            if (added) "¡El pez ha llegado al acuario!" else "Código no válido o acuario lleno.",
                            Toast.LENGTH_LONG).show()
                    }
                    .show()
                true
            }
            menu.add("Alimentar").setOnMenuItemClickListener {
                aquarium.feed()
                Toast.makeText(this@MainActivity, "¡Mira cómo cae la comida!", Toast.LENGTH_SHORT).show()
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

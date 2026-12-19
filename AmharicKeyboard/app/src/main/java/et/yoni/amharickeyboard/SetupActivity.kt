package et.yoni.amharickeyboard

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView

/** Steps: enable, switch, try. Also checks for a newer version of the app. */
class SetupActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var updateButton: Button
    private lateinit var progress: ProgressBar
    private var latest: UpdateInfo? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (20 * resources.displayMetrics.density).toInt()
        val hasUpdater = resources.getBoolean(R.bool.has_updater)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        fun text(s: String, size: Float, bold: Boolean = false) = TextView(this).apply {
            text = s; textSize = size
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 0, 0, pad / 2)
        }
        root.addView(text("Amharic Keyboard", 24f, true))
        root.addView(text("Type with English letters and get Ge'ez. For example: selam becomes ሰላም, and amarnya becomes አማርኛ.", 15f))

        root.addView(text("1. Enable the keyboard", 16f, true))
        root.addView(Button(this).apply {
            text = "Open keyboard settings"
            setOnClickListener { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        })
        root.addView(text("2. Switch to it", 16f, true))
        root.addView(Button(this).apply {
            text = "Choose keyboard"
            setOnClickListener {
                (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
            }
        })
        root.addView(text("Tip: long press EN to switch to your other keyboard.", 14f))
        root.addView(text("3. Try it here", 16f, true))
        root.addView(EditText(this).apply {
            hint = "Type: selam"
            textSize = 20f
        })

        root.addView(text("Keyboard font", 16f, true).apply { setPadding(0, pad, 0, pad / 2) })
        val fonts = RadioGroup(this)
        val current = KeyFonts.selected(this)
        KeyFonts.names.forEachIndexed { i, name ->
            if (i == 0 || KeyFonts.groups[i] != KeyFonts.groups[i - 1]) {
                fonts.addView(TextView(this).apply {
                    text = KeyFonts.groups[i]
                    textSize = 13f
                    setTypeface(typeface, Typeface.BOLD)
                    setPadding(0, pad / 2, 0, 0)
                })
            }
            fonts.addView(RadioButton(this).apply {
                id = 1000 + i
                text = "$name   \u1230\u120B\u121D Abc 123"
                textSize = 16f
                typeface = KeyFonts.typeface(this@SetupActivity, i)
                isChecked = i == current
            })
        }
        fonts.setOnCheckedChangeListener { _, checked ->
            KeyFonts.select(this, checked - 1000)
            status.text = "Font saved. It applies the next time the keyboard opens."
        }
        root.addView(fonts)

        if (hasUpdater) {
            root.addView(text("Updates", 16f, true).apply { setPadding(0, pad, 0, pad / 2) })
        }
        status = text(
            "Version ${UpdateChecker.installedBuild(this)}" + if (hasUpdater) ". Checking for updates..." else "",
            15f
        )
        root.addView(status)
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            visibility = android.view.View.GONE
        }
        updateButton = Button(this).apply {
            text = "Download and install"
            visibility = android.view.View.GONE
            setOnClickListener { downloadAndInstall() }
        }
        if (hasUpdater) {
            root.addView(progress)
            root.addView(updateButton)
            root.addView(Button(this).apply {
                text = "Check for updates"
                setOnClickListener { checkForUpdate() }
            })
        }
        // The page scrolls, and keeps clear of the status bar and navigation bar.
        val scroll = ScrollView(this)
        scroll.addView(root)
        scroll.setOnApplyWindowInsetsListener { _, insets ->
            @Suppress("DEPRECATION")
            root.setPadding(
                pad, insets.systemWindowInsetTop + pad, pad, insets.systemWindowInsetBottom + pad
            )
            insets
        }
        setContentView(scroll)

        if (hasUpdater) {
            if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
            }
            checkForUpdate()
        }
    }

    private fun checkForUpdate() {
        status.text = "Version ${UpdateChecker.installedBuild(this)}. Checking for updates..."
        updateButton.visibility = android.view.View.GONE
        Thread {
            val info = UpdateChecker.fetchLatest()
            runOnUiThread {
                latest = info
                when {
                    info == null ->
                        status.text = "Version ${UpdateChecker.installedBuild(this)}. Could not check. Check your internet."
                    UpdateChecker.isNewer(this, info) -> {
                        status.text = "New version available: build ${info.build}. You have ${UpdateChecker.installedBuild(this)}."
                        updateButton.visibility = android.view.View.VISIBLE
                    }
                    else ->
                        status.text = "Version ${UpdateChecker.installedBuild(this)}. You have the latest version."
                }
            }
        }.start()
    }

    private fun downloadAndInstall() {
        val info = latest ?: return
        updateButton.isEnabled = false
        progress.progress = 0
        progress.visibility = android.view.View.VISIBLE
        status.text = "Downloading build ${info.build}..."
        Thread {
            val file = UpdateChecker.download(this, info) { p -> runOnUiThread { progress.progress = p } }
            runOnUiThread {
                updateButton.isEnabled = true
                progress.visibility = android.view.View.GONE
                if (file == null) {
                    status.text = "Download failed. Try again."
                } else {
                    status.text = "Downloaded. Tap Install in the Android window. If asked, allow this app to install apps, then tap the button again."
                    UpdateChecker.install(this, file)
                }
            }
        }.start()
    }
}

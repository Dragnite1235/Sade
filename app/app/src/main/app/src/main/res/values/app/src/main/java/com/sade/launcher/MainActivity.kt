package com.sade.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs

data class App(val label: String, val pkg: String, val cls: String)

class MainActivity : Activity() {

    private lateinit var homeView: LinearLayout
    private lateinit var pinnedBox: LinearLayout
    private lateinit var drawerView: LinearLayout
    private lateinit var search: EditText
    private lateinit var list: ListView
    private lateinit var lvAdapter: ArrayAdapter<String>
    private lateinit var gd: GestureDetector

    private var apps = listOf<App>()
    private var shown = listOf<App>()
    private val prefs by lazy { getSharedPreferences("sade", MODE_PRIVATE) }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun tv(text: String, size: Float, color: Int = Color.WHITE, font: String = "sans-serif-light") =
        TextView(this).apply {
            this.text = text
            setTextColor(color)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
            typeface = Typeface.create(font, Typeface.NORMAL)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK

        homeView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(dp(32), dp(72), dp(32), dp(40))
        }
        homeView.addView(TextClock(this).apply {
            format24Hour = "HH:mm"
            format12Hour = "HH:mm"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 72f)
            typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL)
        })
        homeView.addView(TextClock(this).apply {
            format24Hour = "EEEE, d MMMM"
            format12Hour = "EEEE, d MMMM"
            setTextColor(Color.parseColor("#8A8A8A"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        })
        pinnedBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        homeView.addView(pinnedBox, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(48) })
        homeView.addView(View(this), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        homeView.addView(tv("\u2191  uygulamalar", 14f, Color.parseColor("#8A8A8A")).apply {
            setPadding(0, dp(16), 0, dp(16))
            setOnClickListener { showDrawer() }
        })

        drawerView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            visibility = View.GONE
            setPadding(0, dp(48), 0, 0)
        }
        search = EditText(this).apply {
            hint = "ara"
            setHintTextColor(Color.parseColor("#666666"))
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            background = null
            setSingleLine()
            imeOptions = EditorInfo.IME_ACTION_GO
            setPadding(dp(32), dp(12), dp(32), dp(12))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) { filter(s?.toString() ?: "") }
            })
            setOnEditorActionListener { _, _, _ ->
                shown.firstOrNull()?.let { launch(it) }
                true
            }
        }
        lvAdapter = object : ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, mutableListOf()) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getView(position, convertView, parent) as TextView
                v.setTextColor(Color.WHITE)
                v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                v.typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
                v.setPadding(dp(32), dp(14), dp(32), dp(14))
                return v
            }
        }
        list = ListView(this).apply {
            divider = null
            dividerHeight = 0
            setBackgroundColor(Color.BLACK)
            cacheColorHint = Color.TRANSPARENT
            adapter = lvAdapter
            setOnItemClickListener { _, _, pos, _ -> launch(shown[pos]) }
            setOnItemLongClickListener { _, _, pos, _ -> menu(shown[pos]); true }
        }
        drawerView.addView(search, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        drawerView.addView(list, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        root.addView(homeView, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        root.addView(drawerView, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(root)

        gd = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (e1 != null && homeView.visibility == View.VISIBLE &&
                    e1.y - e2.y > dp(80) && abs(vy) > 500
                ) {
                    showDrawer()
                    return true
                }
                return false
            }
        })
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        gd.onTouchEvent(ev)
        return super.dispatchTouchEvent(ev)
    }

    override fun onResume() {
        super.onResume()
        loadApps()
        filter(search.text.toString())
        refreshPinned()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        showHome()
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (drawerView.visibility == View.VISIBLE) showHome()
    }

    private fun showDrawer() {
        homeView.visibility = View.GONE
        drawerView.visibility = View.VISIBLE
        search.setText("")
        list.setSelection(0)
    }

    private fun showHome() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(search.windowToken, 0)
        search.setText("")
        drawerView.visibility = View.GONE
        homeView.visibility = View.VISIBLE
    }

    private fun loadApps() {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps = packageManager.queryIntentActivities(i, 0)
            .map { App(it.loadLabel(packageManager).toString(), it.activityInfo.packageName, it.activityInfo.name) }
            .filter { it.pkg != packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun filter(q: String) {
        shown = apps.filter { it.label.contains(q, ignoreCase = true) }
        lvAdapter.clear()
        lvAdapter.addAll(shown.map { it.label })
        lvAdapter.notifyDataSetChanged()
    }

    private fun launch(a: App) {
        try {
            val i = Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(ComponentName(a.pkg, a.cls))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            startActivity(i)
            showHome()
        } catch (e: Exception) {
            Toast.makeText(this, "Açılamadı", Toast.LENGTH_SHORT).show()
        }
    }

    private fun pins(): List<String> =
        (prefs.getString("pins", "") ?: "").split(",").filter { it.isNotEmpty() }

    private fun togglePin(pkg: String) {
        val p = pins().toMutableList()
        if (p.contains(pkg)) p.remove(pkg)
        else if (p.size < 6) p.add(pkg)
        else Toast.makeText(this, "En fazla 6 uygulama", Toast.LENGTH_SHORT).show()
        prefs.edit().putString("pins", p.joinToString(",")).apply()
        refreshPinned()
    }

    private fun refreshPinned() {
        pinnedBox.removeAllViews()
        for (p in pins()) {
            val a = apps.firstOrNull { it.pkg == p } ?: continue
            pinnedBox.addView(tv(a.label, 26f).apply {
                setPadding(0, dp(10), 0, dp(10))
                setOnClickListener { launch(a) }
                setOnLongClickListener { togglePin(a.pkg); true }
            })
        }
    }

    private fun menu(a: App) {
        val pinned = pins().contains(a.pkg)
        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(a.label)
            .setItems(arrayOf(
                if (pinned) "Sabitlemeyi kaldır" else "Ana ekrana sabitle",
                "Uygulama bilgisi",
                "Kaldır"
            )) { _, which ->
                when (which) {
                    0 -> togglePin(a.pkg)
                    1 -> startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${a.pkg}")))
                    2 -> startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${a.pkg}")))
                }
            }.show()
    }
}

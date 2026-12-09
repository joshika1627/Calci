package com.joshika.calci

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.GridLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class MainActivity : AppCompatActivity() {

    private var expr = ""
    private lateinit var exprTv: TextView
    private lateinit var resTv: TextView

    // label, value, type (0 = number, 1 = function, 2 = operator, 3 = equals)
    private val keys = listOf(
        Triple("AC", "clear", 1), Triple("⌫", "back", 1), Triple("%", "%", 1), Triple("÷", "/", 2),
        Triple("7", "7", 0), Triple("8", "8", 0), Triple("9", "9", 0), Triple("×", "*", 2),
        Triple("4", "4", 0), Triple("5", "5", 0), Triple("6", "6", 0), Triple("−", "-", 2),
        Triple("1", "1", 0), Triple("2", "2", 0), Triple("3", "3", 0), Triple("+", "+", 2),
        Triple("0", "0", 0), Triple(".", ".", 0), Triple("=", "eq", 3)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        exprTv = findViewById(R.id.expr)
        resTv = findViewById(R.id.result)
        val grid = findViewById<GridLayout>(R.id.keys)
        val m = (6 * resources.displayMetrics.density).toInt()

        for ((label, value, type) in keys) {
            val (bg, fg) = when (type) {
                1 -> "#9DB0D3" to "#1D2640"
                2 -> "#F27B50" to "#FFFFFF"
                3 -> "#F5C04A" to "#2E2A40"
                else -> "#EDE7DA" to "#2E3A59"
            }
            val btn = AppCompatButton(this).apply {
                text = label
                textSize = 26f
                isAllCaps = false
                setTextColor(Color.parseColor(fg))
                background = GradientDrawable().apply {
                    cornerRadius = 48f
                    setColor(Color.parseColor(bg))
                }
                setOnClickListener { onKey(value) }
            }
            val span = if (value == "0") 2 else 1
            btn.layoutParams = GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, 1, 1f),
                GridLayout.spec(GridLayout.UNDEFINED, span, span.toFloat())
            ).apply {
                width = 0; height = 0
                setMargins(m, m, m, m)
                setGravity(Gravity.FILL)
            }
            grid.addView(btn)
        }
    }

    private fun onKey(v: String) {
        when (v) {
            "clear" -> { expr = ""; exprTv.text = ""; resTv.text = "0" }
            "back" -> {
                expr = expr.dropLast(1)
                exprTv.text = pretty(expr)
                resTv.text = if (expr.isEmpty()) "0" else try { fmt(calculate(expr)) } catch (e: Exception) { resTv.text }
            }
            "eq" -> if (expr.isNotEmpty()) {
                try {
                    val r = fmt(calculate(expr))
                    exprTv.text = pretty(expr) + " ="
                    resTv.text = r
                    expr = r
                } catch (e: Exception) {
                    resTv.text = e.message ?: "Error"; expr = ""
                }
            }
            else -> {
                if ("+-*/".contains(v) && expr.isNotEmpty() && "+-*/".contains(expr.last())) expr = expr.dropLast(1)
                val part = expr.split(Regex("[+\\-*/]")).last()
                if (v == "." && part.contains(".")) return
                expr += v
                exprTv.text = pretty(expr)
                try { resTv.text = fmt(calculate(expr)) } catch (e: Exception) { }
            }
        }
    }

    private fun pretty(s: String) = s.replace("*", "×").replace("/", "÷").replace("-", "−")
    private fun fmt(d: Double) = if (d == Math.floor(d) && Math.abs(d) < 1e15) d.toLong().toString() else d.toString()

    // Shunting-yard evaluator (no eval)
    private fun calculate(s: String): Double {
        val tokens = Regex("""\d*\.?\d+%?|[+\-*/]""").findAll(s).map { it.value }.toList()
        if (tokens.isEmpty()) return 0.0
        val prec = mapOf("+" to 1, "-" to 1, "*" to 2, "/" to 2)
        val out = ArrayList<Any>()
        val ops = ArrayDeque<String>()
        var expectNum = true
        for (t in tokens) {
            if (t in prec && !(expectNum && t == "-")) {
                while (ops.isNotEmpty() && prec[ops.last()]!! >= prec[t]!!) out.add(ops.removeLast())
                ops.addLast(t); expectNum = true
            } else if (t == "-") { out.add(0.0); ops.addLast("-") }
            else {
                out.add(if (t.endsWith("%")) t.dropLast(1).toDouble() / 100 else t.toDouble())
                expectNum = false
            }
        }
        while (ops.isNotEmpty()) out.add(ops.removeLast())
        val st = ArrayDeque<Double>()
        for (x in out) {
            if (x is Double) { st.addLast(x); continue }
            val b = st.removeLastOrNull(); val a = st.removeLastOrNull()
            if (a == null || b == null) throw Exception("Incomplete")
            if (x == "/" && b == 0.0) throw Exception("Can't ÷ by 0")
            st.addLast(when (x) { "+" -> a + b; "-" -> a - b; "*" -> a * b; else -> a / b })
        }
        return st.last()
    }
}

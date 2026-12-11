package com.joshika.calci

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

class MainActivity : AppCompatActivity() {
    private val bg = Color.rgb(0, 0, 0)
    private val keyBg = Color.rgb(3, 25, 25)
    private val blue = Color.rgb(91, 211, 215)
    private val paleBlue = Color.rgb(111, 183, 203)
    private val equalBg = Color.rgb(42, 111, 128)
    private val red = Color.rgb(235, 65, 65)

    private var expression = ""
    private lateinit var expressionView: TextView
    private lateinit var resultView: TextView
    private lateinit var historyButton: TextView
    private val prefs by lazy { getSharedPreferences("calci_history", Context.MODE_PRIVATE) }
    private val history = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        history.addAll(prefs.getStringSet("items", emptySet())!!.toList().reversed())
        buildScreen()
        updateDisplay()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(14))
            setBackgroundColor(bg)
        }

        val title = TextView(this).apply {
            text = "Calci"
            textSize = 25f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(blue)
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
        }
        root.addView(title, LinearLayout.LayoutParams(-1, dp(42)))

        val display = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM or Gravity.END
            setPadding(dp(8), dp(12), dp(8), dp(12))
        }
        expressionView = TextView(this).apply {
            textSize = 25f
            setTextColor(Color.rgb(85, 105, 105))
            gravity = Gravity.END
            maxLines = 2
        }
        resultView = TextView(this).apply {
            text = "0"
            textSize = 42f
            setTextColor(blue)
            gravity = Gravity.END
            maxLines = 1
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        display.addView(expressionView, LinearLayout.LayoutParams(-1, 0, 1f))
        display.addView(resultView, LinearLayout.LayoutParams(-1, dp(64)))
        root.addView(display, LinearLayout.LayoutParams(-1, 0, 1.15f))

        val tools = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            orientation = LinearLayout.HORIZONTAL
        }
        historyButton = toolIcon("◷", "History") { showHistory() }
        tools.addView(historyButton, LinearLayout.LayoutParams(0, dp(52), 1f))
        tools.addView(toolIcon("±", "Sign") { toggleSign() }, LinearLayout.LayoutParams(0, dp(52), 1f))
        tools.addView(toolIcon("⌫", "Delete") { deleteLast() }, LinearLayout.LayoutParams(0, dp(52), 1f))
        root.addView(tools, LinearLayout.LayoutParams(-1, dp(58)))

        val divider = View(this).apply { setBackgroundColor(Color.DKGRAY) }
        val divParams = LinearLayout.LayoutParams(-1, dp(1)).apply {
            topMargin = dp(8); bottomMargin = dp(14)
        }
        root.addView(divider, divParams)

        val grid = GridLayout(this).apply {
            columnCount = 4
            rowCount = 5
            useDefaultMargins = false
        }
        val keys = listOf(
            "C", "()", "%", "÷",
            "7", "8", "9", "×",
            "4", "5", "6", "−",
            "1", "2", "3", "+",
            "+/−", "0", ".", "="
        )
        keys.forEach { key ->
            val isOperator = key in listOf("÷", "×", "−", "+")
            val isUtility = key in listOf("C", "()", "%", "+/−", ".")
            val button = TextView(this).apply {
                text = key
                textSize = if (key == "+/−") 25f else 31f
                gravity = Gravity.CENTER
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(
                    when {
                        key == "C" -> red
                        key == "=" -> Color.WHITE
                        isOperator -> paleBlue
                        else -> blue
                    }
                )
                background = rounded(if (key == "=") equalBg else keyBg, 1000f)
                isClickable = true
                isFocusable = true
                setOnClickListener { onKey(key) }
            }
            val lp = GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, 1f),
                GridLayout.spec(GridLayout.UNDEFINED, 1f)
            ).apply {
                width = 0
                height = 0
                setMargins(dp(5), dp(5), dp(5), dp(5))
            }
            grid.addView(button, lp)
        }
        root.addView(grid, LinearLayout.LayoutParams(-1, 0, 2.8f))
        setContentView(root)
    }

    private fun toolIcon(symbol: String, description: String, action: () -> Unit): TextView =
        TextView(this).apply {
            text = symbol
            contentDescription = description
            textSize = 28f
            gravity = Gravity.CENTER
            setTextColor(blue)
            setOnClickListener { action() }
        }

    private fun onKey(key: String) {
        when (key) {
            "C" -> { expression = ""; updateDisplay() }
            "()" -> {
                val opens = expression.count { it == '(' }
                val closes = expression.count { it == ')' }
                expression += if (expression.isEmpty() || expression.last() in "+-*/(") "("
                              else if (opens > closes) ")" else "×("
                updateDisplay()
            }
            "%" -> {
                if (expression.isNotEmpty() && expression.last().isDigit() && !expression.endsWith("%")) {
                    expression += "%"
                    updateDisplay()
                }
            }
            "⌫" -> deleteLast()
            "+/−" -> toggleSign()
            "=" -> calculateAndSave()
            "." -> {
                val current = expression.takeLastWhile { it.isDigit() || it == '.' }
                if (!current.contains('.')) expression += if (expression.isEmpty() || expression.last() in "+-*/(") "0." else "."
                updateDisplay()
            }
            "÷", "×", "−", "+" -> {
                if (expression.isNotEmpty()) {
                    val op = when (key) { "÷" -> "/"; "×" -> "*"; "−" -> "-"; else -> "+" }
                    if (expression.last() in "+-*/") expression = expression.dropLast(1)
                    expression += op
                    updateDisplay()
                }
            }
            else -> {
                if (key.all { it.isDigit() }) {
                    if (expression.endsWith("%")) expression += "*"
                    if (expression.isNotEmpty() && expression.last() == ')') expression += "*"
                    expression += key
                    updateDisplay()
                }
            }
        }
    }

    private fun deleteLast() {
        if (expression.isNotEmpty()) expression = expression.dropLast(1)
        updateDisplay()
    }

    private fun toggleSign() {
        if (expression.isEmpty()) return
        val start = expression.indexOfLast { it in "+-*/(" } + 1
        val number = expression.substring(start)
        expression = if (number.startsWith("-")) expression.removeRange(start, start + 1)
                     else expression.substring(0, start) + "-" + number
        updateDisplay()
    }

    private fun updateDisplay() {
        expressionView.text = pretty(expression)
        resultView.text = if (expression.isBlank()) "0" else try {
            formatNumber(evaluate(expression))
        } catch (_: Exception) { "" }
    }

    private fun calculateAndSave() {
        if (expression.isBlank()) return
        try {
            val original = pretty(expression)
            val answer = evaluate(expression)
            val formatted = formatNumber(answer)
            val entry = "$original = $formatted"
            history.add(entry)
            if (history.size > 100) history.removeAt(0)
            prefs.edit().putStringSet("items", history.toSet()).apply()
            expression = answer.toString()
            expressionView.text = "$original ="
            resultView.text = formatted
        } catch (_: Exception) {
            resultView.text = "Error"
        }
    }

    private fun showHistory() {
        if (history.isEmpty()) {
            AlertDialog.Builder(this).setTitle("History")
                .setMessage("No calculations yet.")
                .setPositiveButton("OK", null).show()
            return
        }
        val items = history.asReversed().toTypedArray()
        AlertDialog.Builder(this).setTitle("History")
            .setItems(items) { _, which ->
                val selected = items[which]
                val answer = selected.substringAfter(" = ", "")
                if (answer.isNotBlank()) {
                    expression = answer.replace(",", "")
                    updateDisplay()
                }
            }
            .setNeutralButton("Clear history") { _, _ ->
                history.clear()
                prefs.edit().remove("items").apply()
            }
            .setPositiveButton("Close", null).show()
    }

    private fun evaluate(input: String): Double {
        val tokens = Regex("""\d+(?:\.\d+)?%?|[()+\-*/]""").findAll(input).map { it.value }.toList()
        if (tokens.isEmpty()) throw IllegalArgumentException()
        val values = ArrayDeque<Double>()
        val ops = ArrayDeque<String>()
        fun precedence(op: String) = if (op == "*" || op == "/") 2 else 1
        var expectValue = true
        for (token in tokens) {
            when {
                token.toDoubleOrNull() != null || token.endsWith("%") -> {
                    val number = if (token.endsWith("%")) token.dropLast(1).toDouble() / 100.0 else token.toDouble()
                    values.addLast(number)
                    expectValue = false
                }
                token == "(" -> { ops.addLast(token); expectValue = true }
                token == ")" -> {
                    while (ops.isNotEmpty() && ops.last() != "(") applyOp(values, ops.removeLast())
                    if (ops.isEmpty()) throw IllegalArgumentException()
                    ops.removeLast()
                    expectValue = false
                }
                token in listOf("+", "-", "*", "/") -> {
                    if (expectValue && token == "-") {
                        values.addLast(0.0)
                    } else if (expectValue) throw IllegalArgumentException()
                    while (ops.isNotEmpty() && ops.last() != "(" && precedence(ops.last()) >= precedence(token)) {
                        applyOp(values, ops.removeLast())
                    }
                    ops.addLast(token)
                    expectValue = true
                }
            }
        }
        if (expectValue) throw IllegalArgumentException()
        while (ops.isNotEmpty()) {
            if (ops.last() == "(") throw IllegalArgumentException()
            applyOp(values, ops.removeLast())
        }
        if (values.size != 1) throw IllegalArgumentException()
        return values.last()
    }

    private fun applyOp(values: ArrayDeque<Double>, op: String) {
        if (values.size < 2) throw IllegalArgumentException()
        val b = values.removeLast()
        val a = values.removeLast()
        val result = when (op) {
            "+" -> a + b
            "-" -> a - b
            "*" -> a * b
            "/" -> if (b == 0.0) throw ArithmeticException() else a / b
            else -> throw IllegalArgumentException()
        }
        values.addLast(result)
    }

    private fun formatNumber(value: Double): String {
        if (!value.isFinite()) return "Error"
        val raw = if (abs(value - value.toLong()) < 1e-10 && abs(value) < 1e15)
            value.toLong().toString() else DecimalFormat("0.##########", DecimalFormatSymbols(Locale.US)).format(value)
        val parts = raw.split(".")
        val grouped = parts[0].reversed().chunked(3).joinToString(",").reversed()
        return if (parts.size > 1) "$grouped.${parts[1]}" else grouped
    }

    private fun pretty(value: String) = value.replace("*", "×").replace("/", "÷").replace("-", "−")
    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}

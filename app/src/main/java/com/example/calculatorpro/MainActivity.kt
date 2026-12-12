package com.example.calculatorpro

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DecimalFormat
import java.util.Locale
import kotlin.math.*

private val Bg = Color(0xFF101114)
private val Key = Color(0xFF292C33)
private val Orange = Color(0xFFFF9F0A)
private val Muted = Color(0xFF9A9DA5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CalculatorApp() }
    }
}

private const val HISTORY_PREFS = "calculator_preferences"
private const val HISTORY_KEY = "calculation_history"

private fun loadHistory(context: Context): List<Pair<String, String>> = try {
    val raw = context.getSharedPreferences(HISTORY_PREFS, Context.MODE_PRIVATE).getString(HISTORY_KEY, "[]") ?: "[]"
    val array = JSONArray(raw)
    (0 until array.length()).mapNotNull { index ->
        val item = array.optJSONObject(index) ?: return@mapNotNull null
        val savedExpression = item.optString("expression")
        val savedResult = item.optString("result")
        if (savedExpression.isNotBlank() && savedResult.isNotBlank()) savedExpression to savedResult else null
    }.take(50)
} catch (_: Exception) { emptyList() }

private fun saveHistory(context: Context, history: List<Pair<String, String>>) {
    val array = JSONArray()
    history.forEach { (savedExpression, savedResult) ->
        array.put(JSONObject().put("expression", savedExpression).put("result", savedResult))
    }
    context.getSharedPreferences(HISTORY_PREFS, Context.MODE_PRIVATE)
        .edit().putString(HISTORY_KEY, array.toString()).apply()
}

@Composable
fun CalculatorApp() {
    val context = LocalContext.current
    var expression by remember { mutableStateOf("0") }
    var result by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf(loadHistory(context)) }
    var justCalculated by remember { mutableStateOf(false) }
    LaunchedEffect(history) { saveHistory(context, history) }
    var showHistory by remember { mutableStateOf(false) }
    var degrees by remember { mutableStateOf(true) }

    fun press(value: String) {
        error = false
        when (value) {
            "AC" -> { expression = "0"; result = ""; justCalculated = false }
            "⌫" -> { expression = if (expression.length <= 1) "0" else expression.dropLast(1); result = ""; justCalculated = false }
            "=" -> {
                try {
                    val answer = ExpressionParser(degrees).parse(expression)
                    val formatted = DecimalFormat("0.##########", java.text.DecimalFormatSymbols.getInstance(Locale.US)).format(answer)
                    result = formatted
                    history = (listOf(expression to formatted) + history).take(50)
                    expression = formatted
                    justCalculated = true
                } catch (_: Exception) { error = true; result = "Ошибка"; justCalculated = false }
            }
            else -> {
                val startsNew = justCalculated && value !in listOf("+", "-", "×", "÷", "%", ")", "=")
                expression = if (startsNew || (expression == "0" && value !in listOf(".", "+", "-", "×", "÷", "%", ")"))) value
                    else expression + value
                result = ""
                justCalculated = false
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Color(0xFF1B1D22), primary = Orange,
        onBackground = Color.White, onSurface = Color.White, secondary = Muted
    )) {
        Column(Modifier.fillMaxSize().background(Bg).padding(horizontal = 18.dp, vertical = 14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("CALCULATOR PRO", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("Калькулятор", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (degrees) "DEG" else "RAD", color = Orange, modifier = Modifier.clickable { degrees = !degrees }.padding(10.dp))
                    Text("◷", color = Color.White, fontSize = 26.sp, modifier = Modifier.clickable { showHistory = !showHistory }.padding(8.dp))
                }
            }

            if (showHistory) {
                Text("История вычислений", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 22.dp, bottom = 10.dp))
                if (history.isEmpty()) Text("Пока нет вычислений", color = Muted)
                LazyColumn(Modifier.weight(1f)) {
                    items(history) { item ->
                        Column(Modifier.fillMaxWidth().clickable { expression = item.first; result = item.second; showHistory = false }.padding(vertical = 12.dp)) {
                            Text(item.first, color = Muted, fontSize = 15.sp)
                            Text("= ${item.second}", color = Color.White, fontSize = 20.sp)
                        }
                        HorizontalDivider(color = Key)
                    }
                }
                Text("Очистить историю", color = Orange, modifier = Modifier.clickable { history = emptyList() }.padding(12.dp))
            } else {
                Spacer(Modifier.weight(1f))
                Text(expression, color = Color.White, fontSize = 34.sp, textAlign = TextAlign.End, maxLines = 2, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
                Text(if (error) "Проверь выражение" else result, color = if (error) Color(0xFFFF5B5B) else Muted,
                    fontSize = 25.sp, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp))
                val rows = listOf(
                    listOf("sin(", "cos(", "tan(", "√("),
                    listOf("(", ")", "ln(", "log("),
                    listOf("AC", "⌫", "%", "÷"),
                    listOf("7", "8", "9", "×"),
                    listOf("4", "5", "6", "-"),
                    listOf("1", "2", "3", "+"),
                    listOf("0", ".", "π", "=")
                )
                rows.forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { label ->
                            val isOperator = label in listOf("÷", "×", "-", "+", "=", "%")
                            val isSpecial = label in listOf("AC", "⌫")
                            val neonOutline = if (isOperator) Orange else if (isSpecial) Color(0xFF9AA4B2) else Color(0xFF35D9FF)
                            Box(
                                Modifier.weight(1f).padding(vertical = 5.dp).height(58.dp)
                                    .background(if (isOperator) Orange else if (isSpecial) Color(0xFF454952) else Key, CircleShape)
                                    .border(width = 1.5.dp, color = neonOutline, shape = CircleShape)
                                    .clickable { press(label) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, color = if (isOperator) Color.Black else Color.White, fontSize = if (label.length > 3) 16.sp else 21.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    }
}

private class ExpressionParser(private val degrees: Boolean) {
    private var pos = 0
    private lateinit var input: String

    fun parse(source: String): Double {
        input = source.replace("×", "*").replace("÷", "/").replace("π", "pi").replace("√(", "sqrt(").replace(" ", "")
        pos = 0
        val value = expression()
        if (pos != input.length || !value.isFinite()) throw IllegalArgumentException()
        return value
    }

    private fun expression(): Double {
        var v = term()
        while (pos < input.length && (input[pos] == '+' || input[pos] == '-')) {
            val op = input[pos++]
            val r = term()
            v = if (op == '+') v + r else v - r
        }
        return v
    }

    private fun term(): Double {
        var v = unary()
        while (pos < input.length) {
            val explicitOperator = input[pos] in "*/%"
            val implicitMultiplication = input[pos] == '(' || input[pos] == 'p' || input[pos].isLetter()
            if (!explicitOperator && !implicitMultiplication) break
            if (implicitMultiplication) {
                v *= unary()
            } else {
                val op = input[pos++]
                val r = unary()
                v = when (op) { '*' -> v * r; '/' -> v / r; else -> v % r }
            }
        }
        return v
    }

    private fun unary(): Double {
        if (pos < input.length && input[pos] == '+') { pos++; return unary() }
        if (pos < input.length && input[pos] == '-') { pos++; return -unary() }
        return atom()
    }

    private fun atom(): Double {
        if (pos >= input.length) throw IllegalArgumentException()
        if (input[pos] == '(') {
            pos++
            val v = expression()
            if (pos >= input.length || input[pos++] != ')') throw IllegalArgumentException()
            return v
        }
        if (input.startsWith("pi", pos)) { pos += 2; return Math.PI }
        val start = pos
        while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
        if (pos > start) return input.substring(start, pos).toDouble()
        val fnStart = pos
        while (pos < input.length && input[pos].isLetter()) pos++
        if (pos == fnStart) throw IllegalArgumentException()
        val fn = input.substring(fnStart, pos)
        if (pos >= input.length || input[pos++] != '(') throw IllegalArgumentException()
        val x = expression()
        if (pos >= input.length || input[pos++] != ')') throw IllegalArgumentException()
        val angle = if (degrees) Math.toRadians(x) else x
        return when (fn) {
            "sin" -> sin(angle); "cos" -> cos(angle); "tan" -> tan(angle)
            "sqrt" -> sqrt(x); "ln" -> ln(x); "log" -> log10(x)
            else -> throw IllegalArgumentException()
        }
    }
}

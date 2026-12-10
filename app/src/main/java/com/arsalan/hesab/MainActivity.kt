package com.arsalan.hesab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal

private val Background = Color(0xFFF6F7FB)
private val Ink = Color(0xFF202638)
private val Blue = Color(0xFF4778E8)
private val PaleBlue = Color(0xFFE8EEFC)
private val White = Color.White

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CalculatorApp() }
    }
}

@Composable
private fun CalculatorApp() {
    var expression by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("۰") }
    var persian by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }

    fun localize(value: String): String {
        if (!persian) return value
        val digits = "۰۱۲۳۴۵۶۷۸۹"
        return value.map { if (it in '0'..'9') digits[it - '0'] else it }.joinToString("")
    }

    fun tap(key: String) {
        hasError = false
        when (key) {
            "AC" -> { expression = ""; result = "۰" }
            "DEL" -> expression = expression.dropLast(1)
            "=" -> if (expression.isNotBlank()) {
                try {
                    val value = ExpressionParser(expression).calculate()
                    if (!value.isFinite()) error("Invalid result")
                    result = BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
                } catch (_: Exception) {
                    result = "خطا"
                    hasError = true
                }
            }
            else -> if (expression.length < 60) expression += key
        }
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Background) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ماشین حساب", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Button(
                        onClick = { persian = !persian },
                        colors = ButtonDefaults.buttonColors(containerColor = PaleBlue, contentColor = Blue),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text(if (persian) "فا" else "EN", fontWeight = FontWeight.Bold) }
                }

                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(bottom = 14.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        localize(expression.ifBlank { "۰" }),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End,
                        color = Color(0xFF81899A),
                        fontSize = 26.sp
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        if (hasError) result else localize(result),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End,
                        color = if (hasError) Color(0xFFD94B4B) else Ink,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                val keys = listOf(
                    listOf("AC", "(", ")", "DEL"),
                    listOf("7", "8", "9", "/"),
                    listOf("4", "5", "6", "*"),
                    listOf("1", "2", "3", "-"),
                    listOf("%", "0", ".", "+")
                )
                keys.forEach { line ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        line.forEach { key ->
                            val special = key in listOf("(", ")", "/", "*", "-", "+", "%", "DEL")
                            val clear = key == "AC"
                            Button(
                                onClick = { tap(key) },
                                modifier = Modifier.weight(1f).height(64.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = when {
                                        clear -> Color(0xFFFFEDED)
                                        special -> PaleBlue
                                        else -> White
                                    },
                                    contentColor = when {
                                        clear -> Color(0xFFD94B4B)
                                        special -> Blue
                                        else -> Ink
                                    }
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp)
                            ) {
                                Text(
                                    if (key == "DEL") "⌫" else key,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = { tap("=") },
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Blue, contentColor = White)
                ) {
                    Text("=", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    "نسخهٔ ۱٫۰",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    color = Color(0xFF9AA1AF),
                    fontSize = 12.sp
                )
            }
        }
    }
}

private class ExpressionParser(private val source: String) {
    private var position = 0

    fun calculate(): Double {
        val value = expression()
        skipSpaces()
        require(position == source.length) { "Unexpected input" }
        return value
    }

    private fun expression(): Double {
        var value = term()
        while (true) {
            skipSpaces()
            value = when {
                take('+') -> value + term()
                take('-') -> value - term()
                else -> return value
            }
        }
    }

    private fun term(): Double {
        var value = factor()
        while (true) {
            skipSpaces()
            value = when {
                take('*') -> value * factor()
                take('/') -> value / factor().also { require(it != 0.0) { "Division by zero" } }
                else -> return value
            }
        }
    }

    private fun factor(): Double {
        skipSpaces()
        if (take('+')) return factor()
        if (take('-')) return -factor()
        var value = if (take('(')) {
            expression().also { skipSpaces(); require(take(')')) { "Missing closing parenthesis" } }
        } else number()
        skipSpaces()
        if (take('%')) value /= 100.0
        return value
    }

    private fun number(): Double {
        skipSpaces()
        val start = position
        var dotSeen = false
        while (position < source.length) {
            val c = source[position]
            if (c.isDigit()) position++
            else if (c == '.' && !dotSeen) { dotSeen = true; position++ }
            else break
        }
        require(position > start) { "Number expected" }
        return source.substring(start, position).toDouble()
    }

    private fun take(char: Char): Boolean {
        if (position < source.length && source[position] == char) {
            position++
            return true
        }
        return false
    }

    private fun skipSpaces() {
        while (position < source.length && source[position].isWhitespace()) position++
    }
}

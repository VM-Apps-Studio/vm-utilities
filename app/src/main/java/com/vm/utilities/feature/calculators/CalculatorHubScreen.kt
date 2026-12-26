package com.vm.utilities.feature.calculators

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vm.utilities.R
import com.vm.utilities.core.ui.SoftCard
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.pow
import kotlin.math.sqrt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CalculatorHubScreen(
    vm: CalculatorViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val history by vm.history.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0=Hub, 1=History
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var quickExpr by rememberSaveable { mutableStateOf("") }
    var activeTool by remember { mutableStateOf<CalcCatalogItem?>(null) }

    val quickResult = remember(quickExpr) { CalculatorMath.evalExpression(quickExpr) }
    val filteredCatalog = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) CalculatorMath.CATALOG
        else CalculatorMath.CATALOG.filter {
            it.title.lowercase().contains(q) || it.category.lowercase().contains(q) || it.keywords.contains(q)
        }
    }
    val favoriteItems = remember(favorites) {
        CalculatorMath.CATALOG.filter { favorites.contains(it.key) }
    }
    val grouped = remember(filteredCatalog) {
        filteredCatalog.groupBy { it.category }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.calc_title), maxLines = 1)
                        Text(
                            stringResource(R.string.calc_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    if (selectedTab == 1 && history.isNotEmpty()) {
                        TextButton(onClick = { vm.clearHistory() }) {
                            Text(stringResource(R.string.calc_clear_history))
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(stringResource(R.string.calc_tab_tools)) },
                    icon = { Icon(Icons.Default.Calculate, contentDescription = null) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(stringResource(R.string.calc_tab_history)) },
                    icon = { Icon(Icons.Default.History, contentDescription = null) }
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Quick Basic Calculator Preview
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.calc_quick_basic), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedTextField(
                                    value = quickExpr,
                                    onValueChange = { quickExpr = it },
                                    placeholder = { Text("e.g. (1250 + 350) × 18%") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        quickResult?.let { "= ${CalculatorMath.fmt(it)}" } ?: "—",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row {
                                        if (quickResult != null) {
                                            IconButton(onClick = {
                                                copyText(context, CalculatorMath.fmt(quickResult))
                                            }) { Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                            IconButton(onClick = {
                                                vm.saveHistory("basic", "Quick Calculator", quickExpr, CalculatorMath.fmt(quickResult))
                                            }) { Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                        }
                                        if (quickExpr.isNotEmpty()) {
                                            TextButton(onClick = { quickExpr = "" }) { Text("C") }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Search bar
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            placeholder = { Text(stringResource(R.string.calc_search_hint)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Popular / Pinned Favorites
                    if (searchQuery.isBlank() && favoriteItems.isNotEmpty()) {
                        item {
                            Text(stringResource(R.string.calc_pinned), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                        item {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                favoriteItems.forEach { item ->
                                    FilterChip(
                                        selected = true,
                                        onClick = { activeTool = item },
                                        label = { Text(item.title) }
                                    )
                                }
                            }
                        }
                    }

                    // Grouped catalog
                    grouped.forEach { (cat, tools) ->
                        item {
                            Text(
                                cat,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        items(tools, key = { it.key }) { tool ->
                            val isFav = favorites.contains(tool.key)
                            SoftCard(modifier = Modifier.fillMaxWidth().clickable { activeTool = tool }) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp).fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(tool.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { vm.toggleFavorite(tool.key) }) {
                                        Icon(
                                            if (isFav) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                            contentDescription = null,
                                            tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(32.dp)) }
                }
            } else {
                if (history.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(stringResource(R.string.calc_history_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(history, key = { it.id }) { h ->
                            SoftCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(h.calcTitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                        Text(h.inputSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(h.resultSummary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    IconButton(onClick = { copyText(context, "${h.calcTitle}: ${h.resultSummary}") }) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { vm.deleteHistory(h) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeTool?.let { tool ->
        CalculatorToolDialog(
            tool = tool,
            onSaveHistory = { input, result -> vm.saveHistory(tool.key, tool.title, input, result) },
            onCopy = { copyText(context, it) },
            onShare = { shareText(context, it) },
            onDismiss = { activeTool = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalculatorToolDialog(
    tool: CalcCatalogItem,
    onSaveHistory: (String, String) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var a by remember(tool.key) { mutableStateOf("") }
    var b by remember(tool.key) { mutableStateOf("") }
    var c by remember(tool.key) { mutableStateOf("") }
    var toggle by remember(tool.key) { mutableStateOf(false) }
    var fromUnit by remember(tool.key) {
        mutableStateOf(
            when {
                tool.key == "conv_temp" -> "°C"
                CalculatorMath.UNIT_TABLES.containsKey(tool.key) -> CalculatorMath.UNIT_TABLES[tool.key]!!.keys.first()
                else -> ""
            }
        )
    }
    var toUnit by remember(tool.key) {
        mutableStateOf(
            when {
                tool.key == "conv_temp" -> "°F"
                CalculatorMath.UNIT_TABLES.containsKey(tool.key) -> CalculatorMath.UNIT_TABLES[tool.key]!!.keys.elementAtOrElse(1) { "" }
                else -> ""
            }
        )
    }

    var primaryResult by remember { mutableStateOf("") }
    var detailText by remember { mutableStateOf("") }
    var inputSummary by remember { mutableStateOf("") }
    var fractionBar by remember { mutableStateOf<Float?>(null) }

    fun setOut(prim: String, detail: String, inSum: String, bar: Float? = null) {
        primaryResult = prim
        detailText = detail
        inputSummary = inSum
        fractionBar = bar
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tool.title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (tool.key) {
                    "emi" -> {
                        NumField(a, { a = it }, "Loan Amount (₹)")
                        NumField(b, { b = it }, "Annual Interest Rate (%)")
                        NumField(c, { c = it }, if (toggle) "Tenure (Years)" else "Tenure (Months)")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = !toggle, onClick = { toggle = false }, label = { Text("Months") })
                            FilterChip(selected = toggle, onClick = { toggle = true }, label = { Text("Years") })
                        }
                        val p = a.toDoubleOrNull() ?: 0.0
                        val r = b.toDoubleOrNull() ?: 0.0
                        val m = if (toggle) ((c.toDoubleOrNull() ?: 0.0) * 12).toInt() else (c.toIntOrNull() ?: 0)
                        val res = CalculatorMath.calculateEmi(p, r, m)
                        if (res != null) {
                            val ratio = (res.totalPrincipal / res.totalPayment.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                            setOut(
                                "₹${CalculatorMath.fmt(res.monthlyEmi)} / mo",
                                "Principal: ₹${CalculatorMath.fmt(res.totalPrincipal)}\nInterest: ₹${CalculatorMath.fmt(res.totalInterest)}\nTotal Payment: ₹${CalculatorMath.fmt(res.totalPayment)}\nNote: Estimate only; lender rules may differ.",
                                "₹${CalculatorMath.fmt(p)} @ ${r}% for ${m}m",
                                ratio
                            )
                        } else setOut("", "", "")
                    }
                    "si", "ci", "fd" -> {
                        NumField(a, { a = it }, "Principal (₹)")
                        NumField(b, { b = it }, "Annual Interest Rate (%)")
                        NumField(c, { c = it }, "Duration (Years)")
                        val p = a.toDoubleOrNull() ?: 0.0
                        val r = b.toDoubleOrNull() ?: 0.0
                        val y = c.toDoubleOrNull() ?: 0.0
                        val pair = if (tool.key == "si") CalculatorMath.simpleInterest(p, r, y)
                        else CalculatorMath.compoundInterest(p, r, y, if (tool.key == "fd") 4 else 1)
                        if (pair != null) {
                            setOut(
                                "₹${CalculatorMath.fmt(pair.second)}",
                                "Interest Earned: ₹${CalculatorMath.fmt(pair.first)}\nMaturity Total: ₹${CalculatorMath.fmt(pair.second)}",
                                "₹${CalculatorMath.fmt(p)} @ ${r}% for ${y}y"
                            )
                        } else setOut("", "", "")
                    }
                    "sip" -> {
                        NumField(a, { a = it }, "Monthly Investment (₹)")
                        NumField(b, { b = it }, "Expected Annual Return (%)")
                        NumField(c, { c = it }, "Duration (Years)")
                        val pair = CalculatorMath.sipFutureValue(a.toDoubleOrNull() ?: 0.0, b.toDoubleOrNull() ?: 0.0, c.toDoubleOrNull() ?: 0.0)
                        if (pair != null) {
                            setOut(
                                "₹${CalculatorMath.fmt(pair.second)}",
                                "Invested: ₹${CalculatorMath.fmt(pair.first)}\nEst. Gain: ₹${CalculatorMath.fmt(pair.second - pair.first)}\nNote: Market-linked estimate only.",
                                "SIP ₹${a}/mo @ ${b}% for ${c}y"
                            )
                        } else setOut("", "", "")
                    }
                    "rd" -> {
                        NumField(a, { a = it }, "Monthly Deposit (₹)")
                        NumField(b, { b = it }, "Annual Interest Rate (%)")
                        NumField(c, { c = it }, "Tenure (Months)")
                        val pair = CalculatorMath.rdMaturity(a.toDoubleOrNull() ?: 0.0, b.toDoubleOrNull() ?: 0.0, c.toIntOrNull() ?: 0)
                        if (pair != null) {
                            setOut(
                                "₹${CalculatorMath.fmt(pair.second)}",
                                "Deposited: ₹${CalculatorMath.fmt(pair.first)}\nEst. Interest: ₹${CalculatorMath.fmt(pair.second - pair.first)}",
                                "RD ₹${a}/mo @ ${b}% for ${c}m"
                            )
                        } else setOut("", "", "")
                    }
                    "age" -> {
                        OutlinedTextField(value = a, onValueChange = { a = it }, label = { Text("Date of Birth (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = b, onValueChange = { b = it }, label = { Text("As of Date (blank = Today)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        val res = CalculatorMath.calculateAge(a, b.ifBlank { LocalDate.now().toString() })
                        if (res != null) {
                            val leapNote = if (res.leapDayNote) "\nLeap-day birthdays observed on Feb 28 in non-leap years." else ""
                            setOut(
                                "${res.years}y ${res.months}m ${res.days}d",
                                "Total Days: ${res.totalDays}\nTotal Weeks: ${res.totalWeeks}\nNext Birthday in: ${res.daysToNextBirthday} days\nBirth Weekday: ${res.birthWeekday}$leapNote",
                                "DOB: $a"
                            )
                        } else setOut("", "", "")
                    }
                    "date_diff" -> {
                        OutlinedTextField(value = a, onValueChange = { a = it }, label = { Text("Start Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = b, onValueChange = { b = it }, label = { Text("End Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        val d1 = runCatching { LocalDate.parse(a.trim()) }.getOrNull()
                        val d2 = runCatching { LocalDate.parse(b.trim()) }.getOrNull()
                        if (d1 != null && d2 != null) {
                            val days = ChronoUnit.DAYS.between(d1, d2)
                            setOut("$days days", "Weeks: ${days / 7}\nFrom $d1 to $d2", "$d1 → $d2")
                        } else setOut("", "", "")
                    }
                    "date_add" -> {
                        OutlinedTextField(value = a, onValueChange = { a = it }, label = { Text("Base Date (blank = Today)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        NumField(b, { b = it }, "Days (+ or -)")
                        val base = runCatching { if (a.isBlank()) LocalDate.now() else LocalDate.parse(a.trim()) }.getOrNull()
                        val d = b.toLongOrNull()
                        if (base != null && d != null) {
                            val res = base.plusDays(d)
                            setOut(res.toString(), "${res.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }}", "$base + ${d}d")
                        } else setOut("", "", "")
                    }
                    "percent" -> {
                        NumField(a, { a = it }, "Value / Total")
                        NumField(b, { b = it }, "Percent (%)")
                        val v = a.toDoubleOrNull()
                        val p = b.toDoubleOrNull()
                        if (v != null && p != null) {
                            val res = v * p / 100.0
                            setOut(CalculatorMath.fmt(res), "$p% of $v = ${CalculatorMath.fmt(res)}\n+$p% = ${CalculatorMath.fmt(v + res)}\n-$p% = ${CalculatorMath.fmt(v - res)}", "$p% of $v")
                        } else setOut("", "", "")
                    }
                    "discount" -> {
                        NumField(a, { a = it }, "Original Price (₹)")
                        NumField(b, { b = it }, "Discount (%)")
                        val p = a.toDoubleOrNull()
                        val d = b.toDoubleOrNull()
                        if (p != null && d != null && p >= 0) {
                            val off = p * d / 100.0
                            setOut("₹${CalculatorMath.fmt(p - off)}", "Savings: ₹${CalculatorMath.fmt(off)}\nFinal Price: ₹${CalculatorMath.fmt(p - off)}", "₹$p - $d%")
                        } else setOut("", "", "")
                    }
                    "gst" -> {
                        NumField(a, { a = it }, "Amount (₹)")
                        NumField(b, { b = it }, "GST Rate (%)")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = !toggle, onClick = { toggle = false }, label = { Text("Exclusive (+GST)") })
                            FilterChip(selected = toggle, onClick = { toggle = true }, label = { Text("Inclusive (incl. GST)") })
                        }
                        val res = CalculatorMath.gstCalc(a.toDoubleOrNull() ?: -1.0, b.toDoubleOrNull() ?: -1.0, toggle)
                        if (res != null) {
                            val half = res.second / 2.0
                            setOut(
                                "₹${CalculatorMath.fmt(res.third)}",
                                "Base Price: ₹${CalculatorMath.fmt(res.first)}\nTotal GST: ₹${CalculatorMath.fmt(res.second)} (CGST ₹${CalculatorMath.fmt(half)} + SGST ₹${CalculatorMath.fmt(half)})\nMode: ${if (toggle) "Inclusive" else "Exclusive"}",
                                "₹$a @ $b% GST (${if (toggle) "Incl" else "Excl"})"
                            )
                        } else setOut("", "", "")
                    }
                    "margin" -> {
                        NumField(a, { a = it }, "Cost Price (₹)")
                        NumField(b, { b = it }, "Selling Price (₹)")
                        val cp = a.toDoubleOrNull()
                        val sp = b.toDoubleOrNull()
                        if (cp != null && sp != null && cp > 0 && sp > 0) {
                            val profit = sp - cp
                            val margin = (profit / sp) * 100.0
                            val markup = (profit / cp) * 100.0
                            setOut(
                                "₹${CalculatorMath.fmt(profit)}",
                                "Margin (on SP): ${CalculatorMath.fmt(margin)}%\nMarkup (on CP): ${CalculatorMath.fmt(markup)}%",
                                "CP ₹$cp → SP ₹$sp"
                            )
                        } else setOut("", "", "")
                    }
                    "unit_price" -> {
                        NumField(a, { a = it }, "Price (₹)")
                        NumField(b, { b = it }, "Quantity / Weight")
                        val p = a.toDoubleOrNull(); val q = b.toDoubleOrNull()
                        if (p != null && q != null && q > 0) {
                            setOut("₹${CalculatorMath.fmt(p / q)} / unit", "Per 1 unit: ₹${CalculatorMath.fmt(p / q)}\nPer 100 units: ₹${CalculatorMath.fmt(p / q * 100)}", "₹$p / $q")
                        } else setOut("", "", "")
                    }
                    "ratio" -> {
                        NumField(a, { a = it }, "A")
                        NumField(b, { b = it }, "B")
                        val x = a.toLongOrNull(); val y = b.toLongOrNull()
                        if (x != null && y != null && y != 0L) {
                            val g = CalculatorMath.gcd(x, y).coerceAtLeast(1L)
                            setOut("${x / g} : ${y / g}", "Decimal: ${CalculatorMath.fmt(x.toDouble() / y)}", "$x : $y")
                        } else setOut("", "", "")
                    }
                    "average" -> {
                        OutlinedTextField(value = a, onValueChange = { a = it }, label = { Text("Numbers (comma separated)") }, modifier = Modifier.fillMaxWidth())
                        val nums = a.split(",", " ", "\n").mapNotNull { it.trim().toDoubleOrNull() }
                        if (nums.isNotEmpty()) {
                            val sum = nums.sum()
                            setOut(CalculatorMath.fmt(sum / nums.size), "Count: ${nums.size}\nSum: ${CalculatorMath.fmt(sum)}\nMin: ${CalculatorMath.fmt(nums.min())} · Max: ${CalculatorMath.fmt(nums.max())}", "Avg of ${nums.size} nums")
                        } else setOut("", "", "")
                    }
                    "hcf_lcm" -> {
                        NumField(a, { a = it }, "First Integer")
                        NumField(b, { b = it }, "Second Integer")
                        val x = a.toLongOrNull(); val y = b.toLongOrNull()
                        if (x != null && y != null && x != 0L && y != 0L) {
                            val g = CalculatorMath.gcd(x, y)
                            val l = CalculatorMath.lcm(x, y)
                            setOut("HCF: $g · LCM: $l", "Product: ${x * y}", "($x, $y)")
                        } else setOut("", "", "")
                    }
                    "power_sqrt" -> {
                        NumField(a, { a = it }, "Number (X)")
                        NumField(b, { b = it }, "Exponent (optional)")
                        val x = a.toDoubleOrNull()
                        val y = b.toDoubleOrNull()
                        if (x != null) {
                            val rootStr = if (x >= 0) CalculatorMath.fmt(sqrt(x)) else "N/A"
                            val powStr = if (y != null) CalculatorMath.fmt(x.pow(y)) else "—"
                            setOut(if (y != null) powStr else rootStr, "√$x = $rootStr\n$x^${y ?: 2} = ${CalculatorMath.fmt(x.pow(y ?: 2.0))}", "x=$x, y=${y ?: 2}")
                        } else setOut("", "", "")
                    }
                    "conv_temp" -> {
                        NumField(a, { a = it }, "Temperature")
                        val units = listOf("°C", "°F", "K")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            units.forEach { u -> FilterChip(selected = fromUnit == u, onClick = { fromUnit = u }, label = { Text(u) }) }
                        }
                        Text("→", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            units.forEach { u -> FilterChip(selected = toUnit == u, onClick = { toUnit = u }, label = { Text(u) }) }
                        }
                        val v = a.toDoubleOrNull()
                        if (v != null) {
                            val out = CalculatorMath.convertTemperature(v, fromUnit, toUnit)
                            setOut("${CalculatorMath.fmt(out)} $toUnit", "$v $fromUnit = ${CalculatorMath.fmt(out)} $toUnit", "$v $fromUnit → $toUnit")
                        } else setOut("", "", "")
                    }
                    "electricity" -> {
                        NumField(a, { a = it }, "Appliance Power (Watts)")
                        NumField(b, { b = it }, "Hours per Day")
                        NumField(c, { c = it }, "Rate per Unit / kWh (₹)")
                        val w = a.toDoubleOrNull(); val h = b.toDoubleOrNull(); val r = c.toDoubleOrNull() ?: 0.0
                        if (w != null && h != null && w > 0 && h > 0) {
                            val dailyUnits = (w * h) / 1000.0
                            val monthlyUnits = dailyUnits * 30.0
                            setOut(
                                "₹${CalculatorMath.fmt(monthlyUnits * r)} / mo",
                                "Daily: ${CalculatorMath.fmt(dailyUnits)} kWh (₹${CalculatorMath.fmt(dailyUnits * r)})\n30-day Est.: ${CalculatorMath.fmt(monthlyUnits)} kWh",
                                "${w}W × ${h}h/day"
                            )
                        } else setOut("", "", "")
                    }
                    "water_tank" -> {
                        NumField(a, { a = it }, if (toggle) "Radius (ft)" else "Length (ft)")
                        NumField(b, { b = it }, if (toggle) "Height (ft)" else "Width (ft)")
                        if (!toggle) NumField(c, { c = it }, "Depth (ft)")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = !toggle, onClick = { toggle = false }, label = { Text("Rectangular") })
                            FilterChip(selected = toggle, onClick = { toggle = true }, label = { Text("Cylindrical") })
                        }
                        val x = a.toDoubleOrNull(); val y = b.toDoubleOrNull(); val z = c.toDoubleOrNull()
                        val cuFt = if (toggle) {
                            if (x != null && y != null && x > 0 && y > 0) Math.PI * x * x * y else null
                        } else {
                            if (x != null && y != null && z != null && x > 0 && y > 0 && z > 0) x * y * z else null
                        }
                        if (cuFt != null) {
                            val litres = cuFt * 28.3168
                            setOut("${CalculatorMath.fmt(litres)} L", "Volume: ${CalculatorMath.fmt(cuFt)} cu.ft", if (toggle) "Cyl r=${x}ft, h=${y}ft" else "${x}×${y}×${z}ft")
                        } else setOut("", "", "")
                    }
                    "paint" -> {
                        NumField(a, { a = it }, "Wall Area (sq.ft)")
                        NumField(b, { b = it }, "Coats (default 2)")
                        NumField(c, { c = it }, "Coverage sq.ft/L (default 100)")
                        val area = a.toDoubleOrNull()
                        val coats = b.toDoubleOrNull() ?: 2.0
                        val cov = (c.toDoubleOrNull() ?: 100.0).coerceAtLeast(1.0)
                        if (area != null && area > 0) {
                            val litres = (area * coats) / cov
                            setOut("${CalculatorMath.fmt(litres)} L", "Estimate for $coats coat(s) at $cov sq.ft/L.", "$area sq.ft × $coats coats")
                        } else setOut("", "", "")
                    }
                    else -> {
                        // Generic unit converters
                        val table = CalculatorMath.UNIT_TABLES[tool.key]
                        if (table != null) {
                            NumField(a, { a = it }, "Value")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                table.keys.forEach { u -> FilterChip(selected = fromUnit == u, onClick = { fromUnit = u }, label = { Text(u) }) }
                            }
                            Text("→", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                table.keys.forEach { u -> FilterChip(selected = toUnit == u, onClick = { toUnit = u }, label = { Text(u) }) }
                            }
                            val v = a.toDoubleOrNull()
                            val f1 = table[fromUnit]; val f2 = table[toUnit]
                            if (v != null && f1 != null && f2 != null) {
                                val out = v * f1 / f2
                                setOut("${CalculatorMath.fmt(out)} $toUnit", "$v $fromUnit = ${CalculatorMath.fmt(out)} $toUnit", "$v $fromUnit → $toUnit")
                            } else setOut("", "", "")
                        }
                    }
                }

                if (primaryResult.isNotBlank()) {
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(primaryResult, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            fractionBar?.let { LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth()) }
                            if (detailText.isNotBlank()) {
                                Text(detailText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { onCopy("${tool.title}: $primaryResult") }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.copy))
                                }
                                TextButton(onClick = { onShare("${tool.title}\n$inputSummary\n$primaryResult\n$detailText") }) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.share))
                                }
                                TextButton(onClick = { onSaveHistory(inputSummary, primaryResult) }) {
                                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.save))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) } }
    )
}

@Composable
private fun NumField(value: String, onValueChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

private fun copyText(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("VM Calculator", text))
}

private fun shareText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, null))
}

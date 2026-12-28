package com.pulsefit.app

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*

@Composable
fun App(vm: AppViewModel = viewModel()) {
    val nav = rememberNavController()
    val state by vm.state.collectAsStateWithLifecycle()
    val current = nav.currentBackStackEntryAsState().value?.destination?.route
    val tabs = listOf("Home" to Icons.Filled.Home, "Train" to Icons.Filled.PlayArrow,
        "Habits" to Icons.Filled.CheckCircle, "Water" to Icons.Filled.Favorite, "Coach" to Icons.Filled.Face)
    Scaffold(bottomBar = {
        NavigationBar {
            tabs.forEach { (name, icon) ->
                NavigationBarItem(selected = current == name, label = { Text(name) },
                    icon = { Icon(icon, contentDescription = null) },
                    onClick = {
                        nav.navigate(name) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    })
            }
        }
    }) { padding ->
        NavHost(nav, startDestination = "Home", modifier = Modifier.padding(padding)) {
            composable("Home") { Home(state) }
            composable("Train") { Train(vm, state) }
            composable("Habits") { Habits(vm, state) }
            composable("Water") { Water(vm, state) }
            composable("Coach") { Coach(vm, state) }
        }
    }
}

@Composable
private fun Page(title: String, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
) {
    Text(title, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    content()
}

@Composable
private fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) = Card(Modifier.fillMaxWidth()) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold)
        content()
    }
}

@Composable
private fun Big(text: String) = Text(text, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Lime)

@Composable
private fun Progress(value: Float) =
    LinearProgressIndicator(progress = { value.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())

private fun clock(s: Int) = "%02d:%02d".format(s / 60, s % 60)

@Composable
private fun Home(s: UiState) = Page("PulseFit Pro") {
    val done = s.habits.count { it.doneToday }
    Panel("Water today") {
        Big("${s.waterToday} / ${s.waterGoal} ml")
        Progress(s.waterToday.toFloat() / s.waterGoal)
    }
    Panel("Habits today") {
        Big("$done / ${s.habits.size}")
        Progress(if (s.habits.isEmpty()) 0f else done.toFloat() / s.habits.size)
    }
    Panel("Workouts, last 7 days") {
        val from = s.today.minusDays(6).toString()
        Big("${s.workouts.count { it.date >= from }}")
    }
    Panel("Coach says") { Text(coachTips(s).first()) }
}

@Composable
private fun Train(vm: AppViewModel, s: UiState) = Page("Workouts") {
    var gym by rememberSaveable { mutableStateOf(true) }
    var category by rememberSaveable { mutableStateOf("Chest") }
    val plan = if (gym) gymPlan else homePlan
    val timer by vm.timer.collectAsStateWithLifecycle()

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(gym, { gym = true; category = "Chest" }, { Text("Gym") })
        FilterChip(!gym, { gym = false; category = "Full Body" }, { Text("Home") })
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        plan.keys.forEach { name -> FilterChip(category == name, { category = name }, { Text(name) }) }
    }
    Panel(category) {
        Big(clock(timer.seconds))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(vm::startPause) { Text(if (timer.running) "Pause" else "Start") }
            OutlinedButton({ vm.finishWorkout(category) }, enabled = timer.seconds > 0) { Text("Complete") }
        }
    }
    Panel("Exercises") {
        plan[category].orEmpty().forEach { Text(if (gym) "$it · 4 × 10, rest 90 s" else "$it · 3 rounds, 40 s") }
    }
    Panel("History") {
        if (s.workouts.isEmpty()) Text("No workouts yet.")
        s.workouts.take(10).forEach { Text("${it.date} · ${it.category} · ${clock(it.seconds)}") }
    }
}

@Composable
private fun Habits(vm: AppViewModel, s: UiState) = Page("Habits") {
    var name by rememberSaveable { mutableStateOf("") }
    OutlinedTextField(name, { name = it }, label = { Text("New habit") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    Button({ vm.addHabit(name); name = "" }, enabled = name.isNotBlank()) { Text("Add habit") }
    s.habits.forEach { h ->
        Panel(h.habit.name) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(h.doneToday, { vm.toggle(h) })
                Text("Today · ${h.streak} day streak", Modifier.weight(1f))
                IconButton({ vm.deleteHabit(h.habit.id) }) { Icon(Icons.Filled.Delete, "Delete habit") }
            }
            Text("Last 7 days: " + h.week.joinToString(" ") { if (it) "●" else "○" })
        }
    }
}

@Composable
private fun Water(vm: AppViewModel, s: UiState) = Page("Water") {
    Panel("Today") {
        Big("${s.waterToday} ml")
        Progress(s.waterToday.toFloat() / s.waterGoal)
        Text("Goal ${s.waterGoal} ml")
    }
    listOf(250, 500, 750, 1000).chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pair.forEach { ml -> Button({ vm.addWater(ml) }, Modifier.weight(1f)) { Text("+ $ml ml") } }
        }
    }
    TextButton({ vm.undoWater() }, enabled = s.waterToday > 0) { Text("Undo last") }
}

@Composable
private fun Coach(vm: AppViewModel, s: UiState) = Page("Coach") {
    Panel("Today's advice") { coachTips(s).forEach { Text("• $it") } }
    Panel("Your body") {
        val numbers = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        OutlinedTextField(s.weight, { vm.setBody(it, s.height) }, label = { Text("Weight (kg)") }, keyboardOptions = numbers, singleLine = true)
        OutlinedTextField(s.height, { vm.setBody(s.weight, it) }, label = { Text("Height (cm)") }, keyboardOptions = numbers, singleLine = true)
        val value = bmi(s.weight.toDoubleOrNull() ?: 0.0, s.height.toDoubleOrNull() ?: 0.0)
        Text(if (value == null) "Enter both to see your BMI." else "BMI %.1f".format(value))
    }
}

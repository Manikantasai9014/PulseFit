package com.pulsefit.app

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.delay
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
        "Progress" to Icons.Filled.DateRange, "Habits" to Icons.Filled.CheckCircle, "Water" to Icons.Filled.Favorite)
    fun open(route: String) = nav.navigate(route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
    Scaffold(bottomBar = {
        NavigationBar {
            tabs.forEach { (name, icon) ->
                NavigationBarItem(selected = current == name, label = { Text(name) },
                    icon = { Icon(icon, contentDescription = null) }, onClick = { open(name) })
            }
        }
    }) { padding ->
        NavHost(nav, startDestination = "Home", modifier = Modifier.padding(padding),
            enterTransition = { fadeIn(tween(250)) + slideInHorizontally(tween(300)) { it / 6 } },
            exitTransition = { fadeOut(tween(150)) },
            popEnterTransition = { fadeIn(tween(250)) },
            popExitTransition = { fadeOut(tween(150)) + slideOutHorizontally(tween(250)) { it / 6 } },
        ) {
            composable("Home") { Home(state) { nav.navigate("Coach") } }
            composable("Train") { Train(vm) { nav.navigate("exercise/$it") } }
            composable("exercise/{name}") { Exercise(vm, it.arguments?.getString("name").orEmpty()) { nav.popBackStack() } }
            composable("Progress") { History(state) }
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
private fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) = Card(
    Modifier.fillMaxWidth().animateContentSize(), shape = RoundedCornerShape(22.dp),
) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold)
        content()
    }
}

@Composable
private fun Big(text: String) = Text(text, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Lime)

@Composable
private fun Progress(value: Float) {
    val shown by animateFloatAsState(value.coerceIn(0f, 1f), tween(700), label = "progress")
    LinearProgressIndicator(progress = { shown }, modifier = Modifier.fillMaxWidth().height(10.dp))
}

@Composable
private fun CountUp(value: Int, suffix: String = "", color: Color = Lime) {
    var target by remember { mutableIntStateOf(0) }
    LaunchedEffect(value) { target = value }
    val shown by animateIntAsState(target, tween(900), label = "count")
    Text("$shown$suffix", fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, color = color)
}

private fun clock(s: Int) = "%02d:%02d".format(s / 60, s % 60)

@Composable
private fun Home(s: UiState, coach: () -> Unit) = Page("PulseFit Pro") {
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
    Panel("Coach says") {
        Text(coachTips(s).first())
        TextButton(coach) { Text("Open coach") }
    }
}

@Composable
private fun Train(vm: AppViewModel, openExercise: (String) -> Unit) = Page("Workouts") {
    var gym by rememberSaveable { mutableStateOf(true) }
    var category by rememberSaveable { mutableStateOf("Chest") }
    val plan = if (gym) gymPlan else homePlan
    val timer by vm.timer.collectAsStateWithLifecycle()
    val sets by vm.sets.collectAsStateWithLifecycle()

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
    Text("Exercises", fontSize = 18.sp, fontWeight = FontWeight.Bold)
    plan[category].orEmpty().forEach { name ->
        Card(onClick = { openExercise(name) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Dumbbell(Modifier.size(72.dp, 56.dp))
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(name, fontWeight = FontWeight.SemiBold)
                    Text("${sets[name] ?: 0} of 4 sets done", fontSize = 13.sp)
                }
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null)
            }
        }
    }
}

@Composable
private fun Exercise(vm: AppViewModel, name: String, back: () -> Unit) = Page(name) {
    val sets by vm.sets.collectAsStateWithLifecycle()
    val done = sets[name] ?: 0
    var rest by remember { mutableIntStateOf(0) }
    var round by remember { mutableIntStateOf(0) }
    LaunchedEffect(round) {
        while (rest > 0) { delay(1000); rest-- }
    }
    TextButton(back) { Text("Back to workouts") }
    Dumbbell(Modifier.fillMaxWidth().height(160.dp))
    Panel("Sets · 10 reps each") {
        (1..4).forEach { n ->
            val ticked = n <= done
            val color by animateColorAsState(if (ticked) Lime else Color(0xFF34363F), label = "set")
            val scale by animateFloatAsState(if (ticked) 1.15f else 1f, spring(Spring.DampingRatioHighBouncy), label = "pop")
            Row(Modifier.fillMaxWidth().clickable {
                val next = if (ticked) n - 1 else n
                vm.setDone(name, next)
                rest = if (next > done) 90 else 0
                round++
            }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).scale(scale).background(color, CircleShape), contentAlignment = Alignment.Center) {
                    Text("$n", color = if (ticked) Color.Black else Color.White, fontWeight = FontWeight.Bold)
                }
                Text(if (ticked) "Done" else "Tap when finished", Modifier.padding(start = 16.dp))
            }
        }
    }
    if (rest > 0) Panel("Rest") {
        Big(clock(rest))
        Progress(rest / 90f)
    }
}

@Composable
private fun History(s: UiState) = Page(s.today.month.getDisplayName(TextStyle.FULL, Locale.getDefault()) + " " + s.today.year) {
    val month = s.workouts.filter { it.date.startsWith(s.today.toString().take(7)) }
    val kg = s.weight.toDoubleOrNull()?.takeIf { it > 0 }
    Panel("Workouts") {
        CountUp(month.size)
        val minutes = (1..s.today.lengthOfMonth()).map { day ->
            val date = s.today.withDayOfMonth(day).toString()
            month.filter { it.date == date }.sumOf { it.seconds } / 60f
        }
        val max = minutes.maxOrNull()?.coerceAtLeast(1f) ?: 1f
        var grown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { grown = true }
        val rise by animateFloatAsState(if (grown) 1f else 0f, tween(1000), label = "bars")
        Canvas(Modifier.fillMaxWidth().height(110.dp).semantics { contentDescription = "Workout minutes per day" }) {
            val step = size.width / minutes.size
            minutes.forEachIndexed { i, m ->
                val h = maxOf(4f, size.height * m / max * rise)
                drawRoundRect(if (m > 0) Lime else Color(0xFF34363F), Offset(i * step, size.height - h),
                    Size(step * 0.7f, h), CornerRadius(step / 3))
            }
        }
        Text("Minutes per day this month")
    }
    Panel("Calories (estimate)") {
        CountUp(calories(month.sumOf { it.seconds }, kg ?: 70.0), " kcal", Color(0xFFFF5C7A))
        if (kg == null) Text("Based on 70 kg. Add your weight in Coach.", fontSize = 13.sp)
    }
    Panel("Muscles, last 7 days") {
        val from = s.today.minusDays(6).toString()
        val worked = s.workouts.filter { it.date >= from }.flatMap { musclesFor(it.category) }.toSet()
        BodyMap(worked)
        Text(if (worked.isEmpty()) "Complete a workout to light up muscles." else worked.joinToString(" · "))
    }
    Panel("Recent") {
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

package com.pulsefit.app

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HabitUi(val habit: Habit, val doneToday: Boolean, val streak: Int, val week: List<Boolean>)

data class UiState(
    val today: LocalDate = LocalDate.now(),
    val habits: List<HabitUi> = emptyList(),
    val waterToday: Int = 0,
    val waterGoal: Int = 2500,
    val workouts: List<WorkoutLog> = emptyList(),
    val weight: String = "",
    val height: String = "",
)

data class Timer(val seconds: Int = 0, val running: Boolean = false)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDb.get(app).dao()
    private val prefs = app.getSharedPreferences("profile", Context.MODE_PRIVATE)
    private val body = MutableStateFlow(
        (prefs.getString("weight", "") ?: "") to (prefs.getString("height", "") ?: "")
    )
    // Re-checks the date so the screen rolls over after midnight.
    private val date = flow { while (true) { emit(LocalDate.now()); delay(30_000) } }.distinctUntilChanged()

    private val habits = combine(dao.habits(), dao.habitLogs(), date) { list, logs, today ->
        val byHabit = logs.groupBy({ it.habitId }, { it.date })
        list.map { h ->
            val days = byHabit[h.id].orEmpty().toSet()
            HabitUi(h, today.toString() in days, streak(days, today),
                (6 downTo 0).map { today.minusDays(it.toLong()).toString() in days })
        }
    }

    val state: StateFlow<UiState> = combine(habits, dao.water(), dao.workouts(), body, date) { h, water, workouts, b, today ->
        UiState(today, h, water.filter { it.date == today.toString() }.sumOf { it.ml },
            waterGoal(b.first.toDoubleOrNull() ?: 0.0), workouts, b.first, b.second)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    private val _timer = MutableStateFlow(Timer())
    val timer: StateFlow<Timer> = _timer
    private var startedAt = 0L
    private var banked = 0L

    init {
        viewModelScope.launch {
            while (true) {
                if (_timer.value.running) _timer.value = Timer(elapsed(), true)
                delay(250)
            }
        }
    }

    private fun elapsed() =
        ((banked + if (_timer.value.running) SystemClock.elapsedRealtime() - startedAt else 0L) / 1000).toInt()

    // Sets ticked in the current workout, by exercise name.
    private val _sets = MutableStateFlow<Map<String, Int>>(emptyMap())
    val sets: StateFlow<Map<String, Int>> = _sets
    fun setDone(exercise: String, count: Int) { _sets.value = _sets.value + (exercise to count) }

    fun startPause() {
        if (_timer.value.running) {
            banked += SystemClock.elapsedRealtime() - startedAt
            _timer.value = Timer((banked / 1000).toInt(), false)
        } else {
            startedAt = SystemClock.elapsedRealtime()
            _timer.value = _timer.value.copy(running = true)
        }
    }

    fun finishWorkout(category: String) {
        val seconds = elapsed()
        if (seconds == 0) return
        banked = 0
        _timer.value = Timer()
        _sets.value = emptyMap()
        viewModelScope.launch { dao.addWorkout(WorkoutLog(date = LocalDate.now().toString(), category = category, seconds = seconds)) }
    }

    fun addHabit(name: String) {
        if (name.isNotBlank()) viewModelScope.launch { dao.addHabit(Habit(name = name.trim())) }
    }
    fun deleteHabit(id: Long) = viewModelScope.launch { dao.deleteHabitLogs(id); dao.deleteHabit(id) }
    fun toggle(h: HabitUi) = viewModelScope.launch {
        val log = HabitLog(h.habit.id, LocalDate.now().toString())
        if (h.doneToday) dao.uncheck(log) else dao.check(log)
    }
    fun addWater(ml: Int) = viewModelScope.launch { dao.addWater(WaterLog(date = LocalDate.now().toString(), ml = ml)) }
    fun undoWater() = viewModelScope.launch { dao.undoWater(LocalDate.now().toString()) }

    fun setBody(weight: String, height: String) {
        body.value = weight to height
        prefs.edit().putString("weight", weight).putString("height", height).apply()
    }
}

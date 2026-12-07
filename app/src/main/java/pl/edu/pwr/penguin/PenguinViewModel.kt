package pl.edu.pwr.penguin

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.combine
import org.json.JSONArray
import org.json.JSONObject
import pl.edu.pwr.penguin.data.*
import pl.edu.pwr.penguin.domain.*
import pl.edu.pwr.penguin.ml.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Clock
import java.util.UUID

enum class Screen { WELCOME, HOME, EDIT, ENTRY, HISTORY, GROUP, SETTINGS, MOTIVATION, SURVEY, GOALS }
data class AnalysisSnapshot(val habitId: String, val date: LocalDate, val result: PhotoAnalysis)

class PenguinViewModel @JvmOverloads constructor(application: Application, private val handle: SavedStateHandle,
    private val clock: Clock = Clock.systemDefaultZone()) : AndroidViewModel(application) {
    private val dao = PenguinDatabase.get(application).habitDao()
    private val files = PhotoFiles(application)
    private val analyzer = OcrAnalyzer()
    private var analysisJob: Job? = null
    private val preferences = LocalSettings(application)
    var settings by mutableStateOf(preferences.read()); private set
    var replanning by mutableStateOf(handle.get<Boolean>("replanning") ?: false); private set
    var motivationOnly by mutableStateOf(handle.get<Boolean>("motivationOnly") ?: false); private set
    var screen by mutableStateOf(runCatching { Screen.valueOf(handle.get<String>("screen") ?: "WELCOME") }.getOrDefault(Screen.WELCOME)); private set
    var habits by mutableStateOf<List<Habit>>(emptyList()); private set
    var loaded by mutableStateOf(false); private set
    var entries by mutableStateOf<List<HabitEntry>>(emptyList()); private set
    var selectedId by mutableStateOf<String?>(handle["selectedId"]); private set
    var error by mutableStateOf<String?>(null); private set
    var message by mutableStateOf<String?>(null); private set
    var busy by mutableStateOf(false); private set
    var capturing by mutableStateOf(handle.get<String>("photoPath") != null); private set
    var analyzing by mutableStateOf(false); private set
    var analysis by mutableStateOf<AnalysisSnapshot?>(null); private set
    var today by mutableStateOf(LocalDate.now(clock)); private set
    val selected: Habit? get() = habits.find { it.id == selectedId }

    init {
        if (handle.get<String>("photoStage") == "analyzing") {
            files.delete(handle["photoPath"]); clearCapture()
            error = "Analiza została przerwana. Dodaj zdjęcie ponownie lub zapisz wynik ręcznie."
        }
        val activePath = handle.get<String>("photoPath")
        // Snapshot names before launching cleanup: a new capture must never be swept
        // merely because the IO dispatcher starts after the user opens the camera.
        val orphanPaths = files.orphanPaths(activePath)
        viewModelScope.launch(Dispatchers.IO) { orphanPaths.forEach(files::delete) }
        viewModelScope.launch {
            while(isActive) {
                delay(30_000)
                refreshDay()
            }
        }
        viewModelScope.launch {
            combine(dao.observeHabits(), dao.observeEntries()) { h, e -> h.map { it.toHabit() } to e.map { it.toEntry() } }
                .collect { (h, e) ->
                    habits = h.map { HabitRules.applyScheduled(it, today) }; entries = e
                    if (screen == Screen.WELCOME && h.isNotEmpty()) go(Screen.HOME)
                    loaded = true
                }
        }
    }
    private fun go(target: Screen) { screen = target; handle["screen"] = target.name }
    private fun refreshDay() {
        val date=LocalDate.now(clock)
        if(date!=today) {today=date;habits=habits.map{HabitRules.applyScheduled(it,date)}}
    }
    fun planDraft(key: String, default: String): String = handle["plan.$key"] ?: default
    fun storePlanDraft(values: Map<String,String>) { values.forEach{(key,value)->handle["plan.$key"]=value} }
    private fun runOperation(block: suspend () -> Unit) {
        if (busy || analyzing || capturing) return
        busy = true; error = null
        viewModelScope.launch {
            try { block() } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { error = "Nie udało się zapisać danych. Spróbuj ponownie." }
            finally { busy = false }
        }
    }
    fun navigate(target: Screen) {
        if (busy || capturing) return
        refreshDay()
        if (target != Screen.ENTRY) { analysisJob?.cancel(); analysis = null }
        error = null; message = null; go(target)
    }
    fun start() = runOperation {
        val all = DayOfWeek.entries.toSet()
        dao.seed(listOf(Habit(name="Czytanie", type=HabitType.READING, goal=5.0, days=all),
            Habit(name="Sen", type=HabitType.SLEEP, goal=6.0, days=all),
            Habit(name="Kroki", type=HabitType.STEPS, goal=4000.0, days=all)).map { it.toRow() })
        go(Screen.HOME)
    }
    fun updateSettings(value: UserSettings) {
        val reminderChanged = settings.reminders != value.reminders || settings.hour != value.hour || settings.minute != value.minute
        settings = value; preferences.save(value)
        if (reminderChanged) Reminders.schedule(getApplication(), value)
    }
    fun onboarding(replan: Boolean = false) {
        handle.keys().filter{it.startsWith("plan.")}.forEach{handle.remove<String>(it)}
        replanning = replan; handle["replanning"] = replan; motivationOnly = false; handle["motivationOnly"] = false; navigate(Screen.MOTIVATION)
    }
    fun editMotivation() { motivationOnly = true; handle["motivationOnly"] = true; navigate(Screen.MOTIVATION) }
    fun chooseMotivation(value: String) {
        updateSettings(settings.copy(motivation=value))
        navigate(if (motivationOnly) Screen.SETTINGS else Screen.SURVEY)
    }
    fun cancelOnboarding() = navigate(if (replanning || motivationOnly || habits.isNotEmpty()) Screen.SETTINGS else Screen.WELCOME)
    fun applyPlan(goals: Map<HabitType, Double>) {
        refreshDay()
        if (goals.isEmpty() || goals.any { (type, goal) -> !HabitRules.isValid(type.label, type, goal, DayOfWeek.entries.toSet()) || (type != HabitType.SLEEP && goal % 1.0 != 0.0) }) {
            error = "Wybierz nawyk i podaj poprawne cele. Sen: od 6 do 24 godzin."; return
        }
        runOperation {
            val updates = mutableListOf<HabitRow>(); val additions = mutableListOf<HabitRow>()
            goals.forEach { (type, goal) ->
                val old = habits.filter { !it.archived && it.type == type }
                if (old.isEmpty()) additions += Habit(name=type.label, type=type, goal=goal, days=DayOfWeek.entries.toSet()).toRow()
                else old.forEach { updates += it.copy(nextGoal=goal, nextDays=it.days, effectiveDate=HabitRules.nextMonday(today)).toRow() }
            }
            dao.applyPlan(updates, additions)
            go(Screen.HOME); message = if (updates.isEmpty()) "Twój plan jest gotowy." else "Nowe cele od poniedziałku. Historia pozostaje bez zmian."
        }
    }
    fun edit(id: String?) { if (busy || capturing || analyzing) return; selectedId = id; handle["selectedId"] = id; navigate(Screen.EDIT) }
    fun entry(id: String) { if (busy || capturing || analyzing) return; analysis = null; selectedId = id; handle["selectedId"] = id; navigate(Screen.ENTRY) }
    fun saveHabit(name: String, type: HabitType, text: String, days: Set<DayOfWeek>) {
        refreshDay()
        val goal = text.replace(',', '.').toDoubleOrNull()
        if (goal == null || !HabitRules.isValid(name, type, goal, days) || (type != HabitType.SLEEP && goal % 1.0 != 0.0)) {
            error = "Wpisz nazwę, poprawny cel (sen: 6–24 h) i wybierz co najmniej jeden dzień."; return
        }
        val old = selected
        runOperation {
            if (old == null) dao.insertHabit(Habit(name=name.trim(), type=type, goal=goal, days=days).toRow())
            else dao.updateHabit(old.copy(name=name.trim(), nextGoal=goal, nextDays=days, effectiveDate=HabitRules.nextMonday(today)).toRow())
            go(Screen.HOME); message = if (old == null) "Dodano nawyk." else "Nowy cel i dni zaczną obowiązywać w poniedziałek."
        }
    }
    fun archive(id: String) {
        val habit = habits.find { it.id == id } ?: return
        runOperation { dao.updateHabit(habit.copy(archived=true).toRow()); message = "Nawyk zarchiwizowany; historia pozostaje dostępna." }
    }
    private fun validEntry(text: String): Pair<Habit, Double>? {
        refreshDay()
        val habit = selected ?: return null
        val amount = HabitRules.parseAmount(habit.type,text)
        if (amount == null || !HabitRules.validAmount(habit.type, amount) || (habit.type != HabitType.SLEEP && amount % 1.0 != 0.0)) {
            error = "Podaj poprawny wynik. Strony i kroki wpisz w całości; sen od 0 do 24 godzin."; return null
        }
        if (habit.archived || today.dayOfWeek !in habit.days) { error = "Ten nawyk nie jest zaplanowany na dziś."; return null }
        if (entries.any { it.habitId == habit.id && it.date == today }) { error = "Dzisiejszy wynik został już zapisany."; return null }
        return habit to amount
    }
    fun preparePhoto(text: String): Uri? {
        if (busy || capturing || analyzing) return null
        val (habit, _) = validEntry(if(selected?.type==HabitType.READING) text else "0") ?: return null
        analysis = null; error = null
        return try {
            val file = files.create()
            handle["photoPath"] = file.absolutePath; handle["photoHabit"] = habit.id; handle["photoDate"] = today.toString()
            handle["photoStage"] = "capture"
            capturing = true
            FileProvider.getUriForFile(getApplication(), "${getApplication<Application>().packageName}.fileprovider", file)
        } catch (_: Exception) { cancelPhoto("Nie udało się przygotować zdjęcia. Spróbuj ponownie."); null }
    }
    fun cancelPhoto(reason: String = "Nie wybrano zdjęcia. Możesz spróbować ponownie lub zapisać wynik ręcznie.") {
        files.delete(handle["photoPath"]); clearCapture(); error = reason
    }
    private fun clearCapture() { handle.remove<String>("photoPath"); handle.remove<String>("photoHabit"); handle.remove<String>("photoDate"); handle.remove<String>("photoStage"); capturing = false }
    fun onCameraResult(success: Boolean) { if (success) processPhoto(null) else cancelPhoto() }
    fun onGalleryResult(uri: Uri?) { if (uri != null) processPhoto(uri) else cancelPhoto() }
    private fun processPhoto(gallery: Uri?) {
        val path = handle.get<String>("photoPath") ?: return
        val file = files.owned(path) ?: run { cancelPhoto(); return }
        val habitId = handle.get<String>("photoHabit") ?: run { cancelPhoto(); return }
        val date = runCatching { LocalDate.parse(handle.get<String>("photoDate")) }.getOrNull() ?: run { cancelPhoto(); return }
        if (analyzing) return
        analyzing = true; capturing = false; error = null
        handle["photoStage"] = "analyzing"
        analysisJob = viewModelScope.launch {
            try {
                if (gallery != null) files.copyFrom(gallery, file)
                val type=habits.find {it.id==habitId}?.type ?: return@launch
                val result = analyzer.analyze(file,type)
                refreshDay()
                if (screen == Screen.ENTRY && selectedId == habitId && today == date) analysis = AnalysisSnapshot(habitId, date, result)
                else error = "Dzień lub nawyk się zmienił. Dodaj nowe zdjęcie."
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) {
                if (screen == Screen.ENTRY && selectedId == habitId) analysis = AnalysisSnapshot(habitId, date, PhotoAnalysis(PhotoDecision.ERROR, problem="Nie udało się odczytać zdjęcia. Wybierz inny plik lub zapisz wynik ręcznie.",model=OcrPolicy.MODEL,policy=OcrPolicy.VERSION,engine="OCR"))
            } finally {
                files.delete(path)
                runCatching { getApplication<Application>().revokeUriPermission(FileProvider.getUriForFile(getApplication(), "${getApplication<Application>().packageName}.fileprovider", file), android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
                clearCapture(); analyzing = false
            }
        }
    }
    fun saveEntry(text: String, manual: Boolean = true, dateConfirmed: Boolean = false) {
        val (habit, amount) = validEntry(text) ?: return
        val entryDate = today
        val snapshot = analysis?.takeIf { it.habitId == habit.id && it.date == today }
        val ocr=snapshot?.result
        if (!manual && (ocr?.engine!="OCR" || ocr.decision!=PhotoDecision.POSITIVE)) {
            error = "Najpierw odczytaj nowe zdjęcie albo zapisz wynik ręcznie."; return
        }
        if (!manual && habit.type!=HabitType.READING && (!dateConfirmed || !OcrPolicy.matches(ocr!!.candidates,amount))) {
            error = "Wybierz odczytany wynik i potwierdź, że podsumowanie dotyczy dzisiaj. Inny wynik możesz zapisać ręcznie."; return
        }
        val detected = !manual
        val id = UUID.randomUUID().toString()
        val row = EntryRow(id, habit.id, entryDate.toString(), amount, HabitRules.points(habit.type, amount, habit.goal),
            when { detected && habit.type==HabitType.READING -> "OCR · wykryto tekst; liczba stron zadeklarowana"; detected -> "OCR · odczyt potwierdzony przez Ciebie"; habit.type == HabitType.READING -> "Wpis ręczny · bez weryfikacji zdjęciem"; else -> "Wpis ręczny" },
            when { detected && habit.type==HabitType.READING -> "OCR_TEXT_DETECTED"; detected -> "OCR_USER_CONFIRMED"; habit.type == HabitType.READING -> "MANUAL_UNVERIFIED"; else -> "MANUAL" },
            "LOCAL_ONLY", habit.name, habit.type.unit)
        val evidence = snapshot?.result?.let { result ->
            val json = JSONArray().apply {
                if(result.engine=="OCR") {
                    // Keep a compact audit summary, never the full page or health-screen text.
                    put(JSONObject().put("engine","OCR").put("characters",result.recognizedText.length)
                        .put("candidates",JSONArray().apply {result.candidates.forEach {put(it.amount)}})
                        .put("usedOcr",detected).put("dateConfirmed",detected && dateConfirmed))
                }else result.labels.forEach { label -> put(JSONObject().put("text", label.text).put("confidence", label.confidence.toDouble()).put("index", label.index)) }
            }
            PhotoEvidenceRow(id, result.decision.name, json.toString(), result.elapsedMs, result.model, result.policy)
        }
        runOperation {
            val saved = dao.saveEntry(row, PendingOperation(UUID.randomUUID().toString(), id), evidence)
            if (!saved) { error = "Dzisiejszy wynik został już zapisany."; return@runOperation }
            analysis = null; go(Screen.HOME)
            message = "Zapisano na tym urządzeniu."
        }
    }
}

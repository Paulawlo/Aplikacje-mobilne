package pl.edu.pwr.penguin

import android.os.Bundle
import android.content.ActivityNotFoundException
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.edu.pwr.penguin.domain.*
import java.time.DayOfWeek

@Composable
fun EditHabit(vm: PenguinViewModel) {
    val old = vm.selected
    var name by rememberSaveable(old?.id) { mutableStateOf(old?.name ?: "") }
    var typeName by rememberSaveable(old?.id) { mutableStateOf(old?.type?.name ?: HabitType.READING.name) }
    val type = HabitType.valueOf(typeName)
    var goal by rememberSaveable(old?.id) { mutableStateOf((old?.nextGoal ?: old?.goal)?.toString() ?: "") }
    var selectedDays by rememberSaveable(old?.id) { mutableStateOf((old?.nextDays ?: old?.days ?: DayOfWeek.entries.toSet()).map { it.value }) }
    BackLink { vm.navigate(Screen.HOME) }
    PageHeading(if (old == null) "Nowy nawyk" else "Edytuj nawyk", "Cel, który pasuje do Twojego dnia.", habitIcon(type))
    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nazwa") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    Text("Rodzaj: ${type.label} (${type.unit})")
    if (old == null) Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) { HabitType.entries.forEach { t ->
        FilterChip(selected=type==t, onClick={typeName=t.name;if(name.isBlank() || HabitType.entries.any {it.label==name}) name=t.label}, label={Text(t.label)})
    } }
    OutlinedTextField(value = goal, onValueChange = { goal = it }, label = { Text("Cel: ${type.unit}") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    Text("Dni tygodnia")
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp)) { DayOfWeek.entries.forEach { day ->
        val checked=day.value in selectedDays
        Surface(onClick={selectedDays=if(checked) selectedDays-day.value else selectedDays+day.value},shape=RoundedCornerShape(10.dp),color=if(checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,modifier=Modifier.weight(1f).heightIn(min=48.dp)) {
            Box(contentAlignment=Alignment.Center) {Text(dayNames[day.value-1],style=MaterialTheme.typography.labelMedium,color=if(checked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)}
        }
    } }
    if(old!=null) Notice("Nowy cel i dni zaczną działać od następnego poniedziałku. Historia pozostaje bez zmian.")
    PrimaryAction("Zapisz nawyk",!vm.busy) {vm.saveHabit(name,type,goal,selectedDays.map(DayOfWeek::of).toSet())}
}

@Composable
fun EntryScreen(vm: PenguinViewModel, onCamera: (String) -> Unit, onGallery: (String) -> Unit) {
    val habit = vm.selected ?: return
    val existing = vm.entries.find { it.habitId == habit.id && it.date == vm.today }
    if (existing != null) {
        Text("Dzisiejszy wynik", style=MaterialTheme.typography.headlineMedium)
        Text("${existing.amount} ${habit.type.unit} · ${existing.points} pkt")
        Notice(existing.source)
        Text("Wynik został już zapisany. Jeden nawyk ma jeden wpis dziennie.")
        TextButton(onClick={ vm.navigate(Screen.HOME) }) { Text("Wróć do nawyków") }
        return
    }
    var amount by rememberSaveable(habit.id) { mutableStateOf("") }
    val locked = vm.busy || vm.analyzing || vm.capturing
    TextButton(onClick={ vm.navigate(Screen.HOME) }, enabled=!vm.busy && !vm.capturing) { Text("← Twoje nawyki") }
    PageHeading("Dodaj wynik",habit.name,habitIcon(habit.type))
    Text("Dzisiejszy cel: ${habit.goal} ${habit.type.unit}")
    OutlinedTextField(value=amount, onValueChange={ amount=it }, label={ Text("Wynik: ${habit.type.unit}") }, singleLine=true,
        enabled=!locked, keyboardOptions=KeyboardOptions(keyboardType=if(habit.type==HabitType.SLEEP) KeyboardType.Decimal else KeyboardType.Number), modifier=Modifier.fillMaxWidth())
    if (habit.type == HabitType.READING) {
        Notice("Zdjęcie pomaga wykryć papier. Nie potwierdza przeczytania książki ani liczby stron — tę podajesz samodzielnie.")
        Text("Ujmij stronę z bliska, zadbaj o światło i przytrzymaj aparat nieruchomo.", style=MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick={ onCamera(amount) }, enabled=!locked, modifier=Modifier.weight(1f)) { Text(if(vm.analysis==null) "Zrób zdjęcie" else "Zrób ponownie") }
            OutlinedButton(onClick={ onGallery(amount) }, enabled=!locked, modifier=Modifier.weight(1f)) { Text("Galeria") }
        }
        if (vm.analyzing) {
            LinearProgressIndicator(modifier=Modifier.fillMaxWidth())
            Text("Analizuję zdjęcie na urządzeniu…")
        }
        if (vm.capturing) {
            TextButton(onClick={ vm.cancelPhoto() }) { Text("Anuluj oczekiwanie na zdjęcie") }
        }
        vm.analysis?.result?.let { result ->
            val title = when(result.decision) {
                PhotoDecision.POSITIVE -> "Wykryto papier"
                PhotoDecision.NEGATIVE -> "Nie wykryto papieru"
                PhotoDecision.UNCERTAIN -> "Nie mam pewności"
                PhotoDecision.ERROR -> "Nie udało się przeanalizować zdjęcia"
            }
            val detail = when(result.decision) {
                PhotoDecision.POSITIVE -> "Możesz zapisać zadeklarowaną liczbę stron. Wykrycie papieru nie jest dowodem czytania."
                PhotoDecision.NEGATIVE -> "Na tym zdjęciu model rozpoznał inne obiekty. To nie oznacza, że nie czytałaś lub nie czytałeś."
                PhotoDecision.UNCERTAIN -> "Spróbuj zbliżyć aparat do strony, poprawić światło i usunąć inne przedmioty z kadru."
                PhotoDecision.ERROR -> result.problem ?: "Spróbuj ponownie albo zapisz wynik ręcznie."
            }
            Card(colors=CardDefaults.cardColors(containerColor=if(result.decision==PhotoDecision.ERROR) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    Text(title, fontWeight=FontWeight.Bold); Text(detail)
                }
            }
            if (result.decision == PhotoDecision.POSITIVE) {
                Button(onClick={ vm.saveEntry(amount, manual=false) }, enabled=!locked, modifier=Modifier.fillMaxWidth()) { Text("Zapisz wynik z analizą zdjęcia") }
            }
        }
        OutlinedButton(onClick={ vm.saveEntry(amount, manual=true) }, enabled=!locked, modifier=Modifier.fillMaxWidth()) { Text("Zapisz ręcznie bez weryfikacji zdjęciem") }
        Text("Punkty obliczymy z podanej liczby stron. W historii będzie widoczny sposób zapisu.", style=MaterialTheme.typography.bodySmall)
        Text("Zdjęcie jest analizowane lokalnie i usuwane po analizie. Oryginał w galerii pozostaje bez zmian.", style=MaterialTheme.typography.bodySmall)
    } else {
        Notice(if(habit.type==HabitType.SLEEP) "Wpis ręczny. Mniej niż 5 godzin snu daje 0 punktów." else "Podaj liczbę kroków. Ten nawyk zapisujesz ręcznie, bez analizy zdjęcia.")
        Button(onClick={ vm.saveEntry(amount) }, enabled=!locked, modifier=Modifier.fillMaxWidth()) { Text("Zapisz wynik") }
    }
}


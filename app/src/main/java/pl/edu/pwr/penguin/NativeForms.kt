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

@OptIn(ExperimentalLayoutApi::class)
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
    if (old == null) FlowRow(horizontalArrangement=Arrangement.spacedBy(4.dp)) { HabitType.entries.forEach { t ->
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


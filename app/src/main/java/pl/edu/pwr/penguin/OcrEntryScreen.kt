package pl.edu.pwr.penguin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pl.edu.pwr.penguin.domain.*
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun EntryScreen(vm:PenguinViewModel,onCamera:(String)->Unit,onGallery:(String)->Unit) {
    val habit=vm.selected ?: return
    val existing=vm.entries.find {it.habitId==habit.id && it.date==vm.today}
    if(existing!=null) {
        PageHeading("Dzisiejszy wynik",habit.name,habitIcon(habit.type))
        Text("${number(existing.amount)} ${habit.type.unit} · ${number(existing.points)} pkt",style=MaterialTheme.typography.titleLarge)
        Notice(existing.source)
        Text("Wynik został już zapisany. Jeden nawyk ma jeden wpis dziennie.")
        TextButton(onClick={vm.navigate(Screen.HOME)}) {Text("Wróć do nawyków")}
        return
    }
    var amount by rememberSaveable(habit.id) {mutableStateOf("")}
    var confirmedDay by rememberSaveable(habit.id,vm.analysis) {mutableStateOf(false)}
    var showText by rememberSaveable(habit.id,vm.analysis) {mutableStateOf(false)}
    val reading=habit.type==HabitType.READING
    val result=vm.analysis?.result
    val locked=vm.busy || vm.analyzing || vm.capturing
    TextButton(onClick={vm.navigate(Screen.HOME)},enabled=!vm.busy && !vm.capturing) {Text("← Twoje nawyki")}
    PageHeading("Dodaj wynik",habit.name,habitIcon(habit.type))
    Text("Dzisiejszy cel: ${number(habit.goal)} ${habit.type.unit}",style=MaterialTheme.typography.titleMedium)
    OutlinedTextField(value=amount,onValueChange={amount=it;confirmedDay=false},label={Text(if(habit.type==HabitType.SLEEP) "Sen: np. 6:30 lub 6,5" else "Wynik: ${habit.type.unit}")},singleLine=true,
        enabled=!locked,keyboardOptions=KeyboardOptions(keyboardType=if(habit.type==HabitType.SLEEP) KeyboardType.Ascii else KeyboardType.Number),modifier=Modifier.fillMaxWidth())
    if(reading) Notice("Podaj liczbę stron, a potem dodaj zdjęcie. Odczyt tekstu nie potwierdza przeczytania książki ani liczby stron.")
    else Notice(if(habit.type==HabitType.SLEEP) "Wpisz czas snu lub odczytaj podsumowanie ze zdjęcia. 6 godz. 30 min to 6,5 godziny." else "Wpisz kroki lub odczytaj podsumowanie ze zdjęcia. Wybierzesz odczytaną liczbę przed zapisem.")
    RaisedPanel {
        Text(if(result==null) "Odczytaj zdjęcie" else "Odczyt zdjęcia",style=MaterialTheme.typography.titleMedium)
        Text(if(reading) "Zbliż kadr do tekstu i zadbaj o ostrość." else "Dodaj czytelne podsumowanie z podpisem wyniku. Format aplikacji może wpływać na odczyt.",style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick={onCamera(amount)},enabled=!locked,modifier=Modifier.weight(1f)) {Text("Aparat")}
            OutlinedButton(onClick={onGallery(amount)},enabled=!locked,modifier=Modifier.weight(1f)) {Text("Galeria")}
        }
        if(vm.analyzing) {LinearProgressIndicator(Modifier.fillMaxWidth());Text("Odczytuję tekst na urządzeniu…")}
        if(vm.capturing) TextButton(onClick={vm.cancelPhoto()}) {Text("Anuluj oczekiwanie na zdjęcie")}
        result?.let {r ->
            val title=when(r.decision) {
                PhotoDecision.POSITIVE -> if(reading) "Tekst został odczytany" else if(r.candidates.size>1) "Wybierz właściwy wynik" else "Znaleziono wynik"
                PhotoDecision.NEGATIVE -> "Nie udało się rozpoznać tekstu"
                PhotoDecision.UNCERTAIN -> if(reading) "Za mało czytelnego tekstu" else "Tekst odczytany, wynik niejasny"
                PhotoDecision.ERROR -> "Nie udało się odczytać zdjęcia"
            }
            Text(title,style=MaterialTheme.typography.titleMedium,color=if(r.decision==PhotoDecision.ERROR) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            Text(when(r.decision) {
                PhotoDecision.POSITIVE -> if(reading) "Możesz zapisać zadeklarowaną liczbę stron. Sam tekst nie dowodzi wykonania nawyku." else "Sprawdź liczbę i dzień. Odczyt nie potwierdza daty ani autentyczności podsumowania."
                PhotoDecision.NEGATIVE,PhotoDecision.UNCERTAIN -> "Przytnij zdjęcie do podsumowania, popraw światło lub wybierz wyraźniejszy obraz. Możesz też zapisać wynik ręcznie."
                PhotoDecision.ERROR -> r.problem ?: "Spróbuj ponownie albo zapisz wynik ręcznie."
            },style=MaterialTheme.typography.bodyMedium)
            if(!reading) r.candidates.forEach {candidate ->
                val selected=HabitRules.parseAmount(habit.type,amount)?.let {OcrPolicy.matches(listOf(candidate),it)} ?: false
                OutlinedButton(onClick={
                    val minute=(candidate.amount*60).roundToInt()
                    amount=if(habit.type==HabitType.SLEEP && abs(candidate.amount*60-minute)<0.00001) "%d:%02d".format(minute/60,minute%60) else number(candidate.amount)
                    confirmedDay=false
                },enabled=!locked,modifier=Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth()) {
                        Text((if(selected) "✓ " else "Użyj: ")+candidate.label,fontWeight=FontWeight.Bold)
                        Text(candidate.context,style=MaterialTheme.typography.bodySmall,maxLines=2,overflow=TextOverflow.Ellipsis)
                    }
                }
            }
            if(r.recognizedText.isNotBlank()) {
                TextButton(onClick={showText=!showText}) {Text(if(showText) "Ukryj rozpoznany tekst" else "Pokaż rozpoznany tekst")}
                if(showText) SelectionContainer {Text(r.recognizedText,style=MaterialTheme.typography.bodySmall,modifier=Modifier.fillMaxWidth().heightIn(max=220.dp).verticalScroll(rememberScrollState()).padding(8.dp))}
            }
            if(r.decision==PhotoDecision.POSITIVE) {
                if(!reading) Row(verticalAlignment=Alignment.CenterVertically) {
                    Checkbox(checked=confirmedDay,onCheckedChange={confirmedDay=it},enabled=!locked)
                    Text("Potwierdzam, że podsumowanie dotyczy dzisiaj.",modifier=Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium)
                }
                val matches=HabitRules.parseAmount(habit.type,amount)?.let {OcrPolicy.matches(r.candidates,it)} ?: false
                PrimaryAction("Zapisz wynik z OCR",!locked && (reading || (confirmedDay && matches))) {vm.saveEntry(amount,manual=false,dateConfirmed=confirmedDay)}
                if(!reading && !matches) Text("Wybierz odczytaną liczbę powyżej. Własną wartość zapiszesz ręcznie.",style=MaterialTheme.typography.bodySmall)
            }
        }
    }
    OutlinedButton(onClick={vm.saveEntry(amount,manual=true)},enabled=!locked,modifier=Modifier.fillMaxWidth()) {Text("Zapisz ręcznie bez OCR")}
    if(habit.type==HabitType.SLEEP) Text("Mniej niż 5 godzin snu daje 0 punktów.",style=MaterialTheme.typography.bodySmall)
    Text("Zdjęcie analizujemy lokalnie. Kopia zdjęcia i pełny odczytany tekst nie trafiają do historii; oryginał w galerii zostaje.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
}

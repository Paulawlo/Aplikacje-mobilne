package pl.edu.pwr.penguin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pl.edu.pwr.penguin.domain.HabitType

@Composable fun Motivation(vm:PenguinViewModel){
    var choice by rememberSaveable{mutableStateOf(if(vm.motivationOnly) vm.settings.motivation else vm.planDraft("motivation",if(vm.replanning) vm.settings.motivation else ""))}
    SideEffect{if(!vm.motivationOnly) vm.storePlanDraft(mapOf("motivation" to choice))}
    BackLink(vm::cancelOnboarding)
    SectionTitle("PO TWOJEMU")
    PageHeading("Co pomaga Ci wrócić?","Kiedy trudniej Ci utrzymać nawyk, co bardziej pomaga Ci wrócić?")
    Spacer(Modifier.height(4.dp))
    listOf(Triple("support","Spokojne wsparcie","I mały następny krok."),Triple("direct","Konkretny cel","I jasna informacja, co się stanie.")).forEach{(id,title,detail)->
        Surface(onClick={choice=id},shape=RoundedCornerShape(15.dp),color=if(choice==id) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,border=BorderStroke(if(choice==id) 2.dp else 1.dp,if(choice==id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),shadowElevation=if(choice==id) 3.dp else 1.dp){
            Row(Modifier.fillMaxWidth().padding(18.dp),horizontalArrangement=Arrangement.spacedBy(14.dp),verticalAlignment=Alignment.CenterVertically){
                IconTile(if(id=="support") "heart" else "target")
                Column(Modifier.weight(1f)){Text(title,style=MaterialTheme.typography.titleMedium);Text(detail,style=MaterialTheme.typography.bodyMedium,modifier=Modifier.padding(top=4.dp))}
                RadioButton(selected=choice==id,onClick=null)
            }
        }
    }
    Text("Dopasujemy sposób pisania, a zasady pozostaną te same. Wybór możesz zmienić w ustawieniach.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    PrimaryAction(if(vm.motivationOnly) "Zapisz wybór" else "Dalej",choice.isNotEmpty()){vm.chooseMotivation(choice)}
}

@Composable fun PlanScreen(vm:PenguinViewModel){
    // Both steps stay in one composition so Back preserves the survey and edited goals.
    var sleep by rememberSaveable{mutableStateOf(vm.planDraft("sleep","6"))}
    var steps by rememberSaveable{mutableStateOf(vm.planDraft("steps","4000"))}
    var reading by rememberSaveable{mutableStateOf(vm.planDraft("reading","5"))}
    var sleepKnown by rememberSaveable{mutableStateOf(vm.planDraft("sleepKnown","Nie wiem"))}
    var stepsKnown by rememberSaveable{mutableStateOf(vm.planDraft("stepsKnown","Nie wiem"))}
    var readingKnown by rememberSaveable{mutableStateOf(vm.planDraft("readingKnown","Rzadziej niż raz w tygodniu"))}
    var selected by rememberSaveable{mutableStateOf(vm.planDraft("selected",HabitType.entries.joinToString(","){it.name}).split(',').filter{it.isNotBlank()})}
    SideEffect{vm.storePlanDraft(mapOf("sleep" to sleep,"steps" to steps,"reading" to reading,
        "sleepKnown" to sleepKnown,"stepsKnown" to stepsKnown,"readingKnown" to readingKnown,"selected" to selected.joinToString(",")))}
    BackLink{if(vm.screen==Screen.GOALS) vm.navigate(Screen.SURVEY) else vm.navigate(Screen.MOTIVATION)}
    SectionTitle(if(vm.screen==Screen.SURVEY) "KROK 1 Z 2 · PUNKT WYJŚCIA" else "KROK 2 Z 2 · TWÓJ PLAN")
    if(vm.screen==Screen.SURVEY){
        PageHeading("Jak jest teraz?","Nie musisz znać dokładnych liczb. Wybierz to, co jest najbliższe Twojej codzienności.")
        SurveyChoice("moon","Sen","Ile godzin średnio śpisz?",sleepKnown,listOf("Nie wiem","Mniej niż 6","6–7 godzin","8 lub więcej")){sleepKnown=it;sleep=if(it=="8 lub więcej") "8" else if(it=="6–7 godzin") "7" else "6"}
        SurveyChoice("steps","Ruch","Ile kroków robisz dziennie?",stepsKnown,listOf("Nie wiem","Mniej niż 4000","4000–6000","6000–8000","Ponad 8000")){stepsKnown=it;steps=when(it){"4000–6000"->"6000";"6000–8000"->"8000";"Ponad 8000"->"10000";else->"4000"}}
        SurveyChoice("book","Czytanie","Jak często czytasz?",readingKnown,listOf("Rzadziej niż raz w tygodniu","Kilka razy w tygodniu","Codziennie")){readingKnown=it;reading=if(it=="Codziennie") "15" else if(it=="Kilka razy w tygodniu") "10" else "5"}
        PrimaryAction("Zobacz propozycje"){vm.navigate(Screen.GOALS)}
    }else{
        PageHeading("Zacznij w swoim tempie","To propozycje na początek. Możesz zmienić liczby i wybrać nawyki.")
        HabitType.entries.forEach{type->
            RaisedPanel{
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    IconTile(habitIcon(type),habitColor(type),true);Text(type.label,style=MaterialTheme.typography.titleMedium,modifier=Modifier.weight(1f))
                    Checkbox(checked=type.name in selected,onCheckedChange={checked->selected=if(checked) selected+type.name else selected-type.name},modifier=Modifier.semantics{contentDescription="Uwzględnij ${type.label}"})
                }
                val value=when(type){HabitType.READING->reading;HabitType.SLEEP->sleep;HabitType.STEPS->steps}
                OutlinedTextField(value=value,onValueChange={when(type){HabitType.READING->reading=it;HabitType.SLEEP->sleep=it;HabitType.STEPS->steps=it}},label={Text("Cel dzienny · ${type.unit}")},singleLine=true,enabled=type.name in selected,keyboardOptions=KeyboardOptions(keyboardType=if(type==HabitType.SLEEP) KeyboardType.Decimal else KeyboardType.Number),modifier=Modifier.fillMaxWidth())
            }
        }
        if(vm.replanning) Notice("Dotychczasowe wpisy zostają. Nowe cele istniejących nawyków zaczną działać od następnego poniedziałku; nowe nawyki od dziś.")
        else Text("Na początek planujemy te nawyki codziennie. Dni możesz później zmienić w edycji.",style=MaterialTheme.typography.bodySmall)
        PrimaryAction("Zapisz mój plan",!vm.busy && selected.isNotEmpty()){
            vm.applyPlan(selected.associate{name->val type=HabitType.valueOf(name);type to (when(type){HabitType.READING->reading;HabitType.SLEEP->sleep;HabitType.STEPS->steps}.replace(',','.').toDoubleOrNull() ?: Double.NaN)})
        }
    }
}

@Composable private fun SurveyChoice(icon:String,title:String,question:String,value:String,options:List<String>,onChoice:(String)->Unit){
    var expanded by remember{mutableStateOf(false)}
    RaisedPanel{
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){IconTile(icon,when(icon){"moon"->Amber;"steps"->Green;else->Rose});Column{Text(title,style=MaterialTheme.typography.titleMedium);Text(question,style=MaterialTheme.typography.bodyMedium)}}
        Box{OutlinedButton(onClick={expanded=true},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(10.dp)){Text(value,modifier=Modifier.weight(1f));AppIcon("arrow",Modifier.size(18.dp))};DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}){options.forEach{option->DropdownMenuItem(text={Text(option)},onClick={onChoice(option);expanded=false})}}}
    }
}

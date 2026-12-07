package pl.edu.pwr.penguin

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.Context
import android.content.res.Configuration
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.*
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.edu.pwr.penguin.domain.*
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity:ComponentActivity(){
override fun attachBaseContext(newBase:Context){
    val config=Configuration(newBase.resources.configuration).apply{setLocale(Locale.forLanguageTag("pl"))}
    super.attachBaseContext(newBase.createConfigurationContext(config))
}
override fun onNewIntent(intent:Intent){super.onNewIntent(intent);setIntent(intent);GroupLinks.receive(this,intent.data)}
override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);GroupLinks.receive(this,intent.data);setContent{
    val vm:PenguinViewModel=viewModel()
    LaunchedEffect(GroupLinks.pendingCode){if(GroupLinks.pendingCode.isNotBlank())vm.navigate(Screen.GROUP)}
    PenguinTheme(vm.settings.dark){
        val background=MaterialTheme.colorScheme.background
        SideEffect{
            @Suppress("DEPRECATION")
            window.statusBarColor=background.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor=background.toArgb()
            WindowCompat.getInsetsController(window,window.decorView).apply{isAppearanceLightStatusBars=!vm.settings.dark;isAppearanceLightNavigationBars=!vm.settings.dark}
        }
        PenguinApp(vm)
    }
}}}
val dayNames=listOf("Pn","Wt","Śr","Cz","Pt","Sb","Nd")
private val mainScreens=setOf(Screen.HOME,Screen.HISTORY,Screen.GROUP,Screen.SETTINGS)
private val onboardingScreens=setOf(Screen.MOTIVATION,Screen.SURVEY,Screen.GOALS)
fun number(value:Double)=if(value%1.0==0.0) value.toLong().toString() else value.toString().replace('.',',')
fun habitIcon(type:HabitType)=when(type){HabitType.READING->"book";HabitType.SLEEP->"moon";HabitType.STEPS->"steps"}
fun habitColor(type:HabitType)=when(type){HabitType.READING->Rose;HabitType.SLEEP->Amber;HabitType.STEPS->Green}

@Composable private fun PenguinApp(vm:PenguinViewModel){
    if(!vm.loaded){Surface(color=MaterialTheme.colorScheme.background){Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){CircularProgressIndicator()}};return}
    val scroll=rememberScrollState()
    LaunchedEffect(vm.screen,vm.selectedId){scroll.scrollTo(0)}
    val camera=rememberLauncherForActivityResult(ActivityResultContracts.TakePicture(),vm::onCameraResult)
    val gallery=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument(),vm::onGalleryResult)
    BackHandler(enabled=vm.screen !in setOf(Screen.WELCOME,Screen.HOME) && !vm.busy && !vm.capturing){
        when(vm.screen){Screen.GOALS->vm.navigate(Screen.SURVEY);Screen.SURVEY->vm.navigate(Screen.MOTIVATION);Screen.MOTIVATION->vm.cancelOnboarding();else->vm.navigate(Screen.HOME)}
    }
    Scaffold(containerColor=MaterialTheme.colorScheme.background,topBar={
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start=22.dp,end=12.dp),verticalAlignment=Alignment.CenterVertically){
            Text("PINGWINEK",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary)
            Spacer(Modifier.weight(1f));if(LocalConfiguration.current.fontScale<=1.3f) Text("Na tym urządzeniu",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            IconButton(onClick={vm.updateSettings(vm.settings.copy(dark=!vm.settings.dark))},modifier=Modifier.semantics{contentDescription=if(vm.settings.dark) "Włącz dzień" else "Włącz noc"}){AppIcon(if(vm.settings.dark) "sun" else "moon")}
        }
    },bottomBar={if(vm.screen in mainScreens){Surface(shadowElevation=8.dp,color=MaterialTheme.colorScheme.surface){
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal=8.dp,vertical=5.dp)){
            listOf(Triple(Screen.HOME,"Nawyki","home"),Triple(Screen.HISTORY,"Historia","history"),Triple(Screen.GROUP,"Grupa","group"),Triple(Screen.SETTINGS,"Ustawienia","settings")).forEach{(screen,label,icon)->
                val active=vm.screen==screen
                Column(Modifier.weight(1f).clickable{vm.navigate(screen)}.padding(vertical=6.dp),horizontalAlignment=Alignment.CenterHorizontally){
                    Box(Modifier.size(46.dp,30.dp).background(if(active) MaterialTheme.colorScheme.primary else Color.Transparent,RoundedCornerShape(9.dp)),contentAlignment=Alignment.Center){AppIcon(icon,Modifier.size(20.dp),if(active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)}
                    Text(label,style=MaterialTheme.typography.labelMedium,color=if(active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(top=4.dp))
                }
            }
        }
    }}}){padding->
        Column(Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(scroll).padding(horizontal=22.dp,vertical=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            when(vm.screen){
                Screen.WELCOME->Welcome(vm)
                Screen.HOME->Home(vm)
                Screen.EDIT->EditHabit(vm)
                Screen.ENTRY->EntryScreen(vm,onCamera={amount->vm.preparePhoto(amount)?.let{uri->try{camera.launch(uri)}catch(_:ActivityNotFoundException){vm.cancelPhoto("Brak aplikacji aparatu. Wybierz galerię.")}catch(_:Exception){vm.cancelPhoto("Nie udało się otworzyć aparatu.")}}},onGallery={amount->if(vm.preparePhoto(amount)!=null){try{gallery.launch(arrayOf("image/*"))}catch(_:Exception){vm.cancelPhoto("Nie udało się otworzyć galerii.")}}})
                Screen.HISTORY->History(vm)
                Screen.GROUP->GroupsScreen()
                Screen.SETTINGS->SettingsScreen(vm)
                Screen.MOTIVATION->Motivation(vm)
                Screen.SURVEY,Screen.GOALS->PlanScreen(vm)
            }
            vm.error?.let{Text(it,color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodyMedium)}
            if(vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
        }
    }
}
@Composable fun PageHeading(title:String,subtitle:String,icon:String?=null){Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){if(icon!=null) IconTile(icon,filled=true);Column{Text(title,style=MaterialTheme.typography.headlineMedium);Text(subtitle,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(top=4.dp))}}}
@Composable fun Notice(text:String){Text(text,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant,RoundedCornerShape(12.dp)).padding(14.dp))}
@Composable fun BackLink(action:()->Unit){TextButton(onClick=action,contentPadding=PaddingValues(0.dp)){AppIcon("back",Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text("Wróć")}}
@Composable private fun Welcome(vm:PenguinViewModel){
    val compact=LocalConfiguration.current.screenHeightDp<700
    Text("Pingwinek",style=MaterialTheme.typography.headlineLarge,color=MaterialTheme.colorScheme.primary,modifier=Modifier.fillMaxWidth().wrapContentWidth())
    Text("Twoje nawyki. Twoje tempo.",color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.fillMaxWidth().wrapContentWidth())
    Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){PenguinMascot(Modifier.width(if(compact) 180.dp else 230.dp))}
    Text("Zacznij od czegoś\nmałego.",style=if(LocalConfiguration.current.screenWidthDp<340) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge)
    Text("Wybierz nawyki, dopasuj cele i zapisuj codzienne postępy.",color=MaterialTheme.colorScheme.onSurfaceVariant)
    PrimaryAction("Rozpocznij",onClick={vm.onboarding()})
    Text("Twoje nawyki i historia pozostają na tym urządzeniu.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
}
@Composable private fun Home(vm:PenguinViewModel){
    val planned=vm.habits.filter{!it.archived && vm.today.dayOfWeek in it.days}
    val completed=planned.count{h->vm.entries.any{it.habitId==h.id && it.date==vm.today}}
    PageHeading("Twój dzień",vm.today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM",Locale.forLanguageTag("pl"))))
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
        val monday=vm.today.minusDays((vm.today.dayOfWeek.value-1).toLong())
        dayNames.forEachIndexed{index,day->val date=monday.plusDays(index.toLong());val active=date==vm.today
            Column(Modifier.weight(1f).background(if(active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.55f),RoundedCornerShape(11.dp)).padding(vertical=9.dp),horizontalAlignment=Alignment.CenterHorizontally){Text(day,style=MaterialTheme.typography.bodySmall,color=if(active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant);Text(date.dayOfMonth.toString(),style=MaterialTheme.typography.titleMedium,color=if(active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)}
        }
    }
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Column(Modifier.weight(1f)){Text(if(planned.isEmpty()) "Dziś odpoczynek" else "$completed z ${planned.size}",style=MaterialTheme.typography.headlineMedium);Text(if(planned.isEmpty()) "Wróć w swój kolejny dzień." else if(completed==planned.size) "Dzisiejsze wpisy gotowe." else if(vm.settings.motivation=="support") "Mały krok też się liczy." else "Zapisz wynik każdego nawyku.",style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)}
        PenguinMascot(Modifier.width(120.dp))
    }
    vm.message?.let{Notice(it)}
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text("Dzisiaj",style=MaterialTheme.typography.titleMedium,modifier=Modifier.weight(1f));TextButton(onClick={vm.edit(null)}){Text("+ Dodaj nawyk")}}
    LinearProgressIndicator(progress={if(planned.isEmpty()) 0f else completed.toFloat()/planned.size},modifier=Modifier.fillMaxWidth().height(6.dp),trackColor=MaterialTheme.colorScheme.surfaceVariant)
    val active=vm.habits.filterNot{it.archived}
    if(active.isEmpty()) Notice("Nie masz jeszcze aktywnych nawyków. Dodaj pierwszy.")
    var archiveId by rememberSaveable{mutableStateOf<String?>(null)}
    active.forEach{habit->val entry=vm.entries.find{it.habitId==habit.id && it.date==vm.today};val isDay=vm.today.dayOfWeek in habit.days
        RaisedPanel{
            Row(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically){
                IconTile(habitIcon(habit.type),habitColor(habit.type),true)
                Column(Modifier.weight(1f)){Text(habit.name,style=MaterialTheme.typography.titleMedium);Text("${number(habit.goal)} ${habit.type.unit} · ${if(habit.days.size==7) "codziennie" else habit.days.sortedBy{it.value}.joinToString(", "){dayNames[it.value-1]}}",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant);if(entry!=null) Text("${number(entry.points)} pkt · zapisano",style=MaterialTheme.typography.bodySmall,color=Green) else if(!isDay) Text("Dziś przerwa",style=MaterialTheme.typography.bodySmall)}
                FilledIconButton(onClick={vm.entry(habit.id)},enabled=!vm.busy && (isDay || entry!=null),shape=RoundedCornerShape(12.dp),modifier=Modifier.size(44.dp).semantics{contentDescription=if(entry==null) "Dodaj wynik: ${habit.name}" else "Zobacz wynik: ${habit.name}"}){AppIcon(if(entry==null) "plus" else "check",tint=MaterialTheme.colorScheme.onPrimary)}
            }
            habit.effectiveDate?.let{Text("Nowy cel od $it: ${number(habit.nextGoal ?: habit.goal)} ${habit.type.unit}",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.primary)}
            Row(Modifier.padding(start=48.dp)){TextButton(onClick={vm.edit(habit.id)},enabled=!vm.busy,contentPadding=PaddingValues(horizontal=8.dp)){Text("Edytuj")};TextButton(onClick={archiveId=habit.id},enabled=!vm.busy,contentPadding=PaddingValues(horizontal=8.dp)){Text("Archiwizuj")}}
        }
    }
    Text("Wyniki zapisane lokalnie · zdjęcia analizowane na urządzeniu",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    archiveId?.let{id->AlertDialog(onDismissRequest={archiveId=null},title={Text("Archiwizować nawyk?")},text={Text("Nawyk zniknie z listy. Zapisane wyniki pozostaną w historii.")},confirmButton={TextButton(onClick={vm.archive(id);archiveId=null}){Text("Archiwizuj")}},dismissButton={TextButton(onClick={archiveId=null}){Text("Zostaw")}})}
}
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun History(vm:PenguinViewModel){
    var filter by rememberSaveable{mutableStateOf("Wszystkie")}
    PageHeading("Historia","Twoje zapisane wyniki.","history")
    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("Wszystkie","Dzisiaj","Archiwum").forEach{label->FilterChip(selected=filter==label,onClick={filter=label},label={Text(label)})}}
    val entries=vm.entries.filter{when(filter){"Dzisiaj"->it.date==vm.today;"Archiwum"->vm.habits.any{h->h.id==it.habitId && h.archived};else->true}}.asReversed()
    if(entries.isEmpty()) Notice("Brak wyników w tym widoku.")
    entries.forEach{entry->val habit=vm.habits.find{it.id==entry.habitId};RaisedPanel{
        Row(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically){IconTile(habitIcon(habit?.type ?: HabitType.READING),habitColor(habit?.type ?: HabitType.READING));Column(Modifier.weight(1f)){Text(entry.habitName.ifBlank{habit?.name ?: "Nawyk"},style=MaterialTheme.typography.titleMedium);Text(entry.date.format(DateTimeFormatter.ofPattern("d MMMM yyyy",Locale.forLanguageTag("pl"))),style=MaterialTheme.typography.bodySmall)};Text("${number(entry.points)} pkt",color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)}
        Text("${number(entry.amount)} ${entry.habitUnit.ifBlank{habit?.type?.unit ?: ""}}",style=MaterialTheme.typography.titleLarge);Text(entry.source,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }}
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun SettingsScreen(vm:PenguinViewModel){
    val context=LocalContext.current
    var permissionDenied by remember{mutableStateOf(false)}
    var showTime by rememberSaveable{mutableStateOf(false)}
    if(showTime){
        val time=rememberTimePickerState(initialHour=vm.settings.hour,initialMinute=vm.settings.minute,is24Hour=true)
        AlertDialog(onDismissRequest={showTime=false},title={Text("Godzina przypomnienia")},text={TimeInput(state=time)},
            confirmButton={TextButton(onClick={vm.updateSettings(vm.settings.copy(hour=time.hour,minute=time.minute));showTime=false}){Text("Zapisz godzinę")}},
            dismissButton={TextButton(onClick={showTime=false}){Text("Anuluj")}})
    }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){allowed->permissionDenied=!allowed;vm.updateSettings(vm.settings.copy(reminders=allowed))}
    fun enableReminder(){if(Build.VERSION.SDK_INT>=33 && !Reminders.allowed(context)) permission.launch(Manifest.permission.POST_NOTIFICATIONS) else{vm.updateSettings(vm.settings.copy(reminders=true));permissionDenied=!Reminders.allowed(context)}}
    PageHeading("Ustawienia","Twój sposób korzystania z Pingwinka.","settings")
    SectionTitle("WYGLĄD")
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf(false to "Dzień",true to "Noc").forEach{(dark,label)->FilterChip(selected=vm.settings.dark==dark,onClick={vm.updateSettings(vm.settings.copy(dark=dark))},label={Text(label)},leadingIcon={AppIcon(if(dark) "moon" else "sun",Modifier.size(18.dp))},modifier=Modifier.weight(1f))}}
    SectionTitle("TWÓJ PLAN")
    SettingsRow("heart","Sposób motywowania",if(vm.settings.motivation=="support") "Spokojne wsparcie" else "Konkretny cel",vm::editMotivation)
    SettingsRow("target","Dopasuj cele ponownie","Zachowaj nawyki i dotychczasową historię."){vm.onboarding(true)}
    SectionTitle("PRZYPOMNIENIA")
    RaisedPanel{
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){IconTile("bell");Column(Modifier.weight(1f)){Text("Codzienne przypomnienie",style=MaterialTheme.typography.titleMedium);Text("Chwila na Twoje nawyki",style=MaterialTheme.typography.bodySmall)};Switch(checked=vm.settings.reminders,onCheckedChange={if(it) enableReminder() else vm.updateSettings(vm.settings.copy(reminders=false))},modifier=Modifier.semantics{contentDescription="Codzienne przypomnienie"})}
        OutlinedButton(onClick={showTime=true},modifier=Modifier.fillMaxWidth()){Text("Godzina · %02d:%02d".format(vm.settings.hour,vm.settings.minute))}
        if(vm.settings.reminders){Text("Tylko gdy został nawyk bez wpisu. Około wybranej godziny — oszczędzanie energii może opóźnić powiadomienie.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant);TextButton(onClick={if(Reminders.allowed(context)) Reminders.notify(context) else permissionDenied=true}){Text("Wyślij próbne przypomnienie")}}
        if(permissionDenied || (vm.settings.reminders && !Reminders.allowed(context))){Text("Powiadomienia są zablokowane w systemie.",color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall);TextButton(onClick={context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,context.packageName))}){Text("Otwórz ustawienia powiadomień")}}
    }
    SectionTitle("TWOJE DANE")
    RaisedPanel{Row(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically){IconTile("shield",Green);Column{Text("Zapisane na urządzeniu",style=MaterialTheme.typography.titleMedium);Text("Dane pozostają po zamknięciu aplikacji.",style=MaterialTheme.typography.bodySmall)}};HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.45f));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){Text("${vm.habits.count{!it.archived}} nawyki",fontWeight=FontWeight.Bold);Text("${vm.entries.size} wpisów",fontWeight=FontWeight.Bold)};Text("Synchronizacja i grupy czekają na połączenie z Firebase.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
}
@Composable private fun SettingsRow(icon:String,title:String,detail:String,onClick:()->Unit){Surface(onClick=onClick,shape=RoundedCornerShape(16.dp),color=MaterialTheme.colorScheme.surface,border=BorderStroke(1.dp,MaterialTheme.colorScheme.outline.copy(alpha=.7f)),shadowElevation=2.dp){Row(Modifier.fillMaxWidth().padding(15.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){IconTile(icon);Column(Modifier.weight(1f)){Text(title,style=MaterialTheme.typography.titleMedium);Text(detail,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(top=4.dp))};AppIcon("arrow",Modifier.size(18.dp))}}}
@Composable private fun GroupScreen(){PageHeading("Grupa","Małe kroki, wspólne wsparcie.","group");PenguinMascot(Modifier.width(190.dp));Text("Nawyki razem",style=MaterialTheme.typography.titleLarge);Text("Grupa łączy od 2 do 4 osób. Znajomi widzą nazwy nawyków i statusy — bez prywatnych wyników i zdjęć.",style=MaterialTheme.typography.bodyMedium);Notice("Grupy nie są jeszcze połączone. Do tworzenia grup, zaproszeń i wspólnego stanu potrzebna jest konfiguracja Firebase.")}

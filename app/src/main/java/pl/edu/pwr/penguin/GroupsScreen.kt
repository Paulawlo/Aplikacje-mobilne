package pl.edu.pwr.penguin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

@Composable fun GroupsScreen() {
    val context=LocalContext.current
    val session=remember{GroupSession.get(context)}
    var mode by rememberSaveable {mutableStateOf("login")}
    var email by rememberSaveable {mutableStateOf("")}
    var password by remember {mutableStateOf("")}
    var name by rememberSaveable {mutableStateOf("")}
    var groupName by rememberSaveable {mutableStateOf("")}
    var code by rememberSaveable(GroupLinks.pendingCode) {mutableStateOf(GroupLinks.pendingCode)}
    var showPassword by remember {mutableStateOf(false)}
    var confirmLeave by remember {mutableStateOf(false)}
    var confirmLogout by remember {mutableStateOf(false)}
    val busy=session.busy
    PageHeading("Twoja grupa","Nawyki po swojemu. Wsparcie razem.","group")
    session.problem?.let{Text(it,color=MaterialTheme.colorScheme.error)}
    session.notice?.let{Notice(it)}
    if(busy || session.loading)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(GroupLinks.pendingCode.isNotBlank() && session.group==null)Notice("Masz zaproszenie: ${GroupLinks.format(GroupLinks.pendingCode)}. Zaloguj się, a potem potwierdź dołączenie.")
    if(session.user==null) {
        Text(if(mode=="register") "Utwórz konto" else "Zaloguj się",style=MaterialTheme.typography.titleLarge)
        Text("E-mail i hasło służą do logowania. W grupie widoczna będzie wybrana nazwa.",style=MaterialTheme.typography.bodyMedium)
        if(mode=="register")OutlinedTextField(name,{name=it},label={Text("Twoja nazwa w grupie")},singleLine=true,modifier=Modifier.fillMaxWidth(),enabled=!busy)
        OutlinedTextField(email,{email=it},label={Text("E-mail")},singleLine=true,modifier=Modifier.fillMaxWidth(),enabled=!busy)
        OutlinedTextField(password,{password=it},label={Text(if(mode=="register") "Hasło · minimum 8 znaków" else "Hasło")},singleLine=true,
            visualTransformation=if(showPassword)VisualTransformation.None else PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth(),enabled=!busy,
            trailingIcon={TextButton(onClick={showPassword=!showPassword}){Text(if(showPassword)"Ukryj" else "Pokaż")}})
        PrimaryAction(if(mode=="register")"Utwórz konto" else "Zaloguj się",!busy && email.isNotBlank() && password.isNotBlank()) {
            if(mode=="register")session.register(email,password,name) else session.login(email,password)
            password=""
        }
        TextButton(onClick={mode=if(mode=="register")"login" else "register";password=""},enabled=!busy){Text(if(mode=="register")"Mam już konto" else "Nie mam konta · zarejestruj się")}
        TextButton(onClick={session.resetPassword(email)},enabled=!busy && email.isNotBlank()){Text("Nie pamiętam hasła")}
        Text("Lokalne nawyki i historia pozostają na tym urządzeniu. Grupa nie otrzymuje Twojego e-maila, zdjęć ani prywatnych wyników.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }else if(!session.profileReady && !session.loading) {
        Notice("Uzupełnij nazwę, pod którą będą widzieć Cię znajomi.")
        OutlinedTextField(name,{name=it},label={Text("Nazwa w grupie")},singleLine=true,modifier=Modifier.fillMaxWidth())
        PrimaryAction("Zapisz nazwę",!busy){session.completeProfile(name)}
        TextButton(onClick={session.logout()},enabled=!busy){Text("Wyloguj się")}
    }else if(session.groupId==null && !session.loading) {
        Text("Cześć, ${session.displayName}",style=MaterialTheme.typography.titleLarge)
        RaisedPanel {
            Text("Utwórz grupę",style=MaterialTheme.typography.titleMedium)
            Text("Zaproś do trzech bliskich osób. Każda zachowuje własne cele.")
            OutlinedTextField(groupName,{groupName=it},label={Text("Nazwa grupy")},singleLine=true,modifier=Modifier.fillMaxWidth(),enabled=!busy)
            PrimaryAction("Utwórz grupę",!busy && groupName.isNotBlank()){session.create(groupName)}
        }
        RaisedPanel {
            Text("Masz zaproszenie?",style=MaterialTheme.typography.titleMedium)
            OutlinedTextField(code,{code=it},label={Text("Kod lub link zaproszenia")},singleLine=true,modifier=Modifier.fillMaxWidth(),enabled=!busy)
            PrimaryAction("Dołącz do grupy",!busy && code.isNotBlank()){session.join(code)}
            Text("Możesz też zeskanować QR aparatem telefonu. Zaproszenie otworzy się w aplikacji.",style=MaterialTheme.typography.bodySmall)
        }
        TextButton(onClick={confirmLogout=true},enabled=!busy){Text("Wyloguj się")}
    }else session.group?.let{g ->
        val uid=session.user!!.uid
        val admin=uid in g.admins
        Text(g.name,style=MaterialTheme.typography.headlineMedium)
        Text("${g.members.size} z 4 osób · ${if(session.connected)"aktualne połączenie" else "oczekiwanie na odświeżenie"}",color=MaterialTheme.colorScheme.onSurfaceVariant)
        g.members.forEach{member ->
            Row(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
                IconTile("heart")
                Column(Modifier.weight(1f).padding(start=12.dp)){Text(g.names[member].orEmpty(),style=MaterialTheme.typography.titleMedium);Text(if(member in g.admins)"Administrator${if(member==uid)" · Ty" else ""}" else if(member==uid)"Ty" else "Członek grupy",style=MaterialTheme.typography.bodySmall)}
            }
            if(admin && member !in g.admins)TextButton(onClick={session.promote(member)},enabled=!busy){Text("Nadaj uprawnienia administratora: ${g.names[member]}")}
        }
        Notice("Współdzielicie grupę i listę osób. Prywatne wyniki, zdjęcia oraz odczytany tekst pozostają na urządzeniu. Wspólne rozliczanie punktów nie jest jeszcze dostępne.")
        if(admin && g.members.size<4) {
            PrimaryAction(if(session.inviteCode.isBlank())"Utwórz zaproszenie" else "Utwórz kolejny kod",!busy){session.invite()}
            if(session.inviteCode.isNotBlank()) {
                val value=session.inviteCode
                RaisedPanel {
                    Text("Zaproś bliską osobę",style=MaterialTheme.typography.titleMedium)
                    SelectionContainer{Text(GroupLinks.format(value),style=MaterialTheme.typography.titleLarge)}
                    val qr=remember(value){
                        val matrix=QRCodeWriter().encode(GroupLinks.url(value),BarcodeFormat.QR_CODE,600,600,mapOf(EncodeHintType.MARGIN to 3))
                        Bitmap.createBitmap(600,600,Bitmap.Config.ARGB_8888).apply{val pixels=IntArray(360000){i->if(matrix[i%600,i/600])AndroidColor.BLACK else AndroidColor.WHITE};setPixels(pixels,0,600,0,0,600,600)}.asImageBitmap()
                    }
                    Image(qr,"Kod QR zaproszenia do grupy",Modifier.size(230.dp).align(Alignment.CenterHorizontally))
                    Text("Jednorazowy kod · ważny 24 godziny. Osoba bez aplikacji otworzy Tryb demonstracyjny i zapis do testów.",style=MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick={context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Kod grupy",GroupLinks.format(value)))},modifier=Modifier.fillMaxWidth()){Text("Kopiuj kod")}
                    OutlinedButton(onClick={context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,"Dołącz do mojej grupy w Pingwinku: ${GroupLinks.url(value)}\nKod: ${GroupLinks.format(value)}"),"Udostępnij zaproszenie"))},modifier=Modifier.fillMaxWidth()){Text("Udostępnij link")}
                }
            }
        }else if(g.members.size==4)Notice("Grupa jest pełna. Wszystkie cztery miejsca są zajęte.")
        TextButton(onClick={confirmLeave=true},enabled=!busy){Text("Opuść grupę")}
        if(admin && g.members.size>1 && g.admins.size==1)Text("Przed odejściem nadaj uprawnienia administratora innej osobie.",style=MaterialTheme.typography.bodySmall)
        TextButton(onClick={confirmLogout=true},enabled=!busy){Text("Wyloguj się")}
    }
    TextButton(onClick={context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(GroupLinks.TESTS)))}){Text("Zapisz się do testów aplikacji")}
    if(confirmLeave)AlertDialog(onDismissRequest={confirmLeave=false},title={Text("Opuścić grupę?")},text={Text("Stracisz dostęp do grupy. Lokalne nawyki i historia pozostaną. Odejście ostatniej osoby usuwa pustą grupę.")},confirmButton={TextButton(onClick={confirmLeave=false;session.leave()}){Text("Opuść grupę")}},dismissButton={TextButton(onClick={confirmLeave=false}){Text("Zostań")}})
    if(confirmLogout)AlertDialog(onDismissRequest={confirmLogout=false},title={Text("Wylogować się?")},text={Text("Członkostwo w grupie zostanie zachowane. Lokalne nawyki i historia pozostają na tym urządzeniu.")},confirmButton={TextButton(onClick={confirmLogout=false;session.logout()}){Text("Wyloguj")}},dismissButton={TextButton(onClick={confirmLogout=false}){Text("Anuluj")}})
}

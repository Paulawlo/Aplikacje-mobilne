package pl.edu.pwr.penguin

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.*
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.*
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.*
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.ZoneId
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

object GroupLinks {
    const val BASE="https://pingwinek-c547c.web.app"
    const val TESTS="https://appdistribution.firebase.dev/i/388515ffe74bed29"
    var pendingCode by mutableStateOf("");private set
    fun normalize(raw:String):String? {
        val trimmed=raw.trim()
        val value=if(trimmed.contains("://")) {
            val uri=runCatching { java.net.URI(trimmed) }.getOrNull() ?: return null
            when {
                uri.scheme=="https" && uri.host=="pingwinek-c547c.web.app" && uri.path=="/dolacz" -> uri.fragment
                uri.scheme=="pingwinek" && uri.host=="dolacz" -> uri.rawQuery?.split('&')?.firstOrNull{it.startsWith("code=")}?.substringAfter('=')?.let{runCatching{java.net.URLDecoder.decode(it,"UTF-8")}.getOrNull()}
                else -> null
            } ?: return null
        }else trimmed
        return value.replace(Regex("[\\s-]"),"").uppercase(Locale.ROOT).takeIf {it.matches(Regex("[2-9A-HJ-NP-Z]{12}"))}
    }
    fun receive(context:Context,uri:Uri?) {
        val prefs=context.getSharedPreferences("group-invite",Context.MODE_PRIVATE)
        pendingCode=uri?.toString()?.let(::normalize) ?: prefs.getString("pending","").orEmpty()
        prefs.edit().putString("pending",pendingCode).apply()
    }
    fun clear(context:Context) {pendingCode="";context.getSharedPreferences("group-invite",Context.MODE_PRIVATE).edit().remove("pending").apply()}
    fun hash(code:String)=MessageDigest.getInstance("SHA-256").digest(code.toByteArray()).joinToString(""){"%02x".format(it)}
    fun url(code:String)="$BASE/dolacz#$code"
    fun format(code:String)=code.chunked(4).joinToString("-")
    fun randomCode():String {val alphabet="23456789ABCDEFGHJKLMNPQRSTUVWXYZ";val random=SecureRandom();return (1..12).map {alphabet[random.nextInt(alphabet.length)]}.joinToString("")}
}
data class LiveGroup(val id:String,val name:String,val members:List<String>,val names:Map<String,String>,val admins:List<String>)
private suspend fun <T> Task<T>.result():T=suspendCoroutine {c->addOnSuccessListener{c.resume(it)}.addOnFailureListener{c.resumeWithException(it)}}

class GroupSession private constructor(private val context:Context) {
    companion object {
        @Volatile private var instance:GroupSession?=null
        fun get(context:Context)=instance ?: synchronized(this){instance ?: GroupSession(context.applicationContext).also{instance=it}}
    }
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val auth:FirebaseAuth
    private val db:FirebaseFirestore
    private var profileListener:ListenerRegistration?=null
    private var groupListener:ListenerRegistration?=null
    var user by mutableStateOf<FirebaseUser?>(null);private set
    var displayName by mutableStateOf("");private set
    var group by mutableStateOf<LiveGroup?>(null);private set
    var groupId by mutableStateOf<String?>(null);private set
    var busy by mutableStateOf(false);private set
    var loading by mutableStateOf(false);private set
    var problem by mutableStateOf<String?>(null);private set
    var notice by mutableStateOf<String?>(null);private set
    var inviteCode by mutableStateOf("");private set
    var connected by mutableStateOf(false);private set
    var profileReady by mutableStateOf(false);private set
    init {
        val config=JSONObject(context.assets.open("firebase-config.json").bufferedReader().use{it.readText()})
        val app=FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(context,FirebaseOptions.Builder()
            .setApplicationId(config.getString("appId")).setApiKey(config.getString("apiKey")).setProjectId(config.getString("projectId")).build())!!
        auth=FirebaseAuth.getInstance(app);db=FirebaseFirestore.getInstance(app)
        @Suppress("DEPRECATION")
        db.firestoreSettings=FirebaseFirestoreSettings.Builder().setPersistenceEnabled(false).build()
        auth.addAuthStateListener {state ->
            profileListener?.remove();groupListener?.remove();user=state.currentUser;group=null;groupId=null;inviteCode="";profileReady=false;displayName="";connected=false
            val uid=user?.uid
            loading=uid!=null
            if(uid!=null) profileListener=db.collection("users").document(uid).addSnapshotListener(MetadataChanges.INCLUDE){snap,error ->
                loading=false
                if(error!=null){problem="Nie udało się połączyć z grupą. Sprawdź internet i spróbuj ponownie.";return@addSnapshotListener}
                profileReady=snap?.exists()==true;displayName=snap?.getString("displayName").orEmpty()
                val next=snap?.getString("groupId")
                if(next!=groupId){groupListener?.remove();groupId=next;group=null;inviteCode=""
                    if(next!=null) groupListener=db.collection("groups").document(next).addSnapshotListener(MetadataChanges.INCLUDE){g,e ->
                        if(e!=null){problem="Nie można teraz odświeżyć grupy. Sprawdź połączenie.";connected=false}
                        else if(g!=null && g.exists()) {
                            val ids=(g.get("memberIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
                            if(uid in ids) {
                                @Suppress("UNCHECKED_CAST") val names=(g.get("memberNames") as? Map<String,String>).orEmpty()
                                group=LiveGroup(next,g.getString("name").orEmpty(),ids,names,(g.get("adminIds") as? List<*>)?.filterIsInstance<String>().orEmpty())
                                connected=!g.metadata.isFromCache
                            }else {group=null;connected=false}
                        }
                    }
                }
            }
        }
    }
    private fun run(action:suspend()->Unit) {
        if(busy)return
        busy=true;problem=null;notice=null
        scope.launch {
            try {withTimeout(35_000){action()}}
            catch(_:TimeoutCancellationException){problem="Operacja trwa zbyt długo. Sprawdź połączenie i odśwież grupę — mogła już zostać przyjęta."}
            catch(_:Exception){problem="Nie udało się wykonać operacji. Sprawdź dane, połączenie i ważność kodu. Grupa może być już pełna."}
            finally {busy=false}
        }
    }
    fun login(email:String,password:String)=run {auth.signInWithEmailAndPassword(email.trim(),password).result()}
    fun register(email:String,password:String,name:String) {
        if(name.trim().length !in 1..40 || password.length<8){problem="Podaj nazwę do 40 znaków i hasło mające co najmniej 8 znaków.";return}
        run {
            val result=auth.createUserWithEmailAndPassword(email.trim(),password).result()
            result.user!!.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build()).result()
            db.collection("users").document(result.user!!.uid).set(mapOf("displayName" to name.trim(),"groupId" to null,"pendingInviteHash" to null)).result()
        }
    }
    fun completeProfile(name:String) {
        if(name.trim().length !in 1..40){problem="Podaj nazwę od 1 do 40 znaków.";return}
        run {val uid=requireNotNull(user?.uid);db.collection("users").document(uid).set(mapOf("displayName" to name.trim(),"groupId" to null,"pendingInviteHash" to null)).result()}
    }
    fun resetPassword(email:String)=run {require(email.contains('@'));auth.sendPasswordResetEmail(email.trim()).result();notice="Jeśli adres jest przypisany do konta, otrzymasz wiadomość z dalszymi krokami."}
    fun logout() {if(!busy){auth.signOut();problem=null;notice=null}}
    fun create(name:String) {
        if(name.trim().length !in 1..40){problem="Podaj nazwę grupy od 1 do 40 znaków.";return}
        run {
            val uid=requireNotNull(user?.uid);val ref=db.collection("groups").document();val profile=db.collection("users").document(uid)
            db.runTransaction {tx ->
                val p=tx.get(profile);check(p.getString("groupId")==null)
                tx.set(ref,mapOf("name" to name.trim(),"memberIds" to listOf(uid),"memberNames" to mapOf(uid to p.getString("displayName")),"adminIds" to listOf(uid),"createdAt" to FieldValue.serverTimestamp(),"timeZoneId" to ZoneId.systemDefault().id))
                tx.update(profile,mapOf("groupId" to ref.id,"pendingInviteHash" to null));null
            }.result();notice="Grupa utworzona. Zaproś bliską osobę."
        }
    }
    fun join(raw:String) {
        val code=GroupLinks.normalize(raw)
        if(code==null){problem="Wpisz 12 znaków kodu lub wklej pełny link zaproszenia.";return}
        run {
            val uid=requireNotNull(user?.uid);val profile=db.collection("users").document(uid);val hash=GroupLinks.hash(code);val invite=db.collection("groupInvites").document(hash)
            profile.update("pendingInviteHash",hash).result()
            db.runTransaction {tx ->
                val p=tx.get(profile);check(p.getString("groupId")==null)
                val i=tx.get(invite);val gid=requireNotNull(i.getString("groupId"));check(i.getString("usedBy")==null)
                val ref=db.collection("groups").document(gid);val g=tx.get(ref)
                val members=(g.get("memberIds") as? List<*>)?.filterIsInstance<String>().orEmpty();check(members.size<4 && uid !in members)
                @Suppress("UNCHECKED_CAST") val names=(g.get("memberNames") as? Map<String,String>).orEmpty()
                tx.update(ref,mapOf("memberIds" to members+uid,"memberNames" to names+mapOf(uid to p.getString("displayName").orEmpty())))
                tx.update(profile,mapOf("groupId" to gid,"pendingInviteHash" to null))
                tx.update(invite,mapOf("usedBy" to uid,"usedAt" to FieldValue.serverTimestamp()));null
            }.result();GroupLinks.clear(context);notice="Dołączono do grupy."
        }
    }
    fun invite()=run {
        val gid=requireNotNull(groupId);val code=GroupLinks.randomCode()
        db.collection("groupInvites").document(GroupLinks.hash(code)).set(mapOf("groupId" to gid,"createdBy" to requireNotNull(user?.uid),"createdAt" to FieldValue.serverTimestamp(),"usedBy" to null,"usedAt" to null)).result()
        inviteCode=code;notice="Kod jest jednorazowy i ważny przez 24 godziny."
    }
    fun promote(uid:String)=run {val gid=requireNotNull(groupId);val ref=db.collection("groups").document(gid);db.runTransaction{tx->val g=tx.get(ref);val admins=(g.get("adminIds") as List<*>).filterIsInstance<String>();tx.update(ref,"adminIds",(admins+uid).distinct());null}.result()}
    fun leave()=run {
        val uid=requireNotNull(user?.uid);val gid=requireNotNull(groupId);val ref=db.collection("groups").document(gid);val profile=db.collection("users").document(uid)
        db.runTransaction {tx ->
            val g=tx.get(ref);val members=(g.get("memberIds") as List<*>).filterIsInstance<String>();val admins=(g.get("adminIds") as List<*>).filterIsInstance<String>()
            @Suppress("UNCHECKED_CAST") val names=(g.get("memberNames") as Map<String,String>)
            if(members.size==1)tx.delete(ref)
            else {check((admins-uid).isNotEmpty());tx.update(ref,mapOf("memberIds" to members-uid,"adminIds" to admins-uid,"memberNames" to names-uid))}
            tx.update(profile,mapOf("groupId" to null,"pendingInviteHash" to null));null
        }.result();notice="Opuszczono grupę. Twoje lokalne nawyki i historia pozostały."
    }
}

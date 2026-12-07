package pl.edu.pwr.penguin

import android.graphics.Paint
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.core.graphics.PathParser
import com.caverock.androidsvg.SVG

// Visual thesis: warm cream, confident rose, tactile square controls.
// Content: the penguin introduces the day; habits remain the workspace.
// Interaction: breathing, blinking, an occasional wave and pressed actions.
val Rose=Color(0xFFBC2D6D)
val Amber=Color(0xFFE6A13E)
val Green=Color(0xFF3D9664)
private val BrandFont=FontFamily(Font(R.font.dm_sans))
@Composable fun PenguinTheme(dark:Boolean,content:@Composable ()->Unit) {
    val colors=if(dark) darkColorScheme(primary=Color(0xFFF48CBD),onPrimary=Color(0xFF391326),primaryContainer=Color(0xFF63364E),onPrimaryContainer=Color(0xFFFFD8EA),secondary=Color(0xFFF48CBD),onSecondary=Color(0xFF391326),background=Color(0xFF211C28),surface=Color(0xFF302837),surfaceVariant=Color(0xFF3B3042),onSurface=Color(0xFFFFF1F7),onSurfaceVariant=Color(0xFFD8C0D4),outline=Color(0xFF78607D),secondaryContainer=Color(0xFF513046),onSecondaryContainer=Color(0xFFF5DAE9))
    else lightColorScheme(primary=Rose,onPrimary=Color.White,primaryContainer=Color(0xFFF4D6E4),onPrimaryContainer=Color(0xFF6F1741),secondary=Rose,onSecondary=Color.White,background=Color(0xFFFFF9FC),surface=Color(0xFFFFFDFE),surfaceVariant=Color(0xFFF5E7F0),onSurface=Color(0xFF302334),onSurfaceVariant=Color(0xFF76617E),outline=Color(0xFFC7A6CE),secondaryContainer=Color(0xFFF5DCE9),onSecondaryContainer=Color(0xFF56314B))
    fun style(size:Int,line:Int=size+6,bold:Boolean=false)=TextStyle(fontFamily=BrandFont,fontWeight=if(bold) FontWeight.Bold else FontWeight.Normal,fontSize=size.sp,lineHeight=line.sp)
    MaterialTheme(colorScheme=colors,typography=Typography(headlineLarge=style(34,39,true),headlineMedium=style(29,34,true),titleLarge=style(21,27,true),titleMedium=style(15,21,true),bodyLarge=style(15,23),bodyMedium=style(13,20),bodySmall=style(11,17),labelLarge=style(13,19,true),labelMedium=style(11,17,true)),shapes=Shapes(small=RoundedCornerShape(10.dp),medium=RoundedCornerShape(15.dp),large=RoundedCornerShape(20.dp)),content=content)
}
private val paths=mapOf(
    "home" to "M3 10L12 3L21 10V21H15V14H9V21H3Z",
    "history" to "M4 5H20V21H4ZM8 2V8M16 2V8M4 10H20M8 14H10M14 14H16M8 17H10",
    "group" to "M8 11A4 4 0 1 0 8 3A4 4 0 1 0 8 11M1 22V18Q1 13 8 13Q15 13 15 18V22M17 3Q23 3 21 9Q20 11 17 11M18 14Q23 14 23 19V22",
    "settings" to "M3 6H21M3 12H21M3 18H21M8 3V9M16 9V15M10 15V21",
    "heart" to "M12 21L3 12C-3 4 7 -1 12 6C17 -1 27 4 21 12Z",
    "book" to "M12 5Q7 1 2 4V20Q7 17 12 21Q17 17 22 20V4Q17 1 12 5V21",
    "moon" to "M21 15A9 9 0 0 1 9 3A9 9 0 1 0 21 15Z",
    "sun" to "M16 12A4 4 0 1 0 8 12A4 4 0 1 0 16 12M12 1V4M12 20V23M1 12H4M20 12H23M4 4L6 6M18 18L20 20M4 20L6 18M18 6L20 4",
    "steps" to "M14 5A2 2 0 1 0 10 5A2 2 0 1 0 14 5M11 9L8 15L3 13M11 9L16 13L20 11M8 15L14 17L16 23M8 15L6 22",
    "shield" to "M12 2L21 6V12Q21 19 12 23Q3 19 3 12V6ZM8 12L11 15L17 8",
    "arrow" to "M9 5L16 12L9 19","back" to "M15 5L8 12L15 19M8 12H22","plus" to "M12 4V20M4 12H20","check" to "M4 12L9 17L21 5",
    "target" to "M22 12A10 10 0 1 0 2 12A10 10 0 1 0 22 12M18 12A6 6 0 1 0 6 12A6 6 0 1 0 18 12M14 12A2 2 0 1 0 10 12A2 2 0 1 0 14 12",
    "bell" to "M5 17H19L17 14V8Q17 2 12 2Q7 2 7 8V14ZM9 21H15",
    "camera" to "M2 7H7L9 3H15L17 7H22V21H2ZM16 13A4 4 0 1 0 8 13A4 4 0 1 0 16 13",
    "image" to "M2 3H22V21H2ZM2 18L8 11L13 16L17 12L22 18M17 7H18")
@Composable fun AppIcon(name:String,modifier:Modifier=Modifier.size(22.dp),tint:Color=MaterialTheme.colorScheme.primary) {
    val path=remember(name){PathParser.createPathFromPathData(paths[name] ?: paths.getValue("plus"))!!}
    val paint=remember{Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE;strokeWidth=1.8f;strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND}}
    Canvas(modifier){paint.color=tint.toArgb();drawIntoCanvas{val c=it.nativeCanvas;c.save();c.scale(size.width/24f,size.height/24f);c.drawPath(path,paint);c.restore()}}
}
@Composable fun IconTile(name:String,color:Color=MaterialTheme.colorScheme.primary,filled:Boolean=false) {
    val shape=RoundedCornerShape(11.dp)
    Box(Modifier.size(44.dp).shadow(2.dp,shape).clip(shape).background(if(filled) color else color.copy(alpha=.15f)).border(1.dp,color.copy(alpha=.55f),shape),contentAlignment=Alignment.Center){AppIcon(name,tint=if(filled) Color.White else color)}
}
@Composable fun RaisedPanel(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit) {
    val shape=RoundedCornerShape(16.dp)
    Column(modifier.fillMaxWidth().shadow(3.dp,shape).clip(shape).background(MaterialTheme.colorScheme.surface).border(1.dp,MaterialTheme.colorScheme.outline.copy(alpha=.7f),shape).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),content=content)
}
@Composable fun PrimaryAction(text:String,enabled:Boolean=true,onClick:()->Unit) {
    Button(onClick=onClick,enabled=enabled,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp),shape=RoundedCornerShape(12.dp),elevation=ButtonDefaults.buttonElevation(defaultElevation=3.dp,pressedElevation=0.dp)){Text(text)}
}
@Composable fun SectionTitle(text:String){Text(text,style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(top=10.dp,bottom=2.dp))}
@Composable fun PenguinMascot(modifier:Modifier=Modifier) {
    val context=LocalContext.current
    val pictures=remember{listOf("shadow","left","wing","body","eyes").associateWith{SVG.getFromAsset(context.assets,"mascot/$it.svg").renderToPicture(260,230)}}
    val animation=rememberInfiniteTransition(label="Penguin presence")
    val breathe by animation.animateFloat(0f,-2.5f,infiniteRepeatable(tween(2400,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="Breathe")
    val blink by animation.animateFloat(1f,1f,infiniteRepeatable(keyframes{durationMillis=6800;1f at 0;1f at 2800;.08f at 2900;1f at 3030;1f at 6800}),label="Blink")
    val wave by animation.animateFloat(0f,0f,infiniteRepeatable(keyframes{durationMillis=9000;0f at 0;0f at 1300;-42f at 1700;-23f at 2000;-42f at 2300;0f at 2800;0f at 9000}),label="Wave")
    Canvas(modifier.aspectRatio(260f/230).semantics{contentDescription="Pingwinek w różowym szaliku"}){drawIntoCanvas{
        val c=it.nativeCanvas;c.save();c.scale(size.width/260f,size.height/230f);c.drawPicture(pictures.getValue("shadow"));c.translate(0f,breathe);c.drawPicture(pictures.getValue("left"))
        c.save();c.rotate(wave,176f,117f);c.drawPicture(pictures.getValue("wing"));c.restore();c.drawPicture(pictures.getValue("body"))
        c.save();c.scale(1f,blink,130f,98f);c.drawPicture(pictures.getValue("eyes"));c.restore();c.restore()
    }}
}

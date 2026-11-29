package de.pehab.meiworkout

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.zip.ZipInputStream

/** Original generated artwork, bundled as one small offline archive. */
object ExerciseArtwork {
    const val archiveName="exercise-artwork.zip"
    private val direct=setOf("pushup","diamond","pike","dip","floorpress","dbpress","thruster","curlpress","pullup","chin","barrow","row","hang","gripper","squat","kbgoblet","reverse_lunge","dbrdl","kbdead","dbcalf","wall_sit","squat_jump","plank","side_plank","deadbug","bird_dog","hollow","bridge","mountain","knee_raise","rower","treadmill","rope","burpee","jack","high_knee","bear","rowsteady","march","monkey","rings","wheels","heaven","ascending","rotate","flying","infinite","cargo","kbswing","kbswingone","kbsumo","dbfront","dblateral","curl","bandpull","bandrow","goodmorning","bandwalk","bandcurl","dbsuitmarch")
    private val aliases=mapOf("slowpush" to "pushup","fast_push" to "pushup","vestpush" to "pushup","negpull" to "pullup","activehang" to "hang","monkeyhold" to "hang","dipnegative" to "dip","dbfloorone" to "floorpress","dbsqueeze" to "floorpress","barfloor" to "floorpress","barpress" to "dbpress","goblet" to "kbgoblet","squatpulse" to "squat","vestsquat" to "squat","bandsquat" to "squat","dbfrontsquat" to "kbgoblet","barfront" to "kbgoblet","vestlunge" to "reverse_lunge","dblunge" to "reverse_lunge","rdl" to "dbrdl","kbrdl" to "dbrdl","calf" to "dbcalf","bandbridge" to "bridge","vestbridge" to "bridge","rowtech" to "rower","rowlegs" to "rower","ropecadence" to "rope","ropealternate" to "rope","ropeboxer" to "rope","ropefront" to "rope","sprintmarch" to "march","vestmarch" to "march","hangswitch" to "hang","ringhold" to "rings","wheelhold" to "wheels","cargofoot" to "cargo","rotatehold" to "rotate","dbfarmer" to "farmer_reference","suitcase" to "suitcase_reference","kbcarry" to "suitcase_reference","kbhold" to "suitcase_reference","kbfarmer" to "suitcase_reference","kbmarch" to "dbsuitmarch","bandpullhigh" to "bandpull","barcurl" to "curl_reference","dbreversecurl" to "curl_reference","dbzottman" to "curl_reference")
    val imageKeys:Set<String> get()=direct+aliases.values
    fun resolve(key:String):String?{
        val base=key.substringBefore("_tech_")
        if(base.startsWith("gripper_"))return "gripper"
        return if(base in direct)base else aliases[base]
    }
    fun isReference(key:String):Boolean=key!=resolve(key) || key in setOf("row","rotate","heaven","flying","infinite")
    fun installed(context:Context)=runCatching{context.assets.open(archiveName).use{true}}.getOrDefault(false)
    private val cache by lazy { object:LruCache<String,Bitmap>(8*1024*1024){
        override fun sizeOf(key:String,value:Bitmap)=value.byteCount
    } }
    suspend fun bitmap(context:Context,key:String):Bitmap?=withContext(Dispatchers.IO){
        cache.get(key)?.let{return@withContext it}
        val bitmap=runCatching{
            ZipInputStream(context.assets.open(archiveName)).use{zip->
                var entry=zip.nextEntry
                while(entry!=null){
                    if(entry.name=="exercise_artwork/$key.webp"){
                        val bytes=zip.readBytes()
                        return@use BitmapFactory.decodeByteArray(bytes,0,bytes.size)
                    }
                    zip.closeEntry();entry=zip.nextEntry
                }
                null
            }
        }.getOrNull()
        bitmap?.let{cache.put(key,it)}
        bitmap
    }
}

@Composable fun ArtworkOrFallback(exercise:Exercise,thumbnail:Boolean,fallback:@Composable ()->Unit){
    val key=ExerciseArtwork.resolve(exercise.key)
    if(key==null){fallback();return}
    val context=LocalContext.current.applicationContext
    val bitmap by produceState<Bitmap?>(null,key,context){
        value=null
        value=ExerciseArtwork.bitmap(context,key)
    }
    val image=bitmap
    if(image==null){fallback();return}
    if(thumbnail){
        Image(image.asImageBitmap(),contentDescription="Übungsbild: "+exercise.name,modifier=Modifier.size(88.dp,80.dp),contentScale=ContentScale.Fit)
    }else{
        Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
            Image(image.asImageBitmap(),contentDescription="Übungsbild: "+exercise.name,modifier=Modifier.fillMaxWidth().heightIn(max=260.dp).aspectRatio(image.width.toFloat()/image.height),contentScale=ContentScale.Fit)
            Text(if(ExerciseArtwork.isReference(exercise.key))"Grundbewegung / Referenzbild. Equipment und Variante nach Übungsbeschreibung." else "Illustration der Bewegung. Ausführungshinweise beachten.",style=MaterialTheme.typography.labelSmall)
        }
    }
}

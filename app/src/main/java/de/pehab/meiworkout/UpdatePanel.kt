package de.pehab.meiworkout

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseUpdate(val tag:String,val apk:String)
object Updates {
    fun newer(candidate:String,current:String):Boolean {
        fun parts(s:String):List<Int>? {
            val fields=s.removePrefix("v").split(".")
            if(fields.size!=3)return null
            return fields.map { it.toIntOrNull() ?: return null }
        }
        val a=parts(candidate)?:return false
        val b=parts(current)?:return false
        for(i in 0..2)if(a[i]!=b[i])return a[i]>b[i]
        return false
    }
    suspend fun check(current:String):ReleaseUpdate?=withContext(Dispatchers.IO){
        val conn=URL("https://api.github.com/repos/pehab/MeiWorkout/releases/latest").openConnection() as HttpURLConnection
        conn.connectTimeout=5000;conn.readTimeout=5000
        try{
            if(conn.responseCode==404)return@withContext null
            kotlin.check(conn.responseCode==200){"GitHub HTTP ${conn.responseCode}"}
            val release=JSONObject(conn.inputStream.bufferedReader().use{it.readText()})
            val tag=release.getString("tag_name")
            if(!newer(tag,current))return@withContext null
            val assets=release.getJSONArray("assets")
            for(i in 0 until assets.length()){
                val a=assets.getJSONObject(i)
                val url=a.optString("browser_download_url")
                if(a.optString("name").endsWith(".apk") && url.startsWith("https://github.com/pehab/MeiWorkout/releases/download/"))return@withContext ReleaseUpdate(tag,url)
            }
            null
        }finally{conn.disconnect()}
    }
}
@Composable fun UpdatePanel(){
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var update by remember{mutableStateOf<ReleaseUpdate?>(null)}
    var status by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    val version=remember{context.packageManager.getPackageInfo(context.packageName,0).versionName ?: "0.2.0"}
    suspend fun checkUpdate(){
        busy=true
        try{update=Updates.check(version);status=if(update==null)"Keine neuere veröffentlichte APK gefunden" else "Update ${update!!.tag} verfügbar"}
        catch(e:Exception){status="Updateprüfung derzeit nicht möglich"}
        finally{busy=false}
    }
    LaunchedEffect(Unit){checkUpdate()}
    Text("Version $version")
    if(status.isNotEmpty())Text(status)
    OutlinedButton(enabled=!busy,onClick={scope.launch{checkUpdate()}}){Text("Auf Updates prüfen")}
    update?.let{u->Button(onClick={context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(u.apk)))}){Text("APK herunterladen")}}
}

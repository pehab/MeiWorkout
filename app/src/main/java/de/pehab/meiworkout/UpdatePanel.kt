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

data class ReleaseUpdate(val tag:String,val apk:String,val checksum:String?=null)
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
                if(a.optString("name").endsWith(".apk") && url.startsWith("https://github.com/pehab/MeiWorkout/releases/download/")){
                    val checksum=(0 until assets.length()).map{assets.getJSONObject(it)}.firstOrNull{it.optString("name")==a.optString("name")+".sha256"}?.optString("browser_download_url")?.takeIf{it.startsWith("https://github.com/pehab/MeiWorkout/releases/download/")}
                    return@withContext ReleaseUpdate(tag,url,checksum)
                }
            }
            null
        }finally{conn.disconnect()}
    }
    fun digestMatches(expected:String,actual:String)=expected.matches(Regex("[0-9a-fA-F]{64}")) && expected.equals(actual,true)
    suspend fun verifiedDownload(context:android.content.Context,update:ReleaseUpdate):java.io.File=withContext(Dispatchers.IO){
        val checksumUrl=checkNotNull(update.checksum){"Keine Prüfsumme"}
        fun connection(url:String)=(URL(url).openConnection() as HttpURLConnection).apply{connectTimeout=15000;readTimeout=30000}
        val checkConn=connection(checksumUrl)
        val expected=try{
            check(checkConn.responseCode==200)
            checkConn.inputStream.bufferedReader().use{r->val line=r.readLine().orEmpty();require(line.length<1024);line.trim().substringBefore(' ')}
        }finally{checkConn.disconnect()}
        require(expected.matches(Regex("[0-9a-fA-F]{64}")))
        val dir=java.io.File(context.cacheDir,"updates").apply{mkdirs()}
        val file=java.io.File(dir,"MeiWorkout-update.apk")
        val conn=connection(update.apk)
        try{
            check(conn.responseCode==200)
            val md=java.security.MessageDigest.getInstance("SHA-256")
            conn.inputStream.use{input->file.outputStream().use{output->
                val buf=ByteArray(65536);var total=0L
                while(true){val n=input.read(buf);if(n<0)break;total+=n;require(total<=200L*1024*1024);md.update(buf,0,n);output.write(buf,0,n)}
            }}
            val actual=md.digest().joinToString(""){"%02x".format(it.toInt() and 255)}
            check(digestMatches(expected,actual)){"SHA-256 stimmt nicht"}
            val pm=context.packageManager
            @Suppress("DEPRECATION") val archive=pm.getPackageArchiveInfo(file.path,android.content.pm.PackageManager.GET_SIGNATURES) ?: error("Ungültige APK")
            @Suppress("DEPRECATION") val installed=pm.getPackageInfo(context.packageName,android.content.pm.PackageManager.GET_SIGNATURES)
            @Suppress("DEPRECATION") val same=archive.signatures?.toSet()==installed.signatures?.toSet()
            check(archive.packageName==context.packageName && newer(archive.versionName.orEmpty(),installed.versionName.orEmpty()) && same){"Paket oder Signatur stimmt nicht"}
            file
        }catch(e:Exception){file.delete();throw e}finally{conn.disconnect()}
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
    update?.let{u->
        Button(enabled=!busy && u.checksum!=null,onClick={scope.launch{
            if(!context.packageManager.canRequestPackageInstalls()){
                status="Bitte Installation aus dieser Quelle erlauben und erneut versuchen."
                runCatching{context.startActivity(Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+context.packageName)))}
            }else{
                busy=true;status="APK wird heruntergeladen und geprüft"
                try{
                    val file=Updates.verifiedDownload(context,u)
                    val uri=androidx.core.content.FileProvider.getUriForFile(context,context.packageName+".updates",file)
                    context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                    status="Prüfsumme und Signatur geprüft. Installation bestätigen."
                }catch(e:Exception){status="Download oder Sicherheitsprüfung fehlgeschlagen."}finally{busy=false}
            }
        }}){Text("Update prüfen und installieren")}
        OutlinedButton(onClick={context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(u.apk)))}){Text("Im Browser öffnen")}
    }
}

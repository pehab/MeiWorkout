package de.pehab.meiworkout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import android.net.Uri

@Composable fun BackupDialog(vm:EquipmentViewModel,onClose:()->Unit){
    var status by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    var pending by remember{mutableStateOf<Uri?>(null)}
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
        if(uri!=null){busy=true;vm.exportBackup(uri){ok->busy=false;status=if(ok)"Sicherung erstellt" else "Export fehlgeschlagen"}}
    }
    val restore=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->pending=uri}
    AlertDialog(onDismissRequest={if(!busy)onClose()},title={Text("Datensicherung")},text={
        Column{
            Text("Sichert Equipment, abgeschlossene Trainings, Leistungstests, Wochenziel und Wettkampftermin als lokale JSON-Datei. Keine Cloud. Laufende Trainings sind nicht enthalten.")
            TextButton(enabled=!busy,onClick={export.launch("MeiWorkout-backup.json")}){Text("Sicherung exportieren")}
            TextButton(enabled=!busy && !ActiveWorkoutStore(vm.appContext).exists(),onClick={restore.launch(arrayOf("application/json","text/plain","application/octet-stream"))}){Text("Sicherung importieren")}
            if(status.isNotBlank())Text(status)
        }
    },confirmButton={TextButton(enabled=!busy,onClick=onClose){Text("Schließen")}})
    pending?.let{uri->AlertDialog(onDismissRequest={pending=null},title={Text("Daten ersetzen?")},text={Text("Der Import ersetzt Equipment, abgeschlossene Trainings und Leistungstests. Erstelle vorher eine Sicherung. Die Datei wird vor dem Datenbankimport geprüft.")},confirmButton={TextButton(onClick={pending=null;busy=true;vm.importBackup(uri){ok->busy=false;status=if(ok)"Sicherung wiederhergestellt" else "Import fehlgeschlagen oder Datei ungültig"}}){Text("Ersetzen")}},dismissButton={TextButton(onClick={pending=null}){Text("Abbrechen")}})}
}

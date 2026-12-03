package de.pehab.meiworkout

import android.os.SystemClock
import android.media.AudioManager
import android.media.ToneGenerator
import android.app.Activity
import android.speech.tts.TextToSpeech
import android.os.Vibrator
import android.os.VibratorManager
import android.os.VibrationEffect
import android.os.Build
import android.content.Context
import java.util.Locale
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.pehab.meiworkout.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import java.time.LocalDate
import java.time.ZoneId

@Composable private fun <T> Choices(label:String,values:List<T>,selected:T,onSelect:(T)->Unit,text:(T)->String){
    Text(label,style=MaterialTheme.typography.titleMedium)
    values.chunked(3).forEach { row ->
        Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            row.forEach { value -> FilterChip(selected==value,{onSelect(value)},label={Text(text(value))},modifier=Modifier.weight(1f)) }
        }
    }
}
@Composable fun WorkoutScreen(vm:EquipmentViewModel,onActive:(Boolean)->Unit){
    val equipment by vm.equipment.collectAsState()
    val store=remember { ActiveWorkoutStore(vm.appContext) }
    var saved by remember { mutableStateOf(store.read()) }
    var corrupt by remember { mutableStateOf(store.exists() && saved==null) }
    var resume by remember { mutableStateOf<ActiveWorkout?>(null) }
    var restoring by remember { mutableStateOf(false) }
    var discardSaved by remember { mutableStateOf(false) }
    LaunchedEffect(Unit){vm.refreshRecovery()}
    val sessions by vm.sessions.collectAsState()
    val benchmarks by vm.benchmarks.collectAsState()
    var form by remember{mutableStateOf(DailyForm.NORMAL)}
    val preferences=LocalContext.current.getSharedPreferences("training_preferences",0)
    var weeklyGoal by remember { mutableIntStateOf(preferences.getInt("weekly_goal",3).coerceIn(1,6)) }
    var raceDate by remember { mutableStateOf(preferences.getString("race_date","").orEmpty()) }
    var raceDraft by remember { mutableStateOf(raceDate) }
    var respectRecovery by remember { mutableStateOf(true) }
    var focus by remember { mutableStateOf(Focus.OCR) }
    var area by remember { mutableStateOf(Area.FULL) }
    var minutes by remember { mutableIntStateOf(30) }
    var location by remember { mutableStateOf(TrainingLocation.INDOOR) }
    var effort by remember { mutableStateOf(Effort.MEDIUM) }
    var plan by remember { mutableStateOf<WorkoutPlan?>(null) }
    val context=LocalContext.current
    var exportPlan by remember { mutableStateOf<WorkoutPlan?>(null) }
    var exportStatus by remember { mutableStateOf("") }
    val exporter=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")){uri->
        if(uri!=null){
            val pending=exportPlan
            exportStatus=runCatching{
                checkNotNull(pending)
                checkNotNull(context.contentResolver.openOutputStream(uri)).use{it.write(FitWorkout.encode(pending))}
                "FIT-Datei gespeichert. Manuell in Garmin/NewFiles übertragen."
            }.getOrElse{"FIT-Export fehlgeschlagen."}
        }
        exportPlan=null
    }
    var previewHelp by remember { mutableStateOf<Exercise?>(null) }
    var replaceIndex by remember { mutableStateOf<Int?>(null) }
    var running by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    if(running && resume!=null){
        RunWorkout(resume!!,vm,store,restoring){saved=null;resume=null;running=false;plan=null;onActive(false)}
    }else{
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text("Training planen",style=MaterialTheme.typography.headlineMedium)
            if(saved!=null || corrupt){
                ElevatedCard{Column(Modifier.fillMaxWidth().padding(12.dp)){
                    Text(if(corrupt)"Gespeichertes Training kann nicht gelesen werden" else "Unterbrochenes Training")
                    saved?.let{s->
                        Text("Schritt ${(s.index+1).coerceAtMost(s.plan.steps.size)} / ${s.plan.steps.size} · ${s.results.size} Sätze")
                        Button(onClick={resume=s;restoring=true;running=true;onActive(true)}){Text("Pausiert fortsetzen")}
                    }
                    TextButton(onClick={discardSaved=true}){Text("Gespeichertes Training verwerfen")}
                }}
            }
            if(discardSaved) AlertDialog(onDismissRequest={discardSaved=false},title={Text("Training verwerfen?")},
                text={Text("Noch nicht abgeschlossene Trainingsdaten gehen verloren.")},
                confirmButton={TextButton(onClick={store.clear();saved=null;corrupt=false;discardSaved=false}){Text("Verwerfen")}},
                dismissButton={TextButton(onClick={discardSaved=false}){Text("Abbrechen")}})
            val today=LocalDate.now()
            val zone=ZoneId.systemDefault()
            val done=WeeklyPlanner.completedThisWeek(sessions,today,zone).size
            Text("Wochenziel: $done / $weeklyGoal Einheiten",style=MaterialTheme.typography.titleMedium)
            Choices("Einheiten pro Woche",(1..6).toList(),weeklyGoal,{weeklyGoal=it;preferences.edit().putInt("weekly_goal",it).apply()}){it.toString()}
            OutlinedTextField(raceDraft,{raceDraft=it},label={Text("OCR-Wettkampf (JJJJ-MM-TT)")},singleLine=true)
            val parsedRace=runCatching{LocalDate.parse(raceDraft)}.getOrNull()
            Row {
                TextButton(enabled=parsedRace!=null,onClick={raceDate=parsedRace.toString();preferences.edit().putString("race_date",raceDate).apply();plan=null}){Text("Termin speichern")}
                TextButton(onClick={raceDraft="";raceDate="";preferences.edit().remove("race_date").apply();plan=null}){Text("Entfernen")}
            }
            val phase=runCatching{LocalDate.parse(raceDate)}.getOrNull()?.let{RacePlanning.phase(today,it)}
            phase?.let{Text("Wettkampfphase: "+it.label)}
            vm.recovery?.let{snapshot->
                val baseSuggestion=WeeklyPlanner.suggest(sessions,today,zone,weeklyGoal,snapshot,minutes)
                val suggestion=TrainingProfile.suggestion(phase?.let{RacePlanning.adjust(baseSuggestion,it,snapshot)} ?: baseSuggestion,form)
                ElevatedCard { Column(Modifier.fillMaxWidth().padding(12.dp)){
                    Text("Heute empfohlen: "+suggestion.focus.label+" · "+suggestion.area.label)
                    Text(suggestion.reason,style=MaterialTheme.typography.bodySmall)
                    TextButton(onClick={focus=suggestion.focus;area=suggestion.area;effort=suggestion.effort;minutes=suggestion.minutes;respectRecovery=true;plan=null}){Text("Empfehlung übernehmen")}
                } }
            }
            Choices("Ort",listOf(TrainingLocation.INDOOR,TrainingLocation.OUTDOOR),location,{location=it;plan=null}){it.name}
            Choices("Fokus",Focus.entries,focus,{focus=it;plan=null}){it.label}
            Choices("Körperbereich",Area.entries,area,{area=it;plan=null}){it.label}
            Choices("Dauer",listOf(15,30,45,60,90),minutes,{minutes=it;plan=null}){"$it min"}
            Choices("Tagesform",DailyForm.entries,form,{form=it;plan=null}){it.label}
            Choices("Intensität",Effort.entries,effort,{effort=it;plan=null}){it.label}
            if(form==DailyForm.TIRED)Text("Heute wird die Intensität reduziert; anspruchsvolle Übungen bleiben gesperrt.")
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Checkbox(checked=respectRecovery,onCheckedChange={respectRecovery=it;plan=null})
                Text("Regeneration berücksichtigen",modifier=Modifier.padding(top=12.dp))
            }
            if(respectRecovery) vm.recovery?.let{snapshot->
                val tired=snapshot.mostLoaded.filter{it.readiness<60}
                if(tired.isNotEmpty()) Text("Heute eher schonen: "+tired.joinToString{it.muscle.label})
            }
            Button(enabled=!respectRecovery || vm.recovery!=null,onClick={plan=Generator.create(focus,area,minutes,location,TrainingProfile.effort(effort,form),equipment,recovery=if(respectRecovery)vm.recovery else null,history=vm.recentSets,approved=TrainingProfile.approvals(vm.appContext),form=form,benchmarks=benchmarks);error=plan==null}){Text("Training generieren")}
            if(error && plan==null) Text("Keine passende Übung gefunden. Bitte Fokus, Bereich oder Equipment ändern oder Regeneration wählen.")
            plan?.let { workout ->
                Text("Vorschau · ${workout.minutes} Minuten",style=MaterialTheme.typography.titleLarge)
                workout.steps.forEachIndexed { i,step ->
                    if(!step.rest) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        ExerciseIllustration(step.exercise,thumbnail=true)
                        Text("${step.exercise.name} · ${step.reps?.let { r -> "$r Wdh. / " } ?: ""}${step.seconds} s",modifier=Modifier.weight(1f))
                        Column {
                            TextButton(onClick={previewHelp=step.exercise}){Text("Anleitung")}
                            if(step.exercise.key !in setOf("warm","cool")) TextButton(onClick={replaceIndex=i}){Text("Tauschen")}
                        }
                    }
                }
                Button(enabled=saved==null && !corrupt,onClick={val initial=ActiveWorkout(workout,System.currentTimeMillis(),respectRecovery=respectRecovery);if(store.save(initial)){resume=initial;restoring=false;running=true;onActive(true)}else error=true}){Text("Training starten")}
                if(error) Text("Training konnte nicht gestartet werden. Speicher prüfen.")
                OutlinedButton(onClick={exportPlan=workout;exporter.launch("MeiWorkout-${workout.minutes}min.fit")}){Text("Garmin FIT exportieren (Beta)")}
                Text("Zeitbasierte Garmin-Intervalle; Wiederholungen und Gewichte als Hinweise.",style=MaterialTheme.typography.labelSmall)
                if(exportStatus.isNotBlank())Text(exportStatus)
            }
        }
    }
    previewHelp?.let { ExerciseHelpDialog(it) { previewHelp = null } }
    val selected=replaceIndex
    val current=plan
    if(selected!=null && current!=null){
        val options=Generator.alternatives(current,selected,equipment).filter{!respectRecovery || current.focus==Focus.RECOVERY || (vm.recovery?.score(it) ?: 0)>=60}
        AlertDialog(onDismissRequest={replaceIndex=null},title={Text("Übung austauschen")},
            text={
                if(options.isEmpty()) Text("Keine geeignete Alternative verfügbar.")
                else LazyColumn(Modifier.heightIn(max=360.dp)){
                    items(options,key={it.key}){ ex ->
                        TextButton(onClick={plan=Generator.replace(current,selected,ex,equipment);replaceIndex=null}){Text(ex.name)}
                    }
                }
            },confirmButton={TextButton(onClick={replaceIndex=null}){Text("Schließen")}})
    }
}
@Composable private fun RunWorkout(initial:ActiveWorkout,vm:EquipmentViewModel,store:ActiveWorkoutStore,restoring:Boolean,onFinish:()->Unit){
    var state by remember { mutableStateOf(initial) }
    var paused by remember { mutableStateOf(restoring) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var checkpointError by remember { mutableStateOf(false) }
    var trainingHelp by remember { mutableStateOf<Exercise?>(null) }
    var confirmExit by remember { mutableStateOf(false) }
    var swapping by remember { mutableStateOf(false) }
    var timerRevision by remember { mutableIntStateOf(0) }
    val equipment by vm.equipment.collectAsState()
    val feedbackContext=LocalContext.current
    val feedbackPrefs=feedbackContext.getSharedPreferences("training_feedback",0)
    var voice by remember{mutableStateOf(feedbackPrefs.getBoolean("voice",false))}
    var vibrate by remember{mutableStateOf(feedbackPrefs.getBoolean("vibration",false))}
    var ttsReady by remember{mutableStateOf(false)}
    var tts by remember{mutableStateOf<TextToSpeech?>(null)}
    DisposableEffect(Unit){
        val engine=TextToSpeech(feedbackContext){status->ttsReady=status==TextToSpeech.SUCCESS}
        tts=engine
        onDispose{engine.stop();engine.shutdown()}
    }
    LaunchedEffect(ttsReady){if(ttsReady){val code=tts?.setLanguage(Locale.GERMANY);if(code==TextToSpeech.LANG_MISSING_DATA || code==TextToSpeech.LANG_NOT_SUPPORTED)ttsReady=false}}
    fun pulse(ms:Long){if(vibrate)runCatching{
        val v=if(Build.VERSION.SDK_INT>=31)feedbackContext.getSystemService(VibratorManager::class.java)?.defaultVibrator else @Suppress("DEPRECATION") (feedbackContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
        v?.vibrate(VibrationEffect.createOneShot(ms,VibrationEffect.DEFAULT_AMPLITUDE))
    }}
    val activity=LocalContext.current as? Activity
    val tone=remember { runCatching { ToneGenerator(AudioManager.STREAM_MUSIC,65) }.getOrNull() }
    DisposableEffect(Unit){
        onDispose { tone?.release() }
    }
    fun commit(next:ActiveWorkout){
        state=next
        checkpointError=!store.save(next)
        if(checkpointError)paused=true
    }
    BackHandler { paused=true;confirmExit=true }
    val plan=state.plan
    val index=state.index
    val step=plan.steps.getOrNull(index)
    LaunchedEffect(index,step?.exercise?.key,voice,ttsReady,paused){
        if(voice && ttsReady && !paused && step!=null){
            val next=plan.steps.getOrNull(index+1)?.exercise?.name.orEmpty()
            val message=step.exercise.name+(step.reps?.let{" — $it Wiederholungen"} ?: "")+(if(next.isNotEmpty())". Danach $next" else "")
            tts?.speak(message,TextToSpeech.QUEUE_FLUSH,null,"step-$index")
        }else if(paused)tts?.stop()
    }
    fun advance(record:Boolean){
        val s=state
        val current=s.plan.steps.getOrNull(s.index) ?: return
        val result=if(record && !current.rest && current.exercise.key !in setOf("warm","cool")){
            s.results+ExerciseResult(sessionId=0,exerciseKey=current.exercise.key,setNumber=s.results.count{it.exerciseKey==current.exercise.key}+1,
                repetitions=s.reps.toIntOrNull()?.coerceAtLeast(0),durationSeconds=s.elapsed,
                weightKg=s.weight.replace(',','.').toDoubleOrNull()?.takeIf{it.isFinite() && it>=0},exertion=s.exertion)
        }else s.results
        val next=s.plan.steps.getOrNull(s.index+1)
        paused=false
        commit(s.copy(index=s.index+1,remaining=next?.seconds ?: 0,elapsed=0,reps=next?.reps?.toString().orEmpty(),weight=next?.exercise?.weight?.toString().orEmpty(),exertion=null,results=result))
    }
    LaunchedEffect(index,paused,timerRevision){
        if(step!=null && !paused){
            val start=SystemClock.elapsedRealtime()
            val original=state.remaining
            while(state.remaining>0 && !paused){
                delay(100)
                val before=state.remaining
                val left=(original-((SystemClock.elapsedRealtime()-start)/1000).toInt()).coerceAtLeast(0)
                if(left<before){
                    commit(state.copy(remaining=left,elapsed=state.elapsed+before-left))
                    if(left in 1..3){if(state.sound)tone?.startTone(ToneGenerator.TONE_PROP_BEEP,100);pulse(80)}
                }
            }
            if(!paused && original>0){if(state.sound)tone?.startTone(ToneGenerator.TONE_PROP_ACK,180);pulse(300)}
            if(!paused && state.autoAdvance && step.reps==null && !step.exercise.advanced)advance(true)
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        if(checkpointError){
            Text("Zwischenstand konnte nicht gespeichert werden.",color=MaterialTheme.colorScheme.error)
            TextButton(onClick={commit(state)}){Text("Erneut speichern")}
        }
        if(step==null){
            Text("Training beendet",style=MaterialTheme.typography.headlineMedium)
            Text("${state.results.size} dokumentierte Sätze")
            if(error)Text("Speichern fehlgeschlagen. Bitte erneut versuchen.")
            Button(enabled=!saving,onClick={
                saving=true
                val end=System.currentTimeMillis()
                vm.save(TrainingSession(createdAtEpochMs=state.started,durationMinutes=((end-state.started)/60000).toInt().coerceAtLeast(1),focus=plan.focus.label,targetArea=plan.area.label,location=plan.location,finishedAtEpochMs=end),state.results){ok->
                    saving=false;error=!ok;if(ok){store.clear();onFinish()}
                }
            }){Text("Training speichern")}
        }else{
            Text("Schritt ${index+1} / ${plan.steps.size}")
            LinearProgressIndicator(progress={index.toFloat()/plan.steps.size},modifier=Modifier.fillMaxWidth())
            Text(step.exercise.name,style=MaterialTheme.typography.headlineMedium)
            TextButton(onClick = { trainingHelp = step.exercise }) { Text("Anleitung") }
            vm.recentSets.filter{it.exerciseKey==step.exercise.key}.maxByOrNull{it.finishedAtEpochMs}?.let{last->
                Text("Zuletzt: "+listOfNotNull(last.repetitions?.let{"$it Wdh."},last.durationSeconds?.let{"$it s"},last.weightKg?.let{"$it kg"},last.exertion?.let{"Anstrengung $it/10"}).joinToString(" · "))
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                FilterChip(state.sound,{commit(state.copy(sound=!state.sound))},label={Text("Ton")})
                FilterChip(state.autoAdvance,{commit(state.copy(autoAdvance=!state.autoAdvance))},label={Text("Auto-Wechsel")})
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                FilterChip(voice,{voice=!voice;feedbackPrefs.edit().putBoolean("voice",voice).apply()},label={Text("Sprache")})
                FilterChip(vibrate,{vibrate=!vibrate;feedbackPrefs.edit().putBoolean("vibration",vibrate).apply()},label={Text("Vibration")})
            }
            if(voice && !ttsReady)Text("Deutsche Sprachausgabe nicht verfügbar oder wird geladen.",style=MaterialTheme.typography.bodySmall)
            plan.steps.getOrNull(index+1)?.let{Text("Als Nächstes: ${it.exercise.name}")}
            Text("%02d:%02d".format(state.remaining/60,state.remaining%60),style=MaterialTheme.typography.displayLarge)
            if(step.reps!=null)OutlinedTextField(state.reps,{commit(state.copy(reps=it.take(6)))},label={Text("Geschaffte Wiederholungen")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            if(step.exercise.weight!=null)OutlinedTextField(state.weight,{commit(state.copy(weight=it.take(12)))},label={Text("Gewicht pro Gerät (kg)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
            if(!step.rest && step.exercise.key !in setOf("warm","cool")){
                Text("Anstrengung (optional, 1–10): "+(state.exertion?.toString() ?: "–"))
                Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                    listOf(3,5,7,9,10).forEach{r->FilterChip(state.exertion==r,{commit(state.copy(exertion=r))},label={Text(r.toString())})}
                }
            }
            Button(onClick={advance(true)}){Text("Abschließen / Weiter")}
            OutlinedButton(enabled=!checkpointError,onClick={paused=!paused}){Text(if(paused)"Fortsetzen" else "Pause")}
            if(step.rest){
                Row{
                    TextButton(onClick={commit(LiveWorkoutEdits.extendRest(state,15));timerRevision++}){Text("+15 s Pause")}
                    TextButton(onClick={commit(LiveWorkoutEdits.extendRest(state,30));timerRevision++}){Text("+30 s Pause")}
                }
            }else if(step.exercise.key !in setOf("warm","cool")){
                TextButton(onClick={paused=true;swapping=true}){Text("Übung austauschen")}
                TextButton(onClick={commit(LiveWorkoutEdits.appendSet(state))}){Text("Zusätzlichen Satz einplanen")}
            }
            TextButton(onClick={advance(false)}){Text("Überspringen")}
            TextButton(onClick={paused=true;confirmExit=true}){Text("Training beenden")}
        }
    }
    if(swapping && step!=null){
        val choices=Generator.alternatives(plan,index,equipment).filter{
            !state.respectRecovery || plan.focus==Focus.RECOVERY || (vm.recovery?.score(it) ?: 0)>=60
        }
        AlertDialog(onDismissRequest={swapping=false},title={Text("Übung austauschen")},text={
            Column{
                Text("Der aktuelle, noch nicht abgeschlossene Satz wird neu begonnen.")
                if(choices.isEmpty())Text("Keine geeignete Alternative verfügbar.")
                LazyColumn(Modifier.heightIn(max=300.dp)){
                    items(choices,key={it.key}){ex->
                        TextButton(onClick={
                            val replacement=Generator.replace(plan,index,ex,equipment)
                            val next=replacement.steps[index]
                            commit(state.copy(plan=replacement,remaining=next.seconds,elapsed=0,reps=next.reps?.toString().orEmpty(),weight=ex.weight?.toString().orEmpty(),exertion=null))
                            swapping=false;timerRevision++
                        }){Text(ex.name)}
                    }
                }
            }
        },confirmButton={TextButton(onClick={swapping=false}){Text("Schließen")}})
    }
    trainingHelp?.let { ExerciseHelpDialog(it) { trainingHelp = null } }
    if(confirmExit)AlertDialog(onDismissRequest={confirmExit=false},title={Text("Training beenden?")},text={Text("Bisherige Sätze können gespeichert werden.")},
        confirmButton={TextButton(onClick={confirmExit=false;commit(state.copy(index=plan.steps.size))}){Text("Beenden")}},
        dismissButton={TextButton(onClick={confirmExit=false}){Text("Zurück (pausiert)")}})
}
@Composable fun HistoryScreen(vm:EquipmentViewModel){
    val sessions by vm.sessions.collectAsState()
    var showBenchmarks by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }
    var imported by remember{mutableStateOf<List<ImportedActivity>>(emptyList())}
    var importStatus by remember{mutableStateOf("")}
    val importContext=LocalContext.current
    val importScope=rememberCoroutineScope()
    val fitPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)importScope.launch{
            try{imported=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){
                val data=checkNotNull(importContext.contentResolver.openInputStream(uri)).use{input->
                    val out=java.io.ByteArrayOutputStream();val buf=ByteArray(8192)
                    while(true){val n=input.read(buf);if(n<0)break;require(out.size()+n<=20_000_000);out.write(buf,0,n)};out.toByteArray()
                };FitActivity.decode(data)
            };importStatus=""}catch(e:Exception){importStatus="FIT-Datei ungültig oder nicht unterstützt."}
        }
    }
    LaunchedEffect(Unit){vm.refreshRecovery()}
    if(showBenchmarks){BenchmarkScreen(vm){showBenchmarks=false};return}
    if(showStats){StatisticsScreen(vm){showStats=false};return}
    if(imported.isNotEmpty())AlertDialog(onDismissRequest={imported=emptyList()},title={Text("Garmin-Aktivitäten importieren?")},text={Text(imported.joinToString("\n"){it.label+" · "+it.seconds/60+" min"})},confirmButton={TextButton(onClick={val pending=imported;imported=emptyList();vm.importActivities(pending){ok->importStatus=if(ok)"Aktivitäten importiert (Duplikate übersprungen)." else "Import fehlgeschlagen."}}){Text("Importieren")}},dismissButton={TextButton(onClick={imported=emptyList()}){Text("Abbrechen")}})
    LazyColumn(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        item {
            Text("Trainingshistorie",style=MaterialTheme.typography.headlineMedium)
            Text("${sessions.size} Einheiten · ${sessions.sumOf{it.durationMinutes}} Minuten")
            Button(onClick={showBenchmarks=true}){Text("Leistungstests und Entwicklung")}
            OutlinedButton(onClick={showStats=true}){Text("Kalender und persönliche Bestleistungen")}
            OutlinedButton(onClick={fitPicker.launch(arrayOf("application/octet-stream","application/vnd.ant.fit","*/*"))}){Text("Garmin FIT-Aktivität importieren")}
            if(importStatus.isNotBlank())Text(importStatus)
            val today=LocalDate.now();val zone=ZoneId.systemDefault()
            Text("Letzte 4 Kalenderwochen",style=MaterialTheme.typography.titleMedium)
            (3 downTo 0).forEach{offset->
                val day=today.minusWeeks(offset.toLong())
                val week=WeeklyPlanner.completedThisWeek(sessions,day,zone)
                Text("${day.minusDays((day.dayOfWeek.value-1).toLong())}: ${week.size} Einheiten · ${week.sumOf{it.durationMinutes}} min")
            }
        }
        item {
            Text("Geschätzte Regeneration",style=MaterialTheme.typography.titleLarge)
            Text("Orientierungswerte aus absolvierten Sätzen, keine Messung deiner tatsächlichen Erholung.",style=MaterialTheme.typography.bodySmall)
            vm.recovery?.mostLoaded?.forEach{state->
                Text(state.muscle.label+" · "+state.readiness+" %")
                LinearProgressIndicator(progress={state.readiness/100f},modifier=Modifier.fillMaxWidth())
                Spacer(Modifier.height(5.dp))
            }
        }
        items(sessions,key={it.id}){s-> ElevatedCard { Column(Modifier.fillMaxWidth().padding(12.dp)){Text(s.focus+" · "+s.targetArea);Text("${s.durationMinutes} min · ${s.location.name}");Text(DateFormat.getDateTimeInstance().format(Date(s.createdAtEpochMs))) } } }
    }
}

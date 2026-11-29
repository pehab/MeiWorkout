package de.pehab.meiworkout

import android.os.SystemClock
import android.media.AudioManager
import android.media.ToneGenerator
import android.app.Activity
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
    LaunchedEffect(Unit){vm.refreshRecovery()}
    val sessions by vm.sessions.collectAsState()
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
    var replaceIndex by remember { mutableStateOf<Int?>(null) }
    var running by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    if(running && plan!=null){
        RunWorkout(plan!!,vm){running=false;plan=null;onActive(false)}
    }else{
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text("Training planen",style=MaterialTheme.typography.headlineMedium)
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
                val suggestion=phase?.let{RacePlanning.adjust(baseSuggestion,it,snapshot)} ?: baseSuggestion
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
            Choices("Intensität",Effort.entries,effort,{effort=it;plan=null}){it.label}
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Checkbox(checked=respectRecovery,onCheckedChange={respectRecovery=it;plan=null})
                Text("Regeneration berücksichtigen",modifier=Modifier.padding(top=12.dp))
            }
            if(respectRecovery) vm.recovery?.let{snapshot->
                val tired=snapshot.mostLoaded.filter{it.readiness<60}
                if(tired.isNotEmpty()) Text("Heute eher schonen: "+tired.joinToString{it.muscle.label})
            }
            Button(enabled=!respectRecovery || vm.recovery!=null,onClick={plan=Generator.create(focus,area,minutes,location,effort,equipment,recovery=if(respectRecovery)vm.recovery else null,history=vm.recentSets);error=plan==null}){Text("Training generieren")}
            if(error && plan==null) Text("Keine passende Übung gefunden. Bitte Fokus, Bereich oder Equipment ändern oder Regeneration wählen.")
            plan?.let { workout ->
                Text("Vorschau · ${workout.minutes} Minuten",style=MaterialTheme.typography.titleLarge)
                workout.steps.forEachIndexed { i,step ->
                    if(!step.rest) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        ExerciseIllustration(step.exercise,thumbnail=true)
                        Text("${step.exercise.name} · ${step.reps?.let { r -> "$r Wdh. / " } ?: ""}${step.seconds} s",modifier=Modifier.weight(1f))
                        if(step.exercise.key !in setOf("warm","cool")) TextButton(onClick={replaceIndex=i}){Text("Tauschen")}
                    }
                }
                Button(onClick={running=true;onActive(true)}){Text("Training starten")}
                OutlinedButton(onClick={exportPlan=workout;exporter.launch("MeiWorkout-${workout.minutes}min.fit")}){Text("Garmin FIT exportieren (Beta)")}
                Text("Zeitbasierte Garmin-Intervalle; Wiederholungen und Gewichte als Hinweise.",style=MaterialTheme.typography.labelSmall)
                if(exportStatus.isNotBlank())Text(exportStatus)
            }
        }
    }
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
@Composable private fun RunWorkout(plan:WorkoutPlan,vm:EquipmentViewModel,onFinish:()->Unit){
    var index by remember { mutableIntStateOf(0) }
    var started by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var remaining by remember { mutableIntStateOf(plan.steps[0].seconds) }
    var paused by remember { mutableStateOf(false) }
    var reps by remember { mutableStateOf(plan.steps[0].reps?.toString().orEmpty()) }
    var weight by remember { mutableStateOf(plan.steps[0].exercise.weight?.toString().orEmpty()) }
    var exertion by remember { mutableStateOf<Int?>(null) }
    val results=remember { mutableStateListOf<ExerciseResult>() }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }
    var sound by remember { mutableStateOf(true) }
    var autoAdvance by remember { mutableStateOf(true) }
    val activity=LocalContext.current as? Activity
    val tone=remember { runCatching { ToneGenerator(AudioManager.STREAM_MUSIC,65) }.getOrNull() }
    DisposableEffect(Unit){
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);tone?.release() }
    }
    BackHandler { paused=true;confirmExit=true }
    val step=plan.steps.getOrNull(index)
    fun advance(record:Boolean){
        if(step==null)return
        if(record && !step.rest && step.exercise.key !in listOf("warm","cool")){
            results.add(ExerciseResult(sessionId=0,exerciseKey=step.exercise.key,setNumber=results.count{it.exerciseKey==step.exercise.key}+1,repetitions=reps.toIntOrNull()?.coerceAtLeast(0),durationSeconds=step.seconds-remaining,weightKg=weight.replace(',','.').toDoubleOrNull()?.takeIf{it>=0},exertion=exertion))
        }
        index++
        exertion=null
        plan.steps.getOrNull(index)?.let { remaining=it.seconds;reps=it.reps?.toString().orEmpty();weight=it.exercise.weight?.toString().orEmpty() }
        paused=false
    }
    LaunchedEffect(index,paused){
        if(step!=null && !paused){
            val deadline=SystemClock.elapsedRealtime()+remaining*1000L
            while(remaining>0){
                val before=remaining
                delay(100)
                remaining=((deadline-SystemClock.elapsedRealtime()+999)/1000).coerceAtLeast(0).toInt()
                if(sound && remaining in 1..3 && before!=remaining) tone?.startTone(ToneGenerator.TONE_PROP_BEEP,100)
            }
            if(sound) tone?.startTone(ToneGenerator.TONE_PROP_ACK,180)
            // Repetition sets always require manual confirmation.
            if(autoAdvance && step.reps==null && !step.exercise.advanced) advance(true)
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        if(step==null){
            Text("Training beendet",style=MaterialTheme.typography.headlineMedium)
            Text("${results.size} dokumentierte Sätze")
            if(error) Text("Speichern fehlgeschlagen. Bitte erneut versuchen.")
            Button(enabled=!saving,onClick={
                saving=true
                val end=System.currentTimeMillis()
                vm.save(TrainingSession(createdAtEpochMs=started,durationMinutes=((end-started)/60000).toInt().coerceAtLeast(1),focus=plan.focus.label,targetArea=plan.area.label,location=plan.location,finishedAtEpochMs=end),results.toList()){ok->saving=false;error=!ok;if(ok)onFinish()}
            }){Text("Training speichern")}
        }else{
            Text("Schritt ${index+1} / ${plan.steps.size}")
            LinearProgressIndicator(progress={index.toFloat()/plan.steps.size},modifier=Modifier.fillMaxWidth())
            Text(step.exercise.name,style=MaterialTheme.typography.headlineMedium)
            Text(step.exercise.cue)
            ExerciseIllustration(step.exercise)
            ExerciseMotion(step.exercise.key)
            val previous=vm.recentSets.filter{it.exerciseKey==step.exercise.key}.maxByOrNull{it.finishedAtEpochMs}
            previous?.let{last->
                Text("Zuletzt: "+listOfNotNull(last.repetitions?.let{"$it Wdh."},last.durationSeconds?.let{"$it s"},last.weightKg?.let{"$it kg"},last.exertion?.let{"Anstrengung $it/10"}).joinToString(" · "),style=MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                FilterChip(selected=sound,onClick={sound=!sound},label={Text("Ton")})
                FilterChip(selected=autoAdvance,onClick={autoAdvance=!autoAdvance},label={Text("Auto-Wechsel")})
            }
            plan.steps.getOrNull(index+1)?.let{Text("Als Nächstes: ${it.exercise.name}",style=MaterialTheme.typography.bodyMedium)}
            Text("%02d:%02d".format(remaining/60,remaining%60),style=MaterialTheme.typography.displayLarge)
            if(step.reps!=null) OutlinedTextField(reps,{reps=it},label={Text("Geschaffte Wiederholungen")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            if(step.exercise.weight!=null) OutlinedTextField(weight,{weight=it},label={Text("Gewicht pro Gerät (kg)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
            if(!step.rest && step.exercise.key !in setOf("warm","cool") && step.reps!=null){
                Text("Anstrengung (optional, 1–10): "+(exertion?.toString() ?: "–"))
                Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                    listOf(3,5,7,9,10).forEach{r->FilterChip(exertion==r,{exertion=r},label={Text(r.toString())})}
                }
            }
            Button(onClick={advance(true)}){Text("Abschließen / Weiter")}
            OutlinedButton(onClick={paused=!paused}){Text(if(paused)"Fortsetzen" else "Pause")}
            TextButton(onClick={advance(false)}){Text("Überspringen")}
            TextButton(onClick={paused=true;confirmExit=true}){Text("Training beenden")}
        }
    }
    if(confirmExit) AlertDialog(onDismissRequest={confirmExit=false;paused=false},title={Text("Training beenden?")},text={Text("Bisherige Sätze können gespeichert werden.")},confirmButton={TextButton(onClick={confirmExit=false;index=plan.steps.size}){Text("Beenden")}},dismissButton={TextButton(onClick={confirmExit=false;paused=false}){Text("Fortsetzen")}})
}
@Composable fun HistoryScreen(vm:EquipmentViewModel){
    val sessions by vm.sessions.collectAsState()
    var showBenchmarks by remember { mutableStateOf(false) }
    LaunchedEffect(Unit){vm.refreshRecovery()}
    if(showBenchmarks){BenchmarkScreen(vm){showBenchmarks=false};return}
    LazyColumn(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        item {
            Text("Trainingshistorie",style=MaterialTheme.typography.headlineMedium)
            Text("${sessions.size} Einheiten · ${sessions.sumOf{it.durationMinutes}} Minuten")
            Button(onClick={showBenchmarks=true}){Text("Leistungstests und Entwicklung")}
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

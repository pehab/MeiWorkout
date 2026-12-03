package de.pehab.meiworkout

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId
import java.time.Instant

@Composable fun BenchmarkScreen(vm:EquipmentViewModel,onBack:()->Unit){
    val equipment by vm.equipment.collectAsState()
    val results by vm.benchmarks.collectAsState()
    var selected by remember{mutableStateOf<Benchmark?>(null)}
    val today=LocalDate.now();val zone=ZoneId.systemDefault()
    BackHandler { if(selected!=null)selected=null else onBack() }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        item{
            TextButton(onClick=onBack){Text("Zurück")}
            Text("Leistungstests",style=MaterialTheme.typography.headlineMedium)
            Text("Initiale Referenzwerte und Wiederholung alle 28 Tage. Nur ausgeruht testen, bei Schmerzen oder Schwindel abbrechen.")
        }
        items(Benchmark.entries,key={it.name}){test->
            val history=results.filter{it.testKey==test.name}
            val available=test in Performance.available(equipment)
            ElevatedCard{Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                Text(test.title,style=MaterialTheme.typography.titleMedium)
                Text(if(history.isEmpty())"Initialtest offen" else if(Performance.due(test,results,today,zone))"Wiederholung fällig" else "Nächster Test: "+Instant.ofEpochMilli(history.first().measuredAt).atZone(zone).toLocalDate().plusDays(28))
                history.firstOrNull()?.let{Text("Zuletzt: ${it.value} ${test.unit}")}
                Performance.change(test,results)?.let{Text("Entwicklung seit Ersttest: %+.1f %%".format(it))}
                if(history.size>=2){
                    val points=history.take(12).reversed().map{it.value}
                    val color=MaterialTheme.colorScheme.primary
                    Canvas(Modifier.fillMaxWidth().height(64.dp)){
                        val max=points.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
                        val coords=points.mapIndexed{i,v->Offset(i*size.width/(points.size-1),size.height-(v/max*size.height*.9).toFloat())}
                        coords.zipWithNext().forEach{(a,b)->drawLine(color,a,b,3.dp.toPx())}
                        coords.forEach{drawCircle(color,3.dp.toPx(),it)}
                    }
                }
                history.take(3).forEach{Text("${Instant.ofEpochMilli(it.measuredAt).atZone(zone).toLocalDate()}: ${it.value} ${test.unit}",style=MaterialTheme.typography.bodySmall)}
                Button(enabled=available,onClick={selected=test}){Text(if(available)"Test erfassen" else "Equipment fehlt")}
            }}
        }
    }
    selected?.let{test->BenchmarkDialog(test,vm){selected=null}}
}
@Composable private fun BenchmarkDialog(test:Benchmark,vm:EquipmentViewModel,onClose:()->Unit){
    var value by remember{mutableStateOf("")}
    var start by remember{mutableLongStateOf(0L)}
    var seconds by remember{mutableIntStateOf(0)}
    var saving by remember{mutableStateOf(false)}
    var failed by remember{mutableStateOf(false)}
    LaunchedEffect(start){
        if(start>0)while(true){seconds=((SystemClock.elapsedRealtime()-start)/1000).toInt();delay(200)}
    }
    val parsed=value.replace(',','.').toDoubleOrNull()
    AlertDialog(onDismissRequest={if(!saving)onClose()},title={Text(test.title)},text={
        Column(
            Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(test.protocol)
            Text(test.measurementRule)
            Text("Bei Schmerzen, Schwindel oder Technikverlust abbrechen.")
            var showHelp by remember { mutableStateOf(false) }
            TextButton(onClick = { showHelp = !showHelp }) {
                Text(if (showHelp) "Übungsanleitung ausblenden" else "Übungsanleitung anzeigen")
            }
            if (showHelp) ExerciseHelp(test.exercise)
            Text("Stoppuhr: %02d:%02d".format(seconds/60,seconds%60),style=MaterialTheme.typography.titleLarge)
            OutlinedButton(onClick={if(start==0L){seconds=0;start=SystemClock.elapsedRealtime()}else{start=0L;if(test.unit=="s")value=seconds.toString()}}){Text(if(start==0L)"Stoppuhr starten" else "Stopp")}
            OutlinedTextField(value,{value=it},label={Text("Ergebnis (${test.unit})")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true)
            if(failed)Text("Speichern fehlgeschlagen.")
        }
    },confirmButton={TextButton(enabled=!saving && start==0L && parsed!=null && test.valid(parsed),onClick={
        saving=true;vm.saveBenchmark(test,parsed!!){ok->saving=false;failed=!ok;if(ok)onClose()}
    }){Text("Speichern")}},dismissButton={TextButton(enabled=!saving,onClick=onClose){Text("Abbrechen")}})
}

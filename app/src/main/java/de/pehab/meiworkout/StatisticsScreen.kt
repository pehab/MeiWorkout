package de.pehab.meiworkout
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.*
import java.util.Locale

@Composable fun StatisticsScreen(vm:EquipmentViewModel,onBack:()->Unit){
    val sessions by vm.sessions.collectAsState()
    val sets by vm.allSets.collectAsState()
    val zone=ZoneId.systemDefault()
    var month by remember{mutableStateOf(YearMonth.now())}
    var query by remember{mutableStateOf("")}
    var selected by remember{mutableStateOf<ExerciseRecord?>(null)}
    val catalog=remember{Catalog.exercises.associateBy{it.key}}
    val records=remember(sets){Statistics.records(sets)}
    val monthly=remember(sessions,month){sessions.filter{YearMonth.from(Statistics.date(it.createdAtEpochMs,zone))==month}}
    val days=monthly.groupBy{Statistics.date(it.createdAtEpochMs,zone).dayOfMonth}
    val recent=sets.filter{it.finishedAtEpochMs>=System.currentTimeMillis()-28L*86400000}
    val muscles=remember(recent){Statistics.muscleMinutes(recent).entries.sortedByDescending{it.value}}
    LazyColumn(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        item{
            TextButton(onClick=onBack){Text("Zurück")}
            Text("Leistungsstatistik",style=MaterialTheme.typography.headlineMedium)
            Row{TextButton(onClick={month=month.minusMonths(1)}){Text("‹")};Text(month.toString(),Modifier.weight(1f).padding(12.dp));TextButton(onClick={month=month.plusMonths(1)}){Text("›")}}
            Text("${monthly.size} Einheiten · ${monthly.sumOf{it.durationMinutes}} min")
            Text("Mo     Di     Mi     Do     Fr     Sa     So")
            val first=month.atDay(1).dayOfWeek.value-1
            val cells=List(first){0}+(1..month.lengthOfMonth()).toList()
            cells.chunked(7).forEach{week->
                Row(Modifier.fillMaxWidth()){
                    (week+List(7-week.size){0}).forEach{day->
                        Text(if(day==0)"" else "$day"+(if(day in days)" •" else ""),Modifier.weight(1f).padding(vertical=5.dp),color=if(day in days)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            Text("• = Trainingstag",style=MaterialTheme.typography.bodySmall)
            Text("Muskelbelastung · 28 Tage",style=MaterialTheme.typography.titleLarge)
            Text("Geschätzte gewichtete Aktivitätsminuten, keine direkte physiologische Messung.",style=MaterialTheme.typography.bodySmall)
            val max=muscles.firstOrNull()?.value?.coerceAtLeast(1.0) ?: 1.0
            muscles.forEach{(m,v)->Text(m.label+" · "+String.format(Locale.GERMANY,"%.1f min",v));LinearProgressIndicator(progress={(v/max).toFloat()},modifier=Modifier.fillMaxWidth())}
            Text("Persönliche Bestleistungen",style=MaterialTheme.typography.titleLarge)
            OutlinedTextField(query,{query=it},label={Text("Übung suchen")},singleLine=true)
        }
        items(records.filter{(catalog[it.key]?.name ?: it.key).contains(query,true)},key={it.key}){r->
            ElevatedCard(onClick={selected=r},modifier=Modifier.fillMaxWidth()){
                Column(Modifier.padding(12.dp)){
                    Text(catalog[r.key]?.name ?: r.key)
                    Text(listOfNotNull(r.reps?.let{"$it Wdh."},r.seconds?.let{"$it s"},r.weight?.let{"$it kg"}).joinToString(" · "))
                    Text("${r.sets} dokumentierte Sätze",style=MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
    selected?.let{r->AlertDialog(onDismissRequest={selected=null},title={Text(catalog[r.key]?.name ?: r.key)},text={
        LazyColumn(Modifier.heightIn(max=360.dp)){items(r.history.take(100)){s->
            Text(Statistics.date(s.finishedAtEpochMs,zone).toString()+" · "+listOfNotNull(s.repetitions?.let{"$it Wdh."},s.durationSeconds?.let{"$it s"},s.weightKg?.let{"$it kg"}).joinToString(" / "))
        }}
    },confirmButton={TextButton(onClick={selected=null}){Text("Schließen")}})}
}

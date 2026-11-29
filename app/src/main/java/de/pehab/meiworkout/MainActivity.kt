package de.pehab.meiworkout

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import de.pehab.meiworkout.data.*
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EquipmentViewModel(private val db: WorkoutDatabase,val appContext:android.content.Context): ViewModel() {
    val equipment = db.equipment().observeAll().stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())
    val sessions = db.sessions().observeSessions().stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
    fun save(session: TrainingSession, results: List<ExerciseResult>, done: (Boolean)->Unit) {
        viewModelScope.launch {
            try { db.sessions().saveCompleted(session, results); refreshRecovery(); done(true) }
            catch (e: Exception) { done(false) }
        }
    }
    val benchmarks=db.performance().observeAll().stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
    fun saveBenchmark(test:Benchmark,value:Double,done:(Boolean)->Unit){
        if(!test.valid(value)){done(false);return}
        viewModelScope.launch {
            try { db.performance().insert(PerformanceResult(testKey=test.name,measuredAt=System.currentTimeMillis(),value=value));done(true) }
            catch(e:Exception){done(false)}
        }
    }
    var recentSets by mutableStateOf<List<CompletedSet>>(emptyList())
        private set
    var recovery by mutableStateOf<RecoverySnapshot?>(null)
        private set
    fun refreshRecovery(){
        viewModelScope.launch {
            val now=System.currentTimeMillis()
            recentSets=db.sessions().completedSetsSince(now-28L*86400000)
            recovery=RecoveryEngine.evaluate(recentSets,now)
        }
    }
    fun add(name: String, location: TrainingLocation) {
        if (name.isBlank()) return
        viewModelScope.launch {
            db.equipment().insert(Equipment(name=name.trim(),type=EquipmentType.OTHER,location=location))
        }
    }
    fun remove(item: Equipment) { viewModelScope.launch { db.equipment().delete(item) } }
}
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = WorkoutDatabase.get(applicationContext)
        setContent {
            val vm: EquipmentViewModel = viewModel(factory=object: ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T: ViewModel> create(modelClass: Class<T>): T = EquipmentViewModel(db,applicationContext) as T
            })
            MaterialTheme(colorScheme=darkColorScheme()) { MeiWorkoutScreen(vm) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun MeiWorkoutScreen(vm: EquipmentViewModel) {
    var selectedTab by remember { mutableIntStateOf(if(ActiveWorkoutStore(vm.appContext).exists())2 else 0) }
    val tabs=listOf("Start","Equipment","Training","Statistik","Übungen")
    var workoutActive by remember { mutableStateOf(false) }
    Scaffold(topBar={TopAppBar(title={Text("MeiWorkout")})},
        bottomBar={NavigationBar {
            tabs.forEachIndexed { index,title ->
                NavigationBarItem(selected=selectedTab==index,onClick={if (!workoutActive) selectedTab=index},
                    icon={Text((index+1).toString())},label={Text(title)})
            }
        }}) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when(selectedTab) {
                0 -> Column(Modifier.padding(20.dp), verticalArrangement=Arrangement.spacedBy(16.dp)) {
                    Text("Dein OCR-Training",style=MaterialTheme.typography.headlineMedium)
                    Text("Erstelle dein individuelles OCR-Training.")
                    Button(onClick={selectedTab=2}) { Text("Training planen") }
                    UpdatePanel()
                    Button(onClick={selectedTab=1}) { Text("Equipment ansehen") }
                    OutlinedButton(onClick={selectedTab=4}) { Text("Übungsbibliothek") }
                }
                1 -> EquipmentScreen(vm)
                2 -> WorkoutScreen(vm) { workoutActive = it }
                3 -> HistoryScreen(vm)
                else -> ExerciseLibraryScreen(vm)
            }
        }
    }
}
@Composable fun EquipmentScreen(vm: EquipmentViewModel) {
    val equipment by vm.equipment.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf<TrainingLocation?>(null) }
    Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("Mein Equipment",style=MaterialTheme.typography.headlineSmall,modifier=Modifier.weight(1f))
            IconButton(onClick={showAdd=true}) { Icon(Icons.Default.Add,contentDescription="Equipment hinzufügen") }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            listOf(null,TrainingLocation.INDOOR,TrainingLocation.OUTDOOR).forEach { option ->
                FilterChip(selected=filter==option,onClick={filter=option},
                    label={Text(option?.name ?: "Alle")})
            }
        }
        LazyColumn(verticalArrangement=Arrangement.spacedBy(6.dp)) {
            items(equipment.filter { filter==null || it.location==filter || it.location==TrainingLocation.BOTH },
                key={it.id}) { item ->
                ElevatedCard {
                    Row(Modifier.fillMaxWidth().padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.name)
                            Text("${item.quantity} × · ${item.location.name}",style=MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick={vm.remove(item)}) { Icon(Icons.Default.Delete,contentDescription="${item.name} löschen") }
                    }
                }
            }
        }
    }
    if(showAdd) {
        var name by remember { mutableStateOf("") }
        var location by remember { mutableStateOf(TrainingLocation.INDOOR) }
        AlertDialog(onDismissRequest={showAdd=false},title={Text("Equipment hinzufügen")},
            text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name,{name=it},label={Text("Name")},singleLine=true)
                Row {
                    TrainingLocation.entries.forEach { option ->
                        FilterChip(selected=location==option,onClick={location=option},label={Text(option.name)})
                    }
                }
            }},confirmButton={TextButton(onClick={vm.add(name,location);showAdd=false},enabled=name.isNotBlank()){Text("Speichern")}},
            dismissButton={TextButton(onClick={showAdd=false}){Text("Abbrechen")}})
    }
}

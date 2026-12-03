package de.pehab.meiworkout

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Edit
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
import androidx.room.withTransaction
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
    fun importActivities(activities:List<ImportedActivity>,done:(Boolean)->Unit){
        viewModelScope.launch{
            try{db.withTransaction{activities.forEach{db.sessions().saveCompleted(it.session(),listOf(it.result()))}};refreshRecovery();done(true)}
            catch(e:Exception){done(false)}
        }
    }
    val allSets=db.sessions().observeCompletedSets().stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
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
    fun saveEquipment(item:Equipment){
        viewModelScope.launch { if(item.id==0L)db.equipment().insert(item) else db.equipment().update(item) }
    }
    fun exportBackup(uri:android.net.Uri,done:(Boolean)->Unit){
        viewModelScope.launch { done(runCatching{ BackupService.export(db,appContext,uri) }.isSuccess) }
    }
    fun importBackup(uri:android.net.Uri,done:(Boolean)->Unit){
        viewModelScope.launch { val ok=runCatching{ BackupService.restore(db,appContext,uri) }.isSuccess; if(ok)refreshRecovery();done(ok) }
    }
    fun remove(item: Equipment) { viewModelScope.launch { db.equipment().delete(item) } }
}
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Android only honors this window flag while this activity is visible.
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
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
    var showBackup by remember { mutableStateOf(false) }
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
                0 -> Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement=Arrangement.spacedBy(16.dp)) {
                    Text("Dein OCR-Training",style=MaterialTheme.typography.headlineMedium)
                    Text("Erstelle dein individuelles OCR-Training.")
                    Button(onClick={selectedTab=2}) { Text("Training planen") }
                    UpdatePanel()
                    Button(onClick={selectedTab=1}) { Text("Equipment ansehen") }
                    OutlinedButton(onClick={selectedTab=4}) { Text("Übungsbibliothek") }
                    OutlinedButton(onClick={showBackup=true}) { Text("Datensicherung") }
                    if(showBackup)BackupDialog(vm){showBackup=false}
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
    var editing by remember { mutableStateOf<Equipment?>(null) }
    var deleting by remember { mutableStateOf<Equipment?>(null) }
    var filter by remember { mutableStateOf<TrainingLocation?>(null) }
    Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("Mein Equipment",style=MaterialTheme.typography.headlineSmall,modifier=Modifier.weight(1f))
            IconButton(onClick={editing=Equipment(name="",type=EquipmentType.OTHER,location=TrainingLocation.INDOOR)}) { Icon(Icons.Default.Add,contentDescription="Equipment hinzufügen") }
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
                            Text("${item.quantity} × · ${item.location.name}"+(item.weightKg?.let{" · $it kg"} ?: "")+(item.resistanceLbs?.let{" · $it lbs"} ?: ""),style=MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick={editing=item}) { Icon(Icons.Default.Edit,contentDescription="Equipment bearbeiten") }
                        IconButton(onClick={deleting=item}) { Icon(Icons.Default.Delete,contentDescription="${item.name} löschen") }
                    }
                }
            }
        }
    }
    editing?.let{item->EquipmentEditor(item,{editing=null}){vm.saveEquipment(it);editing=null}}
    deleting?.let{item->AlertDialog(onDismissRequest={deleting=null},title={Text("Equipment löschen?")},text={Text(item.name)},confirmButton={TextButton(onClick={vm.remove(item);deleting=null}){Text("Löschen")}},dismissButton={TextButton(onClick={deleting=null}){Text("Abbrechen")}})}
}
@Composable private fun EquipmentEditor(item:Equipment,onClose:()->Unit,onSave:(Equipment)->Unit){
    var name by remember(item){mutableStateOf(item.name)}
    var location by remember(item){mutableStateOf(item.location)}
    var type by remember(item){mutableStateOf(item.type)}
    var quantity by remember(item){mutableStateOf(item.quantity.toString())}
    var weight by remember(item){mutableStateOf(item.weightKg?.toString().orEmpty())}
    var resistance by remember(item){mutableStateOf(item.resistanceLbs?.toString().orEmpty())}
    var typeMenu by remember{mutableStateOf(false)}
    val q=quantity.toIntOrNull()
    val kg=weight.replace(',','.').toDoubleOrNull()
    val lbs=resistance.toIntOrNull()
    val valid=name.isNotBlank() && q!=null && q in 1..100 && (weight.isBlank() || (kg!=null && kg.isFinite() && kg>0 && kg<=1000)) && (resistance.isBlank() || (lbs!=null && lbs in 1..2000))
    AlertDialog(onDismissRequest=onClose,title={Text("Equipment bearbeiten")},text={
        Column(Modifier.heightIn(max=460.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedTextField(name,{name=it},label={Text("Name")},singleLine=true)
            Text("Katalogübungen werden über den Equipmentnamen zugeordnet. Namen möglichst beibehalten.",style=MaterialTheme.typography.bodySmall)
            Box{OutlinedButton(onClick={typeMenu=true}){Text("Typ: "+type.name)}
                DropdownMenu(expanded=typeMenu,onDismissRequest={typeMenu=false}){
                    EquipmentType.entries.forEach{t->DropdownMenuItem(text={Text(t.name)},onClick={type=t;typeMenu=false})}
                }
            }
            TrainingLocation.entries.forEach{loc->FilterChip(location==loc,{location=loc},label={Text(loc.name)})}
            OutlinedTextField(quantity,{quantity=it},label={Text("Anzahl")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            OutlinedTextField(weight,{weight=it},label={Text("Gewicht kg (optional)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
            OutlinedTextField(resistance,{resistance=it},label={Text("Widerstand lbs (optional)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
        }
    },confirmButton={TextButton(enabled=valid,onClick={onSave(item.copy(name=name.trim(),type=type,location=location,quantity=q!!,weightKg=kg,resistanceLbs=lbs))}){Text("Speichern")}},dismissButton={TextButton(onClick=onClose){Text("Abbrechen")}})
}

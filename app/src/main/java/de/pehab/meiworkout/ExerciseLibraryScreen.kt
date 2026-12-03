package de.pehab.meiworkout

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import de.pehab.meiworkout.data.TrainingLocation

@Composable fun ExerciseLibraryScreen(vm:EquipmentViewModel){
    val equipment by vm.equipment.collectAsState()
    val artworkInstalled=remember{ExerciseArtwork.installed(vm.appContext)}
    fun hasPicture(ex:Exercise)=PoseCoverage.hasFrames(ex.key) || IllustrationLibrary.resolve(ex.key)!=null || (artworkInstalled && ExerciseArtwork.resolve(ex.key)!=null)
    var approved by remember{mutableStateOf(TrainingProfile.approvals(vm.appContext))}
    var confirmApproval by remember{mutableStateOf<Exercise?>(null)}
    var query by remember { mutableStateOf("") }
    var animated by remember { mutableStateOf(false) }
    var illustrated by remember { mutableStateOf(false) }
    var availableOnly by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Exercise?>(null) }
    val filtered=remember(query,animated,illustrated,availableOnly,equipment){
        Catalog.exercises.filter { ex ->
            val fits=ex.equipment==null || listOf(TrainingLocation.INDOOR,TrainingLocation.OUTDOOR).any{loc->
                (!ex.outdoor || loc==TrainingLocation.OUTDOOR) &&
                equipment.filter{it.name==ex.equipment && (it.location==loc || it.location==TrainingLocation.BOTH)}.sumOf{it.quantity}>=ex.count
            }
            (query.isBlank() || listOf(ex.name,ex.area.label,ex.equipment.orEmpty()).any{it.contains(query,true)}) &&
                (!animated || MotionLibrary.resolve(ex.key)!=null) && (!illustrated || hasPicture(ex)) && (!availableOnly || fits)
        }.sortedBy{it.name}
    }
    Column(Modifier.fillMaxSize().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        Text("Übungsbibliothek",style=MaterialTheme.typography.headlineSmall)
        OutlinedTextField(query,{query=it},label={Text("Übung suchen")},singleLine=true,modifier=Modifier.fillMaxWidth())
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
            FilterChip(animated,{animated=!animated},label={Text("Animiert")})
            FilterChip(availableOnly,{availableOnly=!availableOnly},label={Text("Mein Equipment")})
        }
        FilterChip(illustrated,{illustrated=!illustrated},label={Text("Mit Bild")})
        Text("${filtered.size} von ${Catalog.exercises.size} Übungen")
        LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
            items(filtered,key={it.key}){ex->
                ElevatedCard(onClick={selected=ex},modifier=Modifier.fillMaxWidth()){
                    Row(Modifier.fillMaxWidth().padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        ExerciseIllustration(ex,thumbnail=true)
                        Column(Modifier.weight(1f)){
                        Text(ex.name,style=MaterialTheme.typography.titleMedium)
                        Text(ex.area.label+" · "+(ex.equipment ?: "Körpergewicht"),style=MaterialTheme.typography.bodySmall)
                        if(MotionLibrary.resolve(ex.key)!=null)Text("Bewegungsansicht verfügbar",style=MaterialTheme.typography.labelSmall)
                        else if(hasPicture(ex))Text("Übungsbild verfügbar",style=MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
    selected?.let{ex->
        AlertDialog(onDismissRequest={selected=null},title={Text(ex.name)},text={
            Column(Modifier.heightIn(max=430.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text(ex.area.label+" · "+ex.focuses.joinToString{it.label})
                Text(ex.equipment?.let{"Equipment: $it (${ex.count} ×)"} ?: "Ohne Equipment")
                Text(if(ex.outdoor)"Nur Outdoor" else "Indoor oder Outdoor, abhängig vom Equipment")
                if(TrainingProfile.requiresApproval(ex)){
                    Text("Fortgeschritten – erst nach sicher beherrschter Technik")
                    FilterChip(ex.key in approved,{if(ex.key in approved){TrainingProfile.approve(vm.appContext,ex.key,false);approved=TrainingProfile.approvals(vm.appContext)}else confirmApproval=ex},label={Text(if(ex.key in approved)"Für Planung freigegeben" else "Technik freigeben")})
                }
                Text("Muskeln: "+MuscleMap.loadWeights(ex).entries.sortedByDescending{it.value}.joinToString{it.key.label+(if(it.value<1) " (mitwirkend)" else "")})
                ExerciseIllustration(ex)
                if(MotionLibrary.resolve(ex.key)!=null) ExerciseMotion(ex.key,controls=true)
                else Text("Für diese Übung ist noch keine Animation verfügbar.")
                ExerciseInstruction(ex)
            }
        },confirmButton={TextButton(onClick={selected=null}){Text("Schließen")}})
    }
    confirmApproval?.let{ex->AlertDialog(onDismissRequest={confirmApproval=null},title={Text("Technik selbst bestätigen")},text={Text("Nur freigeben, wenn du ${ex.name} mit dem angegebenen Equipment und Gewicht bereits sicher beherrschst. Die App überprüft deine Technik nicht.")},confirmButton={TextButton(onClick={TrainingProfile.approve(vm.appContext,ex.key,true);approved=TrainingProfile.approvals(vm.appContext);confirmApproval=null}){Text("Freigeben")}},dismissButton={TextButton(onClick={confirmApproval=null}){Text("Abbrechen")}})}
}

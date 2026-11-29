package de.pehab.meiworkout.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TrainingLocation { INDOOR, OUTDOOR, BOTH }
enum class EquipmentType { CARDIO, BAR, DUMBBELL, KETTLEBELL, WEIGHT, GRIP, BAND, OBSTACLE, OTHER }

@Entity(tableName = "equipment")
data class Equipment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: EquipmentType,
    val location: TrainingLocation,
    val quantity: Int = 1,
    val weightKg: Double? = null,
    val resistanceLbs: Int? = null
)

object StarterEquipment {
    const val KETTLEBELL_NAME = "Kettlebell 20 kg"
    fun kettlebell() = Equipment(name=KETTLEBELL_NAME,type=EquipmentType.KETTLEBELL,location=TrainingLocation.BOTH,weightKg=20.0)
    fun create(): List<Equipment> = listOf(
        kettlebell(),
        Equipment(name="Rudergerät",type=EquipmentType.CARDIO,location=TrainingLocation.INDOOR),
        Equipment(name="Laufband",type=EquipmentType.CARDIO,location=TrainingLocation.INDOOR),
        Equipment(name="Dip-Stange",type=EquipmentType.BAR,location=TrainingLocation.INDOOR),
        Equipment(name="Klimmzugstange",type=EquipmentType.BAR,location=TrainingLocation.INDOOR),
        Equipment(name="Kurzhantel 4 kg",type=EquipmentType.DUMBBELL,location=TrainingLocation.INDOOR,quantity=2,weightKg=4.0),
        Equipment(name="Kurzhantel 13 kg",type=EquipmentType.DUMBBELL,location=TrainingLocation.INDOOR,weightKg=13.0),
        Equipment(name="Langhantel 10 kg",type=EquipmentType.BAR,location=TrainingLocation.INDOOR,weightKg=10.0),
        Equipment(name="Gewichtsmanschette 3 kg",type=EquipmentType.WEIGHT,location=TrainingLocation.BOTH,quantity=4,weightKg=3.0),
        Equipment(name="Gewichtsweste 10 kg (fest)",type=EquipmentType.WEIGHT,location=TrainingLocation.BOTH,weightKg=10.0),
        Equipment(name="Geschlossenes Resistance-Band",type=EquipmentType.BAND,location=TrainingLocation.BOTH),
        Equipment(name="Springseil",type=EquipmentType.CARDIO,location=TrainingLocation.BOTH)
    ) + (100..300 step 50).map {
        Equipment(name="Griffkrafttrainer $it lbs",type=EquipmentType.GRIP,location=TrainingLocation.BOTH,resistanceLbs=it)
    } + listOf(
        "Ninja Rings","Ninja Wheels","Monkeybars","Himmelsleiter",
        "Ascending Monkeybar","Rotierende Stange","Unendliche Monkeybar",
        "Flying Monkeybar","Cargo Net"
    ).map { Equipment(name=it,type=EquipmentType.OBSTACLE,location=TrainingLocation.OUTDOOR) }
}

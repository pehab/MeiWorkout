package de.pehab.meiworkout

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

data class PoseInstruction(
    val start: String,
    val movement: String,
    val first: String? = null,
    val second: String? = null
)

private val poseSequences = mapOf(
    "heaven" to listOf("ladder1", "ladder2", "ladder3"),
    "flying" to listOf("fly1", "fly2", "fly3"),
    "dbsnatch" to listOf("lift1", "lift2", "lift3", "lift4"),
    "kbclean" to listOf("bell1", "bell2", "bell3"),
    "kbcleanpress" to listOf("bell1", "bell2", "bell3", "bell4", "bell3"),
    "kbsnatch" to listOf("bell1", "bell2", "bell5", "bell4", "bell3"),
    "kbtgu" to listOf("get1", "get2", "get3", "get4", "get5", "get6", "get7"),

    "row" to listOf("rowThighStart", "rowThighFinish", "rowThighStart"),
    "manmaker" to listOf("stand", "push", "pushLow", "push", "stand", "deadLow", "manMakerRow", "rack", "squatRack", "rack", "press", "rack"),
    "dbclean" to listOf("deadLow", "carry", "squatRack", "rack", "press", "rack", "carry"),
    "dbcleanonly" to listOf("hangCleanLoad", "carry", "squatRack", "rack", "carry", "hangCleanLoad"),
    "dbdevil" to listOf("stand", "push", "stand", "deadLow", "carry", "squatRack", "rack", "press", "rack"),
    "snowangel" to listOf("proneArmsBack", "proneT", "proneY", "proneT"),
    "squatcalf" to listOf("stand", "squat", "stand", "calf"),
    "dbsquatcurl" to listOf("carry", "squatWeight", "carry", "curl", "carry")
)
object PoseGuideLibrary {
    private val entries=buildMap<String,PoseInstruction>{
        put("heaven", PoseInstruction(
            "An einer niedrigen, beaufsichtigten Trainingsstation mit geeigneter Matte starten. Die lose Stange im Obergriff fassen und prüfen, dass beide Enden in derselben Raststufe aufliegen.",
            "1. Aus dem Hang Zug und Körperspannung aufbauen. 2. Die Stange mit beiden Händen gleichzeitig aus den Auflagen heben und waagerecht zur nächsten Stufe führen. 3. Beide Enden vollständig auflegen, bevor du wieder in den Hang gehst. Zunächst einzelne Stufen in niedriger Höhe üben.",
            "ladder1", "ladder3"
        ))
        put("flying", PoseInstruction(
            "An zwei niedrigen, fest montierten Querstreben mit geeigneter Matte und Betreuung üben. Den nächsten Griff und den Abstieg vor dem Start prüfen.",
            "1. Mit beiden Händen an der ersten Stange hängen und einen kontrollierten Schwung aufbauen. 2. Auf dem Vorschwung die erste Stange loslassen und beide Hände zur Zielstange führen. 3. Die Zielstange sicher fassen und den Schwung auffangen. Mit kurzem Abstand beginnen und bei unsicherer Reichweite absteigen.",
            "fly1", "fly3"
        ))
        put("dbsnatch", PoseInstruction(
            "Eine leichte Kurzhantel zwischen den Füßen greifen. Hüfte nach hinten führen, Knie beugen und Rücken neutral halten.",
            "1. Beine und Hüfte zügig strecken und die Hantel körpernah nach oben führen. 2. Unter die Hantel kommen und sie mit gestrecktem Arm und leicht gebeugten Knien stabil über der Schulter aufnehmen. 3. Aufrichten. Über die Schulter kontrolliert absenken und neu ansetzen.",
            "lift1", "lift4"
        ))
        put("kbclean", PoseInstruction(
            "Eine leichte Kettlebell einhändig greifen. Hüfte nach hinten schieben und den freien Arm zum Ausbalancieren nutzen.",
            "1. Kettlebell eng zwischen die Beine zurückführen. 2. Hüfte strecken, Ellbogen nah am Rumpf halten und die Hand durch den Griff führen. 3. Die Kugel leise am Unterarm in der Rackposition aufnehmen. Handgelenk gerade halten, dann kontrolliert in den Rückschwung zurückführen.",
            "bell1", "bell3"
        ))
        put("kbcleanpress", PoseInstruction(
            "Mit einer leichten Kettlebell und stabilem Stand beginnen. Clean und Überkopfdrücken zuerst einzeln beherrschen.",
            "1. Die Kugel aus dem Hüftschwung eng in die Rackposition führen. 2. Gesäß und Bauch anspannen und die Kugel ohne Beinschwung über die Schulter drücken. 3. Zur Rackposition zurückführen und kontrolliert absetzen. Die Rippen beim Drücken unten lassen.",
            "bell1", "bell3"
        ))
        put("kbsnatch", PoseInstruction(
            "Eine leichte Kettlebell mit einer Hand greifen und in einen kontrollierten Rückschwung bringen. Erst üben, wenn der einarmige Swing sicher sitzt.",
            "1. Hüfte zügig strecken und die Kugel körpernah steigen lassen. 2. Die Hand durch den Griff führen, bevor die Kugel umschlägt. 3. Mit geradem Handgelenk und gestrecktem Arm über der Schulter stabilisieren. Über die Rackposition absenken und kontrolliert absetzen.",
            "bell1", "bell3"
        ))
        put("kbtgu", PoseInstruction(
            "Für die ersten Durchgänge ohne Last üben. Für die rechte Seite in Rückenlage das rechte Knie beugen, den rechten Fuß aufstellen und den rechten Arm senkrecht halten. Linken Arm und linkes Bein schräg auslegen.",
            "1. Über den linken Ellbogen auf die linke Hand aufrichten. 2. Hüfte anheben und das linke Bein unter dem Körper bis in den Kniestand durchziehen. 3. Oberkörper aufrichten, Fußstellung ausrichten und aus dem Halbkniestand aufstehen. 4. Dieselben Positionen rückwärts durchlaufen und die Seite wechseln. Arm über der Schulter halten und jede Position kurz stabilisieren.",
            "get1", "get7"
        ))

        put("pushup", PoseInstruction("Hände etwa schulterbreit aufsetzen, Beine strecken und Bauch anspannen.", "Brust kontrolliert absenken, Ellbogen schräg nach hinten führen. Den Boden wegdrücken, ohne im Rücken durchzuhängen.", "push", "pushLow"))
        put("pullup", PoseInstruction("Eine sicher erreichbare Stange im Obergriff umfassen, Arme lang und Rumpf ruhig.", "Ellbogen nach unten ziehen, bis das Kinn über der Stange ist. Langsam bis in den Hang absenken. Nicht mit den Beinen anschwingen.", "hang", "hangTop"))
        put("hang", PoseInstruction("Eine sicher erreichbare Stange fest umfassen und die Füße kontrolliert abheben.", "Mit gestreckten Armen ruhig hängen und vor Griffverlust kontrolliert absteigen.", "hang", "hang"))
        put("plank", PoseInstruction("Ellbogen unter den Schultern aufsetzen, Füße auf die Zehen stellen.", "Bauch und Gesäß anspannen, Kopf, Rücken und Beine in einer Linie halten. Weiteratmen und bei absinkendem Becken absetzen.", "forearm", "forearm"))
        put("squat", PoseInstruction("Etwa schulterbreit stehen, Fußsohlen voll belasten.", "Hüfte und Knie gemeinsam beugen, Knie in Richtung der Zehen führen. Über den ganzen Fuß wieder aufrichten. Fersen am Boden lassen.", "stand", "squat"))
        put("rower", PoseInstruction("Füße am Gerät fixieren, Griff mit langen Armen halten und mit neutralem Rücken aus der Hüfte leicht nach vorn neigen.", "Erst mit den Beinen abdrücken, dann den Oberkörper leicht aufrichten und zuletzt den Griff zu den unteren Rippen ziehen. Arme lösen, Hüfte nach vorn neigen, dann Knie beugen.", "rowerCatch", "rowerFinish"))
        put("treadmill", PoseInstruction("Sicherheitsclip befestigen, Band langsam starten und einen sicheren Stand finden.", "Mit vertrautem Tempo gehen oder laufen, nach vorn schauen und mittig auf dem Band bleiben. Vor dem Absteigen das Band stoppen.", "treadA", "treadB"))
        put("manmaker", PoseInstruction("Zwei Hanteln neben dir abstellen, auf freier Bodenfläche starten.", "1. Hände flach auf den Boden setzen und einen Liegestütz machen. 2. Füße wieder heranholen und aufstehen. 3. Hanteln aufnehmen, Hüfte nach hinten führen und Hanteln zum Rumpf ziehen. 4. Aufrichten, Hanteln zu den Schultern führen, Kniebeuge machen und nach dem Aufrichten über Kopf drücken. Den Ablauf erst ohne Last üben.", "push", "manMakerRow"))
        put("dbclean", PoseInstruction("Zwei Hanteln vor den Füßen bereitstellen. Mit neutralem Rücken über Hüfte und Knie absenken und die Hanteln greifen.", "1. Über Beine und Hüfte aufrichten und die Hanteln eng am Körper führen. 2. Die Hanteln an den Schultern aufnehmen, dabei Knie leicht beugen. 3. Stabil aufrichten und die Hanteln kontrolliert über Kopf drücken. Ohne Hohlkreuz arbeiten und in umgekehrter Reihenfolge absetzen.", "deadLow", "press"))
        put("dbcleanonly", PoseInstruction("Mit zwei Hanteln aufrecht stehen, dann Hüfte leicht nach hinten schieben und Knie leicht beugen. Die Hanteln hängen vor den Oberschenkeln.", "1. Hüfte und Knie zügig strecken. 2. Hanteln dicht am Körper führen und mit weichen Knien an den Schultern aufnehmen. 3. Aufrichten und Hanteln kontrolliert bis zu den Oberschenkeln absenken.", "hangCleanLoad", "rack"))
        put("dbdevil", PoseInstruction("Zwei Hanteln neben einer freien Bodenfläche abstellen.", "1. Hände flach auf den Boden setzen und in den hohen Stütz gehen. 2. Füße wieder heranholen und aufstehen. 3. Hanteln aufnehmen, körpernah zu den Schultern umsetzen und stabil über Kopf drücken. Zurück zu den Schultern führen und kontrolliert absetzen. Hände beim Stütz am Boden lassen.", "push", "press"))
        put("dbswing", PoseInstruction("Kurzhantel ausschließlich mit sicherem beidhändigem Griff verwenden. Hüftbreit stehen und die Hüfte mit leicht gebeugten Knien nach hinten führen.", "1. Hantel nah zwischen die Oberschenkel führen. 2. Die Hüfte zügig strecken und das Gewicht mit langen Armen nach vorn bis höchstens Schulterhöhe schwingen lassen. 3. Beim Rückweg erst wieder aus der Hüfte beugen, wenn das Gewicht nah am Körper ist. Arme nicht aktiv hochziehen und sicher absetzen.", "swingDbBack", "swingDbFront"))
        put("row", PoseInstruction("In Schrittstellung die freie Hand am eigenen Oberschenkel abstützen. Die Hüfte nach hinten schieben und die Hantel mit langem Arm halten.", "Den Ellbogen dicht am Körper nach hinten Richtung Hüfte ziehen und die Hantel langsam absenken. Oberkörper ruhig halten.", "rowThighStart", "rowThighFinish"))
        for(key in "scapula".split(" "))put(key,PoseInstruction("Vierfüßler oder hoher Stütz, Arme gerade.","Schulterblätter zusammenführen, dann Boden wegdrücken. Ellbogen bleiben gestreckt.","push","push"))
        for(key in "side_lunge cossack".split(" "))put(key,PoseInstruction("Breiter Stand, Zehen leicht nach außen.","Hüfte zu einer Seite nach hinten unten führen; anderes Bein lang lassen. Zur Mitte zurück.","stand","side"))
        for(key in "single_bridge".split(" "))put(key,PoseInstruction("Rückenlage, ein Fuß am Boden, anderes Bein angehoben.","Becken anheben, ohne es zu verdrehen; langsam absenken.","bridgeLow","bridgeSingle"))
        for(key in "reverse_crunch".split(" "))put(key,PoseInstruction("Rückenlage, Knie über Hüfte, Beine gebeugt.","Becken mit Bauchspannung leicht einrollen, Knie Richtung Brust; kontrolliert zurück.","deadbug","crunch"))
        for(key in "shoulder_tap plankreach".split(" "))put(key,PoseInstruction("Hoher Stütz, Füße breit.","Eine Hand von Boden lösen und Schulter berühren beziehungsweise nach vorn führen, Becken ruhig halten.","push","reach"))
        for(key in "shadow kneebox".split(" "))put(key,PoseInstruction("Aufrechter lockerer Stand, Hände vor Gesicht.","Gerade Schläge locker abwechseln; bei Kniehub den gegenüberliegenden Arm vorführen.","guard","punch"))
        for(key in "skater".split(" "))put(key,PoseInstruction("Leicht gebeugter Stand.","Seitlich auf ein Bein springen, anderes Bein hinterführen; weich landen.","stand","skater"))
        for(key in "broad squat_jump".split(" "))put(key,PoseInstruction("Stabiler Stand, Hüfte und Knie leicht gebeugt.","Arme mitschwingen, kräftig abdrücken; mit gebeugten Knien kontrolliert landen.","squat","jump"))
        for(key in "crab crabreach".split(" "))put(key,PoseInstruction("Sitz, Hände hinter Körper, Füße aufstellen.","Becken anheben; gegengleich Hände und Füße versetzen. Beim Reach einen Arm kontrolliert heben.","crab","crabReach"))
        for(key in "run walkoutdoor shuttle shuttlerun skip".split(" "))put(key,PoseInstruction("Aufrecht stehen, freie Strecke prüfen.","Arme gegengleich führen; kurze kontrollierte Schritte im vorgegebenen Tempo.","walkA","walkB"))
        for(key in "scap_pull".split(" "))put(key,PoseInstruction("Sicherer Hang, Arme gestreckt.","Schultern leicht von Ohren wegziehen, Brust minimal anheben; langsam entspannen.","hang","hangActive"))
        for(key in "support dipshrug".split(" "))put(key,PoseInstruction("Stütz an stabilen Dip-Holmen, Arme gestreckt.","Schultern stabil nach unten halten; beim Schulterheben nur Schulterblätter bewegen.","dipSupport","dipSupport"))
        for(key in "mobshoulder".split(" "))put(key,PoseInstruction("Aufrecht stehen, Arme locker.","Schultern in kleinen schmerzfreien Kreisen vorwärts und rückwärts bewegen.","stand","shrug"))
        for(key in "mobhip".split(" "))put(key,PoseInstruction("Hüftbreiter Stand, Knie locker.","Becken langsam kreisen lassen, Oberkörper ruhig halten.","stand","stand"))
        for(key in "mobankle calfmob".split(" "))put(key,PoseInstruction("Schrittstellung, vorderer Fuß flach auf Boden.","Knie sanft nach vorn über Fuß führen; Ferse bleibt unten.","lunge","ankle"))
        put("mobspine", PoseInstruction("Aufrecht sitzen, Füße aufstellen und Arme vor der Brust kreuzen.", "Brustkorb langsam zu einer Seite drehen, Becken ruhig halten. Zur Mitte zurückkehren und die Seite wechseln.", "seatedRotationStart", "seatedRotationEnd"))
        put("thoracic", PoseInstruction("Seitlich liegen, Knie beugen und aufeinanderlegen. Arme vor der Brust übereinander ausstrecken.", "Oberen Arm im Bogen zur Gegenseite öffnen und mit dem Blick folgen. Beide Knie liegen lassen. Ohne Druck zurückführen und Seiten wechseln.", "openbookA", "openbookB"))
        for(key in "archer".split(" "))put(key,PoseInstruction("Hoher Stütz, Hände deutlich breiter als Schultern.","Gewicht zu einer Seite verlagern und dort Ellbogen beugen; anderen Arm lang lassen.","archerWide","archer"))
        for(key in "hindu".split(" "))put(key,PoseInstruction("Hüfte hoch im umgekehrten V.","Brust bogenförmig zwischen Händen nach vorn führen, dann kontrolliert zur Ausgangsposition.","pike","cobra"))
        for(key in "commando".split(" "))put(key,PoseInstruction("Unterarmstütz, Rumpf stabil.","Nacheinander auf Hände hochdrücken und wieder auf Unterarme absenken; Führungsarm wechseln.","forearm","push"))
        for(key in "heel".split(" "))put(key,PoseInstruction("Rückenlage, Füße aufgestellt, Schultern leicht angehoben.","Rumpf seitlich beugen und abwechselnd Richtung Ferse greifen.","heelStart","heelTap"))
        for(key in "bicycle".split(" "))put(key,PoseInstruction("Rückenlage, Knie gebeugt, Hände locker am Kopf.","Gegenüberliegenden Ellbogen und Knie zusammenführen, anderes Bein lang; Seite wechseln.","bicycleA","bicycleB"))
        for(key in "vup".split(" "))put(key,PoseInstruction("Rückenlage, Arme und Beine lang.","Arme und Beine gleichzeitig Richtung Mitte anheben, kontrolliert absenken.","supine","vup"))
        for(key in "bearhold".split(" "))put(key,PoseInstruction("Vierfüßlerstand, Hände unter Schultern, Knie unter Hüfte.","Knie wenige Zentimeter vom Boden anheben, Rücken neutral halten.","quad","bear"))
        for(key in "stepback".split(" "))put(key,PoseInstruction("Aufrechter Stand.","Rückwärtigen Ausfallschritt machen, aufrichten und hinteres Knie kontrolliert nach vorn heben.","lunge","march"))
        for(key in "singlehinge".split(" "))put(key,PoseInstruction("Stand auf einem Bein, Knie leicht gebeugt.","Hüfte nach hinten führen, Oberkörper und freies Bein bilden eine Linie; wieder aufrichten.","stand","hingeOne"))
        for(key in "walkout".split(" "))put(key,PoseInstruction("Aufrecht stehen, Knie leicht beugen.","Hände zum Boden, nach vorn bis zum hohen Stütz laufen, zurück und aufrichten.","pike","push"))
        for(key in "stepjack".split(" "))put(key,PoseInstruction("Aufrecht, Füße zusammen.","Einen Fuß seitlich herausstellen, Arme anheben, zurück; Seite wechseln, nicht springen.","stand","jack"))
        for(key in "anklehops".split(" "))put(key,PoseInstruction("Aufrechter Stand, Knie weich.","Kleine federnde Sprünge aus Sprunggelenken; leise und kontrolliert landen.","stand","jump"))
        for(key in "lungejump".split(" "))put(key,PoseInstruction("Stabile Schrittstellung.","Nur bei sicherer Technik abspringen, Beine in Luft wechseln und weich in Schrittstellung landen.","lunge","lungeOther"))
        for(key in "tuck".split(" "))put(key,PoseInstruction("Stand mit weichen Knien.","Nur bei sicherer Sprungtechnik abspringen, Knie kurz anheben und weich landen.","squat","tuck"))
        for(key in "dbsquatcurl".split(" "))put(key,PoseInstruction("Hanteln seitlich halten, stabil stehen.","Kniebeuge ausführen, aufrichten und Hanteln zu Schultern curlen; langsam ablassen.","squatWeight","curl"))
        for(key in "dbreversepress".split(" "))put(key,PoseInstruction("Hantel in Schulterposition, sicherer Stand.","Rückwärtigen Ausfallschritt ausführen, aufrichten und Hantel kontrolliert über Kopf drücken.","lungeRack","press"))
        for(key in "dbtriceps".split(" "))put(key,PoseInstruction("Rückenlage, Hanteln über Schultern, Oberarme ruhig.","Nur Ellbogen beugen, Hanteln seitlich Richtung Kopf führen, wieder strecken.","floorPress","floorTriceps"))
        for(key in "dbgorilla".split(" "))put(key,PoseInstruction("Breiter Stand, Hüfte nach hinten, Hanteln zwischen Füßen.","Abwechselnd eine Hantel Richtung Rumpf ziehen, andere bleibt unten; Rücken neutral.","hingeWeight","rowWeight"))
        put("dbwood", PoseInstruction("Hantel beidhändig neben einer Schulter halten, Knie leicht beugen.", "Hantel kontrolliert diagonal zur gegenüberliegenden Hüfte führen und auf demselben Weg zurück. Füße und Hüfte dürfen mitdrehen.", "chopHigh", "chopLow"))
        put("dbchoplow", PoseInstruction("Hantel beidhändig neben einer Hüfte halten, Knie leicht beugen.", "Hantel kontrolliert diagonal zur gegenüberliegenden Schulter führen und auf demselben Weg absenken. Füße und Hüfte dürfen mitdrehen.", "chopLow", "chopHigh"))
        for(key in "dbhalo kbhalo".split(" "))put(key,PoseInstruction("Gewicht beidhändig nah vor Brust halten.","Nur bei sicherer Lastkontrolle langsam um Kopf führen, Rumpf stabil; Richtung wechseln.","rack","haloSide"))
        for(key in "dbdrag".split(" "))put(key,PoseInstruction("Hoher Stütz, Hantel neben einer Hand.","Mit anderer Hand Hantel unter Körper auf andere Seite ziehen; Becken stabil halten.","push","drag"))
        for(key in "dbdead kboffsetdead".split(" "))put(key,PoseInstruction("Gewicht seitlich neben Fuß, stabiler Stand.","Hüfte nach hinten und Knie beugen, Gewicht aufnehmen und aufrichten ohne seitliches Neigen.","deadLow","carry"))
        for(key in "bargood bandgood".split(" "))put(key,PoseInstruction("Stange sicher auf oberem Rücken beziehungsweise Band unter Füßen und über Schultern.","Knie weich, Hüfte nach hinten schieben, neutralen Rücken halten und aufrichten.","goodStand","goodHinge"))
        for(key in "banddead".split(" "))put(key,PoseInstruction("Auf Band stehen und Enden sicher greifen.","Hüfte nach hinten, Band körpernah nach oben ziehen; kontrolliert zurück.","bandHinge","bandStand"))
        for(key in "bandabduct".split(" "))put(key,PoseInstruction("Band um Beine, mit Hand bei Bedarf abstützen.","Ein Bein seitlich gegen Bandspannung führen; Becken bleibt gerade.","abductNeutral","abduct"))
        for(key in "bandexternal".split(" "))put(key,PoseInstruction("Ellbogen am Körper, Unterarme vor Bauch, Band gespannt.","Unterarme nach außen drehen, Ellbogen bleiben am Rumpf.","externalA","externalB"))
        for(key in "dipknees dipleg".split(" "))put(key,PoseInstruction("Sicherer Stütz auf Dip-Holmen, Arme gestreckt.","Knie beziehungsweise Beine gemäß Übung kontrolliert anheben, nicht schwingen.","dipSupport","dipKnee"))
        for(key in "treadwalk treadincline".split(" "))put(key,PoseInstruction("Laufband mit Sicherheitsclip, vertraute Geschwindigkeit.","Aufrecht gehen; Steigung nur wenn Gerät dafür geeignet und sicher beherrscht.","treadA","treadB"))
        for(key in "crawlside beaststep".split(" "))put(key,PoseInstruction("Vierfüßler, Knie knapp über Boden.","Hände und Füße in kleinen kontrollierten Schritten versetzen, Rumpf ruhig.","bear","bearStep"))
        for(key in "catcow".split(" "))put(key,PoseInstruction("Vierfüßlerstand, Hände unter Schultern.","Rücken langsam runden und anschließend sanft in Gegenrichtung bewegen.","cat","cow"))
        for(key in "wrist".split(" "))put(key,PoseInstruction("Unterarm abgestützt, Hand frei beweglich.","Handgelenk langsam in schmerzfreiem Bereich beugen und strecken.","wristA","wristB"))
        for(key in "hip90".split(" "))put(key,PoseInstruction("Sitz, beide Knie etwa rechtwinklig gebeugt.","Knie kontrolliert gemeinsam zur anderen Seite führen, Hände bei Bedarf abstützen.","hip90A","hip90B"))
        put("prone_y", PoseInstruction("Bauchlage, Stirn nah am Boden, Arme schräg nach vorn zum Y ausstrecken.", "Hände und Arme leicht anheben, Daumen nach oben. Langsam ablegen und den Nacken neutral halten.", "proneY", "proneY"))
        put("prone_t", PoseInstruction("Bauchlage, Arme seitlich auf Schulterhöhe ausstrecken.", "Beide Arme leicht vom Boden heben. Schultern von den Ohren weg lassen und Arme langsam ablegen.", "proneT", "proneT"))
        put("prone_w", PoseInstruction("Bauchlage, Ellbogen beugen und die Hände schräg vor den Ellbogen ausrichten.", "Unterarme und Ellbogen leicht anheben, Schulterblätter zusammenführen und langsam senken. Brust und Becken am Boden lassen.", "proneW", "proneW"))
        put("snowangel", PoseInstruction("Bauchlage, Arme neben den Hüften, Stirn nah am Boden.", "Arme knapp über dem Boden seitlich im Bogen nach vorn und zurück führen. Schultern tief halten und den Rücken nicht überstrecken.", "proneArmsBack", "proneY"))
        for(key in "wallslide".split(" "))put(key,PoseInstruction("Rücken an Wand, Arme seitlich gebeugt.","Arme kontrolliert an Wand hoch und wieder herunter führen; Rippen ruhig halten.","wallW","wallY"))
        for(key in "wallpush".split(" "))put(key,PoseInstruction("Hände auf Schulterhöhe an Wand, Körper gerade.","Ellbogen beugen, Brust Richtung Wand führen, dann wegdrücken.","wallPushA","wallPushB"))
        for(key in "sphinxpush".split(" "))put(key,PoseInstruction("Unterarmstütz mit Händen flach am Boden.","Ellbogen kontrolliert strecken und wieder auf Unterarme absenken.","forearm","push"))
        for(key in "pushrotate".split(" "))put(key,PoseInstruction("Hoher Stütz, Liegestütz ausführen.","Nach dem Hochdrücken Rumpf seitlich öffnen und einen Arm nach oben führen.","push","sideplank"))
        for(key in "plankjack".split(" "))put(key,PoseInstruction("Hoher Stütz, Füße zusammen.","Füße nacheinander seitlich heraus- und zurückstellen, Becken stabil halten.","push","plankWide"))
        for(key in "plankknee".split(" "))put(key,PoseInstruction("Hoher Stütz, Knie gestreckt.","Knie kontrolliert Richtung Boden senken beziehungsweise antippen, wieder strecken.","push","bear"))
        for(key in "sidehip sideknee".split(" "))put(key,PoseInstruction("Seitstütz auf Unterarm, Rumpf stabil.","Bei Hüftheben Becken kontrolliert senken und anheben; beim Kniezug oberes Knie heranziehen.","sideplank","sideKnee"))
        for(key in "quadruped".split(" "))put(key,PoseInstruction("Vierfüßler, Ellbogen gestreckt.","Brust zwischen Schultern leicht absenken und Boden wegdrücken.","quad","quad"))
        for(key in "superman swimmer".split(" "))put(key,PoseInstruction("Bauchlage, Arme nach vorn.","Gegenüberliegenden Arm und Bein leicht anheben und wechseln; Nacken neutral halten.","prone","proneLift"))
        for(key in "leglower".split(" "))put(key,PoseInstruction("Rückenlage, Hüfte und Knie gebeugt.","Ein gebeugtes Bein kontrolliert Richtung Boden absenken, ohne Hohlkreuz; wechseln.","deadbug","legLower"))
        for(key in "heelwalk".split(" "))put(key,PoseInstruction("Rückenlage mit aufgestellten Füßen, Becken angehoben.","Fersen in kleinen Schritten nach außen und zurück setzen, Becken stabil.","bridgeHigh","bridgeWalk"))
        for(key in "frogpump".split(" "))put(key,PoseInstruction("Rückenlage, Fußsohlen zusammen, Knie nach außen.","Becken mit Gesäßspannung anheben und langsam absenken.","frogLow","frogHigh"))
        for(key in "clamshell bandclam".split(" "))put(key,PoseInstruction("Seitlage, Knie gebeugt, Füße aufeinander.","Oberes Knie öffnen, ohne Becken zu drehen; langsam schließen.","clamLow","clamHigh"))
        for(key in "sideleg cuffside".split(" "))put(key,PoseInstruction("Seitlage, unteres Bein ggf. beugen, oberes Bein lang.","Oberes Bein kontrolliert anheben, Becken bleibt ruhig; langsam absenken.","sideLow","sideHigh"))
        for(key in "donkey bandkick".split(" "))put(key,PoseInstruction("Vierfüßler, Knie unter Hüfte.","Ein gebeugtes Bein nach hinten oben führen, ohne ins Hohlkreuz zu gehen.","quad","donkey"))
        for(key in "hydrant".split(" "))put(key,PoseInstruction("Vierfüßlerstand, Rumpf stabil.","Gebeugtes Knie seitlich anheben und zurückführen, Becken nicht verdrehen.","quad","hydrant"))
        for(key in "adduct".split(" "))put(key,PoseInstruction("Seitlage, oberes Bein vor unterem abstützen.","Unteres gestrecktes Bein leicht anheben und kontrolliert senken.","adductLow","adductHigh"))
        for(key in "tibialis".split(" "))put(key,PoseInstruction("Rücken an Wand, Fersen am Boden, Füße etwas vor Körper.","Fußspitzen anheben und langsam absenken.","wallStand","toes"))
        for(key in "squatcalf".split(" "))put(key,PoseInstruction("Hüftbreiter Stand.","Kniebeuge ausführen, aufrichten und anschließend auf Zehenspitzen steigen.","squat","calf"))
        for(key in "curtsy".split(" "))put(key,PoseInstruction("Aufrechter Stand.","Ein Bein schräg hinter das andere stellen und beide Knie kontrolliert beugen; zurück.","stand","curtsy"))
        for(key in "clocklunge".split(" "))put(key,PoseInstruction("Aufrechter Stand.","Ausfallschritte in verschiedene Richtungen ausführen, jeweils zur Mitte zurück.","lunge","side"))
        for(key in "balance".split(" "))put(key,PoseInstruction("Auf einem Bein stehen, Knie weich.","Arme langsam bewegen, Becken stabil halten; Seite wechseln.","stand","balance"))
        for(key in "fastfeet".split(" "))put(key,PoseInstruction("Knie leicht beugen, Füße hüftbreit.","Kleine schnelle Schritte am Platz, kontrolliert abbremsen.","walkA","walkB"))
        for(key in "stepburpee".split(" "))put(key,PoseInstruction("Aufrecht stehen.","Hände zum Boden, Füße einzeln zurück in Stütz und wieder nach vorn setzen, aufrichten.","pike","push"))
        for(key in "lateralstep".split(" "))put(key,PoseInstruction("Stand, Knie weich.","Seitlich einen Schritt setzen und Arme gegengleich bewegen, dann zurück.","stand","side"))
        for(key in "standingcross".split(" "))put(key,PoseInstruction("Aufrecht stehen, Hände locker am Kopf.","Ein Knie Richtung gegenüberliegenden Ellbogen führen; Seite wechseln.","stand","cross"))
        for(key in "dbpullover".split(" "))put(key,PoseInstruction("Rückenlage, Hantel sicher beidhändig über Brust.","Arme leicht gebeugt Richtung Kopf absenken, nur schmerzfreie Schulterbewegung; zurück.","floorPress","pullover"))
        for(key in "dbkickback".split(" "))put(key,PoseInstruction("Hüfte nach hinten, Oberarm am Rumpf.","Ellbogen strecken, Hantel nach hinten führen, langsam beugen.","kickbackStart","kickback"))
        for(key in "dbwrist".split(" "))put(key,PoseInstruction("Sitz, Unterarm auf Oberschenkel abgestützt.","Handgelenk mit leichter Hantel beugen und strecken; Unterarm ruhig.","wristWeightA","wristWeightB"))
        for(key in "dbrack kbrack".split(" "))put(key,PoseInstruction("Gewicht sicher in Schulter-/Rackposition aufnehmen.","Aufrecht halten, Rippen und Becken stabil; ruhig atmen.","rack","rack"))
        for(key in "dbmarch".split(" "))put(key,PoseInstruction("Hanteln sicher in Rackposition halten.","Knie abwechselnd kontrolliert anheben, Rumpf ruhig.","rack","rackMarch"))
        for(key in "dbdeadbug".split(" "))put(key,PoseInstruction("Rückenlage, Hantel sicher über Brust, Knie gebeugt.","Beine abwechselnd kontrolliert strecken; Hantel ruhig halten.","deadbugWeight","legLowerWeight"))
        put("dbsumo", PoseInstruction("Breit stehen, Fußspitzen leicht ausdrehen und die Hantel mittig zwischen den Füßen beidhändig greifen.", "Knie in Zehenrichtung führen und zusammen mit der Hüfte strecken. Arme lang und Rücken neutral halten, dann die Hantel mittig absetzen.", "sumoLow", "sumoHigh"))
        put("barsumo", PoseInstruction("Breit stehen, Fußspitzen leicht ausdrehen und die Stange nah vor den Schienbeinen innerhalb der Knie greifen.", "Mit langem Arm aufrichten, die Stange dicht am Körper führen und kontrolliert wieder absetzen. Oben aufrecht bleiben.", "sumoBarLow", "sumoBarHigh"))
        for(key in "dbsuitstep".split(" "))put(key,PoseInstruction("Hantel einseitig neben Körper halten.","Rückwärtigen Ausfallschritt ausführen, ohne zur Lastseite zu neigen.","carry","lungeWeight"))
        for(key in "dbrowhold".split(" "))put(key,PoseInstruction("Hüfte nach hinten, freie Hand am Oberschenkel abstützen.","Hantel zum Rumpf ziehen und stabil halten, nicht verdrehen.","rowWeight","rowWeight"))
        for(key in "dbfrontcarry kbgobhold".split(" "))put(key,PoseInstruction("Gewicht beidhändig nah vor Brust halten.","Aufrecht stehen beziehungsweise bei Carry kontrolliert gehen; ruhig atmen.","rack","rack"))
        for(key in "barreverse".split(" "))put(key,PoseInstruction("Stange im Obergriff vor Oberschenkeln.","Ellbogen am Körper lassen und Stange kontrolliert curlen, langsam senken.","carry","curl"))
        for(key in "barhold".split(" "))put(key,PoseInstruction("Stange mit beiden Händen vor Oberschenkeln halten.","Aufrecht stehen, Schultern ruhig, Stange kontrolliert absetzen.","barHold","barHold"))
        for(key in "barshrug".split(" "))put(key,PoseInstruction("Stange vor Oberschenkeln, Arme lang.","Schultern gerade nach oben heben und langsam senken, nicht kreisen.","barHold","shrug"))
        for(key in "bandpress".split(" "))put(key,PoseInstruction("Loop sicher um oberen Rücken führen und Enden greifen.","Hände kontrolliert nach vorn drücken und zurückführen; Band auf Schäden prüfen.","bandChest","bandPress"))
        for(key in "bandtriceps".split(" "))put(key,PoseInstruction("Band mit Gegenhand sicher fixieren, arbeitenden Oberarm ruhig halten.","Arbeitenden Ellbogen kontrolliert strecken und wieder beugen.","bandTriA","bandTriB"))
        put("bandfront", PoseInstruction("Auf dem Loop stehen und beide Enden greifen.", "Arme mit leicht gebeugten Ellbogen nach vorn bis Schulterhöhe heben. Ohne Schwung langsam absenken.", "bandStand", "bandFront"))
        put("bandlat", PoseInstruction("Auf dem Loop stehen und beide Enden greifen.", "Arme mit leicht gebeugten Ellbogen seitlich bis Schulterhöhe heben. Schultern tief halten und langsam absenken.", "bandStand", "bandLateral"))
        for(key in "bandmarch".split(" "))put(key,PoseInstruction("Loop um Oberschenkel, aufrechter Stand.","Knie abwechselnd gegen Bandspannung heben, Becken stabil halten.","abductNeutral","bandMarch"))
        for(key in "hangingmarch hangleg".split(" "))put(key,PoseInstruction("Sicherer Hang, Schultern aktiv.","Knie abwechselnd beziehungsweise gestreckte Beine kontrolliert anheben; kein Schwung.","hang","hangKnee"))
        for(key in "cuffleg".split(" "))put(key,PoseInstruction("Sitz, Oberschenkel abgestützt, Manschette sicher schließen.","Unterschenkel langsam strecken und wieder beugen; nur verträgliche Last.","seat","seatExtend"))
        for(key in "cuffcurl".split(" "))put(key,PoseInstruction("Bauchlage, Manschette sicher geschlossen.","Knie langsam beugen und wieder strecken, Hüfte bleibt am Boden.","prone","proneCurl"))
        for(key in "anklecircles".split(" "))put(key,PoseInstruction("Sitz oder stabil abgestützter Stand.","Fuß langsam in beide Richtungen kreisen; Bewegung aus Sprunggelenk.","seat","seatExtend"))
        for(key in "neckturn".split(" "))put(key,PoseInstruction("Aufrechter Sitz oder Stand, Schultern locker.","Kopf langsam schmerzfrei nach links und rechts drehen, nicht in Endstellung drücken.","stand","stand"))
        for(key in "wallchest".split(" "))put(key,PoseInstruction("Unterarm an Wand, stabiler Schrittstand.","Rumpf sanft von Wand wegdrehen bis leichter Dehnung; ruhig atmen.","wallW","wallW"))
        for(key in "hipflex".split(" "))put(key,PoseInstruction("Halbkniestand, vorderer Fuß flach.","Becken leicht nach hinten kippen und sanft nach vorn bewegen.","lunge","lunge"))
        for(key in "hamstring".split(" "))put(key,PoseInstruction("Ferse vorn aufsetzen, Knie leicht gebeugt.","Hüfte nach hinten führen, Rücken neutral, wieder aufrichten.","stand","hingeOne"))
        for(key in "childpose".split(" "))put(key,PoseInstruction("Kniestand, Hände vor Körper am Boden.","Becken Richtung Fersen führen und Arme nach vorn lang lassen, ruhig atmen.","quad","child"))
        for(key in "threadneedle".split(" "))put(key,PoseInstruction("Vierfüßlerstand, Rumpf stabil.","Einen Arm unter dem Körper hindurchführen, Schulter kontrolliert absenken; Seite wechseln.","quad","thread"))
        for(key in "kbsplit".split(" "))put(key,PoseInstruction("Kettlebell sicher vor Brust halten, versetzter Stand.","Beide Knie kontrolliert beugen und aufrichten, Seiten wechseln.","rack","lungeRack"))
        for(key in "kbpress".split(" "))put(key,PoseInstruction("Kettlebell sicher in Rackposition, Handgelenk neutral.","Nur bei beherrschter Technik kontrolliert über Kopf drücken und zurückführen.","rack","press"))
    }
    fun resolve(key: String): PoseInstruction? {
        val base = key.substringBefore("_tech_")
        return entries[base] ?: AdditionalExerciseInstructions.resolve(base)
    }
}
@Composable fun ExerciseInstruction(exercise:Exercise){
    val guide=PoseGuideLibrary.resolve(exercise.key)
    if(guide!=null){
        Text("Ausgangsposition: "+guide.start)
        Text("Bewegung: "+guide.movement)
    }
    if(exercise.cue.isNotBlank()) {
        val cue = if ("_tech_" in exercise.key) "Variantenhinweis: ${exercise.cue}" else exercise.cue
        Text(cue)
    }
}

private val poses=buildMap { putAll(mapOf(
    "ladder1" to floatArrayOf(120f, 62f, 120f, 79f, 120f, 115f, 100f, 48f, 94f, 34f, 140f, 48f, 146f, 34f, 107f, 131f, 96f, 127f, 133f, 131f, 144f, 127f),
    "ladder2" to floatArrayOf(120f, 48f, 120f, 65f, 120f, 104f, 94f, 52f, 94f, 22f, 146f, 52f, 146f, 22f, 102f, 115f, 98f, 127f, 138f, 115f, 142f, 127f),
    "ladder3" to floatArrayOf(120f, 41f, 120f, 58f, 120f, 96f, 99f, 27f, 94f, 12f, 141f, 27f, 146f, 12f, 106f, 114f, 109f, 132f, 134f, 114f, 131f, 132f),
    "fly1" to floatArrayOf(66f, 58f, 68f, 72f, 58f, 110f, 64f, 46f, 55f, 22f, 70f, 47f, 61f, 22f, 48f, 122f, 28f, 130f, 53f, 127f, 36f, 139f),
    "fly2" to floatArrayOf(114f, 57f, 104f, 70f, 76f, 100f, 127f, 56f, 151f, 43f, 130f, 61f, 154f, 48f, 57f, 117f, 38f, 127f, 63f, 123f, 44f, 135f),
    "fly3" to floatArrayOf(173f, 58f, 170f, 73f, 150f, 111f, 176f, 48f, 184f, 22f, 181f, 48f, 190f, 22f, 133f, 122f, 117f, 132f, 141f, 129f, 126f, 139f),
    "lift1" to floatArrayOf(151f, 58f, 136f, 67f, 98f, 95f, 128f, 92f, 120f, 131f, 153f, 83f, 159f, 104f, 129f, 112f, 135f, 140f, 120f, 115f, 124f, 140f),
    "lift2" to floatArrayOf(120f, 23f, 120f, 42f, 120f, 85f, 105f, 57f, 124f, 64f, 143f, 63f, 152f, 80f, 110f, 114f, 111f, 140f, 131f, 113f, 132f, 140f),
    "lift3" to floatArrayOf(120f, 32f, 120f, 48f, 113f, 94f, 106f, 27f, 107f, 10f, 144f, 59f, 157f, 70f, 101f, 116f, 104f, 140f, 136f, 113f, 137f, 140f),
    "lift4" to floatArrayOf(120f, 25f, 120f, 43f, 120f, 87f, 107f, 25f, 107f, 8f, 138f, 64f, 148f, 80f, 108f, 113f, 108f, 140f, 132f, 113f, 132f, 140f),
    "bell1" to floatArrayOf(151f, 55f, 136f, 65f, 94f, 91f, 115f, 90f, 96f, 106f, 151f, 81f, 168f, 86f, 121f, 110f, 129f, 140f, 112f, 114f, 119f, 140f),
    "bell2" to floatArrayOf(120f, 23f, 120f, 42f, 120f, 86f, 108f, 64f, 124f, 69f, 141f, 62f, 156f, 75f, 108f, 114f, 109f, 140f, 133f, 113f, 133f, 140f),
    "bell3" to floatArrayOf(120f, 23f, 120f, 42f, 120f, 86f, 109f, 68f, 111f, 49f, 138f, 63f, 148f, 80f, 108f, 114f, 109f, 140f, 133f, 114f, 133f, 140f),
    "bell4" to floatArrayOf(120f, 25f, 120f, 43f, 120f, 87f, 107f, 26f, 107f, 10f, 138f, 64f, 148f, 80f, 108f, 113f, 108f, 140f, 132f, 113f, 132f, 140f),
    "bell5" to floatArrayOf(120f, 24f, 120f, 42f, 120f, 87f, 103f, 37f, 101f, 18f, 138f, 63f, 148f, 78f, 108f, 113f, 108f, 140f, 132f, 113f, 132f, 140f),
    "get1" to floatArrayOf(59f, 124f, 74f, 133f, 119f, 134f, 77f, 105f, 77f, 78f, 89f, 139f, 65f, 140f, 147f, 104f, 167f, 140f, 151f, 135f, 190f, 139f),
    "get2" to floatArrayOf(72f, 103f, 82f, 116f, 125f, 135f, 83f, 88f, 83f, 60f, 66f, 136f, 91f, 140f, 152f, 104f, 171f, 140f, 153f, 135f, 190f, 140f),
    "get3" to floatArrayOf(85f, 82f, 96f, 98f, 124f, 134f, 97f, 71f, 96f, 44f, 81f, 117f, 74f, 140f, 153f, 105f, 174f, 140f, 152f, 136f, 191f, 140f),
    "get4" to floatArrayOf(93f, 70f, 104f, 86f, 128f, 108f, 103f, 61f, 101f, 36f, 91f, 114f, 83f, 140f, 155f, 106f, 175f, 140f, 105f, 137f, 82f, 136f),
    "get5" to floatArrayOf(113f, 54f, 119f, 71f, 131f, 107f, 119f, 45f, 118f, 20f, 101f, 96f, 83f, 140f, 159f, 104f, 173f, 140f, 118f, 139f, 97f, 139f),
    "get6" to floatArrayOf(130f, 51f, 130f, 69f, 132f, 106f, 130f, 45f, 130f, 19f, 114f, 90f, 109f, 109f, 162f, 108f, 173f, 140f, 115f, 139f, 91f, 139f),
    "get7" to floatArrayOf(130f, 29f, 130f, 47f, 132f, 90f, 129f, 29f, 129f, 9f, 114f, 65f, 108f, 81f, 122f, 115f, 120f, 140f, 145f, 115f, 150f, 140f),

    "swingDbBack" to floatArrayOf(163f, 60f, 147f, 76f, 100f, 90f, 129f, 96f, 97f, 109f, 133f, 101f, 101f, 112f, 119f, 111f, 119f, 140f, 125f, 114f, 125f, 140f),
    "swingDbFront" to floatArrayOf(120f, 22f, 120f, 40f, 120f, 85f, 145f, 44f, 170f, 45f, 145f, 48f, 170f, 49f, 111f, 113f, 108f, 140f, 129f, 113f, 132f, 140f),
    "hangCleanLoad" to floatArrayOf(147f, 35f, 135f, 52f, 106f, 89f, 131f, 79f, 128f, 105f, 139f, 80f, 138f, 108f, 118f, 112f, 119f, 140f, 125f, 113f, 126f, 140f),
    "heelStart" to floatArrayOf(120f, 20f, 120f, 38f, 120f, 79f, 98f, 56f, 94f, 77f, 142f, 56f, 146f, 77f, 102f, 105f, 98f, 84f, 138f, 105f, 142f, 84f),
    "heelTap" to floatArrayOf(103f, 23f, 106f, 38f, 120f, 79f, 97f, 62f, 98f, 84f, 135f, 52f, 149f, 74f, 102f, 105f, 98f, 84f, 138f, 105f, 142f, 84f),
    "bicycleA" to floatArrayOf(64f, 96f, 79f, 111f, 118f, 132f, 52f, 99f, 61f, 92f, 111f, 95f, 84f, 84f, 110f, 88f, 149f, 100f, 154f, 121f, 195f, 112f),
    "bicycleB" to floatArrayOf(64f, 96f, 79f, 111f, 118f, 132f, 111f, 95f, 84f, 84f, 52f, 99f, 61f, 92f, 154f, 121f, 195f, 112f, 110f, 88f, 149f, 100f),
    "frogLow" to floatArrayOf(120f, 20f, 120f, 39f, 120f, 91f, 99f, 63f, 92f, 87f, 141f, 63f, 148f, 87f, 76f, 108f, 116f, 132f, 164f, 108f, 124f, 132f),
    "frogHigh" to floatArrayOf(120f, 20f, 120f, 39f, 120f, 80f, 99f, 63f, 92f, 87f, 141f, 63f, 148f, 87f, 79f, 105f, 116f, 132f, 161f, 105f, 124f, 132f),
    "hydrant" to floatArrayOf(171f, 69f, 155f, 82f, 99f, 82f, 155f, 110f, 155f, 140f, 162f, 110f, 162f, 140f, 99f, 139f, 72f, 139f, 89f, 101f, 64f, 109f),
    "adductLow" to floatArrayOf(48f, 118f, 62f, 130f, 113f, 130f, 82f, 139f, 108f, 139f, 83f, 109f, 110f, 112f, 153f, 135f, 193f, 135f, 134f, 103f, 156f, 140f),
    "adductHigh" to floatArrayOf(48f, 118f, 62f, 130f, 113f, 130f, 82f, 139f, 108f, 139f, 83f, 109f, 110f, 112f, 151f, 115f, 190f, 103f, 134f, 103f, 156f, 140f),
    "thread" to floatArrayOf(148f, 124f, 135f, 130f, 99f, 86f, 117f, 131f, 84f, 138f, 156f, 108f, 163f, 140f, 99f, 139f, 72f, 139f, 105f, 139f, 78f, 139f),
    "drag" to floatArrayOf(177f, 76f, 163f, 86f, 103f, 110f, 163f, 112f, 165f, 140f, 148f, 116f, 126f, 133f, 72f, 124f, 40f, 140f, 67f, 117f, 35f, 131f),
    "externalA" to floatArrayOf(120f, 22f, 120f, 40f, 120f, 85f, 102f, 70f, 113f, 68f, 138f, 70f, 127f, 68f, 111f, 113f, 108f, 140f, 129f, 113f, 132f, 140f),
    "externalB" to floatArrayOf(120f, 22f, 120f, 40f, 120f, 85f, 102f, 70f, 77f, 68f, 138f, 70f, 163f, 68f, 111f, 113f, 108f, 140f, 129f, 113f, 132f, 140f),
    "wristA" to floatArrayOf(100f, 42f, 100f, 60f, 100f, 103f, 109f, 100f, 140f, 103f, 96f, 80f, 104f, 101f, 140f, 103f, 140f, 139f, 149f, 105f, 149f, 139f),
    "wristB" to floatArrayOf(100f, 42f, 100f, 60f, 100f, 103f, 109f, 100f, 140f, 103f, 96f, 80f, 104f, 101f, 140f, 103f, 140f, 139f, 149f, 105f, 149f, 139f),
    "hip90A" to floatArrayOf(110f, 27f, 110f, 46f, 110f, 102f, 90f, 77f, 78f, 110f, 128f, 73f, 137f, 100f, 147f, 109f, 145f, 137f, 78f, 120f, 58f, 102f),
    "hip90B" to floatArrayOf(130f, 27f, 130f, 46f, 130f, 102f, 112f, 73f, 103f, 100f, 150f, 77f, 162f, 110f, 162f, 120f, 182f, 102f, 93f, 109f, 95f, 137f),
    "deadbugWeight" to floatArrayOf(48f, 123f, 64f, 132f, 113f, 132f, 66f, 103f, 66f, 76f, 75f, 104f, 75f, 76f, 115f, 91f, 155f, 91f, 115f, 91f, 155f, 91f),
    "legLowerWeight" to floatArrayOf(48f, 123f, 64f, 132f, 113f, 132f, 66f, 103f, 66f, 76f, 75f, 104f, 75f, 76f, 115f, 91f, 155f, 91f, 150f, 126f, 194f, 136f),
    "sumoLow" to floatArrayOf(120f, 46f, 120f, 61f, 120f, 96f, 111f, 86f, 115f, 114f, 129f, 86f, 125f, 114f, 89f, 111f, 81f, 140f, 151f, 111f, 159f, 140f),
    "sumoHigh" to floatArrayOf(120f, 22f, 120f, 40f, 120f, 85f, 110f, 65f, 115f, 90f, 130f, 65f, 125f, 90f, 98f, 113f, 82f, 140f, 142f, 113f, 158f, 140f),
    "sumoBarLow" to floatArrayOf(120f, 46f, 120f, 61f, 120f, 96f, 107f, 86f, 106f, 121f, 133f, 86f, 134f, 121f, 89f, 111f, 81f, 140f, 151f, 111f, 159f, 140f),
    "sumoBarHigh" to floatArrayOf(120f, 22f, 120f, 40f, 120f, 85f, 107f, 65f, 106f, 90f, 133f, 65f, 134f, 90f, 98f, 113f, 82f, 140f, 142f, 113f, 158f, 140f),
    "bandChest" to floatArrayOf(139f, 27f, 137f, 45f, 128f, 89f, 117f, 53f, 138f, 65f, 118f, 59f, 139f, 72f, 143f, 114f, 150f, 140f, 113f, 111f, 104f, 140f),
    "bandPress" to floatArrayOf(139f, 27f, 137f, 45f, 128f, 89f, 159f, 46f, 181f, 47f, 159f, 52f, 181f, 53f, 143f, 114f, 150f, 140f, 113f, 111f, 104f, 140f),
    "bandTriA" to floatArrayOf(120f, 22f, 120f, 40f, 120f, 85f, 103f, 59f, 117f, 43f, 145f, 63f, 130f, 49f, 111f, 113f, 108f, 140f, 129f, 113f, 132f, 140f),
    "bandTriB" to floatArrayOf(120f, 22f, 120f, 40f, 120f, 85f, 103f, 59f, 117f, 43f, 145f, 63f, 149f, 90f, 111f, 113f, 108f, 140f, 129f, 113f, 132f, 140f),
    "chopLow" to floatArrayOf(120f, 32f, 120f, 50f, 120f, 94f, 105f, 70f, 85f, 100f, 107f, 73f, 90f, 100f, 110f, 113f, 105f, 140f, 139f, 113f, 146f, 140f),
    "chopHigh" to floatArrayOf(126f, 28f, 125f, 47f, 120f, 94f, 143f, 35f, 159f, 23f, 145f, 42f, 163f, 27f, 111f, 113f, 105f, 140f, 138f, 113f, 146f, 140f),
    "haloSide" to floatArrayOf(120f, 22f, 120f, 40f, 120f, 85f, 132f, 41f, 135f, 16f, 151f, 42f, 142f, 17f, 111f, 113f, 108f, 140f, 129f, 113f, 132f, 140f),
    "proneY" to floatArrayOf(120f, 63f, 120f, 79f, 120f, 112f, 97f, 63f, 81f, 47f, 143f, 63f, 159f, 47f, 111f, 126f, 107f, 139f, 129f, 126f, 133f, 139f),
    "proneT" to floatArrayOf(120f, 63f, 120f, 79f, 120f, 112f, 89f, 79f, 62f, 79f, 151f, 79f, 178f, 79f, 111f, 126f, 107f, 139f, 129f, 126f, 133f, 139f),
    "proneW" to floatArrayOf(120f, 63f, 120f, 79f, 120f, 112f, 96f, 93f, 84f, 73f, 144f, 93f, 156f, 73f, 111f, 126f, 107f, 139f, 129f, 126f, 133f, 139f),
    "proneArmsBack" to floatArrayOf(120f, 63f, 120f, 79f, 120f, 112f, 105f, 98f, 104f, 124f, 135f, 98f, 136f, 124f, 111f, 126f, 107f, 139f, 129f, 126f, 133f, 139f),

    "squatRack" to floatArrayOf(128f, 43f, 123f, 60f, 98f, 99f, 110f, 76f, 121f, 56f, 132f, 76f, 137f, 56f, 138f, 109f, 138f, 140f, 126f, 110f, 126f, 140f),
    "seatedRotationStart" to floatArrayOf(120f, 25f, 120f, 43f, 120f, 91f, 92f, 69f, 127f, 54f, 148f, 69f, 113f, 54f, 96f, 105f, 96f, 139f, 144f, 105f, 144f, 139f),
    "seatedRotationEnd" to floatArrayOf(109f, 25f, 117f, 43f, 120f, 91f, 103f, 69f, 121f, 54f, 132f, 69f, 109f, 54f, 96f, 105f, 96f, 139f, 144f, 105f, 144f, 139f),
    "openbookA" to floatArrayOf(49f, 74f, 65f, 81f, 122f, 81f, 69f, 103f, 72f, 127f, 73f, 103f, 76f, 127f, 130f, 119f, 169f, 119f, 132f, 122f, 171f, 122f),
    "openbookB" to floatArrayOf(49f, 74f, 65f, 81f, 122f, 81f, 69f, 103f, 72f, 127f, 69f, 55f, 73f, 26f, 130f, 119f, 169f, 119f, 132f, 122f, 171f, 122f),
    "pushLow" to floatArrayOf(177f, 108f, 161f, 118f, 102f, 126f, 144f, 118f, 165f, 140f, 151f, 121f, 170f, 140f, 72f, 133f, 40f, 140f, 72f, 133f, 43f, 140f),
    "hangTop" to floatArrayOf(120f, 8f, 120f, 21f, 120f, 67f, 89f, 29f, 93f, 13f, 151f, 29f, 147f, 13f, 111f, 95f, 111f, 118f, 129f, 95f, 129f, 118f),
    "rowerCatch" to floatArrayOf(153f, 55f, 142f, 73f, 118f, 113f, 158f, 87f, 174f, 103f, 158f, 92f, 174f, 108f, 157f, 92f, 176f, 131f, 160f, 94f, 180f, 132f),
    "rowerFinish" to floatArrayOf(79f, 52f, 84f, 71f, 99f, 113f, 71f, 94f, 107f, 94f, 75f, 97f, 111f, 97f, 141f, 120f, 176f, 131f, 144f, 124f, 180f, 132f),
    "manMakerRow" to floatArrayOf(166f, 60f, 151f, 75f, 101f, 88f, 124f, 75f, 136f, 95f, 129f, 81f, 141f, 101f, 111f, 112f, 111f, 140f, 123f, 112f, 123f, 140f),
    "rowThighStart" to floatArrayOf(169f, 58f, 153f, 73f, 105f, 90f, 145f, 98f, 141f, 122f, 147f, 90f, 133f, 110f, 134f, 113f, 141f, 140f, 85f, 113f, 75f, 140f),
    "rowThighFinish" to floatArrayOf(169f, 58f, 153f, 73f, 105f, 90f, 124f, 75f, 130f, 99f, 147f, 90f, 133f, 110f, 134f, 113f, 141f, 140f, 85f, 113f, 75f, 140f),

    "plankWide" to floatArrayOf(177f, 76f, 163f, 86f, 103f, 110f, 163f, 112f, 165f, 140f, 168f, 113f, 170f, 140f, 72f, 124f, 40f, 140f, 62f, 107f, 27f, 118f),
    "kickbackStart" to floatArrayOf(166f, 60f, 151f, 75f, 101f, 88f, 124f, 75f, 124f, 101f, 155f, 104f, 151f, 117f, 111f, 112f, 111f, 140f, 123f, 112f, 123f, 140f),
    "kickback" to floatArrayOf(166f, 60f, 151f, 75f, 101f, 88f, 124f, 75f, 97f, 77f, 155f, 104f, 151f, 117f, 111f, 112f, 111f, 140f, 123f, 112f, 123f, 140f),
    "calf" to floatArrayOf(120f, 15f, 120f, 33f, 120f, 78f, 104f, 50f, 102f, 72f, 136f, 50f, 138f, 72f, 111f, 105f, 112f, 133f, 129f, 105f, 130f, 133f),
    "wallStand" to floatArrayOf(175f, 24f, 185f, 43f, 177f, 89f, 156f, 62f, 154f, 85f, 167f, 63f, 164f, 85f, 157f, 113f, 142f, 134f, 151f, 113f, 136f, 134f),
    "toes" to floatArrayOf(175f, 24f, 185f, 43f, 177f, 89f, 156f, 62f, 154f, 85f, 167f, 63f, 164f, 85f, 157f, 113f, 142f, 134f, 151f, 113f, 136f, 134f),
    "archerWide" to floatArrayOf(120f, 62f, 120f, 76f, 120f, 107f, 91f, 97f, 58f, 116f, 149f, 97f, 182f, 116f, 110f, 125f, 94f, 140f, 130f, 125f, 146f, 140f),
    "archer" to floatArrayOf(78f, 87f, 86f, 101f, 116f, 111f, 68f, 92f, 58f, 116f, 132f, 108f, 182f, 116f, 110f, 125f, 94f, 140f, 130f, 125f, 146f, 140f),
    "curtsy" to floatArrayOf(120f, 36f, 120f, 54f, 118f, 97f, 106f, 65f, 112f, 49f, 134f, 65f, 128f, 49f, 108f, 111f, 108f, 140f, 131f, 119f, 90f, 140f),
    "squatWeight" to floatArrayOf(128f, 43f, 123f, 60f, 98f, 99f, 109f, 84f, 108f, 108f, 118f, 86f, 116f, 110f, 138f, 109f, 138f, 140f, 126f, 110f, 126f, 140f),
    "bandHinge" to floatArrayOf(166f, 54f, 150f, 71f, 105f, 87f, 148f, 94f, 145f, 118f, 157f, 94f, 154f, 118f, 117f, 114f, 120f, 139f, 125f, 115f, 130f, 139f),
    "bandStand" to floatArrayOf(120f, 22f, 120f, 40f, 120f, 85f, 102f, 66f, 103f, 94f, 138f, 66f, 137f, 94f, 111f, 113f, 108f, 140f, 129f, 113f, 132f, 140f),
    "bandFront" to floatArrayOf(120f, 22f, 120f, 40f, 120f, 85f, 148f, 43f, 174f, 42f, 148f, 48f, 174f, 47f, 111f, 113f, 108f, 140f, 129f, 113f, 132f, 140f),
    "bandLateral" to floatArrayOf(120f, 22f, 120f, 40f, 120f, 85f, 93f, 43f, 65f, 43f, 147f, 43f, 175f, 43f, 111f, 113f, 108f, 140f, 129f, 113f, 132f, 140f),
    "abductNeutral" to floatArrayOf(120f, 22f, 120f, 40f, 120f, 85f, 104f, 62f, 104f, 85f, 137f, 63f, 138f, 86f, 109f, 112f, 109f, 140f, 131f, 112f, 131f, 140f),
    "abduct" to floatArrayOf(120f, 22f, 120f, 40f, 120f, 85f, 104f, 62f, 104f, 85f, 137f, 63f, 138f, 86f, 109f, 112f, 109f, 140f, 147f, 105f, 166f, 124f),
    "bandMarch" to floatArrayOf(120f, 22f, 120f, 40f, 120f, 85f, 103f, 63f, 103f, 85f, 137f, 63f, 137f, 85f, 109f, 112f, 109f, 140f, 149f, 86f, 149f, 112f),

    "stand" to floatArrayOf(120f,22f,120f,40f,120f,85f,104f,57f,102f,79f,136f,57f,138f,79f,111f,113f,108f,140f,129f,113f,132f,140f),
    "squat" to floatArrayOf(128f,43f,123f,60f,98f,99f,144f,63f,166f,63f,142f,69f,166f,69f,138f,109f,138f,140f,126f,110f,126f,140f),
    "side" to floatArrayOf(100f,40f,105f,58f,98f,91f,88f,75f,107f,81f,124f,75f,107f,81f,65f,112f,65f,140f,142f,119f,180f,140f),
    "bridgeLow" to floatArrayOf(48f,122f,62f,132f,112f,132f,82f,135f,105f,139f,82f,135f,105f,139f,151f,98f,177f,139f,151f,98f,177f,139f),
    "bridgeSingle" to floatArrayOf(48f,122f,62f,132f,114f,106f,82f,135f,105f,139f,82f,135f,105f,139f,151f,98f,177f,139f,149f,77f,184f,48f),
    "deadbug" to floatArrayOf(48f,123f,64f,132f,113f,132f,66f,103f,66f,79f,75f,104f,75f,79f,115f,91f,155f,91f,115f,91f,155f,91f),
    "crunch" to floatArrayOf(48f,122f,64f,130f,113f,117f,86f,137f,108f,137f,86f,137f,108f,137f,88f,83f,115f,66f,88f,83f,115f,66f),
    "push" to floatArrayOf(177f,76f,163f,86f,103f,110f,163f,112f,165f,140f,168f,113f,170f,140f,72f,124f,40f,140f,72f,124f,43f,140f),
    "reach" to floatArrayOf(177f,76f,163f,86f,103f,110f,163f,112f,165f,140f,143f,89f,130f,76f,72f,124f,40f,140f,72f,124f,43f,140f),
    "forearm" to floatArrayOf(177f,99f,163f,109f,103f,119f,159f,139f,185f,139f,164f,139f,191f,139f,72f,129f,40f,140f,72f,129f,43f,140f),
    "guard" to floatArrayOf(120f,22f,120f,42f,120f,88f,102f,65f,112f,33f,138f,65f,128f,33f,108f,113f,100f,140f,135f,113f,145f,140f),
    "punch" to floatArrayOf(120f,22f,120f,42f,120f,88f,143f,43f,170f,43f,103f,65f,112f,33f,108f,113f,100f,140f,135f,113f,145f,140f),
    "skater" to floatArrayOf(125f,41f,113f,58f,96f,98f,145f,69f,165f,74f,92f,75f,78f,97f,125f,116f,122f,140f,63f,112f,40f,122f),
    "jump" to floatArrayOf(120f,12f,120f,30f,120f,74f,100f,46f,89f,30f,140f,46f,151f,30f,109f,99f,108f,126f,131f,99f,132f,126f),
    "crab" to floatArrayOf(58f,66f,70f,82f,119f,103f,57f,113f,45f,140f,67f,113f,56f,140f,154f,101f,175f,140f,160f,103f,181f,140f),
    "crabReach" to floatArrayOf(58f,66f,70f,82f,119f,103f,57f,113f,45f,140f,98f,58f,120f,30f,154f,101f,175f,140f,160f,103f,181f,140f),
    "walkA" to floatArrayOf(120f,22f,120f,40f,120f,85f,103f,58f,91f,44f,138f,59f,151f,76f,142f,110f,157f,140f,100f,111f,83f,133f),
    "walkB" to floatArrayOf(120f,22f,120f,40f,120f,85f,103f,59f,91f,76f,138f,58f,151f,44f,100f,111f,83f,133f,142f,110f,157f,140f),
    "hang" to floatArrayOf(120f,52f,120f,69f,120f,105f,99f,45f,93f,13f,141f,45f,147f,13f,111f,122f,111f,140f,129f,122f,129f,140f),
    "hangActive" to floatArrayOf(120f,44f,120f,61f,120f,97f,99f,38f,93f,13f,141f,38f,147f,13f,111f,114f,111f,132f,129f,114f,129f,132f),
    "hangKnee" to floatArrayOf(120f,52f,120f,69f,120f,105f,99f,45f,93f,13f,141f,45f,147f,13f,143f,85f,143f,111f,151f,88f,151f,114f),
    "dipSupport" to floatArrayOf(120f,25f,120f,43f,120f,87f,104f,65f,104f,87f,136f,65f,136f,87f,111f,110f,100f,130f,130f,110f,120f,130f),
    "dipKnee" to floatArrayOf(120f,25f,120f,43f,120f,87f,104f,65f,104f,87f,136f,65f,136f,87f,145f,88f,146f,114f,151f,92f,151f,117f),
    "lunge" to floatArrayOf(120f,30f,120f,48f,120f,94f,105f,64f,104f,88f,135f,64f,136f,88f,155f,110f,155f,140f,91f,136f,62f,140f),
    "lungeOther" to floatArrayOf(120f,30f,120f,48f,120f,94f,105f,64f,104f,88f,135f,64f,136f,88f,91f,136f,62f,140f,155f,110f,155f,140f),
    "ankle" to floatArrayOf(120f,30f,120f,48f,120f,94f,105f,64f,104f,88f,135f,64f,136f,88f,156f,111f,140f,140f,86f,122f,63f,140f),
    "pike" to floatArrayOf(175f,88f,163f,77f,103f,38f,167f,108f,175f,140f,174f,108f,182f,140f,76f,90f,52f,140f,82f,91f,58f,140f),
    "cobra" to floatArrayOf(165f,55f,153f,70f,105f,134f,160f,104f,165f,140f,166f,104f,171f,140f,70f,136f,40f,140f,73f,137f,44f,140f),
    "quad" to floatArrayOf(171f,69f,155f,82f,99f,82f,155f,110f,155f,140f,162f,110f,162f,140f,99f,139f,72f,139f,105f,139f,78f,139f),
    "bear" to floatArrayOf(171f,69f,155f,82f,99f,82f,155f,110f,155f,140f,162f,110f,162f,140f,99f,124f,74f,140f,105f,124f,80f,140f),
    "bearStep" to floatArrayOf(177f,69f,160f,82f,105f,82f,175f,110f,193f,140f,151f,110f,151f,140f,115f,124f,94f,140f,81f,124f,60f,140f),
    "march" to floatArrayOf(120f,22f,120f,40f,120f,85f,103f,58f,91f,44f,138f,59f,151f,76f,150f,86f,150f,116f,110f,113f,109f,140f),
    "hingeOne" to floatArrayOf(172f,68f,155f,80f,105f,82f,150f,109f,155f,136f,145f,109f,148f,136f,111f,111f,111f,140f,72f,80f,38f,80f),
    "jack" to floatArrayOf(120f,25f,120f,43f,120f,86f,92f,22f,79f,4f,148f,22f,161f,4f,95f,113f,75f,140f,145f,113f,165f,140f),
    "tuck" to floatArrayOf(120f,12f,120f,30f,120f,74f,102f,55f,125f,80f,138f,55f,151f,80f,145f,62f,145f,91f,152f,66f,152f,94f),
    "carry" to floatArrayOf(120f,22f,120f,40f,120f,85f,102f,64f,101f,90f,138f,64f,139f,90f,111f,113f,108f,140f,129f,113f,132f,140f),
    "rack" to floatArrayOf(120f,22f,120f,40f,120f,85f,102f,62f,111f,48f,138f,62f,129f,48f,111f,113f,108f,140f,129f,113f,132f,140f),
    "press" to floatArrayOf(120f,22f,120f,40f,120f,85f,103f,24f,103f,5f,137f,24f,137f,5f,111f,113f,108f,140f,129f,113f,132f,140f),
    "hingeWeight" to floatArrayOf(166f,60f,151f,75f,101f,88f,147f,104f,147f,130f,155f,104f,155f,130f,111f,112f,111f,140f,123f,112f,123f,140f),
    "rowWeight" to floatArrayOf(166f,60f,151f,75f,101f,88f,124f,75f,136f,95f,155f,104f,155f,130f,111f,112f,111f,140f,123f,112f,123f,140f),
    "deadLow" to floatArrayOf(145f,51f,130f,68f,95f,97f,123f,101f,123f,132f,139f,101f,139f,132f,132f,112f,132f,140f,143f,112f,143f,140f),
    "curl" to floatArrayOf(120f,22f,120f,40f,120f,85f,103f,65f,111f,43f,137f,65f,129f,43f,111f,113f,108f,140f,129f,113f,132f,140f),
    "supine" to floatArrayOf(42f,129f,59f,136f,116f,136f,34f,136f,10f,136f,35f,131f,10f,131f,153f,136f,197f,136f,153f,131f,197f,131f),
    "vup" to floatArrayOf(83f,53f,95f,70f,120f,135f,113f,72f,151f,66f,111f,78f,151f,71f,150f,95f,180f,65f,155f,100f,185f,70f),
    "prone" to floatArrayOf(177f,129f,162f,135f,103f,135f,184f,135f,215f,135f,184f,130f,215f,130f,70f,135f,40f,135f,70f,130f,40f,130f),
    "proneLift" to floatArrayOf(177f,116f,162f,129f,103f,135f,184f,109f,215f,97f,184f,134f,215f,134f,70f,119f,40f,103f,70f,135f,40f,135f),
    "proneCurl" to floatArrayOf(177f,129f,162f,135f,103f,135f,184f,135f,215f,135f,184f,130f,215f,130f,70f,135f,70f,101f,70f,130f,70f,96f),
    "child" to floatArrayOf(163f,115f,148f,120f,105f,117f,172f,137f,212f,137f,172f,133f,212f,133f,108f,139f,69f,139f,115f,139f,76f,139f),
    "donkey" to floatArrayOf(171f,69f,155f,82f,99f,82f,155f,110f,155f,140f,162f,110f,162f,140f,99f,139f,72f,139f,72f,81f,72f,45f),
    "sideplank" to floatArrayOf(165f,61f,150f,76f,102f,104f,150f,139f,178f,139f,150f,45f,150f,15f,73f,124f,42f,139f,75f,120f,44f,135f),
    "sideLow" to floatArrayOf(48f,118f,62f,130f,113f,130f,82f,139f,108f,139f,83f,109f,110f,112f,153f,135f,193f,135f,153f,130f,193f,130f),
    "sideHigh" to floatArrayOf(48f,118f,62f,130f,113f,130f,82f,139f,108f,139f,83f,109f,110f,112f,153f,135f,193f,135f,148f,105f,183f,80f),
    "clamLow" to floatArrayOf(48f,118f,62f,130f,113f,130f,82f,139f,108f,139f,83f,109f,110f,112f,151f,112f,138f,139f,151f,112f,138f,139f),
    "clamHigh" to floatArrayOf(48f,118f,62f,130f,113f,130f,82f,139f,108f,139f,83f,109f,110f,112f,151f,112f,138f,139f,144f,82f,138f,139f),
    "cat" to floatArrayOf(171f,83f,155f,74f,99f,68f,155f,110f,155f,140f,162f,110f,162f,140f,99f,139f,72f,139f,105f,139f,78f,139f),
    "cow" to floatArrayOf(171f,62f,155f,82f,99f,79f,155f,110f,155f,140f,162f,110f,162f,140f,99f,139f,72f,139f,105f,139f,78f,139f),
    "seat" to floatArrayOf(100f,42f,100f,60f,100f,103f,116f,83f,135f,87f,116f,83f,135f,87f,140f,103f,140f,139f,150f,103f,150f,139f),
    "seatExtend" to floatArrayOf(100f,42f,100f,60f,100f,103f,116f,83f,135f,87f,116f,83f,135f,87f,140f,103f,180f,103f,150f,103f,150f,139f),
    "wallPushA" to floatArrayOf(141f,45f,128f,59f,101f,97f,155f,68f,190f,69f,155f,74f,190f,75f,86f,117f,70f,140f,91f,118f,75f,140f),
    "wallPushB" to floatArrayOf(174f,45f,160f,60f,119f,98f,145f,86f,190f,69f,151f,90f,190f,75f,91f,119f,70f,140f,96f,119f,75f,140f),
    "wallW" to floatArrayOf(120f,22f,120f,40f,120f,85f,92f,45f,92f,20f,148f,45f,148f,20f,111f,113f,108f,140f,129f,113f,132f,140f),
    "wallY" to floatArrayOf(120f,22f,120f,40f,120f,85f,100f,23f,85f,5f,140f,23f,155f,5f,111f,113f,108f,140f,129f,113f,132f,140f),
    "floorPress" to floatArrayOf(48f,130f,65f,135f,116f,135f,73f,100f,73f,64f,83f,100f,83f,64f,155f,99f,180f,140f,155f,99f,180f,140f),
    "floorTriceps" to floatArrayOf(48f,130f,65f,135f,116f,135f,73f,100f,45f,101f,83f,100f,53f,101f,155f,99f,180f,140f,155f,99f,180f,140f),
    "pullover" to floatArrayOf(48f,130f,65f,135f,116f,135f,49f,100f,20f,98f,57f,100f,28f,98f,155f,99f,180f,140f,155f,99f,180f,140f),
    "shrug" to floatArrayOf(120f,22f,120f,34f,120f,85f,102f,60f,101f,90f,138f,60f,139f,90f,111f,113f,108f,140f,129f,113f,132f,140f),
    "goodStand" to floatArrayOf(120f,22f,120f,40f,120f,85f,98f,43f,116f,35f,142f,43f,124f,35f,111f,113f,108f,140f,129f,113f,132f,140f),
    "goodHinge" to floatArrayOf(172f,65f,155f,75f,103f,85f,145f,55f,160f,64f,159f,55f,166f,64f,111f,113f,108f,140f,129f,113f,132f,140f),
    "sideKnee" to floatArrayOf(165f,61f,150f,76f,102f,104f,150f,139f,178f,139f,150f,45f,150f,15f,73f,124f,42f,139f,131f,89f,106f,71f),
    "legLower" to floatArrayOf(48f,123f,64f,132f,113f,132f,66f,103f,66f,79f,75f,104f,75f,79f,115f,91f,155f,91f,147f,118f,176f,139f),
    "bridgeHigh" to floatArrayOf(48f,122f,62f,132f,114f,106f,82f,135f,105f,139f,82f,135f,105f,139f,151f,98f,177f,139f,151f,98f,177f,139f),
    "bridgeWalk" to floatArrayOf(48f,122f,62f,132f,114f,106f,82f,135f,105f,139f,82f,135f,105f,139f,151f,108f,197f,139f,151f,108f,197f,139f),
    "balance" to floatArrayOf(120f,22f,120f,40f,120f,85f,92f,49f,67f,49f,148f,49f,173f,49f,110f,113f,109f,140f,146f,102f,146f,120f),
    "cross" to floatArrayOf(120f,22f,120f,40f,120f,85f,103f,60f,135f,78f,138f,60f,129f,30f,146f,81f,146f,109f,110f,113f,109f,140f),
    "barHold" to floatArrayOf(120f,22f,120f,40f,120f,85f,102f,64f,101f,90f,138f,64f,139f,90f,111f,113f,108f,140f,129f,113f,132f,140f),
    "rackMarch" to floatArrayOf(120f,22f,120f,40f,120f,85f,102f,62f,111f,48f,138f,62f,129f,48f,150f,86f,150f,116f,110f,113f,109f,140f),
    "lungeRack" to floatArrayOf(120f,30f,120f,48f,120f,94f,102f,64f,111f,48f,138f,64f,129f,48f,155f,110f,155f,140f,91f,136f,62f,140f),
    "lungeWeight" to floatArrayOf(120f,30f,120f,48f,120f,94f,105f,64f,104f,88f,135f,64f,136f,88f,155f,110f,155f,140f,91f,136f,62f,140f),
    "treadA" to floatArrayOf(120f,22f,120f,40f,120f,85f,103f,58f,91f,44f,138f,59f,151f,76f,142f,110f,157f,140f,100f,111f,83f,133f),
    "treadB" to floatArrayOf(120f,22f,120f,40f,120f,85f,103f,59f,91f,76f,138f,58f,151f,44f,100f,111f,83f,133f,142f,110f,157f,140f)
))
    put("wristWeightA", getValue("wristA"))
    put("wristWeightB", getValue("wristB"))
}
object PoseCoverage {
    private fun validFrame(key: String?) = key?.let(poses::get)?.let { frame ->
        frame.size == 22 && frame.all { it.isFinite() } &&
            frame.indices.all { frame[it] in 0f..(if (it % 2 == 0) 240f else 150f) }
    } ?: false

    fun hasFrames(key: String): Boolean = PoseGuideLibrary.resolve(key)?.let {
        validFrame(it.first) && validFrame(it.second)
    } ?: false

    fun hasVisual(key: String) = hasFrames(key) || hasSequence(key)

    fun hasSequence(key: String): Boolean = poseSequences[key]?.all(::validFrame) ?: false
}
@Composable fun PoseGuide(exercise:Exercise,thumbnail:Boolean){
    val guide=PoseGuideLibrary.resolve(exercise.key) ?: return
    val first = guide.first ?: return
    val second = guide.second ?: return
    if(!PoseCoverage.hasFrames(exercise.key))return
    if(thumbnail){PoseFrame(first,Modifier.size(88.dp,72.dp))}
    else{
        if (first == second) {
            PoseFrame(first, Modifier.fillMaxWidth().height(116.dp))
            Text("Körperposition", style = MaterialTheme.typography.labelSmall)
        } else Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Column(Modifier.weight(1f)){PoseFrame(first,Modifier.fillMaxWidth().height(116.dp));Text("Ausgangsposition",style=MaterialTheme.typography.labelSmall)}
            Column(Modifier.weight(1f)){PoseFrame(second,Modifier.fillMaxWidth().height(116.dp));Text("Bewegungsposition",style=MaterialTheme.typography.labelSmall)}
        }
        Text(
            if ("_tech_" in exercise.key) "Referenz der Grundübung. Beachte den Variantenhinweis."
            else "Schematische Bewegungspositionen",
            style = MaterialTheme.typography.labelSmall
        )
    }
}
@Composable internal fun PosePlayback(key: String) {
    val frames = poseSequences[key] ?: return
    if (!PoseCoverage.hasSequence(key)) return
    var index by remember(key) { mutableIntStateOf(0) }
    var playing by remember(key) { mutableStateOf(false) }
    var slow by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key, playing, slow) {
        while (playing) {
            delay(if (slow) 1800L else 900L)
            index = (index + 1) % frames.size
        }
    }
    PoseFrame(frames[index], Modifier.fillMaxWidth().height(150.dp))
    Text("Bewegungsphase ${index + 1} von ${frames.size}")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(!playing, { playing = !playing }, label = { Text(if (playing) "Pause" else "Abspielen") })
        FilterChip(slow, { slow = !slow }, label = { Text("Zeitlupe") })
    }
    Slider(
        value = index.toFloat(),
        onValueChange = { playing = false; index = it.roundToInt() },
        valueRange = 0f..frames.lastIndex.toFloat(),
        steps = frames.size - 2
    )
}

@Composable private fun PoseFrame(key:String,modifier:Modifier){
    val p=poses[key] ?: return
    val ink=MaterialTheme.colorScheme.onSurface
    val accent=MaterialTheme.colorScheme.primary
    Canvas(modifier){
        val s=minOf(size.width/240f,size.height/150f)
        val origin=Offset((size.width-240*s)/2,(size.height-150*s)/2)
        fun at(i:Int)=origin+Offset(p[i*2]*s,p[i*2+1]*s)
        fun line(a:Int,b:Int)=drawLine(ink,at(a),at(b),5*s,StrokeCap.Round)
        fun xy(x:Float,y:Float)=origin+Offset(x*s,y*s)
        drawLine(ink.copy(alpha=.25f),xy(15f,142f),xy(225f,142f),s)
        drawCircle(ink,8*s,at(0));line(1,2)
        listOf(1 to 3,3 to 4,1 to 5,5 to 6,2 to 7,7 to 8,2 to 9,9 to 10).forEach{(a,b)->line(a,b)}
        if (key.startsWith("ladder")) {
            for (rail in listOf(76f, 164f)) {
                drawLine(accent, xy(rail, 6f), xy(rail, 140f), 3*s)
                for (height in listOf(12f, 34f, 56f, 78f)) {
                    val inner = if (rail < 120f) rail+8f else rail-8f
                    drawLine(accent, xy(rail, height), xy(inner, height), 3*s)
                }
            }
            drawLine(ink, Offset(xy(77f, 0f).x, at(4).y), Offset(xy(163f, 0f).x, at(6).y), 4*s)
        }
        if (key.startsWith("fly")) {
            drawLine(accent, xy(33f, 22f), xy(84f, 22f), 4*s)
            drawLine(accent, xy(160f, 22f), xy(211f, 22f), 4*s)
        }
        if (key.startsWith("lift")) {
            drawLine(accent, at(4)-Offset(8*s, 0f), at(4)+Offset(8*s, 0f), 6*s, StrokeCap.Round)
        }
        if (key.startsWith("bell") || key.startsWith("get")) {
            val handle = at(4)
            val hangs = key in setOf("bell1", "bell2")
            val body = handle + Offset(if (hangs) 0f else -7*s, if (hangs) 10*s else 5*s)
            drawLine(accent, handle, body, 3*s)
            drawCircle(accent, 6*s, body)
        }
        if (key.startsWith("wrist")) {
            val hand = at(4) + Offset(10*s, if (key.endsWith("A")) 6*s else -8*s)
            drawLine(ink, at(4), hand, 4*s, StrokeCap.Round)
            if (key.startsWith("wristWeight")) {
                drawLine(accent, hand-Offset(7*s,0f), hand+Offset(7*s,0f), 5*s, StrokeCap.Round)
            }
        }
        if (key in setOf("externalA", "externalB", "bandTriA", "bandTriB")) {
            drawLine(accent, at(4), at(6), 3*s)
        }
        if (key in setOf("bandChest", "bandPress")) {
            drawLine(accent, at(4), at(1)-Offset(10*s,0f), 2*s)
            drawLine(accent, at(6), at(1)-Offset(10*s,0f), 2*s)
        }
        if (key.startsWith("sumoBar")) {
            drawLine(accent, at(4)-Offset(22*s,0f), at(6)+Offset(22*s,0f), 6*s, StrokeCap.Round)
        }
        if (key in setOf("swingDbBack", "swingDbFront", "chopLow", "chopHigh", "haloSide", "deadbugWeight", "legLowerWeight", "sumoLow", "sumoHigh")) {
            val middle = (at(4)+at(6))/2f
            drawLine(accent, middle-Offset(8*s,0f), middle+Offset(8*s,0f), 6*s, StrokeCap.Round)
        }
        if (key == "drag") {
            drawLine(accent, xy(118f, 138f), xy(134f, 138f), 6*s, StrokeCap.Round)
        }
        if (key in setOf("kickbackStart", "kickback", "rowThighStart", "rowThighFinish")) drawLine(accent, at(4)-Offset(7*s,0f), at(4)+Offset(7*s,0f), 6*s, StrokeCap.Round)
        if(key.startsWith("hang"))drawLine(accent,xy(65f,10f),xy(175f,10f),4*s)
        if(key.startsWith("dip")){drawLine(accent,xy(87f,87f),xy(153f,87f),4*s);drawLine(accent,xy(87f,87f),xy(87f,142f),3*s);drawLine(accent,xy(153f,87f),xy(153f,142f),3*s)}
        if (key in setOf("wallStand", "toes")) {
            drawLine(accent, xy(190f, 15f), xy(190f, 142f), 3*s)
            val toeHeight = if (key == "toes") 128f else 140f
            drawLine(ink, xy(145f, 140f), xy(121f, toeHeight), 5*s, StrokeCap.Round)
        } else if (key.startsWith("wall")) {
            drawLine(accent, xy(194f, 15f), xy(194f, 142f), 3*s)
        }
        if (key in setOf("calf", "wallStand", "toes")) {
            val footEnd = if (key == "calf") xy(142f, 140f) else xy(145f, 140f)
            drawLine(ink, at(10), footEnd, 5*s, StrokeCap.Round)
        }
        if (key in setOf("bandHinge", "bandStand", "bandFront", "bandLateral")) {
            drawLine(accent, at(4), at(8), 2*s)
            drawLine(accent, at(6), at(10), 2*s)
        }
        if (key in setOf("abductNeutral", "abduct", "bandMarch")) {
            drawLine(accent, (at(7)+at(2))/2f, (at(9)+at(2))/2f, 4*s)
        }
        if (key.startsWith("rower")) {
            drawLine(accent, xy(63f, 130f), xy(178f, 130f), 3*s)
            drawLine(accent, xy(174f, 134f), xy(186f, 116f), 4*s)
            drawLine(accent, at(2)+Offset(-10*s,6*s), at(2)+Offset(10*s,6*s), 5*s)
        }
        if(key.startsWith("tread")){drawLine(accent,xy(55f,142f),xy(190f,142f),6*s);drawLine(accent,xy(190f,142f),xy(186f,65f),4*s)}
        if(key in setOf("carry","rack","press","hingeWeight","rowWeight","deadLow","curl","floorPress","floorTriceps","pullover","lungeRack","lungeWeight","rackMarch","barHold","squatWeight","squatRack","manMakerRow","hangCleanLoad")){for(i in listOf(4,6))drawLine(accent,at(i)-Offset(7*s,0f),at(i)+Offset(7*s,0f),6*s,StrokeCap.Round)}
    }
}

package de.pehab.meiworkout
import org.junit.Assert.*
import org.junit.Test
class PoseGuideTest {
 @Test fun instructionsAndFrames(){
    for(key in listOf("side_lunge","single_bridge","reverse_crunch","commando","bearhold","catcow","wallpush","cuffleg","dbtriceps")){
       assertNotNull(PoseGuideLibrary.resolve(key));assertTrue(key,PoseCoverage.hasFrames(key))
    }
    assertFalse(PoseCoverage.hasFrames("unknown"))
    assertEquals(PoseGuideLibrary.resolve("side_lunge"),PoseGuideLibrary.resolve("side_lunge_tech_1"))
 }
}
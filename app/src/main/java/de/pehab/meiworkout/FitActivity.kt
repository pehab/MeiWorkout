package de.pehab.meiworkout

import de.pehab.meiworkout.data.*

data class ImportedActivity(val start:Long,val seconds:Int,val sport:Int,val distanceMeters:Double?){
    val label get()=when(sport){1->"Laufen";2->"Radfahren";5->"Schwimmen";15->"Rudern";10->"Training";else->"Sport"}
    val key get()=when(sport){1->"external_run";2->"external_cycle";5->"external_swim";15->"external_row";else->"external_general"}
    fun session()=TrainingSession(createdAtEpochMs=start,durationMinutes=(seconds/60).coerceAtLeast(1),focus=Focus.CARDIO.label,targetArea=Area.FULL.label,location=TrainingLocation.OUTDOOR,finishedAtEpochMs=start+seconds*1000L)
    fun result()=ExerciseResult(sessionId=0,exerciseKey=key,setNumber=1,repetitions=null,durationSeconds=seconds,weightKg=null,exertion=null)
}

/** FIT session summaries only; rejects corrupt, unsupported or non-activity files. */
object FitActivity {
    private data class Field(val id:Int,val size:Int)
    private data class Definition(val global:Int,val big:Boolean,val fields:List<Field>,val developerSizes:List<Int>)
    fun decode(b:ByteArray):List<ImportedActivity>{
        require(b.size in 14..20_000_000)
        fun u(i:Int)=b[i].toInt() and 255
        fun number(i:Int,n:Int,big:Boolean=false):Long{
            require(n in 1..4 && i>=0 && i+n<=b.size)
            var v=0L
            repeat(n){k->v=v or (u(i+k).toLong() shl (8*(if(big)n-1-k else k)))}
            return v
        }
        val h=u(0);require(h==12 || h==14)
        require(String(b,8,4,Charsets.US_ASCII)==".FIT")
        val length=number(4,4);require(length<=b.size-h-2)
        val end=h+length.toInt()
        require(end+2==b.size && FitWorkout.crc(b.copyOfRange(0,end))==number(end,2).toInt())
        if(h==14 && number(12,2)!=0L)require(FitWorkout.crc(b.copyOfRange(0,12))==number(12,2).toInt())
        var pos=h
        fun read():Int{require(pos<end);return u(pos++)}
        fun skip(n:Int){require(n>=0 && pos+n<=end);pos+=n}
        val definitions=mutableMapOf<Int,Definition>()
        val sessions=mutableListOf<ImportedActivity>()
        var lastTimestamp:Long?=null
        var activityFile=false
        while(pos<end){
            val header=read()
            val compressed=header and 128!=0
            val local=if(compressed)(header shr 5) and 3 else header and 15
            if(!compressed && header and 64!=0){
                read();val architecture=read();require(architecture in 0..1)
                val global=number(pos,2,architecture==1).toInt();skip(2)
                val fields=List(read()){val id=read();val size=read();read();Field(id,size)}
                val dev=if(header and 32!=0)List(read()){read();val size=read();read();size}else emptyList()
                definitions[local]=Definition(global,architecture==1,fields,dev)
            }else{
                val def=definitions[local] ?: error("Missing FIT definition")
                val values=mutableMapOf<Int,Long>()
                if(compressed){
                    val last=lastTimestamp ?: error("Missing FIT timestamp")
                    val low=(header and 31).toLong()
                    var timestamp=(last and 31L.inv()) or low
                    if(timestamp<last)timestamp+=32
                    values[253]=timestamp
                }
                for(field in def.fields){
                    if(compressed && field.id==253 && field.size==4)continue
                    if(field.size in listOf(1,2,4)){
                        val v=number(pos,field.size,def.big)
                        val invalid=(1L shl (field.size*8))-1
                        if(v!=invalid)values[field.id]=v
                    }
                    skip(field.size)
                }
                def.developerSizes.forEach{skip(it)}
                values[253]?.let{lastTimestamp=it}
                if(def.global==0 && values[0]==4L)activityFile=true
                if(def.global==18){
                    val start=values[2] ?: continue
                    val timer=values[8] ?: values[7] ?: continue
                    val seconds=(timer/1000).toInt()
                    if(seconds in 1..172800){
                        val stamp=(start+631065600L)*1000L
                        require(stamp>0 && stamp<=System.currentTimeMillis()+86400000L)
                        sessions.add(ImportedActivity(stamp,seconds,values[5]?.toInt() ?: 0,values[9]?.div(100.0)))
                    }
                }
            }
        }
        require(activityFile && sessions.isNotEmpty())
        return sessions.distinctBy{it.start}
    }
}

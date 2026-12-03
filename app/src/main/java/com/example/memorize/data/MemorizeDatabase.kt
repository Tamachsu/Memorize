package com.example.memorize.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.memorize.data.dao.CulturalPointDao
import com.example.memorize.data.dao.VisitRecordDao
import com.example.memorize.data.entity.CulturalPoint
import com.example.memorize.data.entity.VisitRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [CulturalPoint::class, VisitRecord::class],
    version = 1,
    exportSchema = false,
)
abstract class MemorizeDatabase : RoomDatabase() {

    abstract fun culturalPointDao(): CulturalPointDao
    abstract fun visitRecordDao(): VisitRecordDao

    companion object {
        @Volatile
        private var INSTANCE: MemorizeDatabase? = null

        fun getDatabase(context: Context): MemorizeDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MemorizeDatabase::class.java,
                    "memorize_database"
                )
                    .addCallback(MemorizeDatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class MemorizeDatabaseCallback : Callback() {

        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            CoroutineScope(Dispatchers.IO).launch {
                INSTANCE?.culturalPointDao()?.let { dao ->
                    val samplePoints = listOf(
                        CulturalPoint(
                            beaconUuid = "0000FEAA-0000-1000-8000-00805F9B34FB",
                            major = 1,
                            minor = 101,
                            title = "Gira-Discos Antigo de 1950",
                            roomName = "Sala da Música Antiga",
                            audioDescription = "Encontra-se na Sala da Música Antiga. À sua frente está um gira-discos de madeira escura com uma cornucópia dourada de 1950. Esta peça reproduzia discos de vinil clássicos.",
                            reminiscenceQuestion = "Lembra-se das músicas que costumava ouvir em família na sua juventude?",
                            targetMode = "ALL"
                        ),
                        CulturalPoint(
                            beaconUuid = "0000FEAA-0000-1000-8000-00805F9B34FC",
                            major = 1,
                            minor = 102,
                            title = "Máquina de Escrever Clássica",
                            roomName = "Sala das Comunicações",
                            audioDescription = "Chegou à Sala das Comunicações. Esta é uma máquina de escrever manual em ferro fundido preto com teclas metálicas circulares.",
                            reminiscenceQuestion = "Alguma vez escreveu cartas à mão ou usou uma máquina de escrever como esta?",
                            targetMode = "ALL"
                        ),
                        CulturalPoint(
                            beaconUuid = "0000FEAA-0000-1000-8000-00805F9B34FD",
                            major = 1,
                            minor = 103,
                            title = "Fotografia de Época - Feira Popular",
                            roomName = "Galeria da Memória",
                            audioDescription = "Está na Galeria da Memória. Observa-se uma fotografia a preto e branco da antiga Feira Popular com a roda gigante iluminada.",
                            reminiscenceQuestion = "Recorda-se de passeios ou feiras populares com os seus amigos e família?",
                            targetMode = "ALZHEIMER"
                        )
                    )
                    dao.insertAll(samplePoints)
                }
            }
        }
    }
}

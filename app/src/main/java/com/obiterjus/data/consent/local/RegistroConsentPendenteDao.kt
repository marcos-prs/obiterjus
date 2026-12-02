package com.obiterjus.data.consent.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface RegistroConsentPendenteDao {

    @Insert
    suspend fun inserir(registro: RegistroConsentPendenteEntity): Long

    /** Mais antigos primeiro: a ordem do log é a ordem dos cliques. */
    @Query("SELECT * FROM registros_consent_pendentes ORDER BY criadoEm ASC, id ASC LIMIT :limite")
    suspend fun pendentes(limite: Int = 100): List<RegistroConsentPendenteEntity>

    @Query("DELETE FROM registros_consent_pendentes WHERE id = :id")
    suspend fun apagar(id: Long)

    @Query("UPDATE registros_consent_pendentes SET tentativas = tentativas + 1 WHERE id = :id")
    suspend fun contarTentativa(id: Long)

    @Query("SELECT COUNT(*) FROM registros_consent_pendentes")
    suspend fun total(): Int
}

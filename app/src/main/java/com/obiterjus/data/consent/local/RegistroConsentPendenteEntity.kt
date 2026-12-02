package com.obiterjus.data.consent.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Fila local dos registros de ciência que ainda não chegaram à API.
 *
 * Existe por uma razão só: **o clique do advogado não pode falhar por causa da
 * rede.** O prazo é confirmado na hora, localmente, e o registro na API é
 * consequência — enfileirado aqui e drenado pelo
 * [com.obiterjus.data.consent.worker.RegistroConsentWorker].
 *
 * [payloadJson] é o corpo pronto da requisição. No caso da confirmação ele
 * contém o número do processo, que o servidor usa para gerar o HMAC e não
 * grava. O número já existe em `publicacoes`, e o banco inteiro é cifrado com
 * SQLCipher, então a fila não amplia a exposição — mas a linha é apagada assim
 * que o POST passa, e não fica histórico aqui.
 */
@Entity(tableName = "registros_consent_pendentes")
data class RegistroConsentPendenteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    /** [TIPO_ACEITE] ou [TIPO_CONFIRMACAO]. */
    val tipo: String,
    val payloadJson: String,
    val criadoEm: Long,
    val tentativas: Int = 0,
) {
    companion object {
        const val TIPO_ACEITE = "aceite"
        const val TIPO_CONFIRMACAO = "confirmacao"
    }
}

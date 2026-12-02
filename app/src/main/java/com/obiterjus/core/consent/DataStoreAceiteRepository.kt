package com.obiterjus.core.consent

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.obiterjus.data.settings.obiterSettingsDataStore
import com.obiterjus.domain.model.AceiteAviso
import com.obiterjus.domain.model.DecisaoAviso
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Grava o aceite no DataStore de preferências — a ponta que governa a interface.
 *
 * Um registro por chave. A versão lida é comparada com a versão do aviso em
 * código: decisão de versão antiga não vale, e o portão volta a bloquear
 * (regra (a) de reexibição do consent-wall). O mesmo acontece na troca de
 * conta, porque `SessaoLocalRepository.prepararPara` limpa o DataStore inteiro
 * quando o dono muda.
 */
class DataStoreAceiteRepository(
    context: Context,
) : AceiteRepository {

    private val dataStore = context.applicationContext.obiterSettingsDataStore

    override fun observar(aviso: AvisoConsentimento): Flow<AceiteAviso?> =
        dataStore.data.map { prefs -> prefs[chaveDe(aviso)].paraAceite(aviso) }

    override suspend fun ler(aviso: AvisoConsentimento): AceiteAviso? =
        dataStore.data.first()[chaveDe(aviso)].paraAceite(aviso)

    override suspend fun gravar(aceite: AceiteAviso) {
        val aviso = AvisoConsentimento.porChave(aceite.chave)
            ?: throw IllegalArgumentException("Aviso desconhecido: ${aceite.chave}")
        dataStore.edit { prefs ->
            prefs[chaveDe(aviso)] = json.encodeToString(aceite.paraRegistro())
            // Decisão nova ainda não foi replicada, mesmo que a anterior tenha.
            prefs.remove(chaveReplicaDe(aviso))
        }
    }

    override suspend fun apagar(aviso: AvisoConsentimento) {
        dataStore.edit { prefs ->
            prefs.remove(chaveDe(aviso))
            prefs.remove(chaveReplicaDe(aviso))
        }
    }

    override suspend fun todos(): List<AceiteAviso> {
        val prefs = dataStore.data.first()
        return AvisoConsentimento.entries.mapNotNull { aviso ->
            prefs[chaveDe(aviso)].paraAceite(aviso)
        }
    }

    override suspend fun uidReplicado(aviso: AvisoConsentimento): String? =
        dataStore.data.first()[chaveReplicaDe(aviso)]?.takeIf { it.isNotBlank() }

    override suspend fun marcarReplicado(aviso: AvisoConsentimento, uid: String) {
        dataStore.edit { prefs -> prefs[chaveReplicaDe(aviso)] = uid }
    }

    private fun String?.paraAceite(aviso: AvisoConsentimento): AceiteAviso? {
        val bruto = this?.takeIf { it.isNotBlank() } ?: return null
        val registro = runCatching { json.decodeFromString<RegistroAceite>(bruto) }.getOrNull()
            ?: return null
        // Versão de texto diferente da que está em código = a pessoa decidiu
        // sobre outro texto. Não vale, e o portão bloqueia de novo.
        if (registro.versaoTexto != aviso.versao) return null
        val decisao = DecisaoAviso.porCodigo(registro.decisao) ?: return null
        return AceiteAviso(
            chave = aviso.chave,
            versaoTexto = registro.versaoTexto,
            versaoTermos = registro.versaoTermos,
            hashTexto = registro.hashTexto,
            aceitoEm = Instant.ofEpochMilli(registro.aceitoEmMillis),
            uid = registro.uid,
            origem = registro.origem,
            decisao = decisao,
        )
    }

    private fun AceiteAviso.paraRegistro() = RegistroAceite(
        versaoTexto = versaoTexto,
        versaoTermos = versaoTermos,
        hashTexto = hashTexto,
        aceitoEmMillis = aceitoEm.toEpochMilli(),
        uid = uid,
        origem = origem,
        decisao = decisao.codigo,
    )

    @Serializable
    private data class RegistroAceite(
        @SerialName("versao_texto") val versaoTexto: Int,
        @SerialName("versao_termos") val versaoTermos: String,
        @SerialName("hash_texto") val hashTexto: String,
        @SerialName("aceito_em") val aceitoEmMillis: Long,
        val uid: String,
        val origem: String,
        val decisao: String,
    )

    private companion object {
        val json = Json { ignoreUnknownKeys = true }

        fun chaveDe(aviso: AvisoConsentimento) =
            stringPreferencesKey("aceite_${aviso.chave}")

        fun chaveReplicaDe(aviso: AvisoConsentimento) =
            stringPreferencesKey("aceite_replicado_${aviso.chave}")
    }
}

package com.obiterjus.data.consent

import android.util.Log
import com.obiterjus.data.consent.dto.AceiteRequestDto
import com.obiterjus.data.consent.dto.ConfirmacaoRequestDto
import com.obiterjus.data.consent.local.RegistroConsentPendenteDao
import com.obiterjus.data.consent.local.RegistroConsentPendenteEntity
import java.time.Clock
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json

/**
 * Fila de registros de ciência com destino à API.
 *
 * Contrato desta classe, e razão de ela existir: **enfileirar nunca falha por
 * causa de rede, e enviar nunca bloqueia o usuário.** O aceite do portão e a
 * confirmação de um prazo valem no aparelho no instante do clique; a réplica
 * na API é consequência, drenada pelo
 * [com.obiterjus.data.consent.worker.RegistroConsentWorker].
 *
 * O token vai no construtor em vez de ser lido do BuildConfig aqui para a
 * classe ser testável sem Android. Token vazio não impede o enfileiramento —
 * só o envio —, de modo que uma build sem a chave configurada acumula a fila
 * em vez de perder o registro.
 */
class RegistroConsentRepository(
    private val dao: RegistroConsentPendenteDao,
    private val api: ConsentimentoDataSource,
    private val appToken: String,
    private val agendador: AgendadorRegistroConsent,
    private val uidAtual: suspend () -> String?,
    private val clock: Clock = Clock.systemDefaultZone(),
) {

    suspend fun enfileirarAceite(pedido: AceiteRequestDto) {
        enfileirar(RegistroConsentPendenteEntity.TIPO_ACEITE, json.encodeToString(pedido))
    }

    suspend fun enfileirarConfirmacao(pedido: ConfirmacaoRequestDto) {
        enfileirar(RegistroConsentPendenteEntity.TIPO_CONFIRMACAO, json.encodeToString(pedido))
    }

    private suspend fun enfileirar(tipo: String, payloadJson: String) {
        dao.inserir(
            RegistroConsentPendenteEntity(
                tipo = tipo,
                payloadJson = payloadJson,
                criadoEm = Instant.now(clock).toEpochMilli(),
            ),
        )
        agendador.agendarDrenagem()
    }

    /**
     * Envia o que está na fila, do mais antigo para o mais novo.
     *
     * Devolve [ResultadoDrenagem.Completa] quando a fila esvaziou,
     * [ResultadoDrenagem.Incompleta] quando algo ficou para trás (rede, API
     * fora, token ausente) — e aí o worker pede nova tentativa — e
     * [ResultadoDrenagem.Descartada] nunca: registro não se descarta por
     * conveniência. Payload que não desserializa é a única exceção, porque
     * repetir um corpo ilegível não o torna legível.
     */
    suspend fun drenar(limite: Int = LIMITE_POR_EXECUCAO): ResultadoDrenagem {
        if (appToken.isBlank()) {
            Log.w(TAG, "X-App-Token ausente nesta build: fila mantida, nada enviado")
            return ResultadoDrenagem.Incompleta
        }

        val pendentes = dao.pendentes(limite)
        if (pendentes.isEmpty()) return ResultadoDrenagem.Completa

        var ficouParaTras = false
        for (registro in pendentes) {
            try {
                enviar(registro)
                dao.apagar(registro.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: PayloadIlegivelException) {
                Log.e(TAG, "Registro ${registro.id} (${registro.tipo}) ilegível; descartado", e)
                dao.apagar(registro.id)
            } catch (e: SemContaException) {
                // Clique registrado sem conta. Fica na fila — não se inventa
                // identificador de usuário, e não se perde o registro: a
                // réplica espera a conta, como o consent-wall manda para a
                // sessão anônima. Não conta tentativa: não é falha de envio.
                Log.i(TAG, "Registro ${registro.id} aguarda conta para ser enviado")
                ficouParaTras = true
                break
            } catch (e: Exception) {
                dao.contarTentativa(registro.id)
                Log.w(TAG, "Falha ao enviar registro ${registro.id} (${registro.tipo})", e)
                ficouParaTras = true
                // Para no primeiro erro: a ordem do log é a ordem dos cliques,
                // e insistir nos seguintes com a API fora só queima tentativas.
                break
            }
        }

        val restantes = dao.total()
        return if (ficouParaTras || restantes > 0) {
            ResultadoDrenagem.Incompleta
        } else {
            ResultadoDrenagem.Completa
        }
    }

    private suspend fun enviar(registro: RegistroConsentPendenteEntity) {
        when (registro.tipo) {
            RegistroConsentPendenteEntity.TIPO_ACEITE ->
                api.registrarAceite(
                    appToken,
                    registro.decodificar(AceiteRequestDto.serializer()),
                )

            RegistroConsentPendenteEntity.TIPO_CONFIRMACAO -> {
                val pedido = registro.decodificar(ConfirmacaoRequestDto.serializer())
                // A resposta traz `processo_hmac`. Não é guardado: ver a nota em
                // ConfirmacaoRequestDto.
                api.registrarConfirmacao(appToken, pedido.comUsuario())
            }

            else -> throw PayloadIlegivelException("Tipo desconhecido: ${registro.tipo}")
        }
    }

    /**
     * Preenche o `usuario_id` quando o clique aconteceu sem conta.
     *
     * O corpo é montado no instante do clique, que não pode esperar nem
     * autenticação nem rede; o identificador do usuário é resolvido aqui, na
     * hora do envio.
     */
    private suspend fun ConfirmacaoRequestDto.comUsuario(): ConfirmacaoRequestDto {
        if (usuarioId.isNotBlank()) return this
        val uid = uidAtual()?.takeIf { it.isNotBlank() } ?: throw SemContaException()
        return copy(usuarioId = uid)
    }

    private fun <T> RegistroConsentPendenteEntity.decodificar(
        serializador: DeserializationStrategy<T>,
    ): T =
        try {
            json.decodeFromString(serializador, payloadJson)
        } catch (e: Exception) {
            throw PayloadIlegivelException("Corpo inválido no registro $id", e)
        }

    private class SemContaException : Exception("Sem conta para identificar o registro")

    private class PayloadIlegivelException(
        mensagem: String,
        causa: Throwable? = null,
    ) : Exception(mensagem, causa)

    private companion object {
        const val TAG = "RegistroConsent"
        const val LIMITE_POR_EXECUCAO = 100
        val json = Json {
            ignoreUnknownKeys = true
            explicitNulls = true
            encodeDefaults = true
        }
    }
}

enum class ResultadoDrenagem { Completa, Incompleta }

/** Quem pede ao WorkManager (ou, em teste, a ninguém) que a fila seja drenada. */
interface AgendadorRegistroConsent {
    fun agendarDrenagem()
}

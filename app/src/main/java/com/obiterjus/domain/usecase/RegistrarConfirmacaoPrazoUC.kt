package com.obiterjus.domain.usecase

import android.util.Log
import com.obiterjus.core.consent.AvisoConsentimento
import com.obiterjus.core.consent.VersoesJuridicas
import com.obiterjus.data.consent.RegistroConsentRepository
import com.obiterjus.data.consent.dto.ConfirmacaoRequestDto
import com.obiterjus.domain.model.Publicacao
import com.obiterjus.domain.model.PublicacaoPrazo
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException

/**
 * Registra o clique em "Confirmar prazo" no log da API.
 *
 * É este registro que liga um prazo específico à conferência pessoal do
 * usuário — o portão prova que ele foi informado uma vez; isto prova que ele
 * conferiu *aquele* prazo antes de confirmar.
 *
 * **Nunca lança e nunca espera a rede.** O método é `suspend` só por causa da
 * escrita na fila local; o prazo já está confirmado para o usuário quando ele
 * chega aqui, e nenhuma falha deste registro pode desfazer isso. Daí o
 * `runCatching` largo: um log que derruba a confirmação do prazo seria pior do
 * que um log perdido.
 *
 * O número do processo vai no corpo apenas para o servidor gerar o HMAC com
 * chave secreta. A API não o grava e não o registra em log, e o app não guarda
 * o HMAC devolvido.
 */
class RegistrarConfirmacaoPrazoUC(
    private val registroConsent: RegistroConsentRepository,
    private val popupHash: String,
    private val appVersao: String,
    private val popupVersao: Int = AvisoConsentimento.PRAZO_CONFIRMAR.versao,
    private val clock: Clock = Clock.systemDefaultZone(),
) {

    suspend operator fun invoke(
        publicacao: Publicacao,
        prazo: PublicacaoPrazo,
        /** Conta atual, ou null — resolvida no envio quando o clique foi sem conta. */
        uid: String? = null,
    ) = invoke(
        numeroProcesso = publicacao.numeroProcesso,
        dataDisponibilizacao = publicacao.dataDisponibilizacao,
        prazo = prazo,
        uid = uid,
    )

    /**
     * Mesma coisa a partir dos campos soltos, para quem não tem o
     * [Publicacao] em mãos — o cadastro manual trabalha sobre a entidade do
     * banco, não sobre o modelo de domínio.
     */
    suspend operator fun invoke(
        numeroProcesso: String?,
        dataDisponibilizacao: LocalDate?,
        prazo: PublicacaoPrazo,
        uid: String? = null,
    ) {
        try {
            registroConsent.enfileirarConfirmacao(
                ConfirmacaoRequestDto(
                    usuarioId = uid.orEmpty(),
                    confirmadoEm = DateTimeFormatter.ISO_INSTANT.format(Instant.now(clock)),
                    popupVersao = popupVersao,
                    popupHash = popupHash,
                    versaoTermos = VersoesJuridicas.TERMOS,
                    numeroProcesso = numeroProcesso,
                    dataDisponibilizacao = dataDisponibilizacao?.toString(),
                    prazoDias = prazo.quantidade,
                    prazoUnidade = prazo.unidadeParaApi(),
                    dataVencimento = prazo.dataLimiteEstimada?.toString(),
                    // Nulos quando o prazo não passou pela API — cadastro manual.
                    inputHash = prazo.versoes?.inputHash,
                    rulesetVersion = prazo.versoes?.rulesetVersion,
                    calendarVersion = prazo.versoes?.calendarVersion,
                    appVersao = appVersao,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Confirmação de prazo não entrou na fila do log", e)
        }
    }

    private companion object {
        const val TAG = "ConfirmacaoPrazoLog"
    }
}

/**
 * Unidade no vocabulário da API: `dias_uteis` ou `dias_corridos`.
 *
 * O app guarda a unidade como o texto da publicação a trouxe ("dias", "meses",
 * "horas") mais o booleano [PublicacaoPrazo.diasUteis]; o log registra o
 * regime, que é o que importa para reconstruir a contagem.
 */
private fun PublicacaoPrazo.unidadeParaApi(): String = when {
    unidade.lowercase().startsWith("hora") -> "horas"
    diasUteis -> "dias_uteis"
    else -> "dias_corridos"
}

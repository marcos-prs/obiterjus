package com.obiterjus.domain.usecase

import com.obiterjus.core.consent.AceiteRepository
import com.obiterjus.core.consent.AvisoConsentimento
import com.obiterjus.core.consent.HashTexto
import com.obiterjus.core.consent.VersoesJuridicas
import com.obiterjus.data.consent.AceiteFirestoreSync
import com.obiterjus.data.consent.RegistroConsentRepository
import com.obiterjus.data.consent.dto.AceiteRequestDto
import com.obiterjus.domain.model.AceiteAviso
import com.obiterjus.domain.model.DecisaoAviso
import com.obiterjus.domain.repository.AuthRepository
import java.time.Clock
import java.time.Instant
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.first

/**
 * Grava a decisão do usuário sobre um aviso nas três pontas: DataStore (a que
 * governa a interface), Firestore e API.
 *
 * **A gravação local vem primeiro e não depende de nada.** É ela que decide se
 * o portão bloqueia, e ela tem de funcionar sem rede e sem conta — o app não
 * tem gate de login de propósito. As réplicas são consequência: a da API vai
 * para a fila do [RegistroConsentRepository], e a do Firestore é persistida
 * pelo SDK e reenviada por ele.
 *
 * Sem conta, só a ponta local é gravada, como o consent-wall determina para
 * sessão anônima. [replicarPendentes] fecha o ciclo quando a conta aparece.
 */
class RegistrarAceiteUC(
    private val aceiteRepository: AceiteRepository,
    private val firestoreSync: AceiteFirestoreSync,
    private val registroConsent: RegistroConsentRepository,
    private val authRepository: AuthRepository,
    private val appVersao: String,
    private val clock: Clock = Clock.systemDefaultZone(),
) {

    /**
     * Registra [decisao] sobre [aviso], com [textoExibido] sendo exatamente o
     * texto que a pessoa teve na tela — é dele que sai o hash.
     */
    suspend operator fun invoke(
        aviso: AvisoConsentimento,
        textoExibido: String,
        decisao: DecisaoAviso,
        origem: String = AceiteAviso.ORIGEM_PORTAO,
    ): AceiteAviso {
        val uid = uidAtual()
        val aceite = AceiteAviso(
            chave = aviso.chave,
            versaoTexto = aviso.versao,
            versaoTermos = VersoesJuridicas.TERMOS,
            hashTexto = HashTexto.sha256(textoExibido),
            aceitoEm = Instant.now(clock),
            // Sem conta o registro é local e o uid fica vazio; a réplica espera
            // a conta, e é aí que o uid entra.
            uid = uid.orEmpty(),
            origem = origem,
            decisao = decisao,
        )

        aceiteRepository.gravar(aceite)
        if (uid != null) replicar(aviso, aceite.copy(uid = uid), uid)
        return aceite
    }

    /**
     * Replica as decisões já tomadas que ainda não chegaram à conta atual.
     *
     * Roda na abertura do app e depois de um login: é o que faz o aceite dado
     * sem conta — ou dado com a rede fora — alcançar o Firestore e a API.
     */
    suspend fun replicarPendentes() {
        val uid = uidAtual() ?: return
        AvisoConsentimento.entries.forEach { aviso ->
            if (aceiteRepository.uidReplicado(aviso) == uid) return@forEach
            val aceite = aceiteRepository.ler(aviso) ?: return@forEach
            replicar(aviso, aceite.copy(uid = uid), uid)
        }
    }

    private suspend fun replicar(
        aviso: AvisoConsentimento,
        aceite: AceiteAviso,
        uid: String,
    ) {
        registroConsent.enfileirarAceite(
            AceiteRequestDto(
                usuarioId = uid,
                chave = aceite.chave,
                versaoTexto = aceite.versaoTexto,
                versaoTermos = aceite.versaoTermos,
                hashTexto = aceite.hashTexto,
                decisao = aceite.decisao.codigo,
                origem = aceite.origem,
                aceitoEm = FORMATO_INSTANTE.format(aceite.aceitoEm),
                appVersao = appVersao,
            ),
        )
        firestoreSync.replicar(uid, aceite)
        aceiteRepository.marcarReplicado(aviso, uid)
    }

    /**
     * Conta de verdade, ou null. Sessão anônima do Firebase não conta: o uid
     * dela morre com a desinstalação e não identifica ninguém, e o
     * consent-wall manda guardar o aceite só localmente nesse caso.
     */
    private suspend fun uidAtual(): String? =
        authRepository.currentUser.first()
            ?.takeIf { !it.isAnonymous }
            ?.uid
            ?.takeIf { it.isNotBlank() }

    private companion object {
        val FORMATO_INSTANTE: DateTimeFormatter = DateTimeFormatter.ISO_INSTANT
    }
}

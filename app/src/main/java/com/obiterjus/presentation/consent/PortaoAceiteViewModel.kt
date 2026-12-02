package com.obiterjus.presentation.consent

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.obiterjus.core.consent.AceiteRepository
import com.obiterjus.core.consent.AvisoConsentimento
import com.obiterjus.core.consent.TextoAviso
import com.obiterjus.domain.model.AceiteAviso
import com.obiterjus.domain.model.DecisaoAviso
import com.obiterjus.domain.usecase.RegistrarAceiteUC
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Estado do portão de aceite (consent-wall nível A).
 *
 * [EstadoPortao.Verificando] é o estado inicial e importa: a leitura do
 * DataStore é assíncrona, e exibir o conteúdo do app antes dela voltaria a
 * mostrar prazo a quem não aceitou — ainda que por um quadro só. Nada do
 * acervo é carregado antes de [EstadoPortao.Liberado].
 */
sealed interface EstadoPortao {
    data object Verificando : EstadoPortao

    /** Portão bloqueando: ninguém passa sem decidir. */
    data object Bloqueando : EstadoPortao

    /** Discordou. A ferramenta não é habilitada, e a recusa está registrada. */
    data object Recusado : EstadoPortao

    data object Liberado : EstadoPortao
}

class PortaoAceiteViewModel internal constructor(
    private val aceiteRepository: AceiteRepository,
    private val registrarAceite: RegistrarAceiteUC,
    /**
     * Texto exatamente como a tela o exibe. Entra por aqui, e não como
     * Context, para o portão ser testável sem Android — é o mesmo arranjo do
     * [com.obiterjus.presentation.prazos.PrazosViewModel].
     */
    private val textoExibido: () -> String,
) : ViewModel() {

    constructor(
        context: Context,
        aceiteRepository: AceiteRepository,
        registrarAceite: RegistrarAceiteUC,
    ) : this(
        aceiteRepository = aceiteRepository,
        registrarAceite = registrarAceite,
        textoExibido = { TextoAviso.completo(context, AvisoConsentimento.PORTAO_GERAL) },
    )

    private val _estado = MutableStateFlow<EstadoPortao>(EstadoPortao.Verificando)
    val estado: StateFlow<EstadoPortao> = _estado.asStateFlow()

    private val _registrando = MutableStateFlow(false)
    val registrando: StateFlow<Boolean> = _registrando.asStateFlow()

    init {
        viewModelScope.launch {
            // Decisão de versão anterior não vale: o repositório devolve null
            // e o portão bloqueia de novo (regra (a) de reexibição).
            val aceite = aceiteRepository.ler(AVISO)
            _estado.value = when (aceite?.decisao) {
                DecisaoAviso.CONCORDO -> EstadoPortao.Liberado
                DecisaoAviso.DISCORDO -> EstadoPortao.Recusado
                null -> EstadoPortao.Bloqueando
            }
            // Aceite dado sem conta, ou com a rede fora, alcança as outras duas
            // pontas aqui.
            runCatching { registrarAceite.replicarPendentes() }
        }
    }

    fun aoConcordar() = decidir(DecisaoAviso.CONCORDO, EstadoPortao.Liberado)

    fun aoDiscordar() = decidir(DecisaoAviso.DISCORDO, EstadoPortao.Recusado)

    /** "Rever o aviso" na tela de recusa: volta a bloquear sem apagar a recusa. */
    fun aoRever() {
        _estado.value = EstadoPortao.Bloqueando
    }

    private fun decidir(decisao: DecisaoAviso, destino: EstadoPortao) {
        if (_registrando.value) return
        _registrando.value = true
        viewModelScope.launch {
            try {
                registrarAceite(
                    aviso = AVISO,
                    textoExibido = textoExibido(),
                    decisao = decisao,
                    origem = AceiteAviso.ORIGEM_PORTAO,
                )
                // A gravação local é o que vale; as réplicas são assíncronas e
                // não podem prender o usuário no portão.
                _estado.value = destino
            } finally {
                _registrando.value = false
            }
        }
    }

    private companion object {
        val AVISO = AvisoConsentimento.PORTAO_GERAL
    }
}

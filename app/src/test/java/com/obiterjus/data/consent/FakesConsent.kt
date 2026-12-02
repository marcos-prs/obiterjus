package com.obiterjus.data.consent

import com.obiterjus.core.consent.AceiteRepository
import com.obiterjus.core.consent.AvisoConsentimento
import com.obiterjus.data.consent.dto.AceiteRequestDto
import com.obiterjus.data.consent.dto.AceiteResponseDto
import com.obiterjus.data.consent.dto.ConfirmacaoRequestDto
import com.obiterjus.data.consent.dto.ConfirmacaoResponseDto
import com.obiterjus.data.consent.local.RegistroConsentPendenteDao
import com.obiterjus.data.consent.local.RegistroConsentPendenteEntity
import com.obiterjus.domain.model.AceiteAviso
import com.obiterjus.domain.model.AuthUser
import com.obiterjus.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Fila em memória, com a mesma ordenação e semântica da DAO do Room. */
class FakeRegistroConsentPendenteDao : RegistroConsentPendenteDao {
    private val linhas = mutableListOf<RegistroConsentPendenteEntity>()
    private var proximoId = 1L

    override suspend fun inserir(registro: RegistroConsentPendenteEntity): Long {
        val id = proximoId++
        linhas += registro.copy(id = id)
        return id
    }

    override suspend fun pendentes(limite: Int): List<RegistroConsentPendenteEntity> =
        linhas.sortedWith(compareBy({ it.criadoEm }, { it.id })).take(limite)

    override suspend fun apagar(id: Long) {
        linhas.removeAll { it.id == id }
    }

    override suspend fun contarTentativa(id: Long) {
        val indice = linhas.indexOfFirst { it.id == id }
        if (indice >= 0) linhas[indice] = linhas[indice].copy(tentativas = linhas[indice].tentativas + 1)
    }

    override suspend fun total(): Int = linhas.size

    fun tudo(): List<RegistroConsentPendenteEntity> = linhas.toList()
}

/**
 * API de consentimento controlável: [falhasRestantes] faz as próximas chamadas
 * estourarem, que é como se testa o reenvio sem rede de verdade.
 */
class FakeConsentimentoDataSource(
    var falhasRestantes: Int = 0,
) : ConsentimentoDataSource {
    val aceites = mutableListOf<AceiteRequestDto>()
    val confirmacoes = mutableListOf<ConfirmacaoRequestDto>()
    val tokensRecebidos = mutableListOf<String>()

    override suspend fun registrarAceite(
        token: String,
        pedido: AceiteRequestDto,
    ): AceiteResponseDto {
        falharSeDevido()
        tokensRecebidos += token
        aceites += pedido
        return AceiteResponseDto(registrado = true, id = aceites.size.toLong())
    }

    override suspend fun registrarConfirmacao(
        token: String,
        pedido: ConfirmacaoRequestDto,
    ): ConfirmacaoResponseDto {
        falharSeDevido()
        tokensRecebidos += token
        confirmacoes += pedido
        return ConfirmacaoResponseDto(registrado = true, processoHmac = "deadbeef")
    }

    private fun falharSeDevido() {
        if (falhasRestantes > 0) {
            falhasRestantes -= 1
            throw java.io.IOException("rede fora")
        }
    }
}

class FakeAgendadorRegistroConsent : AgendadorRegistroConsent {
    var vezes = 0
        private set

    override fun agendarDrenagem() {
        vezes += 1
    }
}

/** Aceite em memória, com a mesma regra de versão da implementação real. */
class FakeAceiteRepository(
    inicial: Map<AvisoConsentimento, AceiteAviso> = emptyMap(),
) : AceiteRepository {
    private val gravados = MutableStateFlow(inicial)
    private val replicas = mutableMapOf<AvisoConsentimento, String>()

    override fun observar(aviso: AvisoConsentimento): Flow<AceiteAviso?> =
        gravados.map { it.vigente(aviso) }

    override suspend fun ler(aviso: AvisoConsentimento): AceiteAviso? =
        gravados.value.vigente(aviso)

    override suspend fun gravar(aceite: AceiteAviso) {
        val aviso = AvisoConsentimento.porChave(aceite.chave)
            ?: throw IllegalArgumentException(aceite.chave)
        gravados.value = gravados.value + (aviso to aceite)
        replicas.remove(aviso)
    }

    override suspend fun apagar(aviso: AvisoConsentimento) {
        gravados.value = gravados.value - aviso
        replicas.remove(aviso)
    }

    override suspend fun todos(): List<AceiteAviso> = gravados.value.values.toList()

    override suspend fun uidReplicado(aviso: AvisoConsentimento): String? = replicas[aviso]

    override suspend fun marcarReplicado(aviso: AvisoConsentimento, uid: String) {
        replicas[aviso] = uid
    }

    private fun Map<AvisoConsentimento, AceiteAviso>.vigente(
        aviso: AvisoConsentimento,
    ): AceiteAviso? = this[aviso]?.takeIf { it.versaoTexto == aviso.versao }
}

class FakeAceiteFirestoreSync(
    var sucesso: Boolean = true,
) : AceiteFirestoreSync {
    val replicados = mutableListOf<Pair<String, AceiteAviso>>()

    override suspend fun replicar(uid: String, aceite: AceiteAviso): Boolean {
        replicados += uid to aceite
        return sucesso
    }
}

/** AuthRepository mínimo: só `currentUser` é usado pelo registro de ciência. */
class FakeAuthRepositoryConsent(
    usuario: AuthUser? = null,
) : AuthRepository {
    private val estado = MutableStateFlow(usuario)
    override val currentUser: Flow<AuthUser?> = estado

    fun entrar(usuario: AuthUser?) {
        estado.value = usuario
    }

    override suspend fun linkWithGoogle(idToken: String): Result<AuthUser> = naoUsado()
    override suspend fun signInWithEmail(email: String, password: String): Result<AuthUser> =
        naoUsado()
    override suspend fun signUpWithEmail(email: String, password: String): Result<AuthUser> =
        naoUsado()
    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = naoUsado()
    override suspend fun updatePassword(currentPassword: String, newPassword: String): Result<Unit> = naoUsado()
    override suspend fun signOut() = Unit
    override suspend fun temProvedorSenha(): Boolean = false
    override suspend fun reautenticarComSenha(senha: String): Result<Unit> = naoUsado()
    override suspend fun excluirConta(): Result<Unit> = naoUsado()

    private fun <T> naoUsado(): T =
        throw UnsupportedOperationException("não usado no registro de ciência")
}

/**
 * [RegistrarConfirmacaoPrazoUC] apoiado em fila e API de teste, para quem só
 * precisa satisfazer a dependência. [api] e [fila] ficam acessíveis para o
 * teste que quiser conferir o que foi registrado.
 */
class LogConfirmacaoDeTeste(
    val fila: FakeRegistroConsentPendenteDao = FakeRegistroConsentPendenteDao(),
    val api: FakeConsentimentoDataSource = FakeConsentimentoDataSource(),
    val agendador: FakeAgendadorRegistroConsent = FakeAgendadorRegistroConsent(),
) {
    val repositorio = RegistroConsentRepository(
        dao = fila,
        api = api,
        appToken = "token-de-teste",
        agendador = agendador,
        uidAtual = { "uid-advogado" },
    )

    val uc = com.obiterjus.domain.usecase.RegistrarConfirmacaoPrazoUC(
        registroConsent = repositorio,
        popupHash = "hash-do-popup",
        appVersao = "1.2.0",
    )

    suspend fun drenar(): ResultadoDrenagem = repositorio.drenar()
}

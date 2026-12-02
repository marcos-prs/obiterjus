package com.obiterjus.presentation.consent

import com.obiterjus.core.consent.AvisoConsentimento
import com.obiterjus.core.consent.HashTexto
import com.obiterjus.core.consent.VersoesJuridicas
import com.obiterjus.data.consent.FakeAceiteFirestoreSync
import com.obiterjus.data.consent.FakeAceiteRepository
import com.obiterjus.data.consent.FakeAgendadorRegistroConsent
import com.obiterjus.data.consent.FakeAuthRepositoryConsent
import com.obiterjus.data.consent.FakeConsentimentoDataSource
import com.obiterjus.data.consent.FakeRegistroConsentPendenteDao
import com.obiterjus.data.consent.RegistroConsentRepository
import com.obiterjus.data.consent.local.RegistroConsentPendenteEntity
import com.obiterjus.domain.model.AceiteAviso
import com.obiterjus.domain.model.AuthUser
import com.obiterjus.domain.model.DecisaoAviso
import com.obiterjus.domain.usecase.RegistrarAceiteUC
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * O portão é a primeira camada da prova de ciência: ele tem de bloquear de
 * fato, registrar as duas decisões possíveis e — no caso da recusa — **não**
 * habilitar a ferramenta. Os três testes abaixo cobrem exatamente isso.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PortaoAceiteViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val clock = Clock.fixed(Instant.parse("2026-12-02T14:03:11Z"), ZoneOffset.UTC)

    private val aceites = FakeAceiteRepository()
    private val firestore = FakeAceiteFirestoreSync()
    private val dao = FakeRegistroConsentPendenteDao()
    private val api = FakeConsentimentoDataSource()
    private val agendador = FakeAgendadorRegistroConsent()
    private val auth = FakeAuthRepositoryConsent(
        AuthUser(uid = "uid-advogado", email = "a@b.com", isAnonymous = false),
    )

    private val textoDaTela = """
        Confira antes de confirmar

        O prazo exibido é uma sugestão calculada automaticamente pela ferramenta.
    """.trimIndent()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `portao bloqueia no primeiro acesso e registra o aceite nas tres pontas`() = runTest {
        val modelo = criarModelo()

        // Antes de qualquer decisão: nem liberado, nem recusado.
        advanceUntilIdle()
        assertEquals(EstadoPortao.Bloqueando, modelo.estado.value)

        modelo.aoConcordar()
        advanceUntilIdle()

        assertEquals(EstadoPortao.Liberado, modelo.estado.value)

        // Ponta 1 — DataStore (a que governa a interface).
        val local = aceites.ler(AvisoConsentimento.PORTAO_GERAL)
        assertNotNull(local)
        assertEquals("portao.geral", local!!.chave)
        assertEquals(DecisaoAviso.CONCORDO, local.decisao)
        assertEquals(AvisoConsentimento.PORTAO_GERAL.versao, local.versaoTexto)
        assertEquals(VersoesJuridicas.TERMOS, local.versaoTermos)
        assertEquals(AceiteAviso.ORIGEM_PORTAO, local.origem)
        // O hash é do texto exibido, normalizado — é ele que permite
        // reconstruir o que a pessoa leu.
        assertEquals(HashTexto.sha256(textoDaTela), local.hashTexto)

        // Ponta 2 — Firestore, em users/{uid}/aceites/{chave}.
        assertEquals(1, firestore.replicados.size)
        assertEquals("uid-advogado", firestore.replicados.single().first)

        // Ponta 3 — API, pela fila (o POST não bloqueia o usuário).
        val naFila = dao.tudo().single()
        assertEquals(RegistroConsentPendenteEntity.TIPO_ACEITE, naFila.tipo)
        assertTrue(agendador.vezes >= 1)
    }

    @Test
    fun `recusa nao habilita a ferramenta e fica registrada`() = runTest {
        val modelo = criarModelo()
        advanceUntilIdle()

        modelo.aoDiscordar()
        advanceUntilIdle()

        // O ponto do teste: discordar não libera nada.
        assertEquals(EstadoPortao.Recusado, modelo.estado.value)
        assertFalse(modelo.estado.value == EstadoPortao.Liberado)

        val local = aceites.ler(AvisoConsentimento.PORTAO_GERAL)
        assertEquals(DecisaoAviso.DISCORDO, local?.decisao)

        // A recusa é o que prova que o app não foi habilitado, então ela vai
        // para as réplicas igual ao aceite.
        assertEquals("discordo", firestore.replicados.single().second.decisao.codigo)
        assertEquals(1, dao.tudo().size)

        // "Rever o aviso" volta a bloquear, sem liberar por tabela.
        modelo.aoRever()
        assertEquals(EstadoPortao.Bloqueando, modelo.estado.value)
    }

    @Test
    fun `decisao de versao anterior volta a bloquear`() = runTest {
        val aviso = AvisoConsentimento.PORTAO_GERAL
        val antigos = FakeAceiteRepository()
        antigos.gravar(
            AceiteAviso(
                chave = aviso.chave,
                versaoTexto = aviso.versao - 1,
                versaoTermos = "1.0",
                hashTexto = "hash-de-outro-texto",
                aceitoEm = Instant.parse("2026-01-01T00:00:00Z"),
                uid = "uid-advogado",
                origem = AceiteAviso.ORIGEM_PORTAO,
                decisao = DecisaoAviso.CONCORDO,
            ),
        )

        val modelo = criarModelo(aceiteRepository = antigos)
        advanceUntilIdle()

        assertEquals(EstadoPortao.Bloqueando, modelo.estado.value)
    }

    private fun criarModelo(
        aceiteRepository: FakeAceiteRepository = aceites,
    ): PortaoAceiteViewModel {
        val registroConsent = RegistroConsentRepository(
            dao = dao,
            api = api,
            appToken = "token-de-teste",
            agendador = agendador,
            uidAtual = { "uid-advogado" },
            clock = clock,
        )
        return PortaoAceiteViewModel(
            aceiteRepository = aceiteRepository,
            registrarAceite = RegistrarAceiteUC(
                aceiteRepository = aceiteRepository,
                firestoreSync = firestore,
                registroConsent = registroConsent,
                authRepository = auth,
                appVersao = "1.2.0",
                clock = clock,
            ),
            textoExibido = { textoDaTela },
        )
    }
}

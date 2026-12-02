package com.obiterjus.data.consent

import com.obiterjus.core.consent.VersoesCalculoFixtures
import com.obiterjus.data.consent.local.RegistroConsentPendenteEntity
import com.obiterjus.domain.usecase.RegistrarConfirmacaoPrazoUC
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * O clique em "Confirmar prazo" não pode falhar por causa da rede, e o
 * registro dele não pode se perder. Estes testes cobrem as duas metades:
 * enfileirar sempre funciona, e o que ficou na fila é reenviado.
 */
class RegistroConsentRepositoryTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-02T14:05:00Z"), ZoneOffset.UTC)

    @Test
    fun `confirmacao e enfileirada e reenviada depois da falha de rede`() = runTest {
        val dao = FakeRegistroConsentPendenteDao()
        // Primeira tentativa de envio estoura; é o cenário de rede fora.
        val api = FakeConsentimentoDataSource(falhasRestantes = 1)
        val agendador = FakeAgendadorRegistroConsent()
        val repositorio = RegistroConsentRepository(
            dao = dao,
            api = api,
            appToken = "token-de-teste",
            agendador = agendador,
            uidAtual = { "uid-advogado" },
            clock = clock,
        )
        val registrar = RegistrarConfirmacaoPrazoUC(
            registroConsent = repositorio,
            popupHash = "hash-do-popup",
            appVersao = "1.2.0",
            popupVersao = 1,
            clock = clock,
        )

        registrar(
            publicacao = publicacao(),
            prazo = VersoesCalculoFixtures.prazoCalculado(),
            uid = "uid-advogado",
        )

        // O clique já valeu: está na fila, e o worker foi acordado.
        assertEquals(1, dao.total())
        assertEquals(
            RegistroConsentPendenteEntity.TIPO_CONFIRMACAO,
            dao.tudo().single().tipo,
        )
        assertEquals(1, agendador.vezes)

        // Primeira drenagem falha; o registro NÃO é descartado.
        assertEquals(ResultadoDrenagem.Incompleta, repositorio.drenar())
        assertEquals(1, dao.total())
        assertEquals(1, dao.tudo().single().tentativas)
        assertTrue(api.confirmacoes.isEmpty())

        // Segunda drenagem passa e a fila esvazia.
        assertEquals(ResultadoDrenagem.Completa, repositorio.drenar())
        assertEquals(0, dao.total())

        val enviado = api.confirmacoes.single()
        assertEquals("uid-advogado", enviado.usuarioId)
        assertEquals("2026-12-02T14:05:00Z", enviado.confirmadoEm)
        assertEquals(1, enviado.popupVersao)
        assertEquals("hash-do-popup", enviado.popupHash)
        // O número do processo vai no corpo só para o servidor gerar o HMAC.
        assertEquals("0000000-00.0000.0.00.0000", enviado.numeroProcesso)
        assertEquals("2026-11-28", enviado.dataDisponibilizacao)
        assertEquals(15, enviado.prazoDias)
        assertEquals("dias_uteis", enviado.prazoUnidade)
        assertEquals("2026-12-19", enviado.dataVencimento)
        // Versões do cálculo, vindas da resposta de /calcular-prazo.
        assertEquals("entrada-abc", enviado.inputHash)
        assertEquals("cpc-2026.11", enviado.rulesetVersion)
        assertEquals(3, enviado.calendarVersion)
        assertEquals("token-de-teste", api.tokensRecebidos.single())
    }

    @Test
    fun `prazo cadastrado a mao vai com as versoes nulas`() = runTest {
        val dao = FakeRegistroConsentPendenteDao()
        val api = FakeConsentimentoDataSource()
        val repositorio = RegistroConsentRepository(
            dao = dao,
            api = api,
            appToken = "token-de-teste",
            agendador = FakeAgendadorRegistroConsent(),
            uidAtual = { "uid-advogado" },
            clock = clock,
        )
        val registrar = RegistrarConfirmacaoPrazoUC(
            registroConsent = repositorio,
            popupHash = "hash-do-popup",
            appVersao = "1.2.0",
            clock = clock,
        )

        registrar(
            publicacao = publicacao(),
            prazo = VersoesCalculoFixtures.prazoManual(),
            uid = "uid-advogado",
        )
        repositorio.drenar()

        val enviado = api.confirmacoes.single()
        assertNull(enviado.inputHash)
        assertNull(enviado.rulesetVersion)
        assertNull(enviado.calendarVersion)
    }

    @Test
    fun `clique sem conta fica na fila ate a conta existir`() = runTest {
        val dao = FakeRegistroConsentPendenteDao()
        val api = FakeConsentimentoDataSource()
        var uid: String? = null
        val repositorio = RegistroConsentRepository(
            dao = dao,
            api = api,
            appToken = "token-de-teste",
            agendador = FakeAgendadorRegistroConsent(),
            uidAtual = { uid },
            clock = clock,
        )
        val registrar = RegistrarConfirmacaoPrazoUC(
            registroConsent = repositorio,
            popupHash = "hash-do-popup",
            appVersao = "1.2.0",
            clock = clock,
        )

        registrar(publicacao = publicacao(), prazo = VersoesCalculoFixtures.prazoCalculado())

        // Sem conta não se inventa identificador — e não se descarta registro.
        assertEquals(ResultadoDrenagem.Incompleta, repositorio.drenar())
        assertEquals(1, dao.total())
        assertTrue(api.confirmacoes.isEmpty())
        // Não é falha de envio, então nem conta tentativa.
        assertEquals(0, dao.tudo().single().tentativas)

        uid = "uid-que-chegou-depois"
        assertEquals(ResultadoDrenagem.Completa, repositorio.drenar())
        assertEquals("uid-que-chegou-depois", api.confirmacoes.single().usuarioId)
    }

    @Test
    fun `build sem token mantem a fila intacta`() = runTest {
        val dao = FakeRegistroConsentPendenteDao()
        val api = FakeConsentimentoDataSource()
        val repositorio = RegistroConsentRepository(
            dao = dao,
            api = api,
            appToken = "",
            agendador = FakeAgendadorRegistroConsent(),
            uidAtual = { "uid-advogado" },
            clock = clock,
        )
        val registrar = RegistrarConfirmacaoPrazoUC(
            registroConsent = repositorio,
            popupHash = "hash-do-popup",
            appVersao = "1.2.0",
            clock = clock,
        )

        registrar(publicacao = publicacao(), prazo = VersoesCalculoFixtures.prazoCalculado())

        assertEquals(ResultadoDrenagem.Incompleta, repositorio.drenar())
        assertEquals(1, dao.total())
        assertTrue(api.confirmacoes.isEmpty())
    }

    private fun publicacao() = VersoesCalculoFixtures.publicacao()
}

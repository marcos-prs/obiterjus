package com.obiterjus.core.consent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guarda das chaves e versões do consent-wall.
 *
 * O teste de hash do texto exibido vive em [HashTextoTest]; aqui o que se fixa
 * é o contrato que vai no registro e na API — chave e versão. Trocar qualquer
 * um dos dois é mudar o que "aceitou a v1" significa, e tem de ser deliberado.
 */
class AvisoConsentimentoTest {

    @Test
    fun `chaves e versoes do portao e do popup de prazo estao fixadas`() {
        assertEquals("portao.geral", AvisoConsentimento.PORTAO_GERAL.chave)
        assertEquals(1, AvisoConsentimento.PORTAO_GERAL.versao)

        assertEquals("acao.prazo.confirmar", AvisoConsentimento.PRAZO_CONFIRMAR.chave)
        assertEquals(1, AvisoConsentimento.PRAZO_CONFIRMAR.versao)
    }

    @Test
    fun `nao ha chave repetida`() {
        val chaves = AvisoConsentimento.entries.map { it.chave }
        assertEquals(chaves.size, chaves.distinct().size)
    }

    @Test
    fun `toda chave e resolvivel`() {
        AvisoConsentimento.entries.forEach { aviso ->
            assertEquals(aviso, AvisoConsentimento.porChave(aviso.chave))
        }
    }

    @Test
    fun `versao de texto comeca em um`() {
        assertTrue(AvisoConsentimento.entries.all { it.versao >= 1 })
    }

    @Test
    fun `versao dos termos acompanha os documentos juridicos`() {
        // Atualizar junto com docs/juridico/. O registro do aceite guarda esta
        // string, e é ela que diz com qual texto a pessoa concordou.
        assertEquals("1.1", VersoesJuridicas.TERMOS)
        assertEquals("1.2", VersoesJuridicas.POLITICA)
    }
}

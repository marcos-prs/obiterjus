package com.obiterjus.core.consent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * O hash é o que permite reconstruir o texto que a pessoa leu. Se a
 * normalização não for estável, o registro do aceite deixa de provar isso —
 * daí estes testes serem sobre a normalização, não sobre o SHA-256.
 */
class HashTextoTest {

    @Test
    fun `formatacao do arquivo nao muda o hash`() {
        val doXml = "Primeiro parágrafo.\n\nSegundo parágrafo."
        val doMarkdown = "  Primeiro   parágrafo.  \n\n\n   Segundo parágrafo.\n"

        assertEquals(HashTexto.sha256(doXml), HashTexto.sha256(doMarkdown))
    }

    @Test
    fun `mudanca de uma palavra muda o hash`() {
        val original = "O prazo exibido é uma sugestão."
        val alterado = "O prazo exibido é uma garantia."

        assertNotEquals(HashTexto.sha256(original), HashTexto.sha256(alterado))
    }

    @Test
    fun `hash e hexadecimal minusculo de 64 caracteres`() {
        val hash = HashTexto.sha256("qualquer texto")

        assertEquals(64, hash.length)
        assertEquals(hash, hash.lowercase())
        assertEquals(true, hash.all { it in "0123456789abcdef" })
    }

    @Test
    fun `normalizar colapsa espacos e descarta linhas vazias`() {
        assertEquals(
            "uma linha\noutra linha",
            HashTexto.normalizar("  uma    linha  \n\n\n  outra linha  \n"),
        )
    }
}

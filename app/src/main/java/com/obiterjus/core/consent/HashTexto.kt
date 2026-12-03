package com.obiterjus.core.consent

import java.security.MessageDigest

/**
 * SHA-256 do texto exibido, normalizado.
 *
 * A normalização existe porque o mesmo texto chega com quebras de linha
 * diferentes conforme a origem (XML indentado, heredoc, cópia do Markdown) e o
 * hash tem de ser do *conteúdo lido*, não da formatação do arquivo. Regra
 * única e documentada: cada linha é aparada, espaços internos colapsam em um,
 * linhas vazias caem e o resultado é unido por `\n`.
 */
object HashTexto {

    fun normalizar(texto: String): String =
        texto.lineSequence()
            .map { linha -> linha.trim().replace(ESPACOS, " ") }
            .filter { it.isNotEmpty() }
            .joinToString("\n")

    /** SHA-256 em hexadecimal minúsculo do [texto] já normalizado por [normalizar]. */
    fun sha256(texto: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(normalizar(texto).toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { byte -> "%02x".format(byte) }
    }

    private val ESPACOS = Regex("[ \t\u00a0]+")
}

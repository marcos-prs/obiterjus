package com.obiterjus.domain.model

import java.time.Instant

/**
 * Registro de ciência de um aviso, no formato fixado pelo
 * `docs/juridico/consent-wall.md`, seção 2.
 *
 * [decisao] é o acréscimo da v1.2 do consent-wall: o portão passou a admitir
 * recusa, e é a recusa gravada que prova que a ferramenta não foi habilitada.
 * Sem ela, "não há aceite" e "nunca abriu o app" ficam indistinguíveis.
 */
data class AceiteAviso(
    val chave: String,
    val versaoTexto: Int,
    val versaoTermos: String,
    val hashTexto: String,
    val aceitoEm: Instant,
    val uid: String,
    val origem: String,
    val decisao: DecisaoAviso,
) {
    companion object {
        const val ORIGEM_PORTAO = "portao"
        const val ORIGEM_PRIMEIRA_VISITA = "primeira_visita"
        const val ORIGEM_ACAO = "acao"
    }
}

enum class DecisaoAviso(val codigo: String) {
    CONCORDO("concordo"),
    DISCORDO("discordo"),
    ;

    companion object {
        fun porCodigo(codigo: String?): DecisaoAviso? = entries.firstOrNull { it.codigo == codigo }
    }
}

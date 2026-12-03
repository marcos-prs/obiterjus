package com.obiterjus.core.consent

import androidx.annotation.StringRes
import com.obiterjus.R

/**
 * Catálogo dos avisos que registram ciência, conforme
 * `docs/juridico/consent-wall.md`.
 *
 * A chave é estável e a versão é desta chave, não do aplicativo: o texto do
 * popup de prazo pode mudar sem forçar reaceite do portão. Os textos vivem em
 * `res/values/strings.xml` (item 7.7 do consent-wall) para que o hash do que
 * a pessoa leu seja reconstituível a partir do APK daquela versão.
 *
 * **Incrementar [versao] junto com o texto é obrigatório.** O teste
 * `AvisoConsentimentoTest` fixa o hash de cada versão e falha se o texto mudar
 * sem a versão mudar — sem isso, "aceitou a v1" deixa de provar o que foi
 * lido.
 */
enum class AvisoConsentimento(
    val chave: String,
    val versao: Int,
    @StringRes val tituloRes: Int,
    @StringRes val textoRes: Int,
) {
    /**
     * Portão bloqueante do primeiro acesso (nível A). Discordar não habilita a
     * ferramenta — é a recusa, gravada como tal, que prova isso.
     */
    PORTAO_GERAL(
        chave = "portao.geral",
        versao = 1,
        tituloRes = R.string.portao_geral_titulo,
        textoRes = R.string.portao_geral_texto,
    ),

    /**
     * Popup de confirmação de cada prazo. É ele que liga um prazo específico à
     * conferência pessoal do usuário; o clique vai para o log de confirmações.
     */
    PRAZO_CONFIRMAR(
        chave = "acao.prazo.confirmar",
        versao = 1,
        tituloRes = R.string.prazo_confirmar_aviso_titulo,
        textoRes = R.string.prazo_confirmar_aviso_texto,
    ),
    ;

    companion object {
        fun porChave(chave: String): AvisoConsentimento? = entries.firstOrNull { it.chave == chave }
    }
}

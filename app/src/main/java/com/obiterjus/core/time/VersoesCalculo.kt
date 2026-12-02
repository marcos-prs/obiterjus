package com.obiterjus.core.time

/**
 * O que a API CalendárioForense informa sobre *como* chegou àquela data.
 *
 * Não muda nada no prazo exibido — existe para o log de confirmação. O
 * registro de que o advogado conferiu pessoalmente só tem valor se disser
 * também o que o motor havia dito naquele momento: qual tabela de prazos
 * (`ruleset_version`), qual calendário (`calendar_version`) e qual entrada
 * (`input_hash`).
 *
 * Todos os campos são nulos quando a API não os informa, e o conjunto inteiro
 * é nulo quando o prazo não passou pela API (cadastro manual).
 */
data class VersoesCalculo(
    val inputHash: String? = null,
    val rulesetVersion: String? = null,
    val calendarVersion: Int? = null,
) {
    val vazio: Boolean
        get() = inputHash == null && rulesetVersion == null && calendarVersion == null

    companion object {
        fun ouNulo(
            inputHash: String?,
            rulesetVersion: String?,
            calendarVersion: Int?,
        ): VersoesCalculo? =
            VersoesCalculo(inputHash, rulesetVersion, calendarVersion).takeIf { !it.vazio }
    }
}

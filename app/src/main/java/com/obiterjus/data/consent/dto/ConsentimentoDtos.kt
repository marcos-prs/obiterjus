package com.obiterjus.data.consent.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Corpo de `POST /v1/aceites` — contrato fechado com a API CalendárioForense.
 *
 * Guarda: enquanto a conta estiver ativa e por mais 5 anos depois do
 * encerramento ou do último uso. O expurgo é do servidor.
 */
@Serializable
data class AceiteRequestDto(
    @SerialName("usuario_id") val usuarioId: String,
    val chave: String,
    @SerialName("versao_texto") val versaoTexto: Int,
    @SerialName("versao_termos") val versaoTermos: String,
    @SerialName("hash_texto") val hashTexto: String,
    val decisao: String,
    val origem: String,
    @SerialName("aceito_em") val aceitoEm: String,
    @SerialName("app_versao") val appVersao: String,
)

@Serializable
data class AceiteResponseDto(
    val registrado: Boolean = false,
    val id: Long? = null,
)

/**
 * Corpo de `POST /v1/confirmacoes` — o clique em "Confirmar prazo".
 *
 * [numeroProcesso] vai no corpo **apenas** para o servidor gerar o HMAC com
 * chave secreta. A API não grava o número e não o registra em log; o app, por
 * sua vez, não guarda o HMAC devolvido — guardar o hash no lugar do número
 * criaria no aparelho um identificador que ninguém pediu e que não serve para
 * nada aqui.
 *
 * [inputHash], [rulesetVersion] e [calendarVersion] vêm da resposta de
 * `/calcular-prazo`. Nulos quando o prazo foi cadastrado à mão e não passou
 * pela API — é o que distingue, no log, o prazo que o motor calculou do que o
 * advogado declarou.
 */
@Serializable
data class ConfirmacaoRequestDto(
    @SerialName("usuario_id") val usuarioId: String,
    @SerialName("confirmado_em") val confirmadoEm: String,
    @SerialName("popup_versao") val popupVersao: Int,
    @SerialName("popup_hash") val popupHash: String,
    @SerialName("versao_termos") val versaoTermos: String,
    @SerialName("numero_processo") val numeroProcesso: String?,
    @SerialName("data_disponibilizacao") val dataDisponibilizacao: String?,
    @SerialName("prazo_dias") val prazoDias: Int?,
    @SerialName("prazo_unidade") val prazoUnidade: String?,
    @SerialName("data_vencimento") val dataVencimento: String?,
    @SerialName("input_hash") val inputHash: String?,
    @SerialName("ruleset_version") val rulesetVersion: String?,
    @SerialName("calendar_version") val calendarVersion: Int?,
    @SerialName("app_versao") val appVersao: String,
)

@Serializable
data class ConfirmacaoResponseDto(
    val registrado: Boolean = false,
    // Lido e descartado de propósito: ver a nota em [ConfirmacaoRequestDto].
    @SerialName("processo_hmac") val processoHmac: String? = null,
)

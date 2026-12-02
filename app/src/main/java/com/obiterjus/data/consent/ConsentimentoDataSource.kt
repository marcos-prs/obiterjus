package com.obiterjus.data.consent

import com.obiterjus.data.consent.dto.AceiteRequestDto
import com.obiterjus.data.consent.dto.AceiteResponseDto
import com.obiterjus.data.consent.dto.ConfirmacaoRequestDto
import com.obiterjus.data.consent.dto.ConfirmacaoResponseDto
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * Registro de ciência na API CalendárioForense — a mesma que calcula o prazo,
 * porque é dela que saem `input_hash`, `ruleset_version` e `calendar_version`,
 * e é lá que o motor e o registro do que ele disse ficam no mesmo lugar.
 *
 * O cabeçalho `X-App-Token` é segredo compartilhado que identifica o app, não
 * o usuário: vai dentro do APK e é extraível. Serve para cortar abuso casual
 * do endpoint, não como autenticação.
 */
interface ConsentimentoDataSource {

    @POST("v1/aceites")
    suspend fun registrarAceite(
        @Header("X-App-Token") token: String,
        @Body pedido: AceiteRequestDto,
    ): AceiteResponseDto

    @POST("v1/confirmacoes")
    suspend fun registrarConfirmacao(
        @Header("X-App-Token") token: String,
        @Body pedido: ConfirmacaoRequestDto,
    ): ConfirmacaoResponseDto
}

package com.obiterjus.core.consent

import com.obiterjus.core.time.VersoesCalculo
import com.obiterjus.domain.model.ConfiancaCalculo
import com.obiterjus.domain.model.ConfiancaMatch
import com.obiterjus.domain.model.Publicacao
import com.obiterjus.domain.model.PublicacaoPrazo
import java.time.Instant
import java.time.LocalDate

/**
 * Fixtures do log de confirmação de prazo.
 *
 * A distinção entre [prazoCalculado] e [prazoManual] é o que os testes
 * precisam fixar: o primeiro passou pela API e leva o rastro do cálculo, o
 * segundo foi declarado pelo advogado e vai com as versões nulas.
 */
object VersoesCalculoFixtures {

    fun prazoCalculado() = PublicacaoPrazo(
        quantidade = 15,
        unidade = "dias",
        diasUteis = true,
        textoOriginal = "prazo de 15 dias",
        dataLimiteEstimada = LocalDate.of(2026, 12, 19),
        confiancaCalculo = ConfiancaCalculo.CONFIAVEL,
        versoes = VersoesCalculo(
            inputHash = "entrada-abc",
            rulesetVersion = "cpc-2026.11",
            calendarVersion = 3,
        ),
    )

    fun prazoManual() = PublicacaoPrazo(
        quantidade = 15,
        unidade = "dias",
        diasUteis = true,
        textoOriginal = "prazo informado pelo usuário",
        dataLimiteEstimada = LocalDate.of(2026, 12, 19),
        confiancaCalculo = ConfiancaCalculo.INCERTO,
        versoes = null,
    )

    fun publicacao(
        numeroProcesso: String? = "0000000-00.0000.0.00.0000",
        dataDisponibilizacao: LocalDate? = LocalDate.of(2026, 11, 28),
        prazo: PublicacaoPrazo? = null,
    ) = Publicacao(
        id = 1L,
        hash = "hash-pub",
        numeroProcesso = numeroProcesso,
        participantes = emptyList(),
        prazo = prazo,
        dataDisponibilizacao = dataDisponibilizacao,
        tribunal = "TJSP",
        tipoComunicacao = "Intimação",
        nomeOrgao = "1ª Vara Cível",
        textoLimpo = "Fica a parte intimada, no prazo de 15 dias.",
        isSigiloso = false,
        fonte = "DJEN",
        capturadoEm = Instant.parse("2026-11-28T08:00:00Z"),
        atualizadoEm = Instant.parse("2026-11-28T08:00:00Z"),
        confiancaMatch = ConfiancaMatch.ALTA,
    )
}

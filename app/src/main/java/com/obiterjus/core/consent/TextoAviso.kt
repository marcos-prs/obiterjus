package com.obiterjus.core.consent

import android.content.Context

/**
 * Monta o texto de um aviso **exatamente como ele é exibido** — título e
 * corpo, na ordem em que a pessoa lê — e é essa composição que vai para o
 * hash.
 *
 * Existe para que haja um lugar só onde isso é decidido: se a tela compusesse
 * o texto de um jeito e o registro de outro, o hash deixaria de descrever o
 * que foi lido, e é o hash que sustenta a prova.
 *
 * Partes variáveis (a data do prazo, o estado da confiança) ficam de fora de
 * propósito: elas mudam a cada prazo, e o que o registro precisa fixar é o
 * aviso, não o dado.
 */
object TextoAviso {

    fun completo(context: Context, aviso: AvisoConsentimento): String =
        completo(
            titulo = context.getString(aviso.tituloRes),
            corpo = context.getString(aviso.textoRes),
        )

    fun completo(titulo: String, corpo: String): String = "$titulo\n\n$corpo"

    fun hash(context: Context, aviso: AvisoConsentimento): String =
        HashTexto.sha256(completo(context, aviso))
}

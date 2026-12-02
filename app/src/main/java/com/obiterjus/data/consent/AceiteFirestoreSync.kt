package com.obiterjus.data.consent

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.obiterjus.domain.model.AceiteAviso
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Replica o aceite em `users/{uid}/aceites/{chave}`.
 *
 * **Independente da preferência de sincronização em nuvem**, de propósito: este
 * registro é prova do dever de informação, não dado de acervo (consent-wall,
 * seção 2). Quem não ligou a cópia do acervo também tem o aceite replicado.
 *
 * O write é persistido localmente pelo SDK e reenviado por ele até o servidor
 * aceitar, então a falha aqui é de diagnóstico — não se perde registro por
 * causa dela.
 */
interface AceiteFirestoreSync {
    suspend fun replicar(uid: String, aceite: AceiteAviso): Boolean
}

class FirestoreAceiteSync(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : AceiteFirestoreSync {

    override suspend fun replicar(uid: String, aceite: AceiteAviso): Boolean = try {
        firestore.collection(COLECAO_USUARIOS)
            .document(uid)
            .collection(COLECAO_ACEITES)
            .document(aceite.chave)
            .set(
                mapOf(
                    "chave" to aceite.chave,
                    "versaoTexto" to aceite.versaoTexto,
                    "versaoTermos" to aceite.versaoTermos,
                    "hashTexto" to aceite.hashTexto,
                    "aceitoEm" to aceite.aceitoEm.toEpochMilli(),
                    "origem" to aceite.origem,
                    "decisao" to aceite.decisao.codigo,
                ),
            )
            .await()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Réplica do aceite ${aceite.chave} não confirmada pelo servidor", e)
        false
    }

    private companion object {
        const val TAG = "AceiteFirestore"
        const val COLECAO_USUARIOS = "users"
        const val COLECAO_ACEITES = "aceites"
    }
}

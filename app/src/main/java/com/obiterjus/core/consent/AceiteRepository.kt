package com.obiterjus.core.consent

import com.obiterjus.domain.model.AceiteAviso
import kotlinx.coroutines.flow.Flow

/**
 * Dono do estado local do aceite — é ele que governa a interface.
 *
 * O DataStore é a ponta que decide se o portão bloqueia: funciona offline e não
 * depende de rede nem de conta. O Firestore e a API são réplicas para prova, e
 * a falha delas nunca pode habilitar nem desabilitar a ferramenta.
 */
interface AceiteRepository {

    /** Aceite vigente para [aviso], ou null se nunca houve decisão nesta versão. */
    fun observar(aviso: AvisoConsentimento): Flow<AceiteAviso?>

    suspend fun ler(aviso: AvisoConsentimento): AceiteAviso?

    suspend fun gravar(aceite: AceiteAviso)

    /** Apaga a decisão de [aviso] — usado pelo "rever avisos" do Perfil. */
    suspend fun apagar(aviso: AvisoConsentimento)

    suspend fun todos(): List<AceiteAviso>

    /**
     * Conta para a qual a decisão de [aviso] já foi replicada (Firestore e
     * fila da API), ou null.
     *
     * Existe porque o portão funciona sem conta — o app não tem gate de login
     * de propósito. Sessão sem conta grava o aceite só aqui; quando a conta
     * aparece, a réplica acontece e esta marca evita repeti-la a cada abertura.
     */
    suspend fun uidReplicado(aviso: AvisoConsentimento): String?

    suspend fun marcarReplicado(aviso: AvisoConsentimento, uid: String)
}

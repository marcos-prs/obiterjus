package com.obiterjus.data.consent.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.obiterjus.data.consent.AgendadorRegistroConsent
import com.obiterjus.data.consent.RegistroConsentRepository
import com.obiterjus.data.consent.ResultadoDrenagem
import java.util.concurrent.TimeUnit
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Drena a fila de registros de ciência (aceites e confirmações de prazo).
 *
 * É o que garante o reenvio: enquanto houver registro pendente o worker pede
 * nova tentativa com backoff, e o WorkManager o retoma depois de reboot. O
 * clique do advogado já valeu no aparelho antes de este worker existir.
 */
class RegistroConsentWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams), KoinComponent {

    private val repositorio: RegistroConsentRepository by inject()

    override suspend fun doWork(): Result = when (repositorio.drenar()) {
        ResultadoDrenagem.Completa -> Result.success()
        // Nunca Result.failure(): falha encerra a cadeia e o registro ficaria
        // na fila sem ninguém para drená-la até a próxima abertura do app.
        ResultadoDrenagem.Incompleta -> Result.retry()
    }

    companion object {
        const val NOME_TRABALHO = "registro_consent_drenagem"

        fun agendar(context: Context) {
            val pedido = OneTimeWorkRequestBuilder<RegistroConsentWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()

            // KEEP, não REPLACE: substituir cancelaria uma drenagem em curso.
            // O que entrar na fila durante a execução não se perde — o worker
            // confere o total no fim e devolve retry se restou algo.
            WorkManager.getInstance(context).enqueueUniqueWork(
                NOME_TRABALHO,
                ExistingWorkPolicy.KEEP,
                pedido,
            )
        }
    }
}

class AgendadorRegistroConsentWorkManager(
    private val context: Context,
) : AgendadorRegistroConsent {
    override fun agendarDrenagem() = RegistroConsentWorker.agendar(context)
}

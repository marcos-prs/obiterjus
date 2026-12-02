package com.obiterjus.presentation.consent

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.obiterjus.R
import com.obiterjus.core.consent.AvisoConsentimento

/**
 * Portão de aceite: envolve o aplicativo e só deixa [conteudo] existir depois
 * do aceite.
 *
 * [conteudo] não é composto antes de [EstadoPortao.Liberado] — é a tradução do
 * "o portão de entrada precede a restauração de estado" do consent-wall. Se o
 * conteúdo fosse composto atrás do diálogo, os ViewModels da aplicação
 * nasceriam e começariam a carregar acervo e prazos para quem ainda não
 * aceitou (e, no caso da recusa, para quem não vai aceitar).
 */
@Composable
fun PortaoAceite(
    viewModel: PortaoAceiteViewModel,
    conteudo: @Composable () -> Unit,
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val registrando by viewModel.registrando.collectAsStateWithLifecycle()

    when (estado) {
        EstadoPortao.Liberado -> conteudo()

        EstadoPortao.Verificando -> TelaVerificando()

        EstadoPortao.Bloqueando -> DialogoPortao(
            registrando = registrando,
            aoConcordar = viewModel::aoConcordar,
            aoDiscordar = viewModel::aoDiscordar,
        )

        EstadoPortao.Recusado -> TelaRecusa(
            aoRever = viewModel::aoRever,
        )
    }
}

@Composable
private fun TelaVerificando() {
    Surface(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    }
}

@Composable
private fun DialogoPortao(
    registrando: Boolean,
    aoConcordar: () -> Unit,
    aoDiscordar: () -> Unit,
) {
    val rolagem = rememberScrollState()
    // Fim alcançado também quando o texto cabe na tela sem rolar: exigir
    // rolagem onde não há o que rolar travaria o botão para sempre.
    val chegouAoFim = rolagem.maxValue == 0 || rolagem.value >= rolagem.maxValue - TOLERANCIA_FIM_PX

    Dialog(
        onDismissRequest = { /* bloqueante: só sai por um dos dois botões */ },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(AvisoConsentimento.PORTAO_GERAL.tituloRes),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = stringResource(AvisoConsentimento.PORTAO_GERAL.textoRes),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rolagem),
                )
                if (!chegouAoFim) {
                    Text(
                        text = stringResource(R.string.portao_geral_rolar),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = aoDiscordar,
                        enabled = !registrando,
                    ) {
                        Text(text = stringResource(R.string.portao_geral_discordo))
                    }
                    Button(
                        onClick = aoConcordar,
                        // Rolagem obrigatória até o fim (consent-wall 7.2): o
                        // aceite de um texto que não foi percorrido não prova
                        // informação nenhuma. Discordar nunca é bloqueado.
                        enabled = chegouAoFim && !registrando,
                        modifier = Modifier.padding(start = 8.dp),
                    ) {
                        Text(text = stringResource(R.string.portao_geral_concordo))
                    }
                }
            }
        }
    }
}

@Composable
private fun TelaRecusa(aoRever: () -> Unit) {
    val atividade = LocalActivity.current
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.portao_recusa_titulo),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.portao_recusa_texto),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp),
            )
            Button(
                onClick = aoRever,
                modifier = Modifier.padding(top = 24.dp),
            ) {
                Text(text = stringResource(R.string.portao_recusa_rever))
            }
            TextButton(onClick = { atividade?.finish() }) {
                Text(text = stringResource(R.string.portao_recusa_sair))
            }
        }
    }
}

/**
 * Folga em pixels para considerar a rolagem no fim.
 *
 * Arredondamento de layout e overscroll deixam `value` um ou dois pixels
 * abaixo de `maxValue` mesmo com o texto todo percorrido; sem a folga o botão
 * fica desabilitado com a pessoa já no fim do texto.
 */
private const val TOLERANCIA_FIM_PX = 4

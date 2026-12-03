# Play Console — respostas prontas para o teste fechado

Documento de trabalho: cada seção corresponde a um formulário da Play Console.
O que está escrito aqui pode ser copiado como está. O que depende de decisão sua
está marcado com **▶ VOCÊ**.

Pacote: `com.obiterjus` · minSdk 26 · targetSdk 36

| Envio | versionCode | versionName | O que leva |
| --- | --- | --- | --- |
| 06/11/2026 | 1 | 1.0 | primeiro envio ao teste interno; **sem push** — é anterior a `ff17b62` |
| 13/11/2026 | 2 | 0.0002 | gerado e conferido, **não enviado**: nasceu com o host do push errado |
| 13/11/2026 | 3 | 0.0002 | Fase 1 do push, a chave da Fase 2 e o host `obiterpush.duckdns.org` |
| 21/11/2026 | 4 | 0.0004 | flag do push lido do Firebase, diária ancorada às 7h após falha, retentativa no DJEN; **push ainda inerte**: `register()` falhava antes da inscrição |
| a enviar | 5 | 0.0005 | inscrição no tópico sem `register()` — o push das 7h passa a alcançar o aparelho; ícone novo |

Onde o arquivo cai depende de como foi gerado: `gradlew bundleRelease` escreve em
`app/build/outputs/bundle/release/app-release.aab`; o *Generate Signed App Bundle* do
Android Studio escreve em `app/release/app-release.aab`. Os dois saem assinados pela mesma
chave de upload — conferido no envio de 13/11 comparando o certificado dentro do pacote com
o do keystore (SHA-1 `00:2A:3B:2A:13:F1:31:E9:86:D8:CE:73:A4:07:1E:C4:9E:42:03:0D`).

Não rode build pela linha de comando com o Android Studio compilando o mesmo módulo: em
13/11 isso apagou intermediários no meio do R8 e, na tentativa seguinte, derrubou o daemon.

---

## 1. Ficha da loja (Store listing)

**Nome do app** (até 30 caracteres)

```
UbiJus
```

Alternativa, se quiser palavra-chave no nome (21 caracteres):

```
UbiJus: prazos e DJEN
```

A ficha nasceu como `ObiterJus`, no primeiro envio ao teste interno (06/11/2026). O nome
se troca na ficha principal da loja, no campo **Nome do app**; o pacote `com.obiterjus`
fica, porque a Play não troca `applicationId`.

**Descrição breve** (até 80 caracteres) — 75:

```
Publicações do DJEN, prazos calculados e processos organizados num só lugar.
```

**Descrição completa** (até 4000 caracteres):

```
O UbiJus acompanha as publicações oficiais em nome do advogado, calcula os prazos
e mantém o acervo organizado no próprio aparelho.

MONITORAMENTO DAS PUBLICAÇÕES
Informe sua inscrição na OAB e o aplicativo consulta diariamente o Diário de Justiça
Eletrônico Nacional (DJEN), do Conselho Nacional de Justiça. As publicações novas
chegam por notificação, já vinculadas ao processo correspondente.

PRAZOS CALCULADOS, NÃO ADIVINHADOS
Cada publicação passa por uma leitura que identifica o prazo, a contagem em dias úteis
ou corridos e o termo inicial. O cálculo considera feriados nacionais, feriados locais
e os períodos de suspensão do tribunal. Todo prazo fica como sugestão até você conferir
e confirmar.

AGENDA E CALENDÁRIO
Os prazos confirmados aparecem numa agenda própria e podem ser enviados para o Google
Agenda, se você autorizar.

PROCESSOS E CLIENTES
Os dados de cada processo são completados com a base pública do DataJud (CNJ): classe,
assunto, órgão julgador, data de distribuição. Os clientes ficam cadastrados uma vez e
podem ser vinculados a vários processos.

RASCUNHO DE PEÇAS
A partir do PDF de uma peça recebida, o aplicativo extrai a estrutura do documento e
sugere um rascunho da peça de resposta. O texto gerado é ponto de partida: precisa ser
lido, corrigido e conferido antes de qualquer uso. As citações vêm marcadas para
conferência justamente porque não são verificadas automaticamente.

SEUS DADOS FICAM COM VOCÊ
O acervo é guardado no aparelho, em banco de dados cifrado. A sincronização em nuvem é
opcional e só funciona se você ligar. Não há anúncios, não há rastreamento e o
aplicativo não usa identificador de publicidade.

IMPORTANTE
O UbiJus é ferramenta de apoio. Não é sistema oficial de tribunal, não substitui a
consulta aos autos nem a conferência do prazo pelo advogado responsável. A
responsabilidade profissional continua inteira sua.
```

**Categoria do app**: `Produtividade`

**Recursos gráficos**

| Item | Situação |
| --- | --- |
| Ícone 512×512 | Pronto: `play/graficos/icone-512.png` |
| Gráfico de destaque 1024×500 | Pronto: `play/graficos/destaque-1024x500.png` |
| Capturas de tela de celular (mín. 2, máx. 8) | **▶ VOCÊ** — veja a seção 9 |

**Dados de contato**

- E-mail: `contato@ubijus.com.br`
- Site: `https://ubijus.com.br`
- Telefone: opcional

---

## 2. Segurança dos dados (Data safety)

Levantado do código: as permissões declaradas são apenas `INTERNET` e `POST_NOTIFICATIONS`;
não há SDK de anúncios, de analytics ou de relatório de falhas; tráfego em texto claro está
bloqueado por `network_security_config`; `allowBackup` é `false`.

**O app coleta ou compartilha algum dos tipos de dados exigidos?** → **Sim**

**Todos os dados em trânsito são criptografados?** → **Sim**

**Você oferece um jeito de o usuário pedir a exclusão dos dados?** → **Sim**

URL de exclusão de conta: `https://ubijus.com.br/exclusao-de-conta`

Declarar que a exclusão existe **no aplicativo e por solicitação** — os dois caminhos
existem (Perfil → menu ⋮ → Excluir conta).

### Tipos de dados a declarar

| Tipo | Coletado | Compartilhado | Obrigatório | Finalidades |
| --- | --- | --- | --- | --- |
| Informações pessoais › Nome | Sim | Não | Opcional | Funcionalidade do app; Gerenciamento da conta |
| Informações pessoais › Endereço de e-mail | Sim | Não | Obrigatório | Funcionalidade do app; Gerenciamento da conta |
| Informações pessoais › IDs do usuário | Sim | Não | Obrigatório | Funcionalidade do app; Gerenciamento da conta |
| Informações pessoais › Outras informações | Sim | Não | Obrigatório | Funcionalidade do app |
| Arquivos e documentos › Arquivos e documentos | Sim | Não | Opcional | Funcionalidade do app |
| IDs do dispositivo ou outros IDs | Sim | Não | Obrigatório | Funcionalidade do app |

Observações para preencher cada linha:

- **Outras informações**: número de inscrição na OAB, números de processo e o teor das
  publicações — que contém nomes de partes, advogados e representantes. É o acervo.
- **Arquivos e documentos**: só os PDFs que o usuário manda, deliberadamente, para gerar
  rascunho de peça. Não há varredura de armazenamento.
- **IDs do dispositivo ou outros IDs**: identificador de instalação usado pelo Firebase
  Remote Config. Não é identificador de publicidade — o app não declara `AD_ID`.
- **Coletado, não compartilhado**: os dados saem do aparelho apenas para serviços que
  processam em nome do desenvolvedor (Firebase, API Obiter-Minuta e o provedor de IA que
  ela contrata), o que a Play trata como operador, não como terceiro. O envio ao Google
  Agenda é ação iniciada pelo usuário, também fora da definição de compartilhamento.

**▶ VOCÊ — decida antes de enviar:** se preferir declarar o acervo como *opcional* em vez
de *obrigatório*, a leitura também se sustenta, já que a sincronização em nuvem só funciona
se o usuário ligar. Escolha uma e mantenha coerente com a Política de Privacidade.

---

## 3. Classificação de conteúdo (questionário IARC)

Categoria do questionário: **Utilitário, produtividade, comunicação ou outro**

| Pergunta | Resposta |
| --- | --- |
| Contém violência? | Não |
| Contém conteúdo sexual ou nudez? | Não |
| Contém linguagem imprópria? | Não |
| Contém referência a drogas, álcool ou tabaco? | Não |
| Contém jogos de azar ou simulação de apostas? | Não |
| Permite comunicação entre usuários? | Não |
| Permite compartilhar a localização do usuário? | Não |
| Permite compartilhar conteúdo gerado pelo usuário? | Não |
| Permite compras no app? | Não |
| Contém conteúdo assustador ou perturbador? | Não |

Observação: o aplicativo exibe textos de publicações judiciais, que podem tratar de
matéria criminal ou de família. É conteúdo oficial, factual e dirigido a profissional do
Direito — não é "conteúdo violento" no sentido do questionário.

---

## 4. Público-alvo e conteúdo

- **Faixas etárias**: apenas **18 anos ou mais**
- **O app é direcionado a crianças?** Não
- **Pode atrair crianças involuntariamente?** Não — é ferramenta de trabalho para advogados
- **Política para Famílias**: não se aplica

---

## 5. Acesso ao app (App access)

A revisão precisa ver o app funcionando. Hoje a maior parte das telas abre sem login, mas
monitoramento e geração de minuta não funcionam sem conta.

Resposta: **Todas ou algumas funcionalidades são restritas**

**▶ VOCÊ — crie uma conta de demonstração** (e-mail e senha dedicados, com algum processo e
alguma publicação já carregados) e preencha assim:

```
Nome das instruções: Conta de demonstração

Instruções:
1. Abra o aplicativo e toque na aba Perfil.
2. Toque em Entrar e use as credenciais informadas nos campos de usuário e senha.
3. A aba Publicações traz comunicações de exemplo vinculadas a processos.
4. A aba Prazos mostra os prazos calculados a partir dessas publicações.

Observação: o monitoramento consulta o Diário de Justiça Eletrônico Nacional (DJEN)
do CNJ pela inscrição na OAB cadastrada no perfil. A conta acima já está configurada.
```

---

## 6. Declarações restantes do painel "Políticas"

| Formulário | Resposta |
| --- | --- |
| Anúncios | **Não**, o app não contém anúncios |
| ID de publicidade | **Não usa** (a permissão `AD_ID` não é declarada) |
| App de notícias | Não |
| App de empréstimo pessoal | Não |
| Apps de saúde | Não |
| Recursos financeiros | Não |
| Apps governamentais | Não |
| COVID-19 / rastreamento de contato | Não |
| Conteúdo gerado por IA | **Sim** — o app gera rascunho de peça por IA generativa |
| URL da Política de Privacidade | `https://ubijus.com.br/privacidade` |

Sobre a declaração de IA: a política da Play para apps com IA generativa pede um caminho
para o usuário reportar conteúdo impróprio. Hoje o canal é o e-mail de contato da ficha da
loja; se a revisão pedir algo dentro do app, vale acrescentar um item "Reportar problema"
na tela de resultado da minuta.

---

## 7. Teste fechado

1. **Criar o app**: Todos os apps → Criar app. Idioma padrão `português (Brasil)`,
   tipo `App`, `Gratuito`. Feito no primeiro envio, com o nome `ObiterJus` — que passa
   a `UbiJus` pela ficha da loja (seção 1), não por app novo.
2. **Testes → Teste fechado** → criar uma faixa (a padrão `alpha` serve).
3. **Enviar** o `app-release.aab` — veja no início deste documento onde ele cai.
4. **Lista de testadores**: e-mails de Contas Google, um por testador.
5. **URL de feedback**: `mailto:contato@ubijus.com.br` serve.
6. **Notas da versão**:

```
Primeira versão em teste fechado.

- Monitoramento diário das publicações do DJEN pela inscrição na OAB
- Cálculo de prazos com feriados e suspensões do tribunal
- Agenda de prazos, com envio opcional ao Google Agenda
- Dados do processo completados pela base pública do DataJud
- Cadastro de clientes vinculados a processos
- Rascunho de peça a partir do PDF da peça recebida
- Acervo guardado no aparelho em banco cifrado; sincronização em nuvem opcional
```

**▶ VOCÊ — regra dos 12 testadores:** contas de desenvolvedor pessoais criadas depois de
novembro de 2023 precisam de **12 testadores participando por 14 dias seguidos** no teste
fechado antes de poder pedir acesso à produção. Vale montar a lista com folga.

---

## 8. As páginas jurídicas

As páginas ficam no site do app, `https://ubijus.com.br` — Next.js com exportação
estática, publicado no Cloudflare Pages (projeto `ubijus`) desde 02/12/2026. Antes era o
Firebase Hosting do projeto `obiterjus`, em `obiterjus.web.app`; nem o app nem esta ficha
apontam mais para lá.

Estado em 02/12/2026, conferido no ar:

| Rota | Situação |
| --- | --- |
| `/privacidade` | **No ar** (200) — Política v1.2; é a URL do item 6 |
| `/termos` | **No ar** (200) — Termos v1.1 |
| `/exclusao-de-conta` | **No ar** (200) — atende à Segurança dos dados |
| rota inexistente | 404 — a URL não "funciona" sem entregar a página |

Para republicar depois de mexer em `docs/juridico/`, os passos estão em `web/README.md`.

---

## 9. O que depende de você

| Item | Por quê |
| --- | --- |
| Comarca de eleição de foro (Cláusula 25.7 dos Termos) | É dado seu; não cabe inventar em documento jurídico. O resto da identificação já está resolvido: o controlador, na tabela da Política, é o próprio **UbiJus** — sem razão social, sem CNPJ/CPF e sem endereço — e o titular/Encarregado é Marcos Paulo Rocha de Souza |
| Capturas de tela | Exigem o app rodando com acervo real; telas vazias fazem ficha ruim |
| Conta de demonstração para a revisão | Precisa de e-mail e senha criados por você |
| Criar o app na Play Console e enviar o AAB | Exige sua conta de desenvolvedor |
| Google Cloud: habilitar a Calendar API e configurar a tela de consentimento | Exige o console, com sua conta |
| Registrar no Firebase o SHA-1 da **chave de assinatura do app** da Play | Esse certificado só existe depois do primeiro envio |
| O nome `UbiJus` fora do repositório | Exige os consoles: **Nome do app** na ficha da loja (seção 1); **nome público** do projeto no Firebase (Configurações do projeto → Geral), que assina os e-mails do Firebase Auth, como o de redefinição de senha; e a **Branding** da Google Auth Platform — nome do app, página inicial `https://ubijus.com.br`, política `/privacidade`, termos `/termos` e `ubijus.com.br` nos domínios autorizados. A verificação de marca do OAuth pede o domínio verificado no Search Console |

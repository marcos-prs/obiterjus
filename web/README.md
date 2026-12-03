# Páginas jurídicas do UbiJus

A Google Play exige, fora do aplicativo, uma Política de Privacidade acessível por URL e
um caminho de exclusão de conta. As páginas vivem no **site do app**, não aqui:

```
C:\Users\marcos\Xablau Iniciative\APPS\ObiterJus\site
```

Next.js com `output: 'export'`, publicado no Cloudflare Pages, projeto `ubijus`, em
`https://ubijus.com.br` — desde 02/12/2026. Antes era o Firebase Hosting do projeto
`obiterjus`, em `obiterjus.web.app`; a pasta no disco ficou com o nome antigo.

| Rota | Origem | Situação em 02/12/2026 |
| --- | --- | --- |
| `/privacidade` | gerada de `docs/juridico/politica-de-privacidade.md` | **No ar**, Política v1.2 |
| `/termos` | gerada de `docs/juridico/termos-de-uso.md` | **No ar**, Termos v1.1 |
| `/exclusao-de-conta` | `src/app/exclusao-de-conta/page.tsx`, escrita à mão | **No ar** |

`docs/juridico/consent-wall.md` não vira página: é a especificação dos avisos do app, e
os textos que ele define vivem em `app/src/main/res/values/strings.xml`. Mexer nele não
pede `build.py`; pede conferir que o texto do `strings.xml` diz o mesmo.

## O que esta pasta faz

Só `build.py` e os dados que ele consome. A fonte da verdade dos dois documentos longos é
o markdown em `docs/juridico/`; `build.py` o converte e escreve, dentro do site,
`src/app/<rota>/conteudo.ts` **e** `src/app/<rota>/page.tsx`.

As duas páginas são geradas juntas de propósito: assim nunca existe no site uma `page.tsx`
importando um `conteudo.ts` que o gate de dados impediu de nascer — o que quebraria o
`npm run build`.

## Como publicar

1. Preencher os campos vazios de `dados-do-controlador.json`. O `build.py` **recusa gerar**
   enquanto faltar qualquer um — de propósito: documento jurídico com lacuna no ar é pior
   do que documento ausente.
2. `python web/build.py`
3. No site: `npm run build` e `npx wrangler pages deploy out --project-name ubijus --branch main`

Para ver antes sem tocar a produção, publique com outro branch (`--branch preview`): o
deployment sai como preview, num endereço próprio em `ubijus.pages.dev`, e
`ubijus.com.br` não muda.

## Armadilhas já pagas

- **Rota inexistente tem de dar 404.** No Firebase, um `rewrite` de `**` para
  `/index.html` fazia toda rota inexistente devolver a home com **200** — `/termos` e
  `/exclusao-de-conta` "existiam" sem existir, o que numa revisão da Play é pior do que um
  404 honesto. No Pages o risco tem outra cara: sem um `404.html` na raiz do `out/`, ele
  trata o site como SPA e faz a mesma coisa. Quem segura isso é o `404.html` que o próprio
  Next exporta; não acrescentar `_redirects` com `/* /index.html 200`.
- **Um e-mail de contato só: `contato@ubijus.com.br`**, decidido em 02/12/2026 — na
  Política, nos Termos, nas páginas e na ficha da Play. Antes circulavam três:
  `suporte@obiterjus.com.br` na política antiga do site, `obiterjus@xablauinitiative.com.br`
  nos documentos e na ficha, e o `contato@xablauinitiative.com.br` do Hub, que continua lá
  como contato da casa, não do app.
- **`obiterjus.duckdns.org` não é o site**, é a API Obiter-Minuta. O `BASE_URL` em
  `ObiterMinutaRetrofitFactory.kt` aponta para lá e deve continuar apontando. Uma versão
  anterior deste README dizia que as páginas eram servidas por aquele host; não são.
  Chegou a existir lá um `/exclusao-de-conta` publicado por engano, com `handle_path` no
  Caddy e um bind mount `./publico`; foi **removido em 07/11/2026** e o host voltou a
  servir só a API. Se alguém reintroduzir página estática ali, será no lugar errado.

## Detalhe que se perde

As URLs publicadas têm de continuar batendo com `url_termos_uso`,
`url_politica_privacidade` e `url_exclusao_conta`, em
`app/src/main/res/values/strings.xml` — são os links que o próprio aplicativo abre.

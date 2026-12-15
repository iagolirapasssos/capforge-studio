<p align="center">
  <img src="appinventor/appengine/war/static/images/capforge-icon-192.png" width="96" alt="CapForge Studio">
</p>

<h1 align="center">CapForge Studio</h1>

<p align="center">
  Crie apps para Android e iOS com blocos, direto no navegador.<br>
  <a href="https://iagolirapasssos.github.io/appinventor-sources/"><b>Abrir o CapForge Studio</b></a> ·
  <a href="https://github.com/iagolirapasssos/appinventor-sources/releases/tag/companion">Baixar o CapForge Companion</a> ·
  <a href="https://github.com/iagolirapasssos/capforge">CapForge</a>
</p>

---

O **CapForge Studio** é uma plataforma independente de criação de apps por blocos, no mesmo espírito do Kodular e do Niotron. Ela nasceu do código aberto do [MIT App Inventor](https://appinventor.mit.edu) e segue o próprio caminho: roda inteira no navegador, sem servidor, e compila os apps no GitHub Actions da sua própria conta, pelo [CapForge](https://github.com/iagolirapasssos/capforge).

## O que tem de diferente

- **Roda só no navegador.** Os projetos ficam guardados no próprio navegador (IndexedDB). Não precisa de conta, servidor nem Java instalado.
- **Compila APK, AAB e IPA** no GitHub Actions, num repositório privado da sua conta, com o seu token do GitHub (que fica só no seu navegador).
- **iOS de verdade:** gera o pedido de certificado (CSR) da Apple no próprio editor e assina o IPA com o seu perfil de provisionamento.
- **Editor de extensões** em Projetos > Editor de extensões, com exemplos prontos que funcionam no Android (Java) e no iOS (Swift).
- **CapForge Companion** próprio, com visual novo e pacote próprio, para testar o app ao vivo no celular. O link de download fica em Conectar > Baixar o Companion.
- **Project Properties completas:** nome do app, ícone, versão (código e nome) e o **nome do pacote** editável, além do botão **Hash do app** com o SHA-1, o SHA-256 e o MD5 do certificado de assinatura (para Firebase e login do Google).
- **Visual Moderno**, claro ou escuro, e busca global com Ctrl+Shift+F.
- Interface em 20 idiomas.

## Como usar

1. Abra o [CapForge Studio](https://iagolirapasssos.github.io/appinventor-sources/) e crie um projeto.
2. Monte as telas no Designer e a lógica nos Blocos.
3. Para testar no celular, instale o [CapForge Companion](https://github.com/iagolirapasssos/appinventor-sources/releases/tag/companion) e use Conectar > AI Companion.
4. Para gerar o app, abra o menu Compilar e escolha APK, AAB ou iOS. Na primeira vez, a janela Compilar com CapForge pede um token do GitHub (clássico, com os escopos `repo` e `workflow`). O arquivo aparece para download quando a compilação termina.

A chave de assinatura (`android.keystore`) é guardada no repositório privado de compilação. Não torne esse repositório público.

## Desenvolvimento

O branch principal é o `capforge-build`. Cada push nele publica o site no GitHub Pages (workflow `pages.yml`) e, quando o Companion muda, gera de novo o APK e o IPA do Companion (workflow `companion.yml`).

Para compilar o editor localmente (Java 11 ou mais novo e Ant):

```bash
cd appinventor/appengine
ant -Dlocal.services=true YaClientApp
ant CopyToBuildWarPost
local/build-site.sh /tmp/site
cd /tmp/site && python3 -m http.server 8765
```

Depois abra http://localhost:8765/.

As instruções originais do MIT para rodar o servidor completo do App Inventor estão em [README.mit-app-inventor.md](README.mit-app-inventor.md).

## English

CapForge Studio is an independent, browser-only block-based app builder for Android and iOS, derived from MIT App Inventor. Projects live in your browser, and apps (APK, AAB and IPA) are built on GitHub Actions in a private repository of your own account through [CapForge](https://github.com/iagolirapasssos/capforge). It includes its own Companion app, an extension editor for Android and iOS, editable package names, signing-certificate hashes, a light and dark Modern look, and a UI in 20 languages.

## Créditos e licença

O CapForge Studio é baseado no [MIT App Inventor](https://github.com/mit-cml/appinventor-sources), © Google e Massachusetts Institute of Technology, e é distribuído sob a mesma [Licença Apache 2.0](LICENSE). CapForge Studio não é um produto do MIT nem é endossado pelo MIT. "MIT App Inventor" é marca do MIT.

# APK Android

O APK empacota a interface web e roda com WebView e armazenamento local por aplicativo. Não depende de GitHub Pages para abrir. Pesquisa e capas da Open Library requerem conexão. Em Android, o backup JSON usa o seletor nativo de arquivos; exporte antes de desinstalar.

Para compilar em Linux: use um JDK completo (17 ou 21), Android SDK Platform 35 e Android Build Tools 35.0.0, além de `zip`. Informe `ANDROID_SDK_ROOT` ou os caminhos `ANDROID_PLATFORM_JAR` e `ANDROID_BUILD_TOOLS`.

Configure `SIGN_KEYSTORE` (caminho do certificado privado), `SIGN_KS_PASS` (senha) e, se necessário, `SIGN_KEY_PASS`. O nome padrão da chave é `meus-livros`; para outro nome, defina `SIGN_KEY_ALIAS`. Execute `android/build.sh`; o arquivo padrão é `dist/meus-livros-1.0.1.apk`. Mantenha a chave fora do Git e reutilize-a para atualizações do mesmo pacote (`br.com.meuslivros.app`).

Teste em Android: instale, coloque o aparelho em modo avião, adicione um livro, salve a página e reabra o app. Exporte o backup para Arquivos e importe um backup de teste. A pesquisa online deve falhar sem bloquear a biblioteca offline.

## Tela cheia no Android

O conteúdo ocupa a janela inteira e as barras do Android reaparecem temporariamente com um gesto na borda. A interface respeita recortes da tela e o espaço ocupado pelo teclado. Para conferir em aparelho ou emulador: abra o app, faça um gesto da borda para mostrar as barras, deixe-as sumir, abra a busca ou o editor de página, digite e feche o teclado. Confira os botões inferiores e repita com recorte simulado ou em outro aparelho.

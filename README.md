# Meus Livros

Sua estante, no seu ritmo. Registre a página da sua leitura, salve anotações e encontre a próxima. O Pingo acompanha a estante.

- **Android:** baixe o APK em [Releases](https://github.com/kacerato/meus-livros/releases).
- **Web local:** execute `python3 -m http.server 8080` na raiz e abra `http://localhost:8080`.
- **Backup:** abra **Backup e privacidade** para exportar ou importar JSON. Faça uma cópia antes de apagar dados ou desinstalar.

A estante inicia vazia. Progresso e anotações ficam no armazenamento do navegador ou do app; não há conta, servidor próprio ou sincronização automática. A busca iniciada por você e capas da Open Library usam a internet. Sem conexão, o cadastro manual e a estante continuam disponíveis.

`node --test data.test.mjs` testa a camada de dados. Veja [a documentação Android](android/README.md) para compilar.

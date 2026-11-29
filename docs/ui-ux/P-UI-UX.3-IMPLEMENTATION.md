# P-UI-UX.3 — Relatório de implementação

**Status:** em andamento; implementação integrada em branch, testes JVM/build debug aprovados em CI, validação física ainda aberta.  
**Branch:** `feat/p-ui-ux-implementation`  
**Base:** `feat/p2-accessibility-automation`  
**Limite de commits acordado:** 15.  
**Última revisão documental:** 29/11/2026.

## 1. Escopo e preservação de arquitetura

A implementação é paralela à P2. Não altera o protocolo de automação, o executor Python, Room, os repositórios, os contratos de persistência ou as capacidades Android já implementadas. A interface consome os serviços existentes.

## 2. Entregas implementadas em código

- Tema Compose Industrial Futurista: superfícies grafite/preto, texto claro e acento dourado/bronze.
- Shell global com menu acessível por botão e gesto de borda esquerda, com destinos Principal/Biblioteca, Editor Python e Configurações.
- Configurações em camada sobre o workspace para preservar o estado do editor ao navegar; exibe estado do Accessibility Gateway, acesso às configurações Android e diagnóstico do processo.
- Biblioteca inicial como destino de entrada; criação com nome definido pelo usuário, pesquisa e menu contextual para abrir, duplicar, exportar e excluir.
- Preservados os fluxos existentes de importação/exportação SAF e CRUD.
- Editor reorganizado em torno do código, com salvamento manual, indicação de rascunho, confirmação para sair descartando, confirmação para salvar antes de executar, parâmetros por tipo, metadados, console inferior, histórico de versões e histórico de execuções.
- Restauração de versão bloqueada enquanto o rascunho atual estiver sujo, evitando descarte acidental.
- Integração isolada de Sora Editor 0.23.6, TextMate e gramática MagicPython 1.1.1; tema TextMate próprio e fallback para o editor Compose anterior caso a carga da gramática falhe.
- Avisos e textos de licenças de Sora (LGPL-2.1-or-later), TM4E (EPL-2.0/MIT), MagicPython (MIT), dependências transitivas e helper adaptado de My-CT (Apache-2.0).

## 3. Decisões importantes

- O editor Sora fica encapsulado em `SoraPythonEditor`; o restante do aplicativo não conhece as APIs do Sora.
- O Sora foi integrado apenas nesta branch para permitir a prova real de build e comportamento. A adoção definitiva depende de build, IME/Gboard, lifecycle, gestos, estabilidade e desempenho físico no Moto G06.
- Nenhuma dependência ou componente novo substitui o executor, Room ou repositórios existentes.
- O console e o painel de parâmetros são superfícies contextuais; não são novas telas independentes.
- A biblioteca abre primeiro, sem criar automaticamente um script padrão ou iniciar diretamente no editor.

## 4. Validação automatizada

Foi criado o workflow `.github/workflows/android-ui-validation.yml` para executar `testDebugUnitTest` e `assembleDebug` com JDK 17, Python 3.13 e Android SDK 36.

As primeiras execuções falharam durante a preparação do SDK, antes de compilar o aplicativo; o workflow foi corrigido para usar o SDK pré-instalado do runner. Uma execução inicial também falhou por dois erros Kotlin identificados e corrigidos (referência LocalContext não utilizada e opt-in da API experimental do ModalBottomSheet).

**Resultado aprovado:** workflow run [46229902917](https://github.com/Samuel-Francisco-AS/Androide-PY/actions/runs/46229902917), commit `d8d7d7c`: `testDebugUnitTest` PASS e `assembleDebug` PASS. Isso comprova compilação Kotlin, testes JVM e geração do APK debug.

A execução do commit `0c36125` adiciona upload do artefato `androide-py-debug-apk`; seu resultado ainda deve ser confirmado para disponibilizar o APK pela página de Actions. O resultado aprovado acima permanece evidência válida para o mesmo código-fonte do aplicativo, pois o commit seguinte alterou apenas avisos/documentação e o workflow.

A validação física no Moto G06 não está incluída no CI e continua pendente.

## 5. Validação física pendente — Moto G06

1. Instalação/abertura e navegação entre Biblioteca, Editor e Configurações.
2. Abertura/fechamento do menu pelo botão e pelo gesto de borda, inclusive com teclado aberto.
3. Sora: Gboard, composição/acentos, Enter, seleção, copiar/colar, cursor, rolagem e edição contínua.
4. Abrir Configurações/Parâmetros/Console e retornar sem perder cursor, seleção ou buffer.
5. Salvar manualmente, sair com rascunho sujo, descartar/cancelar/salvar e reabrir.
6. Executar com alterações: confirmar salvamento, verificar versão associada, stdout/stderr/erro e histórico.
7. Parâmetros string/integer/number/boolean/json, defaults e obrigatoriedade.
8. Restaurar versão limpa e verificar que o rascunho sujo não permite restauração direta.
9. Testar scripts pequenos, médios e próximos ao limite de 1 MiB; observar memória, latência, teclado e fluidez.
10. Forçar rotação/recriação de Activity, background/foreground e fechamento do processo; documentar o que é preservado e o que se perde.

## 6. Licenciamento

Os artefatos Sora são distribuídos sob LGPL-2.1-or-later e devem permanecer modificáveis/substituíveis. A documentação inclui licença, atribuições e referência ao arquivo de fontes correspondente. Antes de qualquer distribuição pública do APK, conferir a árvore de dependências resolvida e garantir que o arquivo de fontes corresponda exatamente aos artefatos usados. O helper adaptado de My-CT está atribuído e acompanhado da Apache-2.0.

## 7. Estado de encerramento

P-UI-UX.3 **não está encerrada**. Não abrir merge para `main` nem declarar o Sora definitivamente aprovado até:
- build e testes JVM aprovados;
- revisão de diff e licenças;
- validação física concluída no Moto G06;
- documentação e evidências atualizadas.

A implementação deve permanecer dentro do limite máximo de 15 commits. O limite não é motivo para pular correções; agrupar ajustes coerentes em poucos commits.


## 8. Refinamento visual e ergonômico 01 — 2026-11-29

O registro detalhado desta rodada está em [P-UI-UX.3 — Refinamento 01](P-UI-UX.3-REFINEMENT-01.md). Código e documentação publicados; build local e validação física após as alterações ainda não executados. A P-UI-UX.3 permanece em andamento.


### Correção pós-validação visual — barras do sistema e cabeçalho

A primeira instalação do refinamento revelou uma regressão: as barras de status/navegação apareciam claras e o botão Menu sobrepunha o cabeçalho do Editor. A causa foi a adoção incompleta do tratamento edge-to-edge do My-CT: faltaram estilos explícitos transparentes/escuros para as barras, uma Surface raiz e a reserva vertical do botão Menu. A correção foi incorporada ao mesmo commit da rodada para manter o limite de 15 commits. Build e validação física desta correção permanecem pendentes.

# P2 — Relatório de validação automatizada do diagnóstico persistente

**Data:** 2026-11-28  
**Projeto:** Androide PY  
**Branch:** \`feat/p2-accessibility-automation\`  
**Commit de implementação validado localmente:** \`e9ce93ff1e764933205f814f162f00500b77584d\`  
**Ambiente:** Fedora; checkout sincronizado por \`git pull --ff-only\`.

## 1. Sincronização

Sam executou \`git pull --ff-only\` em \`~/Projetos/Androide-PY\`. O checkout avançou de \`163b890\` para \`e9ce93f\`, atualizando a branch local a partir de \`origin/feat/p2-accessibility-automation\`. A saída reportou 17 arquivos alterados, 658 inserções e 8 remoções.

## 2. Testes Python

Comando:

\`\`\`bash
PYTHONPATH=app/src/main/python \\
python3.13 -m unittest discover \\
  -s app/src/test/python \\
  -p 'test_*.py' \\
  -v
\`\`\`

**Resultado: PASS — 32 testes, 0 falhas, 0 erros.** Duração reportada: 0,010 s.

Os quatro testes novos de \`mobile.diagnostics\` passaram:
- \`test_limit_validation\`
- \`test_missing_bridge_method_is_reported\`
- \`test_recent_events_are_returned\`
- \`test_status_exposes_persistent_document_location\`

Também passaram os testes existentes de catálogo/API mobile, runner e API \`mobile.screen\`.

## 3. Testes JVM e build Android

Comando:

\`\`\`bash
./gradlew testDebugUnitTest assembleDebug
\`\`\`

**Resultado: BUILD SUCCESSFUL in 36s.** O Gradle reportou 55 tarefas acionáveis: 19 executadas e 36 atualizadas. A saída inclui \`compileDebugKotlin\`, \`testDebugUnitTest\` e \`assembleDebug\`; portanto, os testes unitários JVM e o empacotamento debug concluíram sem falha.

A compilação apresentou somente avisos de depreciação:
- \`Display.defaultDisplay\` em \`AndroidePyAccessibilityService.kt\`, linhas 244 e 256;
- \`recycle()\` em \`AndroidePyAccessibilityService.kt\`, linhas 643 e 644;
- \`Display.defaultDisplay\` em \`AndroidBridgeAdapter.kt\`, linha 296.

Esses avisos não impediram o build e não foram introduzidos como falhas nesta validação. O Gradle também indicou o relatório geral de problemas em \`android/build/reports/problems/problems-report.html\`.

O comando inclui \`assembleDebug\`; o artefato esperado é \`android/app/build/outputs/apk/debug/app-debug.apk\`. O usuário não informou hash/tamanho do APK nesta execução, portanto esses valores não são registrados.

## 4. Escopo do que foi comprovado

Esta execução confirma:
- checkout local sincronizado com o commit remoto informado;
- 32 testes Python aprovados;
- tarefa de testes unitários JVM concluída com sucesso;
- compilação Kotlin e build debug concluídos com sucesso.

Esta execução **não** confirma:
- instalação ou execução do APK no Moto G06;
- criação efetiva do documento no MediaStore;
- gravação incremental durante uma sessão real com overlay ativo;
- recuperação e leitura do JSONL após reinicialização física;
- detecção real de bloqueio da main Looper;
- captura de eventos durante a falha B3 anteriormente observada.

Não houve relato de instalação, teste físico ou extração de logs nesta etapa. A validação física do módulo de diagnóstico permanece pendente e deve ocorrer de forma controlada, sem retomar ainda a bateria B3 completa.

## 5. Estado

**Diagnóstico persistente: implementação compilável e testes automatizados aprovados no Fedora. Validação física de persistência/recuperação no Moto G06 pendente.**

A falha física B3 anterior permanece aberta; os resultados desta etapa não a corrigem nem explicam sua causa raiz.

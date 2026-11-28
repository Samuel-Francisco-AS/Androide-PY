# P2.2-B3 — Registro operacional de achados e plano de correção

**Data de abertura:** 2026-11-28  
**Branch de trabalho:** `feat/p2-accessibility-automation`  
**HEAD de referência antes da implementação:** `1a8d937b7d9d88abba571e2f0b1e560be91d2cd5`  
**Dispositivo da falha original:** Moto G06 — Android 15 / API 35  
**Estado inicial:** B3 bloqueada; 1 PASS, 1 FAIL, 13 testes não executados.  
**Autorização:** Sam autorizou revisão corretiva de código, fluxo e testes automatizados, com limite máximo de 10 commits nesta implementação.

## 1. Objetivo e limites

Corrigir o ciclo de vida da captura de coordenadas B3 para que uma falha durante a criação/atualização/remoção do overlay não deixe uma janela interativa órfã, não declare encerramento sem confirmação e não perca a causa técnica original.

O trabalho segue CONFERE → IMPLEMENTA → VERIFICA → CONFIRMA. A validação física no Moto G06 permanece bloqueada até conclusão das verificações automatizadas, revisão do diff e aprovação de um plano de reteste seguro. Não repetir a falha grave, não executar os testes físicos 3–15, não usar ADB e não mascarar/reclassificar o FAIL original.

Não alterar `main`. Limite de commits: 10 no total para esta implementação. Este documento é o primeiro registro e primeiro commit da intervenção.

## 2. Linha de base e evidências

- Branch remota confirmada: `feat/p2-accessibility-automation`.
- HEAD de referência: `1a8d937b7d9d88abba571e2f0b1e560be91d2cd5`.
- Relatório físico: `docs/operations/P2_2B3_PHYSICAL_VALIDATION_REPORT.md`.
- Contratos consultados: `docs/operations/P2_2B2_CAPTURE_SESSION_CONTRACT.md`, `docs/operations/P2_DIAGNOSTICS_CONTRACT.md` e API Python P2.
- A validação física original permanece 1 PASS / 1 FAIL / 13 não executados. O relato original descreve overlay persistente, timer visual parado, Cancelar sem removê-lo e necessidade de reinicialização forçada.
- Na reprodução instrumentada de 2026-11-28, o log JSONL registra `capture.start_requested`, criação/anexação reportada do overlay, ativação do controlador, primeiro `capture.timer_tick`, encerramento `FAILED/INTERNAL_ERROR` e `capture.start_failed` em aproximadamente 75 ms. Não há `capture.scheduler_rejected` nem `capture.timeout_callback` antes do encerramento.
- O log registra interações de toque e botões após o encerramento lógico e, posteriormente, um novo `app.process_started` e reconexão do AccessibilityService. Isso comprova reinicialização do processo/serviço no período, mas não identifica por si só quem iniciou o reboot nem prova um congelamento da main Looper nesta reprodução.
- O log não registra `overlay.remove_requested`, `overlay.window_removed` ou `overlay.remove_failed`, embora registre `capture.overlay_removed`.

## 3. Achados confirmados no código

### A1 — Sucesso de remoção não comprova remoção da janela (crítico)

Arquivo: `CaptureOverlayController.kt`, método `remove()`.

Quando `overlayView` existe, mas `isAttachedToWindow == false`, o método chama `clearReferences()` e retorna normalmente sem chamar `WindowManager.removeView()`. O controlador interpreta qualquer retorno normal como remoção bem-sucedida e emite `capture.overlay_removed`, transitando para `IDLE`.

Consequência: o estado do controlador pode declarar limpeza concluída sem prova de que a janela foi removida. A referência local também é descartada, reduzindo a capacidade de recuperação. A sequência de eventos do log é compatível com esse caminho, mas a condição exata de anexação no instante do incidente não foi capturada; será instrumentada e testada.

### A2 — Exceção da primeira atualização do timer é descartada (alta)

Arquivo: `CoordinateCaptureController.kt`, método `updateTimerAndSchedule()`.

A chamada `overlay.updateRemainingSeconds(nextRemaining)` captura `Exception`, descarta a instância/stack trace e encerra com `INTERNAL_ERROR`. O scheduler registra `capture.scheduler_rejected` em um caminho separado; esse evento não existe no log da reprodução.

Hipótese prioritária a confirmar: a exceção veio de `CaptureOverlayController.updateRemainingSeconds()`, que lança `IllegalStateException` se a referência do timer estiver ausente ou a View não estiver anexada. A causa exata não pode ser afirmada sem instrumentação adicional.

### A3 — Overlay permanece interativo após terminal lógico (alta)

O listener de toque e os listeners dos botões são criados na View e não verificam uma condição terminal compartilhada. Se a janela não for removida, esses listeners continuam recebendo eventos, embora o controlador/registry já tenham encerrado a captura. O JSONL confirma interações após `capture.start_failed`.

A correção deve impedir novas mutações/ações de seleção depois de a sessão entrar em encerramento ou estado terminal, mantendo disponível uma ação de recuperação quando a remoção falhar.

### A4 — Contrato de duração e timeout não está suficientemente alinhado (média)

A Bridge aceita `timeout_ms` como prazo total, enquanto o serviço inicia o controlador sempre com `DEFAULT_DURATION_SECONDS` (120 s). São limites conceitualmente distintos, mas a API pública atual não expõe a duração interna da seleção. O teste instrumentado pediu 30 s de timeout total e o controlador registrou 120 s de duração visual. A mudança deve preservar a distinção dos prazos e documentar/validar a política, sem presumir que o timeout externo é a duração visual.

### A5 — Cancelamento assíncrono pode confirmar antes de enfileirar (média)

O serviço agenda cancelamento na main Handler sem verificar o retorno de `post()`; a Bridge pode retornar `cancel_requested` sem confirmação de que o callback foi aceito. Corrigir o contrato de aceitação/erro sem bloquear a thread chamadora.

### A6 — Registry mantém entradas durante a vida do processo (média/baixa)

`CoordinateCaptureRegistry` mantém entradas em mapa application-scoped sem política de retenção. Avaliar limite/expurgo seguro de sessões terminais, sem remover estado ainda consultável ou em persistência.

### A7 — Exceções da Bridge podem ser classificadas como payload inválido (média)

`startCoordinateCaptureJson()` captura qualquer `Exception` e devolve `INVALID_REQUEST`. Separar validação de payload de falhas internas, preservando mensagens seguras e códigos estáveis.

### A8 — Contador local de pontos pode divergir do Registry (baixa)

O callback visual de desfazer não utiliza o resultado de `onRemoveLast()`; pode decrementar o contador mesmo quando o Registry não removeu ponto. Fazer a interface atualizar apenas após sucesso.

## 4. Plano de correção

1. Tornar o ciclo de vida da janela verificável e idempotente. Não apagar a referência nem declarar remoção concluída sem uma condição de término verificável. Tratar explicitamente a diferença entre janela já destacada e janela que ainda pode estar anexada; quando o estado for inconsistente, reter estado de falha e permitir recuperação.
2. Instrumentar exceções de criação/atualização/remoção com classe, mensagem sanitizada e stack trace útil no diagnóstico, sem registrar texto digitado, conteúdo da tela ou payload sensível.
3. Introduzir uma guarda de sessão compartilhada com a View para desativar toques e ações mutáveis após início do encerramento/terminal. Se a remoção falhar, preservar somente o controle de retry/cancelamento que permita nova tentativa segura.
4. Garantir que o controlador só transite para `IDLE` quando a limpeza estiver confirmada; em falha, manter `FAILED` e referências necessárias para retry. Evitar que callbacks tardios reativem estado ou alterem resultado terminal.
5. Fazer o callback visual de desfazer refletir o resultado real do Registry.
6. Verificar aceitação de `Handler.post()` no cancelamento e representar falha de enfileiramento sem alegar cancelamento concluído.
7. Separar erros de entrada inválida de erros internos na Bridge.
8. Definir retenção limitada para entradas terminais do Registry, mantendo entradas ativas/saving e resultados recentes consultáveis.
9. Resolver a política de duração de captura e timeout externo explicitamente. Não fazer o timeout público depender de uma segunda contagem concorrente com semântica ambígua; preservar o limite global e o relógio monotônico.
10. Atualizar este documento e o relatório operacional B3 com os resultados reais, sem alterar o histórico do FAIL.

## 5. Testes automatizados exigidos

- Falha na primeira atualização do timer registra diagnóstico com causa e stack trace, encerra em falha e tenta remover o overlay.
- Falha na remoção não gera `capture.overlay_removed`, não retorna `IDLE` e conserva caminho de retry.
- View já destacada e janela ausente são distinguidas de estado inconsistente; remoção repetida é idempotente.
- Toques, adicionar, desfazer e concluir após terminal não mutam o Registry nem a sessão.
- Cancelamento em estado ativo, falha de enfileiramento, cancelamento repetido e callback tardio.
- Rejeição do scheduler, timeout total e duração visual com semânticas explícitas.
- Callback de desfazer só atualiza o contador quando o Registry confirma remoção.
- Retenção do Registry não remove sessões ativas/saving e limita entradas terminais conforme política.
- Testes Python mantêm compatibilidade com o contrato público.
- Build JVM/Android e suíte Python completos.

A cobertura local JVM não deve fingir validar o `WindowManager` real. Se não houver infraestrutura Robolectric/instrumentada no projeto, testar o controlador e a lógica de janela através de abstrações injetáveis/fakes determinísticos, registrando a limitação e deixando a validação Android real para etapa física controlada.

## 6. Critérios de saída da implementação

- Todos os testes automatizados relevantes passam.
- Build debug concluído.
- Diff revisado contra este plano e contratos P2.
- Nenhum falso sucesso de remoção ou sessão ativa órfã permanece no fluxo corrigido.
- Relatórios/documentos atualizados com evidências, commit(s), comandos e resultados reais.
- Plano físico de reteste isolado preparado; não executar teste no Moto G06 sem comunicar riscos e obter decisão específica para a instalação/execução.

## 7. Controle de commits

Teto autorizado: 10 commits nesta implementação, incluindo este documento inicial. Agrupar mudanças coerentes; evitar commits por arquivo. Não fazer merge em `main`.

| # | Objetivo | Commit |
|---:|---|---|
| 1 | Registrar achados e plano antes das alterações de código | `d367280` |
| 2 | Corrigir estado terminal, atualização do timer e lifecycle do overlay | `02fb290` |
| 3 | Tornar despacho de cancelamento e erros da Bridge explícitos | `0d1f7db` |
| 4 | Extrair lifecycle de janela testável e cobrir remoção/retry | `cb46e1b` |
| 5 | Corrigir callback de desfazer e limitar histórico terminal do Registry | `a2c1649` |
| 6 | Alinhar timer visual ao prazo total restante e testar limites | `7f949dc` |
| 7 | Limitar detalhes de exceção aos frames técnicos, sem mensagens | `7b237ca` |
| 8 | Registrar reprodução diagnóstica, progresso e semântica atualizada da API | `8cd6645` |
| 9 | Revisão estática e ajustes de consistência/testes/privacy | `9ed0577` |
| 10 | Propagar aceite de início, completar evento de remoção e fechar relatório remoto | commit desta atualização |

## 8. Estado inicial

- [x] Branch e HEAD remoto conferidos.
- [x] Evidência JSONL e relatório físico considerados.
- [x] Achados iniciais e plano de correção registrados antes de alterar código.
- [ ] Implementação.
- [ ] Testes JVM/Python.
- [ ] Build.
- [ ] Revisão final do diff.
- [ ] Relatório de conclusão e plano de reteste.


## 9. Progresso da implementação — 2026-11-28

**Último HEAD registrado nesta atualização:** `9ed0577abeef7dd578bd9920e15a45657c7b16fe`.  
**Commits utilizados antes do fechamento:** 9 de 10 autorizados.  
**Estado:** correções de código e testes adicionados; execução automatizada/build ainda pendente.

| Achado | Correção implementada | Verificação pendente |
|---|---|---|
| A1 — falso sucesso/remoção não confirmada | `OverlayWindowLifecycle` rastreia aceite de `addView` independentemente de `isAttachedToWindow`; remove com `removeViewImmediate`, verifica pós-condição e mantém ownership se falhar | Executar testes JVM e validar no Android real após autorização |
| A2 — exceção do primeiro timer descartada | removida a verificação transitória de anexação como pré-condição da atualização após `addView` aceito; exceções agora registram classe e frames | Executar teste de falha da primeira atualização; observar log no próximo reteste autorizado |
| A3 — interface mutável após encerramento | `deactivate()` desativa seleção, campo de nome, adicionar, desfazer e concluir; Cancelar continua habilitado para retry | Teste de integração Android e validação física controlada |
| A4 — duração interna fixa em 120 s | B3 calcula a duração visível a partir do prazo monotônico total restante, incluindo a espera inicial; B2 mantém mínimo de 15 s e padrão de 120 s | Executar testes de limite e suíte JVM |
| A5 — cancelamento reportado sem aceite | serviço retorna o resultado de `Handler.post()`; Gateway/Bridge propagam rejeição e distinguem fallback local de solicitação enfileirada | Testes JVM/integração da Bridge |
| A6 — crescimento do Registry | histórico terminal limitado a 100 entradas; sessões scheduled/active/saving não são removidas pela poda | Executar teste de retenção |
| A7 — falha interna classificada como payload inválido | Bridge separa JSON/argumentos inválidos de falhas internas | Testes/compilação |
| A8 — contador de desfazer divergente | callback agora só decrementa o contador visual quando Registry confirma remoção | Executar suíte e validação visual |

### Cobertura adicionada

- `OverlayWindowLifecycleTest`: janela aceita pelo WindowManager é removida mesmo quando a flag de anexação ainda está falsa; falha mantém ownership para retry; pós-condição inválida é rejeitada; falha de add sem anexação não inventa ownership; exceção após detach é tratada como remoção confirmada.
- `CoordinateCaptureControllerTest`: exceção na primeira atualização com diagnóstico, falha de remoção sem evento de sucesso e retry, duração assíncrona de 1 segundo sem relaxar o mínimo B2.
- `CoordinateCaptureRegistryTest`: retenção limitada sem evicção de sessão ativa.
- `CaptureTimeoutTest`: conversão do prazo restante para segundos visíveis, arredondamento para cima e limites.

### Limitações de verificação nesta etapa

A revisão e as alterações foram realizadas via integração GitHub. O ambiente desta sessão não dispõe de checkout local do repositório nem conseguiu resolver `github.com` por rede no container; portanto, **nenhum teste, Gradle ou build foi executado nesta sessão**. Os testes listados acima foram adicionados, não aprovados. A validação real do `WindowManager` continua dependendo do Android.

Não solicitar nem executar teste físico neste estado. A próxima etapa deve obter o checkout atualizado no Fedora, executar a suíte Python e JVM, compilar o APK, revisar o diff completo e só então apresentar plano de reteste. O FAIL original e o bloqueio dos testes 3–15 permanecem inalterados.


## 10. Fechamento da intervenção remota — 2026-11-28

A revisão final encontrou e corrigiu duas inconsistências de contrato:
- O método nativo de início agora retorna se o callback foi aceito pela main Handler; Gateway propaga esse resultado e a Bridge consulta o estado atual do Registry em vez de sempre devolver `state=scheduled` quando o despacho foi rejeitado.
- O overlay registra explicitamente `overlay.remove_requested` antes de solicitar a remoção, preservando a trilha de auditoria junto a `overlay.window_removed` ou `overlay.remove_failed`.

O diff foi conferido contra o HEAD inicial e permanece restrito ao fluxo B3, seus testes e documentos operacionais. O limite de 10 commits foi atingido; nenhuma alteração adicional será feita nesta intervenção. O commit de fechamento é o HEAD remoto final da branch.

**Limite importante:** o fechamento remoto não equivale a aprovação técnica final. Testes JVM/Python, Gradle e build continuam sem execução nesta sessão. O procedimento VERIFICA/CONFIRMA precisa ser concluído no Fedora com o checkout atualizado antes de qualquer APK ser instalado ou teste físico solicitado.


## 11. Verificação no Fedora e correção de compilação — 2026-11-28

O usuário executou a suíte Python após sincronizar o HEAD remoto: **32 testes passaram**. A etapa Gradle falhou em `compileDebugKotlin` com dois erros relacionados ao mesmo contrato:

- `CaptureOverlayController.showSelection` não sobrescrevia a declaração da interface porque a interface ainda declarava `onRemoveLast: () -> Unit`, enquanto a implementação já recebia `() -> Boolean`.
- A chamada do controlador propagava `() -> Boolean` para a interface que ainda esperava `() -> Unit`.

Correção aplicada nesta atualização: alinhar a assinatura de `CoordinateCaptureOverlay.showSelection` para `() -> Boolean`. Isso preserva a confirmação de remoção do Registry; não se deve descartar o retorno convertendo o callback para `Unit`.

**Resultado ainda pendente:** os testes JVM e a build Android precisam ser executados novamente após esta correção. O erro observado foi de compilação Kotlin, não evidência de falha de configuração do Gradle. Nenhum APK validado ou teste físico autorizado por esta atualização.

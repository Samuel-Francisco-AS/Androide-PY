# P2.2-B3 — Relatório de validação física inicial e análise da falha

**Data:** 2026-11-28  
**Projeto:** Androide PY  
**Branch:** `feat/p2-accessibility-automation`  
**Commit do código/APK instalado:** `163b890cd2185538e82776647fc66359c6897257`  
**Dispositivo:** Moto G06 — Android 15 / API 35  
**Estado:** validação física bloqueada após o teste 2/15.

## 1. Resumo executivo

A primeira execução integrada no Moto G06 confirmou a inicialização do aplicativo e a conexão do AccessibilityService. O início da captura B3 também foi confirmado: o script Python retornou sem erro, o overlay apareceu e os toques foram representados como coordenadas no painel.

Entretanto, o fluxo não atingiu um estado terminal utilizável. O contador permaneceu visualmente em 2 minutos, o botão Cancelar não removeu o overlay e a sessão permaneceu na tela mesmo após aproximadamente dez minutos. O aparelho precisou de reinicialização forçada. Após reiniciar, Sam confirmou que o overlay desapareceu, o Moto G06 voltou ao funcionamento normal e o Androide PY continuou indicando **Conectado**.

**Resultado da bateria até aqui: 1 PASS, 1 FAIL, 13 não executados.** A validação permanece suspensa. O teste 2 não será apagado nem reclassificado; uma futura repetição após correção será registrada como reteste do mesmo caso, mantendo o teto de 15 testes.

## 2. Evidências da validação física

### Teste 1/15 — Inicialização e conexão do serviço

**Resultado: PASS**

Relato de Sam:
- O aplicativo foi fechado pela tela de recentes e aberto novamente.
- A interface carregou normalmente.
- O estado da Acessibilidade permaneceu **Conectado**.

### Teste 2/15 — Início da captura e apresentação do overlay

**Resultado: FAIL**

Script executado no editor Python do Moto G06:

```python
from mobile.screen import capture_coordinates

handle = capture_coordinates(
    "B3_VALIDACAO_OVERLAY_01",
    delay_ms=0,
    timeout_ms=120000
)

print("ID da captura:", handle.capture_id)
print("Estado:", handle.status())
```

**Comportamentos confirmados como funcionais:**
- O script iniciou sem erro.
- O overlay transparente e o painel inferior foram apresentados.
- Toques na tela foram mapeados e as coordenadas apareceram no painel.

**Comportamentos observados como defeituosos ou inconclusivos:**
- O timer permaneceu visualmente em 2 minutos.
- Os controles do painel responderam visualmente ao toque, mas Sam não conseguiu concluir as ações esperadas.
- Cancelar não removeu o overlay.
- A sessão permaneceu ativa por aproximadamente dez minutos, sem expiração observável.
- Foi necessária reinicialização forçada do aparelho.

Não foram fornecidos logs Android, stack traces ou capturas de diagnóstico do momento da falha. A evidência deste teste é o relato direto de Sam; não se afirma que a integração tenha observado o evento no dispositivo.

### Recuperação após a falha

Sam confirmou:
- O overlay desapareceu após a reinicialização.
- O Moto G06 voltou a funcionar normalmente.
- O estado do Androide PY voltou a apresentar **Conectado**.

Isto confirma recuperação operacional após reboot, mas não demonstra que a sessão tenha encerrado corretamente antes da reinicialização.

## 3. Artefato instalado

O APK foi gerado no Fedora a partir do commit indicado acima e transferido por Sam ao Moto G06 via My-CT.

- Caminho local do artefato: `android/app/build/outputs/apk/debug/app-debug.apk`
- SHA-256: `ec7b0b155a5c09372ac2471c48108a5de0e9ccd46155184c9170072b997275d4`
- Tamanho reportado: 32 MB.

Os dois commits que faltavam no checkout Fedora antes do build eram documentais; por isso o hash do APK permaneceu igual ao artefato anterior. A instalação/atualização no Moto G06 foi confirmada por Sam.

A autorização explícita previamente concedida por Sam para a possível migração Room schema 2 → 3 foi utilizada nesta instalação. Este relatório não presume nem afirma perda de dados; nenhuma evidência de perda foi relatada.

## 4. Revisão estática do código remoto

Arquivos principais examinados na branch:
- `android/app/src/main/java/com/samuel/androidepy/accessibility/CaptureOverlayController.kt`
- `android/app/src/main/java/com/samuel/androidepy/accessibility/CoordinateCaptureController.kt`
- `android/app/src/main/java/com/samuel/androidepy/accessibility/AndroidePyAccessibilityService.kt`
- `android/app/src/main/java/com/samuel/androidepy/accessibility/CoordinateCaptureRegistry.kt`
- `android/app/src/main/java/com/samuel/androidepy/bridge/AndroidBridgeAdapter.kt`
- `android/app/src/main/python/mobile/screen.py`
- `android/app/src/test/java/com/samuel/androidepy/accessibility/CoordinateCaptureControllerTest.kt`
- `docs/operations/P2_PYTHON_API.md`
- `docs/operations/P2_2B2_CAPTURE_SESSION_CONTRACT.md`

### 4.1 Interceptação dos toques: comportamento previsto pelo contrato

O overlay de seleção é uma janela `TYPE_ACCESSIBILITY_OVERLAY` de tela inteira (`MATCH_PARENT`). A raiz recebe um `OnTouchListener` que retorna `true`, registra a posição em `ACTION_UP` fora do painel e consome os demais eventos.

**Importante:** a interceptação dos toques fora do painel não é, por si só, um defeito de implementação. O contrato P2 e o checklist operacional dizem expressamente que, durante a seleção, o overlay intercepta os toques para transformá-los em pontos do mapa; ele não deve ser transparente aos eventos. Portanto, não é esperado que o usuário consiga operar normalmente o aplicativo que está por baixo durante a seleção. O requisito é que os controles do próprio painel funcionem e que a sessão possa ser encerrada com segurança.

O overlay atual não usa `FLAG_NOT_TOUCHABLE`, o que é coerente com a necessidade de receber os toques de seleção. Não se deve simplesmente adicionar essa flag ou tornar a janela pass-through: isso impediria a captura de coordenadas pelo mesmo mecanismo.

### 4.2 Controles do painel: callbacks presentes, mas condições de ação

A revisão encontrou listeners explicitamente registrados:
- **Adicionar ponto:** só age se já houver uma coordenada pendente e um nome não vazio, com até 80 caracteres; a aceitação também depende de `registry.addPoint()`.
- **Desfazer último:** só chama a remoção quando o contador local de pontos é maior que zero.
- **Concluir mapa:** só chama `onFinish()` quando existe pelo menos um ponto.
- **Cancelar:** sempre chama o callback de cancelamento.

O encadeamento de Cancelar está presente no código: o botão chama `onCancel`; o controlador associa esse callback à sessão e tenta executar `finish(CANCELLED)`, remover o overlay e notificar o callback terminal. Assim, a revisão estática não encontrou um callback de Cancelar ausente ou deliberadamente vazio.

As condições de Adicionar, Desfazer e Concluir podem explicar ações aparentemente inertes quando seus pré-requisitos não foram satisfeitos. Elas não explicam, sozinhas, a falha de Cancelar. O relato não permite determinar se todos os pré-requisitos de cada botão foram satisfeitos durante o teste.

### 4.3 Timer e timeout: ambos dependem da main Looper

Há dois mecanismos de prazo:
1. `CoordinateCaptureController` calcula um deadline monotônico com `SystemClock.elapsedRealtime()` e agenda atualizações/expiração pelo `HandlerCoordinateCaptureScheduler`, ligado à main Looper.
2. `AndroidePyAccessibilityService` agenda um timeout global pelo mesmo `mainHandler`.

Em condições normais, os callbacks devem atualizar o texto do timer e encerrar a sessão no prazo. Como os dois mecanismos dependem da thread principal, uma obstrução prolongada da main Looper poderia explicar conjuntamente timer congelado, controles sem resposta e timeout que não dispara.

**Isso é uma hipótese compatível com os sintomas, não uma causa raiz confirmada.** A inspeção dos caminhos apresentados não identificou, até aqui, um loop infinito ou uma espera explícita dentro do callback de atualização do timer ou dos listeners do overlay. É necessário continuar a revisão do ciclo de vida, do despacho de callbacks e de qualquer trabalho síncrono que possa alcançar a main Looper; não há evidência suficiente para atribuir a falha a um ponto específico.

### 4.4 Divergência concreta entre timeout público e duração interna

A API Python aceita `timeout_ms` entre 1.000 e 300.000 ms e a documentação define esse parâmetro como prazo total da captura. Separadamente, a sessão visual B2 possui duração de 15 a 300 segundos, com padrão de 120 segundos.

Na integração do serviço, porém, a chamada de `captureController.start()` usa sempre `CoordinateCaptureController.DEFAULT_DURATION_SECONDS` (120 segundos), sem derivar essa duração do prazo público. O timeout global continua usando o valor recebido.

Consequência: para uma chamada com `timeout_ms` superior a 120.000 ms, o controlador interno ainda expirará aos 120 segundos, antes do prazo total solicitado. Isso é uma divergência real entre o contrato documentado e a integração. **Não explica o caso executado**, que usou exatamente 120.000 ms, mas precisa ser corrigida ou o contrato precisa ser explicitamente ajustado antes de aprovar B3.

### 4.5 Cobertura automatizada não exercita o overlay real

O teste `CoordinateCaptureControllerTest` usa `FakeOverlay`. Esse fake implementa `show()`, mas não substitui `showSelection()`; portanto, a implementação padrão da interface apenas delega para `show()`.

Consequentemente, os testes de controller não exercitam:
- criação da janela Android real;
- dispatch de toque da raiz e do painel;
- listeners dos botões reais;
- atualização real do TextView;
- remoção do overlay pelo WindowManager no dispositivo.

A suíte valida a máquina de estados e o scheduler falso, mas não cobre a interação View/WindowManager que falhou fisicamente. Não foi localizado, entre os arquivos examinados, teste de instrumentação específico para `CaptureOverlayController`.

### 4.6 Remoção e falha de cleanup

O controlador tenta remover o overlay e, se a remoção lançar exceção, mantém o estado `FAILED` para permitir nova tentativa. O botão Cancelar também pode tentar novamente a remoção quando o estado já está `FAILED`.

Esse mecanismo é uma proteção útil, mas a UI não apresenta ao usuário uma indicação explícita de que a remoção falhou ou de que a sessão está em estado `FAILED`. Se a main Looper estiver bloqueada ou o callback do botão não for entregue, a tentativa de recuperação também não poderá ocorrer.

## 5. Achados e classificação

| ID | Achado | Classificação | Evidência |
|---|---|---|---|
| B3-F01 | A janela de tela inteira intercepta toques fora do painel | Comportamento previsto; não é defeito isolado | Contrato B2, checklist P2 e `CaptureOverlayController` |
| B3-F02 | Timer e timeout dependem da main Looper | Risco técnico / hipótese compatível com a falha | `CoordinateCaptureController` e `AndroidePyAccessibilityService` |
| B3-F03 | Callbacks dos botões existem; três ações possuem pré-condições | Revisão estática; causa da falha de Cancelar não determinada | `CaptureOverlayController` e `CoordinateCaptureController` |
| B3-F04 | `timeout_ms` aceita até 300 s, mas a duração interna é sempre 120 s | Divergência concreta de contrato/integração | `screen.py`, `AndroidBridgeAdapter` e `AndroidePyAccessibilityService` |
| B3-F05 | Testes JVM usam overlay falso e não exercitam Views/WindowManager | Lacuna de cobertura automatizada | `CoordinateCaptureControllerTest` |
| B3-F06 | Falha de remoção mantém overlay em `FAILED`, sem feedback visual explícito | Limitação de recuperação/diagnóstico | `CoordinateCaptureController` e `CaptureOverlayController` |

Nenhum dos achados acima comprova isoladamente a causa raiz do congelamento observado. O diagnóstico permanece parcialmente aberto até que o fluxo de callbacks e a execução na main Looper sejam examinados com maior profundidade e cobertos por testes dirigidos.

## 6. Próxima etapa recomendada

Antes de alterar o código ou pedir novo teste físico:

1. Inspecionar integralmente o caminho da Bridge e do AccessibilityService, incluindo agendamento, cancelamento, timeout, callback terminal e transições do registry.
2. Verificar se existe trabalho síncrono ou bloqueio indireto na main Looper durante a abertura/uso do overlay.
3. Revisar o comportamento real de dispatch de toque do `FrameLayout`, painel e botões, mantendo a interceptação externa que é exigida pelo contrato.
4. Resolver a divergência entre duração interna de 120 segundos e `timeout_ms` de até 300 segundos.
5. Acrescentar cobertura automatizada dirigida para callbacks e condições dos controles; quando apropriado, usar teste Android instrumentado para a janela/View real, sem ampliar desnecessariamente a suíte.
6. Somente depois da revisão e de correções aprovadas, gerar novo APK e planejar um reteste seguro do teste 2. Não repetir a captura com o APK atual.

Não executar os testes físicos 3–15 enquanto a falha crítica do teste 2 não estiver corrigida e o reteste controlado não for aprovado.

## 7. Estado final desta sessão

- Teste 1/15: **PASS**.
- Teste 2/15: **FAIL**.
- Testes 3–15: **não executados / bloqueados**.
- Recuperação do Moto G06 após reboot: **confirmada por Sam**.
- AccessibilityService após reboot: **Conectado**, conforme relato de Sam.
- Revisão estática: **parcialmente concluída; causa raiz ainda não confirmada**.
- Alterações de código: **nenhuma**.
- Validação física B3: **bloqueada**.
- Merge em `main`: **não realizado**.

A retomada deve começar pela continuação da revisão estática, e não por uma nova tentativa de captura no dispositivo.


---

## 8. Atualização posterior — reprodução diagnóstica e remediação (2026-11-28)

Sam confirmou que o overlay voltou a falhar **exatamente da mesma forma visível** que a falha física originalmente documentada. Esta reprodução não substitui nem reclassifica o Teste 2/15; é evidência adicional do mesmo defeito.

### 8.1 Evidência JSONL da reprodução

O arquivo de diagnóstico enviado por Sam contém a seguinte sequência:

- `capture.start_requested` com `timeout_ms=30000`;
- `capture.controller_start` com `duration_seconds=120`;
- `overlay.window_attached`;
- `capture.controller_active`;
- primeiro `capture.timer_tick`;
- `capture.controller_terminal` com `outcome=FAILED;failure=INTERNAL_ERROR`;
- `capture.overlay_removed`, `capture.terminal` e `capture.start_failed`.

A sequência ocorre em aproximadamente 75 ms. Não há `capture.scheduler_rejected` nem `capture.timeout_callback` antes do encerramento. Depois de `capture.start_failed`, o log registra toques e tentativas de Adicionar, Desfazer, Concluir e Cancelar. Mais tarde há novo `app.process_started` e reconexão do AccessibilityService.

A evidência confirma falha imediata no início e interação posterior com a View. Não demonstra congelamento da main Looper nesta reprodução, nem identifica quem iniciou a reinicialização do processo/aparelho.

### 8.2 Diagnóstico atualizado

O controlador tinha dois caminhos para `INTERNAL_ERROR` no primeiro ciclo: exceção em `overlay.updateRemainingSeconds()` ou rejeição do scheduler. A ausência de `capture.scheduler_rejected` torna a exceção de atualização a hipótese prioritária. O log original não preservava stack trace, portanto a classe/linha exata não pode ser afirmada retrospectivamente.

O método de atualização rejeitava a View quando `isAttachedToWindow` ainda era falso, embora `WindowManager.addView()` já tivesse retornado. A implementação passa a separar **aceite/ownership da janela** do estado transitório de anexação da View. A remoção passa a usar `WindowManager.removeViewImmediate()` para que o detach seja executado antes do retorno e verifica a pós-condição; se falhar mantendo a View anexada, o controller permanece em `FAILED` e conserva a referência para retry.

A API Android documenta `removeViewImmediate()` como a variação que invoca imediatamente `onDetachedFromWindow()` antes de retornar; também alerta que seu uso exige cuidado. Nesta implementação ela é restrita ao teardown explícito do overlay de acessibilidade, e a decisão é coberta por uma abstração de lifecycle testável. Fonte: [Android WindowManager API](https://developer.android.com/reference/android/view/WindowManager#removeViewImmediate(android.view.View)).

### 8.3 Correções adicionais incluídas

- Desativação dos controles mutáveis no início do encerramento; Cancelar permanece disponível para retry de remoção.
- Desfazer só atualiza o contador se o Registry confirmar a remoção.
- Timeout total passa a definir o tempo restante exibido na seleção B3, descontando a espera inicial; a duração B2 mantém seus limites próprios.
- Cancelamento assíncrono só é reportado como enfileirado quando `Handler.post()` aceita o callback; fallback local informa explicitamente que não houve despacho.
- Bridge distingue erro de JSON/argumento de falha interna.
- Registry mantém até 100 entradas terminais recentes, sem podar sessões em andamento.
- Diagnósticos de falhas de captura registram classe e frames limitados, sem mensagem de exceção, texto digitado, coordenadas ou nomes de pontos.

### 8.4 Estado após as alterações remotas

As correções e testes foram adicionados à branch `feat/p2-accessibility-automation` em dez commits totais, dentro do teto autorizado, sem merge em `main`. A suíte automatizada e o build ainda não foram executados após essas alterações. Não há APK novo validado.

**Estado físico permanece:** Teste 1/15 PASS; Teste 2/15 FAIL; testes 3–15 não executados/bloqueados. Nenhum reteste físico foi realizado após as correções remotas. A B3 continua bloqueada até testes no Fedora, build, revisão do diff e plano de reteste aprovado.


### 8.5 Fechamento remoto — limite de commits

A intervenção foi encerrada no commit HEAD final remoto da branch `feat/p2-accessibility-automation`, totalizando 10 commits desde o HEAD inicial de referência. O início da captura agora propaga a aceitação de despacho da main Handler e a Bridge devolve o estado observado no Registry; a instrumentação também registra `overlay.remove_requested` antes da operação de remoção.

Este fechamento é de implementação remota, não de validação. Testes automatizados e build permanecem pendentes de execução no Fedora. Nenhum APK foi gerado/validado nesta sessão e nenhum reteste físico foi realizado.


---

## 9. Reteste físico após remediação — 2026-11-28

**Dispositivo:** Moto G06 — Android 15 / API 35  
**Responsável pela execução:** Sam  
**Origem da evidência:** relato direto do usuário e consulta posterior pela API Python no próprio dispositivo.

### 9.1 Resultado do reteste do caso 2/15

O reteste do fluxo de captura foi executado após as correções e a instalação do APK atualizado. Os resultados observados:

- O módulo de diagnóstico iniciou e registrou eventos.
- O overlay foi apresentado corretamente.
- Em uma sessão com prazo de 30 segundos, a contagem regressiva avançou até zero; o overlay encerrou automaticamente e devolveu o controle da tela.
- Durante a seleção, os toques foram capturados como coordenadas.
- **Cancelar:** encerrou o overlay.
- **Adicionar ponto:** funcionou e habilitou a ação Concluir.
- **Concluir:** encerrou a sessão quando havia ao menos um ponto registrado.
- **Desfazer:** após adicionar um ponto, o contador passou de 1 para 0.
- Ao concluir uma captura sem pontos, nenhum mapa vazio foi encontrado pela consulta posterior à API Python, comportamento esperado pelo contrato.
- Em uma captura concluída com ponto, `list_coordinate_maps()` e `get_coordinate_map()` recuperaram o mapa pelo nome registrado e os campos `x_px`, `y_px`, `x_normalized` e `y_normalized`. Isso confirma persistência e leitura dos dados no dispositivo.

### 9.2 Classificação

**Reteste do caso 2/15: PASS**, limitado aos comportamentos acima efetivamente exercitados.

O resultado histórico original do Teste 2/15 permanece **FAIL** e não é reclassificado retroativamente. O reteste bem-sucedido é uma nova evidência após a remediação, para o mesmo caso de teste; não aumenta o total planejado de 15 testes.

### 9.3 Matriz de evidências deste reteste

| Comportamento | Resultado |
|---|---|
| Diagnóstico inicia e registra eventos | PASS |
| Overlay abre | PASS |
| Timer visual decrementa | PASS |
| Expiração encerra o overlay | PASS |
| Toques geram coordenadas | PASS |
| Cancelar encerra o overlay | PASS |
| Adicionar ponto | PASS |
| Concluir com ponto | PASS |
| Desfazer último ponto (1 → 0) | PASS |
| Concluir sem pontos não persiste mapa vazio | PASS |
| Mapa concluído é recuperável pela API Python | PASS |

### 9.4 Limites que permanecem

Este reteste não comprova por si só todos os critérios da bateria B3. Permanecem sem evidência física nesta sessão: seleção de múltiplos pontos em um mesmo mapa, desfazer entre vários pontos, nomes duplicados/validação de nomes, colisão de mapas, exclusão de mapas e cascata no SQLite real, reprojeção em contexto de display diferente e execução de `tap_point`. Também não se deve marcar os demais casos 3–15 como aprovados sem executar seus critérios específicos.

**Estado:** o reteste do caso 2/15 está aprovado no escopo descrito. A bateria física B3 continua parcial; os casos ainda não executados permanecem pendentes/bloqueados conforme seus critérios.


---

## 10. Bateria física complementar para encerramento da B3 — 2026-11-28

Por decisão de Sam, foram formalizados cinco testes físicos complementares no checklist operacional (seção 3.26). A execução será realizada no Moto G06 — Android 15/API 35 — após conferência do APK/HEAD e das condições de segurança.

| ID | Teste | Critério principal de aprovação | Estado |
|---|---|---|---|
| B3-PF-01 | Captura/persistência de múltiplos pontos | Três pontos nomeados recuperados com coordenadas pixel e normalizadas | **PASS** — 2026-11-28 |
| B3-PF-02 | Desfazer vários pontos | Contador 3 → 2 → 1; somente o primeiro ponto persiste | **PASS** — 2026-11-28 |
| B3-PF-03 | Nomes duplicados | Duplicidade de nome de ponto e de mapa é rejeitada conforme contrato, sem sobrescrita ou corrupção | **PASS** — 2026-11-28 |
| B3-PF-04 | Exclusão/cascata no SQLite real | Excluir mapa remove pai e linhas filhas no SQLite físico; ausência apenas na API não basta | **DIFERIDO** — dívida técnica futura, fora do gate atual |
| B3-PF-05 | Execução física de `tap_point` | Toque atinge o alvo nomeado correto usando mapa persistido | **PASS** — 2026-11-28 |

### 10.1 Resultado físico — B3-PF-01 (2026-11-28)

**Dispositivo:** Moto G06 — Android 15 / API 35  
**Resultado:** **PASS**, conforme relato direto de Sam.

- Foram registrados três pontos na mesma captura, cada um com nome distinto.
- Após concluir o mapa, `get_coordinate_map()` recuperou o mapa.
- O retorno continha as coordenadas em pixels e normalizadas dos três pontos nomeados.
- Sam confirmou o resultado como PASS.

**Limite da evidência:** a saída integral do objeto retornado não foi preservada nesta sessão; o relatório registra somente os fatos explicitamente confirmados pelo usuário. Não se afirma inspeção independente dos valores numéricos.

### 10.2 Resultado físico — B3-PF-02 (2026-11-28)

**Dispositivo:** Moto G06 — Android 15 / API 35  
**Resultado do critério principal:** **PASS**, conforme relato direto de Sam.

- Foram registrados três pontos.
- Duas ações de Desfazer produziram a sequência observada do contador: 3 → 2 → 1.
- Após concluir e consultar os mapas, somente a primeira coordenada permanecia registrada.
- Os pontos segundo e terceiro, removidos pelas ações de Desfazer, não reapareceram na persistência.

**Limite da evidência:** a tentativa de Desfazer com zero pontos não foi executada; permanece fora do PASS do critério principal. A saída integral do mapa não foi preservada nesta sessão.

### 10.3 Resultado físico — B3-PF-03 (2026-11-28)

**Dispositivo:** Moto G06 — Android 15 / API 35  
**Resultado:** **PASS integral**, conforme relato direto de Sam.

**Duplicidade de nomes de pontos**
- Durante uma mesma captura, o sistema rejeitou a tentativa de adicionar `PONTO_A` após o registro de `ponto_a`.
- A inclusão de `ponto_b` foi aceita.
- A consulta do mapa persistido retornou somente `ponto_a` e `ponto_b`; o ponto duplicado não foi persistido.
- O comportamento é compatível com `CoordinateCaptureRegistry.addPoint()`, que aplica `trim()` e compara nomes com `equals(ignoreCase = true)`.

**Colisão de nome de mapa**
- Sam executou no APK um script que tentou criar um novo mapa usando um nome já existente.
- A tentativa falhou antes de abrir o Overlay; o script terminou no estado `failed` e apresentou aviso pertinente informando o motivo.
- Não foi observada sobrescrita do mapa anterior.
- As duas verificações — duplicidade de ponto e colisão de mapa — foram aprovadas. O caso composto B3-PF-03 está integralmente PASS.

### 10.4 B3-PF-04 — Exclusão/cascata no SQLite real: dívida técnica diferida (2026-11-28)

**Estado:** **DIFERIDO**, por decisão explícita de Sam; não é PASS e não integra o gate operacional atual da P2.2-B.

- A implementação de `AppDatabase` confirma Room com banco `androide_py.db`, armazenado no espaço privado do aplicativo. A relação de mapa/pontos declara exclusão em cascata.
- A API Python pública não oferece consulta SQL, exportação do banco nem leitura direta das tabelas. Não foi identificado mecanismo já disponível para inspecionar o SQLite físico sem ADB.
- Sam decidiu deixar a comprovação física da cascata como dívida técnica para o futuro. Não haverá instrumentação temporária, alteração de código nem novo APK para este teste nesta etapa.
- A ausência do mapa na API, isoladamente, não comprova a remoção das linhas filhas. A dívida deverá ser retomada futuramente com método seguro e autorizado de inspeção sem ADB.

### 10.5 Resultado físico — B3-PF-05: execução de `tap_point` (2026-11-28)

**Dispositivo:** Moto G06 — Android 15 / API 35  
**Resultado:** **PASS**, conforme relato direto de Sam.

- O script abriu o Instagram pelo pacote `com.instagram.android` e aguardou cinco segundos.
- Executou `tap_point("B3-PF-03-teste_fisico_tap_point-2", "abrir_story")`; o toque atingiu o ponto calibrado e abriu o primeiro Story.
- Após nova espera de cinco segundos, executou três chamadas de `tap_point("B3-PF-03-teste_fisico_tap_point-2", "passar_story")`, com intervalos variáveis de 2 a 6 segundos entre os avanços.
- Sam confirmou que os toques seguiram as coordenadas corretas e acionaram as ações esperadas.
- O script verificou o campo `completed` no retorno de cada operação e interromperia a execução se algum toque não fosse concluído.

**Classificação:** este teste exercitou efetivamente `mobile.screen.tap_point(map_name, point_name)` com mapa e pontos persistidos. O resultado comprova a recuperação e utilização dos pontos nomeados no fluxo Python/Bridge, no contexto físico testado. **B3-PF-05: PASS.**

### 10.6 Regras e pré-condições

- Executar um caso por vez, registrar evidência e interromper diante de comportamento inesperado, perda de conexão, overlay preso, falha de persistência ou ação em alvo incorreto.
- Não usar ADB. B3-PF-04 está diferido como dívida técnica futura e não deve ser executado nesta etapa; qualquer retomada exige método seguro sem ADB e autorização explícita.
- Antes de qualquer instalação que possa acionar a migração destrutiva Room schema 2 → 3, comunicar novamente o risco de perda do banco local e confirmar a autorização para a instalação específica.
- Em B3-PF-03, conferir no contrato a regra de normalização/case dos nomes antes de executar; registrar o comportamento real, sem assumir sensibilidade ou insensibilidade a maiúsculas/minúsculas.
- Em B3-PF-05, usar apenas aplicativo/tela de teste controlada e alvo inofensivo, mantendo o contexto de display da calibração. Não usar botões destrutivos, pagamentos ou ações irreversíveis.

### 10.7 Critério de fechamento

O gate operacional da P2.2-B foi atendido em 2026-11-28: B3-PF-01, PF-02, PF-03 e PF-05 estão aprovados, com resultados registrados neste relatório. **P2.2-B: FECHADA operacionalmente nesta branch.** B3-PF-04 foi formalmente diferido por decisão de Sam e permanece não aprovado como dívida técnica futura, fora do gate; a prova física de `ON DELETE CASCADE` no SQLite real continua pendente. O Teste 2/15 original permanece FAIL histórico e seu reteste posterior PASS continua separado. Nenhum teste não executado foi marcado como aprovado. Este fechamento não realiza nem autoriza merge em `main`.


---

## 11. Reconciliação formal do estado — 2026-11-28

- P2.2-B/B3: fechamento operacional confirmado. B3-PF-01, PF-02, PF-03 e PF-05: PASS; PF-04: DIFERIDO, não aprovado, como dívida técnica de comprovação de `ON DELETE CASCADE` no SQLite real.
- P2.2-C: as operações `list_coordinate_maps`, `get_coordinate_map`, `delete_coordinate_map` e `tap_point`, reprojeção e validação de contexto estão presentes no código; testes automatizados e build debug foram reportados como aprovados. A evidência física confirma captura/persistência/listagem/consulta, nomes duplicados, `tap_point` e exclusão funcional por `delete_coordinate_map()` (PASS registrado na seção 12.5).
- Permanece sem evidência física registrada o comportamento diante de pacote/orientação/contexto de display divergentes; esse item foi deferido como dívida técnica. A exclusão funcional pela API foi validada com PASS, mas não substitui a prova SQLite de B3-PF-04.
- A pendência B3-PF-04 (verificação SQLite real) é distinta da validação funcional da API `delete_coordinate_map()`; uma não substitui a outra.
- P2.2-A recebeu PASS físico de `type_text()` no cenário Chrome/Moto G06 descrito na seção 12.4. O PASS não implica suporte universal. Nenhum destes registros autoriza merge em `main`.

As seções anteriores que descrevem a B3 bloqueada antes do reteste são histórico cronológico, não o estado atual.


## 12. Nova bateria física autorizada — 2026-11-29

A próxima execução física foi delimitada por Sam a dois testes. Os casos abaixo estão autorizados, mas **ainda não executados**; portanto, não possuem resultado PASS/FAIL.

### 12.1 P2.2-A — `type_text()` após navegação por pontos salvos

- Abrir o Instagram pelo script de teste.
- Executar dois `tap_point(map_name, point_name)` em pontos diferentes, preenchidos por Sam conforme o mapa/tela de teste.
- Executar `type_text(text)` com texto de teste preenchido por Sam.
- Usar um campo comum, focado e compatível com `ACTION_SET_TEXT`. A operação substitui o conteúdo atual; não testar append. Não usar campo de senha, sensível, numérico ou ambíguo.
- Registrar retorno/código de erro e observar o campo no Instagram. `completed=True` comprova o estado terminal reportado pela API Android, não por si só o efeito visual pretendido.

**Estado atualizado:** EXECUTADO — PASS no cenário descrito na seção 12.4. O procedimento abaixo é preservado como registro do plano autorizado à época.

### 12.2 P2.2-C — exclusão funcional por `delete_coordinate_map()`

- Criar/selecionar um mapa de teste descartável e confirmar sua existência por `get_coordinate_map()` ou `list_coordinate_maps()`.
- Executar `delete_coordinate_map(nome_do_mapa)`.
- Confirmar que o mapa não consta mais em `list_coordinate_maps()`.
- Confirmar que `get_coordinate_map(nome_do_mapa)` falha com `ScreenError(code="MAP_NOT_FOUND")`.
- Registrar retorno e evidência observável. Este caso valida o contrato funcional da API, não a remoção física das linhas filhas no SQLite.

**Estado histórico no momento da redação:** AUTORIZADO — PENDENTE DE EXECUÇÃO. O resultado posterior está registrado na seção 12.5.

### 12.3 Itens explicitamente deferidos

1. **B3-PF-04 — `ON DELETE CASCADE` no SQLite real:** dívida técnica deferida. A ausência do mapa na API não prova a remoção das linhas filhas; não executar nesta bateria.
2. **Divergências de pacote/orientação/contexto e reprojeção:** dívida técnica deferida. Não executar nesta bateria.

Os dois itens acima permanecem não aprovados, sem resultado PASS, e fora do escopo autorizado para esta rodada. A validação funcional de `delete_coordinate_map()` não substitui B3-PF-04. A execução destes casos não foi realizada por esta atualização documental.



### 12.4 Resultado físico — P2.2-A / `type_text()` — 2026-11-29

**Dispositivo:** Moto G06 — Android 15 / API 35  
**Aplicativo:** Google Chrome — pacote `com.android.chrome`  
**Mapa/ponto:** `teste_type_text` / `campo_de_texto`  
**Texto:** `type_text() -> ok`  
**Resultado:** **PASS**, conforme relato direto de Sam.

- O Chrome foi aberto por `launch("com.android.chrome")`.
- Após espera de 10 segundos, `tap_point("teste_type_text", "campo_de_texto")` atingiu o ponto calibrado e selecionou o campo de busca.
- Após nova espera de 10 segundos, `type_text("type_text() -> ok")` inseriu o texto exato no campo.
- O script verificou `completed is True` nos retornos de `tap_point()` e `type_text()`.
- O script continha um texto de console legado (“Abrindo Instagram...”), mas o pacote efetivamente aberto foi o Chrome. Foi utilizado apenas um toque, suficiente para focar o campo neste cenário.
- Sam confirmou visualmente o texto inserido e o sucesso do fluxo.

**Limite da evidência:** não foi anexada a saída integral do console; o registro se baseia no script fornecido e na confirmação explícita do usuário. O PASS cobre o campo comum de busca do Chrome no Moto G06, não todos os aplicativos ou tipos de campo.

**Estado atualizado da bateria:** P2.2-A / `type_text()` — PASS no cenário testado; P2.2-C / `delete_coordinate_map()` — AUTORIZADO, PENDENTE DE EXECUÇÃO. B3-PF-04 (cascata no SQLite real) e divergências de contexto/reprojeção permanecem dívidas técnicas deferidas e não aprovadas.


### 12.5 Resultado físico — P2.2-C / `delete_coordinate_map()` — 2026-11-29

**Resultado:** **PASS**, conforme confirmação direta de Sam.

- O script consultou os mapas persistidos e confirmou a existência do mapa escolhido antes de iniciar a exclusão.
- `delete_coordinate_map()` foi executada e os mapas removidos deixaram de constar no registro/listagem, conforme verificação realizada por Sam.
- Sam aproveitou a sessão para excluir outros mapas de teste acumulados e confirmou que também foram retirados do registro.
- O cenário negativo com nome incorreto/inexistente interrompeu a execução corretamente ao não localizar um mapa com o nome selecionado.
- O resultado comprova a exclusão funcional observável e o tratamento do alvo inexistente no fluxo testado.

**Limite da evidência:** a saída integral do console não foi anexada; o relatório registra o relato explícito do usuário e as verificações que ele informou ter realizado. A exclusão funcional não comprova diretamente `ON DELETE CASCADE` no SQLite real. B3-PF-04 permanece deferido e não aprovado. Divergências de pacote/orientação/contexto e reprojeção também permanecem fora da bateria aprovada.

**Estado da bateria física autorizada:** P2.2-A / `type_text()` — PASS no cenário testado; P2.2-C / `delete_coordinate_map()` — PASS no cenário testado. Dívidas técnicas deferidas permanecem explicitamente não aprovadas.


## 13. Fechamento da P2.2 — 2026-11-29

A P2.2-A/B/C está **FECHADA operacionalmente no escopo aprovado**. Os dois casos físicos adicionais autorizados foram executados: `type_text()` — PASS no campo comum de busca do Chrome/Moto G06 (seção 12.4); `delete_coordinate_map()` — PASS funcional no cenário documentado (seção 12.5). A bateria B3 permanece com B3-PF-01, PF-02, PF-03 e PF-05 aprovados e B3-PF-04 formalmente diferido.

**Dívidas técnicas que permanecem NÃO APROVADAS e fora do gate:**
1. B3-PF-04 — comprovação direta de `ON DELETE CASCADE` no SQLite real; a exclusão funcional pela API não comprova a cascata no banco.
2. Validação física de divergências de pacote/orientação/contexto e do comportamento de reprojeção.

O resultado é limitado aos cenários e ao dispositivo documentados; não declara compatibilidade universal. Esta atualização apenas reconcilia a documentação, sem novos testes/build ou alterações de código. Não houve merge em `main`.

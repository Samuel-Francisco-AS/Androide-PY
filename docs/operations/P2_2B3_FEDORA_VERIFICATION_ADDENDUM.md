# P2.2-B3 — Aditivo de verificação automatizada no Fedora

**Data:** 2026-11-28  
**Branch:** `feat/p2-accessibility-automation`  
**HEAD testado:** `030d3e5075ebd495f09852fa9a4adaacbfb4e2bc`  
**Dispositivo-alvo:** Moto G06 — Android 15 / API 35  
**Estado físico:** bloqueado; o reteste ainda não foi autorizado nem executado.

Este aditivo complementa e atualiza o estado de verificação descrito em:
- `P2_2B3_REMEDIATION_PLAN.md`
- `P2_2B3_PHYSICAL_VALIDATION_REPORT.md`

## 1. Resultados executados no Fedora

Após sincronizar o commit `030d3e5`, Sam executou a suíte Python e, depois da correção de assinatura Kotlin, os alvos Gradle `testDebugUnitTest assembleDebug`.

| Verificação | Resultado |
|---|---:|
| Suíte Python | **32 testes aprovados** |
| Relatórios JVM | 15 arquivos XML |
| Testes JVM | **82 testes** |
| Falhas JVM | **0** |
| Erros JVM | **0** |
| Ignorados JVM | **0** |
| `:app:compileDebugKotlin` | **Sucesso** |
| `testDebugUnitTest` | **Sucesso** |
| `assembleDebug` | **Sucesso** |

Saída final do Gradle: `BUILD SUCCESSFUL in 34s`; 55 tarefas acionáveis, 13 executadas e 42 atualizadas/em cache.

### Avisos de compilação

O Gradle apresentou somente avisos de APIs obsoletas:
- `defaultDisplay` em `AndroidePyAccessibilityService.kt` e `AndroidBridgeAdapter.kt`;
- `recycle()` em `AndroidePyAccessibilityService.kt`.

Esses avisos não impediram compilação, testes ou geração do APK. Não foram incluídas refatorações dessas APIs nesta intervenção.

## 2. Artefato gerado

- Caminho local: `android/app/build/outputs/apk/debug/app-debug.apk`
- Tamanho informado: **32 MB**
- Data/hora informada pelo Fedora: **28 nov, 19:12**
- SHA-256:

```
b28be125bb77226cea845402fe0dff547374b13ff6a10a68a472e39e6325f798
```

O hash identifica o artefato gerado no ambiente Fedora. Não significa que o APK tenha sido instalado ou validado no dispositivo.

## 3. Revisão estática após a correção

A branch remota foi conferida no HEAD `030d3e5075ebd495f09852fa9a4adaacbfb4e2bc`. A comparação com a referência `1a8d937b7d9d88abba571e2f0b1e560be91d2cd5` retorna 11 commits à frente e zero atrás: os dez commits da intervenção inicial e o commit corretivo de assinatura.

Na leitura dos pontos centrais do fluxo:
- `CoordinateCaptureOverlay.showSelection` e sua implementação usam o mesmo contrato `onRemoveLast: () -> Boolean`;
- o controlador mantém `FAILED` e a referência de recuperação quando a remoção do overlay lança exceção;
- a implementação do overlay registra `overlay.remove_requested` e distingue remoção confirmada de janela já destacada;
- a atualização do timer usa o ownership mantido pelo lifecycle, sem exigir que `isAttachedToWindow` já esteja verdadeiro no primeiro frame;
- os controles mutáveis da seleção são desativados no encerramento, enquanto Cancelar permanece disponível para retry.

Esta revisão é estática e limitada aos caminhos examinados. Os testes JVM usam fakes/abstrações e não substituem testes instrumentados do `WindowManager`, do dispatch real de toques ou validação no Android físico.

## 4. Estado físico — preservação do histórico

O resultado original não muda:
- Teste 1/15: **PASS**.
- Teste 2/15: **FAIL**.
- Testes 3–15: **não executados / bloqueados**.

A aprovação de Python, JVM e Gradle não reclassifica o FAIL original e não comprova que o defeito observado no Moto G06 foi resolvido. Não houve instalação do APK nem reteste físico após as correções.

**Não iniciar captura no dispositivo ainda.** A próxima etapa é preparar e revisar um protocolo de reteste estritamente limitado ao caso 2, com critérios de interrupção e recuperação definidos. A execução deve depender de autorização explícita de Sam. Não usar ADB, não executar os testes 3–15 e não provocar deliberadamente congelamento severo.

## 5. Conclusão

A etapa automatizada no Fedora está **aprovada**: 32 testes Python e 82 testes JVM passaram, sem falhas, erros ou testes ignorados; a compilação Kotlin e a geração do APK foram concluídas.

A etapa física B3 permanece **bloqueada / não confirmada**. A intervenção não deve ser considerada concluída em termos de validação do dispositivo até que o reteste controlado seja avaliado separadamente.

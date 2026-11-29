# P2 — Relatório operacional de implementação

**Projeto:** Androide PY  
**Branch:** `feat/p2-accessibility-automation`  
**Base:** `main`  
**Marco:** P2 — Automação de interfaces Android  
**Data do registro:** 2026-11-26  
**Estado (fechamento operacional em 2026-11-29):** P2.0, P2.1-A/B/C e P2.2-A/B/C concluídas no escopo aprovado. `type_text()` recebeu PASS físico no campo comum de busca do Chrome/Moto G06; `delete_coordinate_map()` recebeu PASS funcional no cenário documentado. P2.2-B fechada operacionalmente. Permanecem deferidas, não aprovadas e fora do gate: prova direta de `ON DELETE CASCADE` no SQLite real e validação física de divergências de contexto/reprojeção. P2.3, P2.4 e P2.5 ainda não iniciadas. Trabalho na branch `feat/p2-accessibility-automation`; sem merge em `main`.

## 1. Objetivo

Evoluir a Android Bridge do Androide PY para permitir que scripts Python interajam de forma controlada com interfaces de outros aplicativos Android, utilizando um serviço nativo de acessibilidade autorizado pelo usuário.

A P2 deve oferecer dois meios complementares de interação:

- **Geométrico:** operar em posições da tela por coordenadas, inclusive por meio de mapas visuais calibrados e reutilizáveis.
- **Semântico:** consultar e localizar elementos que a árvore de acessibilidade do aplicativo de destino efetivamente disponibiliza.

A lógica de automação continua Python-first. Kotlin hospeda a integração nativa e o serviço Android; os scripts recebem estruturas simples e resultados estáveis, nunca objetos Android arbitrários.

## 2. Baseline e contexto arquitetural

A P2 parte da branch `main` após a integração da P1.

A arquitetura existente estabelece:
- Kotlin e Jetpack Compose como host Android.
- Chaquopy/Python como runtime de automação.
- Android Bridge baseada em capacidades específicas e contratos Python estáveis.
- Acesso a APIs Android por adaptadores Kotlin, sem expor `Context`, `Activity`, `PackageManager` ou objetos Android arbitrários aos scripts.
- Shizuku/ADB/root como alternativas opcionais, não dependências do núcleo.
- Execução Python serial como política inicial; não interromper threads Python arbitrariamente.
- Scripts tratados como código confiável do usuário, sem alegação de sandbox universal.

A ADR-0004 já estabelece a Bridge baseada em capacidades e reconhece AccessibilityService como mecanismo apropriado para eventos e ações de interface autorizadas, sem prometer acesso irrestrito. A P2 concretiza essa direção e deve respeitar as limitações do Android.

A inspeção detalhada do código atual e a confirmação de versões/API Android são tarefas de P2.0; este relatório não presume detalhes ainda não verificados.

## 3. Decisões de escopo aceitas em 25/11/2026

### 3.1 Ordem de prioridades

| Prioridade | Escopo aceito | Objetivo |
|---|---|---|
| A — Interação | Cliques/toques, digitação, rolagem e Mapa de Coordenadas | Tornar possível executar ações essenciais em interfaces |
| B — Consulta e coleta | Consultar informações disponíveis, coletar dados, retornar ao Python, console e possível arquivo | Permitir automações orientadas por dados da interface |
| C — Leitura de elementos | Leitura estruturada e busca na árvore de acessibilidade | Oferecer identificação semântica mais elaborada |

A ordem é intencional: as ações fundamentais vêm primeiro; a consulta/coleta vem em seguida; a leitura completa da árvore e busca avançada são complementares.

### 3.2 Mapa de Coordenadas — parte da Prioridade A

O Mapa de Coordenadas foi aceito como ferramenta de calibração visual reutilizável, e não apenas como seletor pontual.

Fluxo pretendido:
1. Script abre o aplicativo de destino ou aguarda o usuário chegar à tela desejada.
2. Um timer configurável aguarda antes de ativar a seleção (30 segundos foi citado como exemplo).
3. Uma camada translúcida sobrepõe a interface de destino.
4. O usuário toca em uma posição e recebe indicação visual do ponto.
5. O ponto é nomeado e salvo; o usuário pode registrar vários pontos no mesmo mapa.
6. A camada pode ser concluída ou cancelada e deixa de interceptar toques.
7. O script recebe os pontos e pode reutilizá-los em execuções futuras.

A decisão aceita no ADR-0008 é usar `TYPE_ACCESSIBILITY_OVERLAY` associado ao AccessibilityService durante a captura explícita. A camada intercepta intencionalmente o toque durante a seleção; não é transparente aos eventos nesse intervalo. Não se solicita `SYSTEM_ALERT_WINDOW` para esse caso.

Modelo de coordenadas:
- armazenar x/y em pixels e normalizados;
- guardar largura/altura de referência e contexto de orientação/insets/densidade quando necessário;
- verificar compatibilidade antes de reutilizar;
- reconhecer que coordenadas normalizadas não corrigem mudanças de layout ou conteúdo.

O mapa poderá conter pontos nomeados (por exemplo, entrada, pesquisa, confirmar e rolagem) e ser salvo como perfil local reutilizável.

### 3.3 Consulta e saída de dados

A Prioridade B deve devolver dados em tipos Python simples e serializáveis para processamento em variáveis e exibição no console existente. A gravação em arquivo é desejada quando tecnicamente viável, mas depende de uma API de arquivos existente ou de uma extensão aprovada com destino/permissões/limites explícitos. Não se deve prometer exportação antes de verificar e implementar esse contrato.

### 3.4 Segurança e limites

- O usuário deve habilitar explicitamente o serviço nas configurações do Android.
- A aplicação deve explicar finalidade e capacidades e informar quando o serviço estiver indisponível.
- Não solicitar root, ADB ou Shizuku para o funcionamento central.
- Não prometer controle universal de aplicativos, telas seguras, campos protegidos ou conteúdo não exposto pela acessibilidade.
- Minimizar observação e coleta; não persistir conteúdo de tela automaticamente.
- Não registrar texto digitado ou conteúdo sensível em logs por padrão.
- Tratar desconexão, revogação, timeout e operação não suportada com erros claros.


## 3.1 Revisão técnica e conferência da arquitetura — 25/11/2026

A revisão documental e estática inicial foi realizada contra a branch `main` e o estado remoto da branch P2. O resultado detalhado, com evidências, arquivos inspecionados, referências oficiais e inconsistências documentais, está registrado em [P2_EXECUTION_CHECKLIST.md — Resultado da revisão técnica inicial](P2_EXECUTION_CHECKLIST.md).

### Baseline Git

- `main`: `205044caffc9df7acb94f43eb85cbeea0787d9f3`.
- `feat/p2-accessibility-automation`: `281060199fd68122ec0f0b762ccc8d7214a15ad0` antes do registro da revisão.
- A comparação indicou 5 commits à frente, 0 atrás; os únicos arquivos divergentes eram os documentos de abertura da P2. Nenhum código de produção foi alterado na branch.

### Situação técnica encontrada

- O manifesto atual declara somente a Activity principal e consultas de intents para abertura de apps. Não há AccessibilityService, configuração XML, autorização especial ou overlay implementados.
- `AndroidBridgeAdapter` implementa somente `device.get_info` e `apps.launch`.
- O runtime Chaquopy é singleton de processo e exige chamadas fora da thread principal.
- `ScriptExecutor` usa um único worker Python serial e fila limitada; a Bridge é configurada antes de cada execução.
- O módulo Python `mobile` usa um adaptador global e um catálogo de capacidades explícito, que hoje lista apenas as duas funções existentes.
- Não existe API `mobile.screen`, gateway nativo de acessibilidade, persistência de mapas de coordenadas ou API Python genérica para gravar arquivos.
- A arquitetura mantém Room/SQLite atrás de DAOs/repositórios Kotlin. A importação/exportação SAF da UI P1 não equivale a uma API Python de arquivos.
- Os testes existentes cobrem Bridge de apps, repositórios, parâmetros e runner; não há testes P2.

### Direção técnica a preservar

O serviço deverá ser gerenciado pelo Android e expor seu estado a um gerenciador application-scoped; o adaptador Python/Kotlin deverá depender de uma interface/gateway testável, não de uma Activity ou instância criada manualmente do Service. O worker Python pode aguardar uma operação nativa assíncrona com timeout, desde que o serviço processe comandos no handler apropriado e nunca bloqueie a thread principal. Usar request IDs, resultados serializáveis, erros estáveis, timeout, cancelamento lógico e serialização de gestos.

Separar toque geométrico por coordenadas de ação semântica por nó. Digitação depende de campo editável/foco e de suporte a `ACTION_SET_TEXT`; rolagem pode usar ações de nó ou gesto coordenado. Consultas devem produzir snapshots limitados de dados serializáveis, nunca expor nós Android ao Python nem reter referências obsoletas.

O Mapa de Coordenadas deve ser uma janela `TYPE_ACCESSIBILITY_OVERLAY` do serviço conectado, com captura intencional do toque durante a seleção, múltiplos pontos nomeados e persistência reutilizável. A persistência dos mapas foi decidida: Room existente, por repositórios Kotlin, dados mínimos e armazenamento privado, sem exportação/transmissão automática. Regras de backup/transferência ainda precisam ser configuradas e validadas na implementação. A API Python de arquivo de saída continua sem contrato aprovado.

### Compatibilidade e referências Android

A baseline observada no Gradle é minSdk 24, compileSdk/targetSdk 36, ABI arm64-v8a, Chaquopy 17.2.0/Python 3.13 e Kotlin 2.4.21. As referências oficiais consultadas indicam `dispatchGesture()` desde API 24 (exige `canPerformGestures`), `TYPE_ACCESSIBILITY_OVERLAY` desde API 22, `ACTION_SET_TEXT` desde API 21 e consulta da árvore condicionada a `canRetrieveWindowContent`. A documentação alerta contra `typeAllMask` indiscriminado e informa que a árvore pode mudar ou ficar obsoleta. O usuário confirmou por execução de `mobile.device.get_info()` no Moto G06 Android 15/API 35; o registro está detalhado na seção P2.0.5.

### Pendências documentais identificadas

Na revisão P2.0.10 foram confirmadas e corrigidas referências desatualizadas de status P1, a descrição de acessibilidade/`mobile.screen` ainda como fase futura genérica, o roadmap sem prioridades A/B/C e Mapa de Coordenadas, estados antigos dos ADRs-0003/0006, a política de retenção sensível ainda descrita como decisão aberta e referências antigas de preparação ainda pendente. O índice `docs/README.md` já continha os quatro contratos/relatórios P2 e a árvore ADR-0008/0009; foi conferido e mantido.

**Estado:** revisão documental/estática inicial concluída para P2.0.3 e P2.0.4. P2.0.5 ainda depende da confirmação do SDK real no Moto G06 e da conclusão da análise de lifecycle. Nenhum teste, build ou validação física P2 foi executado.

## 3.2 P2.0.5 — Baseline Android e lifecycle — 2026-11-25

### Baseline de build
Conferida estaticamente em `android/app/build.gradle.kts`: compileSdk 36, targetSdk 36, minSdk 24, ABI `arm64-v8a`, JVM target 17, Chaquopy 17.2.0/Python 3.13.

### Dispositivo físico
Sam executou `mobile.device.get_info()` no Moto G06 e reportou:
- Motorola `moto G06`, codinome `lagos`.
- Android 15, API 35.
- ABI `arm64-v8a`.
- Pacote `com.samuel.androidepy`, versão `0.1.0`, schema 1.

A versão real do dispositivo está, portanto, dentro da faixa suportada pela baseline configurada (API 35 >= minSdk 24). Este registro é evidência física reportada pelo usuário; não foi capturada diretamente pela integração de repositório.

### Compatibilidade das APIs
| Recurso | API mínima | Resultado com minSdk 24 / Moto G06 API 35 |
|---|---:|---|
| `ACTION_SET_TEXT` | 21 | API disponível; cada campo/app pode não aceitar a ação |
| `TYPE_ACCESSIBILITY_OVERLAY` | 22 | API disponível para overlay do AccessibilityService conectado |
| Consulta da árvore (capability) | 18 | API disponível; requer `canRetrieveWindowContent` |
| `dispatchGesture()` | 24 | API disponível; requer `canPerformGestures` |

Não há necessidade de elevar o minSdk para P2. O nível API não garante que todo aplicativo exponha seus elementos ou aceite operações de texto/gesto.

### Lifecycle aprovado como direção arquitetural
O Android gerencia exclusivamente o ciclo de vida do AccessibilityService; o usuário precisa habilitá-lo explicitamente nas configurações. Após o bind, o sistema chama `onServiceConnected()`. O serviço pode parar quando o usuário o desabilita ou quando chama `disableSelf()`; os callbacks de interrupção e desconexão devem limpar/atualizar o estado publicado pela aplicação.

A aplicação deverá:
- separar autorização habilitada de conexão efetivamente disponível;
- publicar conexão/desconexão em gerenciador application-scoped;
- registrar a instância apenas a partir dos callbacks do serviço e remover a referência na desconexão/encerramento;
- nunca instanciar manualmente o serviço ou reter Activity;
- solicitar somente capabilities necessárias a cada operação;
- serializar gestos, pois `dispatchGesture()` cancela gestos que já estejam em andamento;
- não interpretar retorno positivo de despacho como confirmação de que a interface de destino concluiu a ação.

Para o Mapa de Coordenadas, `TYPE_ACCESSIBILITY_OVERLAY` permanece a opção prioritária; a camada interceptará intencionalmente o toque durante a seleção. Não há requisito para adicionar `SYSTEM_ALERT_WINDOW` para esse overlay específico.

### Referências oficiais
- https://developer.android.com/reference/android/accessibilityservice/AccessibilityService
- https://developer.android.com/reference/android/accessibilityservice/AccessibilityServiceInfo
- https://developer.android.com/guide/topics/ui/accessibility/views/service

**Evidência e limites:** revisão estática do Gradle e documentação oficial; versão/API do aparelho confirmada por execução reportada pelo usuário. Nenhum teste automatizado, build APK ou validação física de funcionalidade P2 foi realizado nesta subetapa.

## 3.3 P2.0.6 — Protocolo assíncrono Python/Kotlin/AccessibilityService — 2026-11-25

O contrato completo e normativo foi publicado em [P2_ASYNC_PROTOCOL.md](P2_ASYNC_PROTOCOL.md), versão 1.

### Decisão de execução

A API Python inicial será síncrona do ponto de vista do script, para preservar uma experiência simples e sequencial. Internamente, a chamada será assíncrona: a Bridge Kotlin registra uma solicitação no gateway application-scoped, o gateway encaminha o comando ao handler do AccessibilityService e o callback completa um `CompletableFuture`. O adaptador aguarda com timeout finito exclusivamente no worker serial Python.

Essa escolha reutiliza o executor existente e não cria outro runtime Python, worker ou thread por chamada. O código atual confirma que o executor possui um único worker, configura a Bridge antes da execução e já executa Chaquopy fora da main thread.

### Contrato v1

- Solicitação/resposta trafegam como strings JSON versionadas; scripts não recebem objetos Android.
- Cada solicitação possui UUID `request_id`, operação, payload validado e `timeout_ms`.
- Resposta terminal contém `request_id`, `ok`, `result` ou `error` com código estável e mensagem.
- O prazo é calculado com relógio monotônico. O timeout abrange fila e execução.
- Timeout/cancelamento são lógicos: callbacks tardios são ignorados; uma ação já despachada pode continuar no Android e não há garantia de rollback.
- Autorização habilitada é distinta de serviço conectado. Interrupção/desconexão falha pendências; reconexão não restaura solicitações antigas.
- Gateway nativo mantém fila limitada a 16 solicitações; gestos são serializados e o slot físico só é liberado após callback terminal ou teardown.
- Resultado distingue aceitação do despacho, conclusão da API Android e efeito real na interface de destino.

### Compatibilidade Chaquopy/Android

A documentação oficial Chaquopy 17.2 informa que o GIL é liberado durante chamadas Python → Java. A documentação Android confirma `CompletableFuture` e `get(timeout, unit)` desde API 24, igual ao minSdk do projeto. O contrato não utiliza `completeOnTimeout`, introduzido na API 31. Portanto, a estratégia proposta não exige elevar minSdk nem adicionar dependência Kotlin.

### Estado e evidência

P2.0.6 foi concluída como definição documental e revisão estática. O contrato foi conferido contra `PythonRuntime`, `ScriptExecutor`, `AndroidBridgeAdapter`, `runner.py`, fachada `mobile`, contrato P0 da Bridge e contrato P0 de execução. Nenhum código de produção foi alterado; nenhum teste automatizado, build APK ou validação física foi executado.

Os ADRs-0008/0009 foram publicados na P2.0.9; a API pública e seus defaults foram definidos na P2.0.7. Ambos permanecem contratos/decisões, não funcionalidades implementadas.

## 3.4 P2.0.7 — Contrato público Python `mobile.screen` — 25/11/2026

O contrato público v1 foi publicado em [P2_PYTHON_API.md](P2_PYTHON_API.md).

A API será síncrona para os scripts e assíncrona internamente conforme o protocolo P2.0.6. Falhas operacionais serão representadas por `mobile.screen.ScreenError`, derivada de `RuntimeError`, com `code`, `retryable` e `request_id`. Erros locais de argumentos serão `TypeError`/`ValueError`. A API legada `mobile.apps.launch()` permanece inalterada.

A superfície definida inclui:
- Estado de autorização/conexão por `get_status()`, sem abrir Configurações nem solicitar autorização.
- Interação geométrica por `tap`, `type_text`, `swipe` e `scroll`, com pixels como padrão, coordenadas normalizadas opcionais e timeouts finitos.
- Mapa de Coordenadas por `capture_coordinates`, `list_coordinate_maps`, `get_coordinate_map`, `delete_coordinate_map` e `tap_point`; captura de vários pontos nomeados, persistência local e verificação de contexto conhecido.
- Retornos simples serializáveis e distinção explícita entre conclusão da API Android e efeito real no aplicativo de destino.

`type_text` atua apenas no campo focado por `ACTION_SET_TEXT`, substituindo o conteúdo atual; não há promessa de fallback universal. A primeira operação `scroll` é um gesto geométrico a partir do centro do display. Coordenadas normalizadas não garantem compatibilidade entre layouts.

O catálogo `mobile.capabilities` só deverá listar cada operação depois de sua implementação e testes. `API_VERSION = 1` permanece compatível por adição não disruptiva; a versão da biblioteca será atualizada quando o módulo for efetivamente implementado.

**Evidência:** commit documental `dc7e4673cccb1070b594805a9163d059bfdd6a41`; revisão estática contra os módulos Python atuais, testes host, Bridge Kotlin, executor serial e protocolo P2.0.6. Nenhum código de produção foi alterado; nenhum teste, build ou validação física foi executado.


## 3.5 P2.0.8 — Revisão de privacidade e segurança — 25/11/2026

A revisão foi publicada em [P2_SECURITY_REVIEW.md](P2_SECURITY_REVIEW.md). Foram examinados o manifesto, a Bridge, o runtime Python, o executor, runner, persistência Room, histórico, testes e ADRs aplicáveis. Na comparação feita no início desta revisão, a branch estava 20 commits à frente e 0 atrás de main; o diff então observado continha apenas documentação P2.

### Decisões
- Conteúdo comum pode ser lido sob demanda, quando explicitamente solicitado e disponibilizado pelo Android; não haverá coleta contínua nem persistência automática de snapshots.
- Campos sensíveis são bloqueados por padrão. A futura UI hospedeira deverá permitir consentimento expresso e separado para leitura e escrita, limitado à execução e ao aplicativo de destino. O script não pode conceder a própria autorização.
- A classificação usa sinais disponíveis e comportamento conservador; não existe garantia de detecção perfeita nem autorização para contornar proteções do sistema/app.
- Screenshots e notificações permanecem fora do escopo inicial da P2.
- Mapas guardam coordenadas e metadados mínimos em Room, no armazenamento privado, sem exportação ou transmissão automática.
- Overlay é temporário e removido em todos os caminhos terminais previstos.
- O adaptador não deve registrar conteúdo de interface. Foi identificada, porém, uma limitação P1: stdout/stderr, parâmetros e exceções/tracebacks são persistidos no histórico; scripts podem imprimir dados que obtiveram. Essa limitação não foi resolvida nesta subetapa.
- O produto não envia dados de acessibilidade automaticamente, mas scripts não possuem sandbox e podem utilizar rede/bibliotecas disponíveis ao processo.

### Evidência e limites

Revisão documental/estática concluída e documento publicado. Nenhum código de produção foi alterado; nenhum teste automatizado, build APK ou validação física P2 foi executado. A autorização sensível, classificação, overlay, política de retenção e persistência ainda precisam ser implementados e testados nas subetapas seguintes. As decisões arquiteturais foram registradas na P2.0.9 pelos ADRs-0008 e 0009; a harmonização dos documentos principais foi concluída na P2.0.10.


## 3.6 P2.0.9 — ADRs de arquitetura e segurança — 25/11/2026

Foram criados dois ADRs aceitos para orientar a implementação futura:

- [ADR-0008 — AccessibilityService, gateway e fronteira da Android Bridge](../adr/0008-accessibility-service-bridge-and-lifecycle.md): define lifecycle gerenciado pelo Android, gateway application-scoped, fronteira Python/Kotlin, uso do protocolo assíncrono, concorrência/gestos, overlay restrito, minimização e persistência Room por repositórios Kotlin.
- [ADR-0009 — Consentimento para dados sensíveis e retenção de saídas](../adr/0009-sensitive-data-consent-and-retention.md): define bloqueio sensível por padrão, autorizações separadas para leitura e escrita, escopo por execução/aplicativo, revogação, classificação conservadora, retenção efêmera por padrão de stdout/stderr/tracebacks em execuções que receberam acesso sensível e consentimento adicional para persistir essas saídas. Também consolida mapas mínimos e verificação explícita das regras de backup/transferência.

O índice `docs/adr/README.md` foi atualizado. As decisões foram conferidas contra ADRs 0001–0007, visão, arquitetura, roadmap, contratos P2.0.6/P2.0.7 e revisão de segurança P2.0.8.

**Evidência e limites:** ADR-0008 commit `c6b9be89327243ed6164e7b529474d918819a3d8`; ADR-0009 commit `f73f2b0729b683786c2ef4891872472413c06870`. Revisão documental/estática; nenhum código de produção foi alterado e nenhum teste, build APK ou validação física foi executado. Os ADRs estão aceitos como decisões de projeto, não validados por implementação. A harmonização documental dos documentos principais foi concluída na P2.0.10.

## 4. Decomposição aprovada

A decomposição de execução está detalhada no [Checklist Operacional P2](P2_EXECUTION_CHECKLIST.md). Por decisão de Sam em 25/11/2026, cada fase terá no máximo três subetapas de execução; requisitos internos permanecem como critérios verificáveis, não como entregas fragmentadas.

1. **P2.0 — Preparação, baseline e contratos:** leitura da documentação e código real, confirmação das versões/API, protocolo assíncrono, API Python, privacidade e ADRs.
2. **P2.1 — Fundação nativa e autorização**, dividida em:
   - **P2.1-A — Fundação nativa:** AccessibilityService, XML/manifesto, gateway application-scoped e lifecycle.
   - **P2.1-B — Autorização e integração:** explicação e acesso às configurações Android, estados `not_enabled`/`disconnected`/`connected`, política mínima de eventos e erros estáveis.
   - **P2.1-C — Testes e validação:** testes JVM/host, revisão integrada, build local e validação no Moto G06.
   
   Os nove requisitos originais P2.1.1–P2.1.9 foram mapeados nas três entregas e permanecem preservados no checklist.
3. **P2.2 — Prioridade A: interação e Mapa de Coordenadas:** toques/cliques, digitação, rolagem, gestos básicos e mapa visual com timer, overlay, múltiplos pontos, persistência e reutilização.
4. **P2.3 — Prioridade B: consulta e coleta:** snapshot/consulta sob demanda, estruturas Python, filtros, console, opção de arquivo e proteção de dados sensíveis.
5. **P2.4 — Prioridade C: leitura e identificação:** árvore limitada, atributos, busca semântica, referências temporárias e ações sobre elementos.
6. **P2.5 — Integração, testes e validação:** catálogo de capacidades, testes host/JVM, build, validação física no Moto G06, documentação e gate de integração.

A sequência preserva a prioridade funcional sem eliminar dependências técnicas: a fundação do serviço e o protocolo precisam existir antes das ações Python.

## 5. Critérios gerais de aceite

- Cada operação deve ter contrato Python documentado, tipos/retornos previsíveis, timeout e erros estáveis.
- O estado de autorização do AccessibilityService deve ser consultável e a revogação deve falhar de forma controlada.
- Cliques/toques, digitação e rolagem devem ser demonstrados individualmente no Moto G06.
- O Mapa de Coordenadas deve permitir selecionar e nomear múltiplos pontos, persistir o perfil e reutilizá-lo após reabrir o aplicativo.
- Coordenadas em pixels e normalizadas devem ser documentadas; mudanças de orientação/tela devem ser detectadas ou tratadas.
- Consulta/coleta deve retornar dados acessíveis ao Python e exibir resultado no console; arquivo de saída só será considerado aceito se sua implementação for incluída e validada.
- Leitura semântica deve respeitar limites de profundidade/tamanho e indicar quando o app não expõe os elementos.
- Testes host/JVM, build e validação física devem ser relatados separadamente.
- Nenhuma capacidade pode aparecer como implementada no catálogo mobile antes de existir e ter contrato/testes correspondentes.

## 6. Testes e validações

Nenhum teste P2 foi executado na abertura deste relatório.

| Categoria | Estado atualizado em 26/11/2026 |
|---|---|
| Revisão documental e arquitetural | P2.0.1–P2.0.10 concluídas documentalmente |
| Inspeção estática P2.1 | PASS — manifesto, XML, lifecycle, gateway, interrupção/desconexão e main thread revisados |
| Testes Python host | 13/13 PASS, conforme execução reportada por Sam |
| Testes JVM/Kotlin | PASS em `:app:testDebugUnitTest`, conforme execução reportada por Sam |
| Build APK | `:app:assembleDebug` PASS; build combinado com testes JVM: `BUILD SUCCESSFUL`, 32 s, 55 tarefas |
| Autorização/revogação no Moto G06 | PASS — card e estado do Android acompanharam habilitação/revogação |
| Force stop | Comportamento esperado do Android: autorização desabilitada pelo sistema; não é teste de reconexão com autorização preservada |
| Reinicialização normal | PASS — autorização preservada e card `Conectado` após reboot no Moto G06/Android 15 (API 35) |
| P2.2-A — núcleo de interação | Implementação, testes automatizados/build concluídos; validação física de `type_text()` PASS no Chrome/Moto G06 para campo comum; escopo limitado ao cenário observado |
| P2.3/P2.4/P2.5 | Não iniciadas |

Os resultados históricos da P0/P1 não são evidência de funcionamento da P2.

## 7. Fora do escopo

- NotificationListenerService e automação de notificações.
- Agendamento e execução recorrente.
- Workflows/fluxos visuais avançados.
- Dependência obrigatória de Shizuku, ADB ou root.
- OCR/captura de tela como requisito inicial do Mapa de Coordenadas.
- Contorno de permissões, políticas Android ou proteções de aplicativos.
- Controle universal de jogos, apps bancários, telas seguras ou componentes não acessíveis.

## 8. Riscos e questões técnicas a resolver

1. Viabilidade e comportamento de `TYPE_ACCESSIBILITY_OVERLAY` nas versões Android suportadas e no Moto G06.
2. Implementar e testar o protocolo assíncrono já especificado entre execução Python serial e serviço Android, evitando bloqueio da UI, callbacks tardios e chamadas indefinidas.
3. Limitações de `dispatchGesture`, ações de texto e ações de nós conforme API level e aplicativo de destino.
4. Conversão correta entre coordenadas físicas, densidade, orientação, barras do sistema, insets e área útil.
5. Persistência e versionamento de mapas de coordenadas sem criar acoplamento desnecessário.
6. Tratamento de dados sensíveis e limites de coleta.
7. Variação da árvore de acessibilidade entre apps, WebViews, componentes customizados e conteúdo desenhado.
8. Estratégia de testes que diferencie “gesto despachado” de “ação confirmada na interface”.

Esses itens não bloqueiam a criação da branch e dos documentos operacionais, mas devem ser resolvidos antes das respectivas implementações.

## 9. Integração

- Branch de trabalho: `feat/p2-accessibility-automation`.
- Base: `main`.
- Estado: branch criada e documentação operacional inicial publicada e conferida no GitHub.
- PR: ainda não criada.
- Merge: não realizado nem autorizado nesta etapa.
- Implementação: não iniciada.

## 10. Histórico de atualização

| Data | Alteração |
|---|---|
| 2026-11-25 | Abertura da P2; prioridades A/B/C, Mapa de Coordenadas na Prioridade A, decomposição e limites registrados conforme decisões de Sam. Checklist commit `8c23d5b79a9e6d0de86a4ce4287ed6c7996af302`; relatório commit `d8c2e409cf11077a8dd7da596a3380d339603eb8`; índice docs commit `3017ad8fa0983feb2d0950b366242eae0349786c`. |
| 2026-11-25 | P2.0.6: contrato assíncrono v1 publicado em `P2_ASYNC_PROTOCOL.md`; decisão de espera no worker Python com gateway Kotlin assíncrono; sem alterações de produção ou execução de testes/build. |
| 2026-11-25 | P2.0.8: revisão de privacidade e segurança publicada em `P2_SECURITY_REVIEW.md`; autorização sensível separada para leitura/escrita, minimização de dados e riscos residuais P1 documentados; sem alterações de produção ou execução de testes/build. |
| 2026-11-25 | P2.0.9: ADR-0008 e ADR-0009 publicados; fronteira AccessibilityService/Bridge, consentimento sensível e retenção independente de saídas formalizados; sem alterações de produção ou execução de testes/build. |
| 2026-11-25 | P2.0.10: visão, arquitetura, roadmap, ADRs/índices e contratos harmonizados com as decisões aceitas; sem alterações de produção, testes, build ou validação física. Próxima etapa: P2.1. |
| 2026-11-25 | Decomposição P2.1 simplificada por aprovação de Sam: os nove requisitos originais foram preservados e agrupados em P2.1-A (fundação nativa), P2.1-B (autorização e integração) e P2.1-C (testes e validação). Nenhuma implementação foi iniciada nesta atualização documental. |
| 2026-11-25 | P2.1-A: implementação inicial do AccessibilityService, configuração mínima, declaração no manifesto e gateway application-scoped publicada e revisada estaticamente. Sem build, testes automatizados ou validação física; esses gates permanecem pendentes. |
| 2026-11-25 | P2.1-A | Sam confirmou build local `:app:assembleDebug --no-daemon --max-workers=2`: `BUILD SUCCESSFUL` em 38 s (48 tarefas; 18 executadas, 30 atualizadas). Sem testes automatizados ou validação física nesta etapa. P2.1-A concluída quanto à implementação e compilação. |
| 2026-11-25 | P2.1-B | UI de autorização e status, estado Kotlin/Bridge interno, política de interrupção e códigos estáveis publicados e revisados estaticamente. Sam confirmou build local `:app:assembleDebug --no-daemon --max-workers=2`: `BUILD SUCCESSFUL` em 13 s; 48 tarefas (1 executada/47 atualizadas). Testes automatizados e validação física pendentes para P2.1-C; nenhuma API Python anunciada. |


## 3.7 P2.0.10 — Harmonização documental — 25/11/2026

A documentação principal e os contratos foram conferidos contra o checklist operacional, AGENTS.md, os ADRs-0003–0009, o estado final da P1 e as decisões aceitas na P2.0.6–P2.0.9.

### Correções harmonizadas
- README, visão, arquitetura e roadmap agora refletem P0/P1 concluídas e integradas, com as pendências P1 diferidas explicitamente preservadas.
- Roadmap detalha P2.0–P2.5 e as prioridades A (interação e Mapa de Coordenadas), B (consulta/coleta) e C (leitura/identificação), sem apresentar contratos como implementação.
- Arquitetura incorpora a fronteira pública mobile.screen, API Python síncrona/Kotlin assíncrono, lifecycle Android, gateway application-scoped, overlay restrito e política de segurança/retenção.
- ADR-0003 e ADR-0006 e o índice ADR foram alinhados às evidências finais da P1 e à decisão de mapas/retenção P2.
- Contrato Python e revisão de segurança deixaram de descrever decisões já aceitas como pendentes/abertas.
- Índice docs/README.md e árvore de documentos foram conferidos; links P2 e ADR-0008/0009 estão listados.

### Limites preservados
Os contratos continuam futuros: não existe ainda AccessibilityService, gateway, overlay, mobile.screen, persistência de mapas ou controles de consentimento. Screenshots, OCR e notificações continuam fora do escopo inicial; não há observação contínua. Scripts não possuem sandbox. Mapas dependem de validação futura das regras Android de backup/transferência. Em execuções com acesso sensível, saídas não serão persistidas por padrão; consentimento adicional será necessário para salvá-las, política ainda não implementada.

**Evidência e limites:** revisão documental/estática dos arquivos principais, contratos e ADRs; nenhum código de produção alterado, teste automatizado executado, build APK executado ou validação física P2 realizada. A P2.0.10 é documental e não conclui a P2.1.

## 3.8 P2.1 — Decomposição aprovada e início da P2.1-A — 25/11/2026

Por aprovação explícita de Sam, os nove requisitos iniciais de P2.1 foram agrupados em três subetapas: P2.1-A (fundação nativa), P2.1-B (autorização e integração) e P2.1-C (testes e validação). O mapeamento integral e os critérios de aceite estão no checklist operacional.

### CONFERE — P2.1-A

- Branch de trabalho: `feat/p2-accessibility-automation`; comparação com `main` confirmou 54 commits à frente e 0 atrás antes da atualização documental, com base `205044caffc9df7acb94f43eb85cbeea0787d9f3`.
- A branch continha somente alterações documentais da P2.0; o manifesto não declarava AccessibilityService, XML de configuração, gateway ou permissões de acessibilidade.
- `AndroidePyApplication` já é o ponto application-scoped para repositórios e `ScriptExecutor`; não há necessidade de criar outro contêiner ou runtime.
- `ScriptExecutor` mantém um único worker Python serial com fila limitada a 16 e injeta `AndroidBridgeAdapter` antes de cada execução. A P2.1-A não altera esse fluxo.
- ADR-0008 exige lifecycle gerenciado pelo Android, gateway application-scoped, nenhuma Activity retida, nenhum serviço instanciado manualmente e minimização de eventos/capabilities.
- A documentação oficial Android confirma que o sistema inicia o AccessibilityService após habilitação explícita pelo usuário, chama `onServiceConnected()` após o bind e exige intent-filter `android.accessibilityservice.AccessibilityService` e permissão `BIND_ACCESSIBILITY_SERVICE`. A configuração XML permite declarar capabilities como acesso ao conteúdo e gestos; essas capabilities não serão solicitadas na fundação inicial.
- O filtro inicial será limitado a `typeWindowStateChanged`, sem percorrer a árvore, ler texto, executar gestos ou manter coleta contínua. A capability de recuperar conteúdo e a de executar gestos ficam desabilitadas até as fases que implementarem essas operações.

### DEFINE — contrato da P2.1-A

Implementar exclusivamente:
1. `AndroidePyAccessibilityService` em pacote dedicado, com callbacks mínimos e sem processamento de conteúdo dos eventos.
2. XML de configuração sob `res/xml`, descrição curta para as configurações Android e filtro mínimo de mudança de janela.
3. Declaração do serviço no manifesto, protegida por `BIND_ACCESSIBILITY_SERVICE`, com intent-filter e metadata.
4. `AccessibilityGateway` application-scoped com referência volátil à instância conectada e estado de conexão observável internamente; registro apenas em `onServiceConnected()`, remoção idempotente e protegida por identidade em teardown.
5. Exposição do gateway por `AndroidePyApplication`.

Fora da P2.1-A: tela explicativa, abertura de Settings, consulta de autorização habilitada, estados públicos Kotlin/Python, erros operacionais da API, bridge `mobile.screen`, testes integrados e validação física. Esses pontos permanecem para P2.1-B/C conforme o checklist.

### Evidência e estado

A revisão documental e estática de entrada foi concluída. A implementação inicial foi publicada nos seguintes arquivos: `AndroidePyAccessibilityService.kt`, `AccessibilityGateway.kt`, `AndroidePyApplication.kt`, `AndroidManifest.xml`, `res/xml/accessibility_service_config.xml` e `res/values/strings.xml`. Commits de implementação: `9612bc04d8b03da5e2138948a9d428ae3c5c6d41`, `cbdb98fcb7fc5274cae1773d5f010e12d697b7e1`, `fc98ea2a41cf242409fab3adbc92f5cb13ff5588`, `aa61911ebbb793b87e0a8408281818971faac7cd`, `add80e659710fcff40a53b209d49b7cb7d38681e`, `7bdd832cbefd6c87b369905c21aef70f91b6ff37` e `9d5b8af5624142719a8712f39e7087b65929ef8b`.

**Conferência estática:** manifesto contém serviço exportado protegido por `BIND_ACCESSIBILITY_SERVICE`, intent-filter e metadata; XML solicita somente `typeWindowStateChanged`, declara `canRetrieveWindowContent=false` e `canPerformGestures=false`; serviço não lê eventos e registra/desregistra sua instância nos callbacks; gateway é application-scoped, usa referência volátil, estado interno `StateFlow` e limpeza protegida por identidade; nenhum `Activity`, novo worker ou runtime foi introduzido. Os arquivos remotos foram relidos após publicação.

**Build local:** Sam executou `cd android && ./gradlew :app:assembleDebug --no-daemon --max-workers=2` no Fedora em 25/11/2026. Resultado informado: `BUILD SUCCESSFUL` em 38 s; 48 tarefas (18 executadas, 30 atualizadas). Isso confirma compilação, não comportamento em runtime.

**Limites:** não há teste automatizado nem validação física registrada. O reconhecimento pelo Android, habilitação/revogação, reconexão e lifecycle em API 35 permanecem para a P2.1-C. P2.1-A está concluída quanto à implementação e ao build; a validação integrada da P2.1 permanece pendente.

## 3.9 P2.1-B — Autorização e integração: CONFERE / DEFINE / IMPLEMENTA — 25/11/2026

### CONFERE

- P2.1-A foi concluída quanto à implementação e ao build debug local; a validação física integrada continua reservada à P2.1-C.
- A UI principal é Compose em `MainScreen.kt`; a tela Biblioteca já possui espaço de configuração e usa Activity Result APIs.
- O serviço é declarado com filtro mínimo `typeWindowStateChanged`; não solicita acesso ao conteúdo de janelas nem gestos. A interrupção precisa invalidar a disponibilidade operacional sem iniciar coleta contínua.
- `AccessibilityManager.getEnabledAccessibilityServiceList(FEEDBACK_ALL_MASK)` fornece a lista de serviços habilitados; a identidade é conferida por package/class do serviço próprio. A conexão continua determinada exclusivamente pelos callbacks reais do serviço.
- `P2_ASYNC_PROTOCOL.md` e `P2_PYTHON_API.md` exigem distinção entre autorização e conexão, códigos estáveis e catálogo Python conservador.

### DEFINE

Implementar nesta subetapa:
1. Cartão na Biblioteca explicando finalidade e ativação/desativação manual, com botão explícito para abrir `Settings.ACTION_ACCESSIBILITY_SETTINGS`.
2. Estado Kotlin único e observável com `not_enabled`, `disconnected` e `connected`; combinar consulta do AccessibilityManager com lifecycle real, sem inferir conexão da autorização.
3. Atualizar o estado ao retornar das configurações. `onInterrupt()` invalida disponibilidade; somente o próximo evento de janela permitido restaura estado operacional. O payload do evento permanece intocado.
4. Preparar JSON interno na Android Bridge e definir códigos nativos estáveis, sem disponibilizar `mobile.screen` ou alterar o catálogo Python antes dos testes correspondentes.

### IMPLEMENTA

Implementação publicada:
- `AccessibilityGateway.kt`: recebe applicationContext, consulta a lista de serviços habilitados, publica `AccessibilityStatus` por StateFlow, separa autorização/conexão e trata interrupção.
- `AndroidePyAccessibilityService.kt`: encaminha somente o tipo do evento de janela permitido para restaurar disponibilidade após interrupção; não lê payload.
- `MainScreen.kt`: cartão de status na Biblioteca; a tela oficial de configurações só é aberta após toque explícito; status é atualizado no retorno.
- `AndroidBridgeAdapter.kt`: `getAccessibilityStatusJson()` interno, ainda não chamado pela fachada Python.
- `AccessibilityError.kt`: códigos estáveis de serviço não habilitado/desconectado/interrompido, operação não suportada, ação não suportada/rejeitada e timeout.
- `AndroidePyApplication.kt`: injeta applicationContext no gateway.

### CONFERE — revisão estática

Os arquivos publicados foram relidos. O catálogo `mobile.capabilities` permanece sem capacidades de tela; nenhum módulo público `mobile.screen` foi criado. A UI não habilita o serviço nem tenta alterar Settings sem ação do usuário. Não há leitura de conteúdo de janela, captura de tela, gesto, polling contínuo ou novo worker/runtime.

**Build local — evidência reportada por Sam:** em 25/11/2026, na branch `feat/p2-accessibility-automation`, após `git fetch origin`, `git switch feat/p2-accessibility-automation` e `git pull --ff-only` (branch atualizada, sem alterações a baixar), Sam executou em `android/` o comando `./gradlew :app:assembleDebug --no-daemon --max-workers=2`. Resultado: `BUILD SUCCESSFUL` em 13 s; 48 tarefas (1 executada, 47 atualizadas). O build foi realizado sobre o HEAD publicado `be5f91df1f868ab6f9071b3767385c3bf7f09288` (`be5f91d`).

**Limites e estado:** a compilação confirma que a implementação P2.1-B compila no ambiente Fedora, mas não comprova comportamento em runtime. Nenhum teste automatizado JVM/host nem validação física da P2.1-B foi registrado. A subetapa permanece em andamento quanto à validação integrada; P2.1-C continua responsável pelos testes e pelo Moto G06. Nenhuma API Python `mobile.screen` foi anunciada.

## 3.10 P2.1-C — Testes e validação: início — 25/11/2026

### CONFERE

- P2.1-B compila no Fedora conforme build local reportado por Sam; o resultado anterior é evidência da versão be5f91d, anterior aos ajustes de testabilidade descritos abaixo.
- A implementação inicial não tinha testes JVM específicos para o lifecycle do AccessibilityService.
- O gateway usa APIs Android (AccessibilityManager, ComponentName e callbacks de AccessibilityService), enquanto a lógica de transição entre autorização, conexão, interrupção e callbacks antigos pode ser isolada sem framework Android.
- O módulo já utiliza JUnit 4.13.2; não foi adicionada dependência de teste ou runtime.

### DEFINE

Manter a validação proporcional ao escopo P2.1: testar no JVM as regras determinísticas de estado/identidade e os metadados de erro; revisar estaticamente a integração Android; reservar o comportamento real de AccessibilityManager, habilitação, revogação e lifecycle do serviço para o Moto G06. Não adicionar Robolectric, instrumentação ou dependências externas nesta subetapa sem necessidade comprovada.

### IMPLEMENTA

- Criado AccessibilityLifecycleState.kt, reducer Kotlin puro e genérico, responsável pelas transições not_enabled, disconnected e connected, interrupção, retomada por sinal, revogação e proteção por identidade contra callbacks tardios.
- AccessibilityGateway.kt delega as transições ao reducer e serializa consulta de autorização e callbacks sob o mesmo lock, evitando que uma consulta de estado fique intercalada com a atualização de lifecycle.
- Criado AccessibilityLifecycleStateTest.kt: cobre estado inicial/autorização, conexão/interrupção/retomada, revogação, callbacks de instância antiga, desconexão e corrida entre nova conexão e callback de desconexão antigo.
- Criado AccessibilityErrorTest.kt: cobre códigos wire, política retryable e metadados de AccessibilityOperationException.
- Revisão estática do manifesto e XML: serviço declarado com BIND_ACCESSIBILITY_SERVICE, intent-filter e metadata; configuração limitada a typeWindowStateChanged, canRetrieveWindowContent=false e canPerformGestures=false. O serviço lê somente o tipo do evento e não inspeciona o payload.

### CONFERE — estado após implementação

Os arquivos Kotlin e testes foram relidos após publicação. A lógica pura é testável por JUnit local sem Robolectric. A integração Android real não é simulada por esses testes: a consulta ao registro de serviços habilitados, o bind/desbind, a interrupção do sistema e a atualização da UI precisam ser observados no dispositivo.

**Limites e pendências:** os testes JVM ainda não foram executados; os testes Python host existentes ainda não foram executados nesta subetapa; nenhum novo build foi executado após a extração do reducer e os testes. A validação física no Moto G06 permanece pendente. O build aprovado anteriormente de P2.1-B não substitui a compilação dos commits novos de P2.1-C. Nenhuma API Python mobile.screen foi criada ou anunciada.

## 3.11 P2.1-C — Execução automatizada e validação física parcial — 25/11/2026

### Testes automatizados e build

Após a correção do enum compartilhado `AccessibilityStatus`, Sam atualizou a branch `feat/p2-accessibility-automation` até o commit `552d2cd` e executou no Fedora, em `android/`:

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon --max-workers=2
```

**Resultado reportado:** `BUILD SUCCESSFUL` em 32 s; 55 tarefas (18 executadas, 37 atualizadas). A tarefa `:app:testDebugUnitTest` foi executada e concluiu com sucesso; `:app:assembleDebug` também concluiu com sucesso. Os testes Python host executados anteriormente nesta rodada passaram em **13/13** (`unittest discover -s app/src/test/python -v`). Não foi necessário adicionar dependências.

A tentativa anterior de build havia falhado antes de executar os testes JVM devido à ausência de `AccessibilityStatus`, removido acidentalmente durante a extração do reducer. A definição foi restaurada em `AccessibilityStatus.kt`, os valores wire receberam cobertura de teste e a execução seguinte passou.

### Validação física — Moto G06 / Android 15 (API 35)

**Relato de Sam, após atualizar o APK e executar o roteiro:**
1. Ao abrir a Biblioteca, o card apresentou **“Não Habilitado”**, coerente com o serviço ainda desativado.
2. Ao abrir as configurações de Acessibilidade, o Android exigiu permitir **funcionalidades restritas** para o aplicativo antes de habilitar o serviço. Após a autorização, ao retornar à Biblioteca, o card passou a indicar **“Habilitado”**.
3. Sam desativou o serviço nas configurações do Android; ao retornar, o card voltou a **“Não Habilitado”**.

**Resultado:** PASS para o ciclo físico de consulta do estado de autorização, habilitação e revogação, com atualização observável da UI.

**Fricção de instalação reportada:** para atualizar o aplicativo, Sam precisou desativar o Play Protect. Esse fato é registrado apenas como observação do ambiente/processo de instalação. Não é requisito funcional do Androide PY e não constitui recomendação para desativar proteções do dispositivo. O requisito de permitir funcionalidades restritas foi apresentado pelo próprio Android no fluxo de habilitação do serviço.

### Limites que permanecem

- A validação física confirma autorização habilitada/desabilitada e atualização do card. Não confirma ainda o estado operacional `disconnected` em uma desconexão inesperada, interrupção/retomada, reconexão do serviço ou comportamento após reabrir/reiniciar o aplicativo.
- Não foram testados gestos, leitura de conteúdo, digitação, captura de tela, overlay ou qualquer operação da futura API `mobile.screen`; essas capacidades continuam fora do que foi implementado nesta etapa.
- O catálogo Python permanece inalterado, sem anunciar `mobile.screen`.
- A P2.1-C permanece em andamento até a verificação de reconexão e reabertura/reinicialização, ou decisão explícita de Sam para adiar esses casos. Nenhuma integração em `main` foi realizada ou autorizada.

### Evidências desta rodada

- Testes Python host: 13/13 PASS, conforme resultado anterior reportado por Sam.
- Testes JVM + build: comando acima, `BUILD SUCCESSFUL`, 32 s, 55 tarefas.
- Validação física: relato explícito de Sam no Moto G06, Android 15/API 35.
- Checklist operacional atualizado em conjunto com esta seção.


## 3.12 P2.1-C — F2: Forçar parada e comportamento do Android — 26/11/2026

### Relato físico — Moto G06 / Android 15 (API 35)

Sam iniciou o teste com o card em `Conectado`, acionou **Forçar parada** em Configurações Android → Apps → Androide PY e reabriu o aplicativo. O card permaneceu em `Não Habilitado` mesmo após 30 segundos. Sam verificou nas configurações de Acessibilidade que o Android havia desativado a autorização do serviço. Ao habilitar novamente a autorização manualmente, o card retornou a `Conectado`.

### Revisão estática do aplicativo

Foram conferidos: `AndroidManifest.xml`, `res/xml/accessibility_service_config.xml`, `AccessibilityGateway.kt`, `AndroidePyAccessibilityService.kt`, `AccessibilityLifecycleState.kt`, `AccessibilityStatus.kt`, `AndroidePyApplication.kt`, `MainActivity.kt` e `MainScreen.kt`. Não foi encontrado código que desabilite o componente, revogue a autorização de Acessibilidade ou modifique configurações seguras do Android.

### Análise e classificação

O comportamento observado é consistente com o tratamento do Android/AOSP para pacotes submetidos a force-stop: o sistema remove o serviço de acessibilidade do pacote da lista de serviços habilitados. Assim, a autorização deixa de estar habilitada; o estado `Não Habilitado` apresentado pelo app corresponde ao estado reportado pelo sistema.

**Classificação: comportamento esperado da plataforma Android, não defeito do Androide PY.** Como a autorização foi revogada pelo sistema durante o procedimento, o teste não avalia reconexão com a autorização preservada e não pode ser usado como critério de PASS/FAIL de reconexão. Não se deve tentar contornar esse comportamento nem reabilitar o serviço automaticamente: a concessão de Acessibilidade pertence ao usuário e ao sistema operacional.

**Decisão:** nenhuma alteração de código. Registrar F2 como caracterização da plataforma, não como pendência de reconexão.

### Próximo teste físico — reinicialização normal

Sam aprovou somente o teste de reinicialização normal do Moto G06, mantendo a autorização habilitada antes do reboot. Após reiniciar, desbloquear o dispositivo, abrir o Androide PY e entrar na Biblioteca; conferir se a autorização continua habilitada e se o card retorna a `Conectado` sem intervenção manual nas configurações de Acessibilidade. Aguardar até aproximadamente 30 segundos e registrar separadamente o estado da autorização e o estado do card.

O teste ainda não foi executado. Nenhuma integração em `main` foi realizada ou autorizada; a branch de trabalho continua `feat/p2-accessibility-automation`.


## 3.13 P2.1-C — Reinicialização normal — PASS físico — 26/11/2026

### Relato de Sam — Moto G06 / Android 15 (API 35)

Antes da reinicialização normal, a autorização de Acessibilidade estava ativada e o card da Biblioteca apresentava `Conectado`. Após o aparelho reiniciar, Sam observou que a autorização permaneceu ativada e que o status continuou `Conectado`.

### Resultado

**PASS** para os critérios deste teste: a autorização foi preservada pelo Android e o serviço estava conectado após o boot, sem intervenção manual nas configurações de Acessibilidade. Trata-se de evidência física reportada por Sam no Moto G06 / Android 15 (API 35), sem generalização para todos os dispositivos Android.

### Fechamento da validação P2.1-C

Combinando as evidências já registradas — testes JVM e Python host, build debug, ciclo físico de habilitação/revogação, caracterização de Force stop como comportamento esperado da plataforma e reinicialização normal PASS — a validação da fundação nativa e autorização P2.1-C está concluída no escopo acordado.

**Limites preservados:** isso não valida gestos, leitura de conteúdo, digitação, captura de tela, overlay ou a futura API pública `mobile.screen`. Essas capacidades permanecem para as subetapas funcionais posteriores da P2. Nenhuma alteração de código foi necessária nesta rodada. Nenhum merge em `main` foi realizado ou autorizado.


## 3.14 — Fechamento P2.1-C e definição aprovada da P2.2 — 2026-11-26

### Estado consolidado

A P2.1-C foi concluída no escopo acordado. Evidências reportadas por Sam:

- `./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon --max-workers=2`: `BUILD SUCCESSFUL` em 32 s, 55 tarefas (18 executadas/37 atualizadas).
- Testes Python host: 13/13 PASS.
- Revisão estática de manifesto, XML, lifecycle, referências do serviço, interrupção/desconexão e ausência de bloqueio da main thread.
- Moto G06/Android 15 (API 35): habilitação e revogação PASS; Force stop caracterizado como comportamento do Android, que remove a autorização; reinicialização normal PASS, mantendo autorização e card `Conectado`.

Essas evidências não validam gestos, leitura de conteúdo, digitação, captura de tela, overlay ou API pública `mobile.screen`. Nenhuma operação de automação foi anunciada no catálogo.

### Decisões aprovadas para P2.2

1. Decomposição aprovada em três subetapas: **P2.2-A — Núcleo de interação**, **P2.2-B — Captura e persistência dos mapas**, **P2.2-C — Reutilização e validação integrada**. Escopos, critérios e testes constam no checklist operacional.
2. `type_text()` será implementado inicialmente apenas para campos comuns. Campos sensíveis e ambíguos serão bloqueados. Exceções por consentimento explícito para preenchimento sensível ficam para fase futura, conforme ADR-0009.
3. Os scripts e dados atualmente armazenados são apenas de teste e podem ser descartados. Para a mudança de schema Room da P2.2-B, a estratégia destrutiva existente é preferida se exigir menos trabalho e oferecer caminho mais simples/confiável. Não será criada migração de preservação apenas para conservar esses dados. O risco de perda deverá ser comunicado antes do APK que aplicar o novo schema.
4. Saneamento documental e atualização dos estados divergentes devem ocorrer antes da implementação da P2.2-A.

### Limites de autorização e execução

Na ocasião do registro (antes da nova autorização), a aprovação cobria somente saneamento documental. Em 26/11/2026, Sam autorizou explicitamente a implementação de código da P2.2-A na branch dedicada. Não autorizou P2.2-B/C, alteração de schema, merge ou alterações em `main`; build local e validação física permanecem a cargo de Sam.

## 3.15 P2.2-A — Implementação do núcleo de interação — 26/11/2026

### CONFERE
- Branch confirmada: `feat/p2-accessibility-automation`; HEAD de entrada `1bc677743b99197a42bd63e1fbc58189b9b87411`; comparação com `main`: 154 commits à frente, 0 atrás, merge-base igual ao HEAD da `main`.
- Foram relidos AGENTS.md, checklist, contratos Python/assíncrono, ADR-0008/0009, manifesto, serviço, gateway, Bridge, executor serial, runtime Chaquopy, módulos Python e testes relacionados.
- O projeto já possui um único worker Python serial e `CompletableFuture` é compatível com minSdk 24; não foi criado executor Python adicional nem solicitada nova dependência/permissão Android.

### IMPLEMENTA — arquivos publicados
- `AccessibilityOperationCoordinator.kt`: fila FIFO nativa limitada a 16 solicitações totais, correlação por UUID, prazo monotônico com `SystemClock.elapsedRealtime()`, espera finita via `CompletableFuture.get()` fora da main thread, cancelamento lógico e proteção contra callbacks tardios. Um gesto ativo mantém seu slot até callback terminal ou teardown, mesmo após timeout.
- `AccessibilityGateway.kt` e `AccessibilityError.kt`: verificação de autorização/conexão, encaminhamento e códigos estáveis para fila cheia, timeout, cancelamento, interrupção, desconexão e payload/operação inválidos.
- `AndroidePyAccessibilityService.kt`: `tap`, `swipe` e `scroll` via `dispatchGesture`; `type_text` consulta somente o campo atualmente focado e usa `ACTION_SET_TEXT`, sem fallback por teclas.
- `AccessibilityTextInputPolicy.kt`: allow-list conservadora para campos comuns de texto; bloqueia nós marcados como senha/sensíveis, variações de senha, campos numéricos, tipos desconhecidos, campos não focados, não editáveis ou desabilitados.
- `AndroidBridgeAdapter.kt`: envelope JSON v1, UUID, tipos estritos e timeout inteiro finito, com resposta estruturada; chamada bloqueante é recusada na main thread.
- `scroll(direction=...)` indica o movimento do conteúdo e despacha o gesto do dedo no sentido oposto. `tap` usa um traço mínimo de 1 px para evitar gesto de comprimento zero. Falhas de segurança/ação e falhas internas recebem códigos distintos.
- `accessibility_service_config.xml`: habilita `canPerformGestures` e `canRetrieveWindowContent`, mantendo somente `typeWindowStateChanged` como evento configurado.
- `mobile/screen.py`: API síncrona Python `get_status`, `tap`, `type_text`, `swipe` e `scroll`, com validação local e `ScreenError`.
- Testes adicionados: `AccessibilityTextInputPolicyTest.kt` (6 casos) e `test_screen_api.py` (9 casos). O catálogo `mobile.capabilities` foi intencionalmente mantido sem operações `screen.*` até execução/aprovação dos testes correspondentes.

### CONFERE — revisão estática
- A implementação preserva o serviço gerenciado exclusivamente pelo Android, gateway application-scoped, worker Python serial e fronteira JSON/DTO; não expõe nós Android à API Python.
- O conteúdo da janela é consultado apenas no momento de `type_text`, para localizar o foco de entrada; não há varredura de árvore, leitura de texto atual, OCR, screenshot ou monitoramento contínuo.
- O texto digitado não é incluído em logs do adaptador. A operação substitui o conteúdo do campo; string vazia pode limpar o campo, conforme o comportamento documentado de `ACTION_SET_TEXT`.
- A classificação de sensibilidade depende dos sinais que Android/aplicativos fornecem e não garante detectar semanticamente todo campo sensível. A política bloqueia categorias ambíguas, mas não é uma sandbox nem uma garantia universal de proteção.

### TESTES, BUILD E VALIDAÇÃO FÍSICA
- Testes da branch não foram executados nesta rodada; os arquivos de teste foram publicados. Uma execução isolada da lógica Python em harness temporário retornou 9/9, mas não substitui a execução da suíte oficial no checkout da branch.
- Nenhum comando Gradle foi executado pela integração remota; build debug e testes JVM permanecem pendentes de Sam no Fedora.
- Nenhuma operação foi validada fisicamente no Moto G06. Toque, deslize, rolagem e digitação comum permanecem pendentes de teste físico.
- Não houve alteração de schema Room, instalação de APK, merge, PR ou alteração em `main`.

### Commits da implementação
- Coordenador: `8eda85bd3091d5cb979dd26887ae6fc05d398e11`.
- Política de campo: `b2aeb3a7c6c323e4d2582f09fb2ebeb7b432405a`.
- Fachada Python: `caa51d972e58ee9578927abc8031fb61e21ce6bb`.
- Erros estáveis: `23709f38cab4961fb4e23c4c371a67be4b0dbfa2`.
- Gateway: `bb13c92870938fbd51685046e13119cce680c1ac`.
- Configuração XML: `ca89e4d4c422f94c36b5f61e6fdfdab52a14e209`.
- Serviço e operações: `0723c00c9fe6251f5969d93e0fcaa3c8e956dbb6`.
- Bridge: `8ff53217c181a806e41a32d8c3f2ec6eb00431f7`.
- Correção do limite da fila: `b2fd34bfe72a77b38db3104fcdea4abd22ebff1d`.
- Testes Python: `8cbd418bf5c8db724e4d0c3beaf068243198213f`.
- Testes JVM da política: `b402eff3903c5514c3ab0faf426a08dbc7968815`.
- Proteção contra interrupção/desconexão e ajuste de teardown: `7f36551919de5fb17efb519aaecec0f26da4f4aa`, `c8cecb584e52313a5680b1c701b343742f17e439`.
- Validação estrita de payload nativo, semântica de rolagem, traço mínimo do toque e classificação de falhas: `a0bcf6c03c48609dd68bc5d8d66bcc14b6530fb9`, `01e186c2ac3e0f358f2268b3d2946f03e3620ce8`, `6c506c8acf14c80f95fc7a89d3ee40d3555339fb`.

**Estado atualizado em 2026-11-28:** P2.2-A fechada administrativamente com ressalvas: testes automatizados e build aprovados, validação física parcial (4 PASS) e `type_text()` adiado. P2.2-B1 e B2 concluídas no escopo de implementação, revisão estática, testes JVM e build debug. B2 passou nos 63 testes JVM da suíte (16 específicos B2) e no build debug local. B3 permanece pendente; a verificação integrada da FK/cascata em SQLite real e a validação física do Mapa de Coordenadas/overlay ficam para a bateria final da B3.

## 3.16 P2.2-B1 — Modelo de dados e persistência Room: fechamento — 2026-11-28

### Implementação e revisão

B1 implementou as entidades `CoordinateMapEntity` e `CoordinateMapPointEntity`, relação referencial com `ON DELETE CASCADE`, índices de unicidade, DAO e repositório Kotlin, criação transacional de mapa/pontos e integração à instância Room existente. `AppDatabase` passou ao schema v3. A persistência permanece privada no Room; não há acesso Python direto nesta subetapa.

Arquivos centrais:
- `android/app/src/main/java/com/samuel/androidepy/data/CoordinateMapPersistence.kt`
- `android/app/src/main/java/com/samuel/androidepy/data/AppDatabase.kt`
- `android/app/src/test/java/com/samuel/androidepy/data/CoordinateMapRepositoryTest.kt`

Commits de implementação/correção: `088159a`, `2ab4f15`, `bcd0ced`, `70dc7eb` e `cf1d4c7`.

### Testes automatizados e build

Em 2026-11-28, Sam confirmou o checkout local na branch `feat/p2-accessibility-automation`, HEAD `cf1d4c7`, worktree limpa e sincronizada com `origin`. No diretório `android/`, executou:

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon --max-workers=2
```

**Resultado reportado:** `BUILD SUCCESSFUL` em 22 s; 55 tarefas (4 executadas, 51 atualizadas).

Os XMLs JUnit em `app/build/test-results/testDebugUnitTest/` foram conferidos por Sam:
- 9 suítes;
- 47 testes;
- 0 falhas;
- 0 erros;
- 0 testes ignorados;
- `CoordinateMapRepositoryTest`: 9 testes, 0 falhas e 0 erros.

### Limites e decisão de validação

A suíte `CoordinateMapRepositoryTest` usa um DAO fake. Ela valida regras e comportamento do repositório sob esse contrato, mas não comprova execução real do Room/SQLite nem a aplicação efetiva da FK `ON DELETE CASCADE`. Essa verificação integrada fica registrada como pendência para a bateria final da B3.

Por decisão explícita de Sam em 2026-11-28, a validação física do fluxo do Mapa de Coordenadas será concentrada ao final da B3, em vez de ser executada durante B1 ou B2. Nenhum APK foi instalado nem validado fisicamente nesta subetapa.

**Risco de instalação:** a alteração Room schema 2 → 3 mantém `fallbackToDestructiveMigration(true)`. Se a atualização acionar a migração destrutiva, todo o banco local `androide_py.db` poderá ser apagado, incluindo scripts, versões e histórico de execuções. Antes de instalar o APK com esse schema, o risco deverá ser comunicado novamente e Sam deverá decidir conscientemente.

### Resultado

**B1 concluída no escopo aprovado:** implementação, revisão estática, 47 testes JVM aprovados e build debug aprovado. A verificação de FK/cascata no SQLite real e a validação física integrada permanecem explicitamente atribuídas à bateria final de B3. A implementação B2 foi publicada; seus testes ainda aguardam execução local e o build permanece pendente. Não houve alteração em `main`, merge, instalação de APK ou anúncio de capacidades `screen.*`.


## 3.17 P2.2-B2 — Definição do contrato da sessão de captura — 2026-11-28

Sam aprovou o contrato registrado em [P2_2B2_CAPTURE_SESSION_CONTRACT.md](P2_2B2_CAPTURE_SESSION_CONTRACT.md). Decisões: overlay `TYPE_ACCESSIBILITY_OVERLAY` com indicador, timer e botão cancelar; duração configurável de 15 a 300 segundos, padrão 120; contexto inicial obtido somente de `event.packageName`, congelado antes da criação do overlay e ignorando o próprio app. A mudança do aplicativo em primeiro plano **não encerra a sessão**, não atualiza o pacote e não reinicia o timer. Encerramento normal por cancelamento explícito ou expiração; interrupção/desconexão e falhas operacionais são encerramentos de segurança.

Os controladores pertencem à instância conectada do AccessibilityService. A sessão não mantém ocupada a fila de operações pontuais nem o worker Python. B2 não inclui seleção/nomeação de pontos, persistência parcial, screenshots, leitura de conteúdo de tela, API pública Python ou anúncio `screen.*`. O contrato define estados, exclusividade, cleanup idempotente, causas de falha, 16 critérios de aceite e plano de verificação. **A implementação B2 está publicada e foi verificada localmente:** 16 testes JVM específicos passaram; a suíte completa registrou 63 testes, sem falhas, erros ou ignorados, e o build debug foi aprovado. Nenhuma validação física B2 foi realizada, por decisão de Sam; ela segue adiada para a bateria integrada final da B3. O risco Room schema 2 → 3 deverá ser comunicado antes de qualquer instalação de APK.


## 3.18 P2.2-B2 — Sessão de captura e overlay: implementação e revisão estática — 2026-11-28

**Arquivos de produção:**
- `CoordinateCaptureController.kt`: estados `IDLE/STARTING/ACTIVE/STOPPING/FAILED`, resultados terminais, exclusividade, limites/default de duração, relógio monotônico, timer, cancelamento, expiração, invalidação de callbacks tardios e retry de remoção.
- `CoordinateCaptureTargetTracker.kt`: fotografia do último pacote externo válido; ignora o pacote do Androide PY e limpa o valor em interrupção/desconexão.
- `CaptureOverlayController.kt`: janela `TYPE_ACCESSIBILITY_OVERLAY` com indicador, timer e botão Cancelar. A busca do WindowManager é tardia para que indisponibilidade seja tratada como falha de criação, não como falha ao conectar o serviço.
- `AndroidePyAccessibilityService.kt`: captura somente `event.packageName` para contexto nos eventos configurados, cria controladores no lifecycle da instância e encerra/limpa em interrupção, unbind e destroy. O método nativo interno de início é reservado à integração Bridge da B3; B2 não publica `screen.*`.

**Testes adicionados:** 14 testes de `CoordinateCaptureController` e 2 de `CoordinateCaptureTargetTracker` (16 no total), usando relógio e overlay falsos. Cobrem limites/default, contexto imutável, exclusividade, contagem regressiva, início do prazo após anexar overlay, cancelamento, expiração, callback tardio, interrupção/desconexão, falha de criação/remoção, retry de cleanup e idempotência.

**Revisão estática remota:** conferidos diff completo da B2, lifecycle, propriedade dos controladores, uso exclusivo de `event.packageName` além do filtro de tipo, ausência de leitura de nós/payload, timer com `SystemClock.elapsedRealtime()`, Handler da main thread, ausência de espera/bloqueio da fila Python, ausência de persistência parcial e ausência de novas permissões/capabilities. Manifesto e `accessibility_service_config.xml` permaneceram inalterados; não há `SYSTEM_ALERT_WINDOW`.

**Commits de implementação:** `8e7600fb9bf27623c8e6c9ce242004dd86adc435`, `674e2ff7138e046a34367c4602e7df38f7123900`, `fc009d6b999e8fa7e33ccebce0f93989cb32200a`, `f2218d01415a3ae5f2c448719a8c66fabaa2658e`, `60456fd0cf7ffb014316c61963ee896b018231c5`, `119b550b411094656bbb584414b5d95d24c70830`. Total: 6/7 commits permitidos para implementação.

## 3.19 P2.2-B2 — Verificação local e fechamento — 2026-11-28

Sam sincronizou a branch no Fedora e confirmou o checkout `27154e77cab2c18df0fdb7193f17b9a9f75d175c`, igual à referência remota, com worktree limpa. Executou a partir de `android/`:

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon --max-workers=2
```

**Resultado observado:** `BUILD SUCCESSFUL` em 34 s; 55 tarefas (11 executadas, 44 atualizadas). Os XMLs JUnit apresentados por Sam registram 11 suítes, 63 testes, 0 ignorados, 0 falhas e 0 erros. Os testes específicos B2 passaram: `CoordinateCaptureControllerTest` (14/14) e `CoordinateCaptureTargetTrackerTest` (2/2), totalizando 16/16. O APK debug foi gerado em `android/app/build/outputs/apk/debug/app-debug.apk` com 32 MB.

A compilação apresentou dois avisos não fatais de depreciação para `recycle()` nas linhas 423–424 de `AndroidePyAccessibilityService.kt`. Por decisão de Sam, as chamadas permanecem sem alteração; a justificativa e o comportamento por API estão registrados em [ARCHITECTURE.md](../ARCHITECTURE.md) e no [contrato B2](P2_2B2_CAPTURE_SESSION_CONTRACT.md).

**Fechamento:** B2 aprovada no escopo de implementação, revisão estática, testes JVM e build debug. Não houve instalação do APK nem validação física do overlay/serviço. A validação física integrada permanece reservada à bateria final da B3. Antes de qualquer instalação, Sam deverá receber nova comunicação e decidir explicitamente sobre o risco Room schema 2 → 3, que pode apagar `androide_py.db`. B3 não foi iniciada/autorizada por este fechamento.


## 3.20 P2.2-B3 — Plano operacional e decisões de execução — 2026-11-28

Sam autorizou a implementação B3 diretamente na branch remota `feat/p2-accessibility-automation`, com limite de até 8 commits para a execução de implementação. O limite não se aplica a correções posteriores da fase de testes. O checkout Fedora está desatualizado; por decisão de Sam, a sincronização ocorrerá após a implementação remota.

A B3 será uma única execução contínua, organizada por quatro checkpoints internos, sem aprovação/fechamento independente:
1. B3.1 — Núcleo de captura: seleção de múltiplos pontos, nomeação, validação, correção/refazer, conclusão e cancelamento.
2. B3.2 — Persistência e gerenciamento: Room, gravação atômica apenas de mapas completos, listagem, consulta, exclusão e metadados de calibração.
3. B3.3 — Integração: Android Bridge, protocolo assíncrono e API Python pública.
4. B3.4 — Verificação integrada: revisão estática, testes JVM/Python, build, documentação e bateria física autorizada.

Decisões aprovadas:
- A sessão de captura não ocupa a fila de operações pontuais e não bloqueia a thread principal Android.
- O serviço Android mantém o ciclo de vida da sessão; a conclusão/cancelamento/timeout é entregue por mecanismo de resultado próprio, correlacionado à solicitação.
- Preservar o pacote-alvo imutável capturado no início da sessão e o ciclo de vida B2.
- Separar `delay_ms` (espera inicial), duração da sessão B2 (15–300 s, padrão 120 s) e `timeout_ms` (prazo total). Não tratar esses parâmetros como equivalentes.
- Persistir exclusivamente por Kotlin/Room e somente após conclusão válida; cancelamento/falha descarta estado parcial; duplicidade não sobrescreve mapas.
- Não instalar APK durante esta execução. A migração Room schema 2 → 3 ainda usa `fallbackToDestructiveMigration(true)` e pode recriar `androide_py.db`; qualquer instalação requer comunicação prévia e autorização explícita.
- Validação física do overlay/fluxo e verificação da FK/cascata em SQLite real ficam reservadas à bateria integrada final da B3.
- A sincronização do Fedora será feita após a implementação remota, conforme decisão do usuário.

A implementação seguirá CONFERE → IMPLEMENTA → VERIFICA → CONFIRMA. Publicação/revisão estática, testes automatizados executados, build e validação física serão registrados como evidências distintas. Este registro documenta a autorização e as decisões; não declara qualquer item B3 implementado/testado.


## 3.21 P2.2-B3 — Autorização do handle assíncrono — 2026-11-28

Após análise da incompatibilidade entre o retorno síncrono originalmente documentado para `capture_coordinates()` e a decisão de manter o worker Python livre durante toda a coleta, Sam autorizou a mudança do contrato público para um handle assíncrono.

Contrato aprovado:
- `capture_coordinates(name, delay_ms=30_000, timeout_ms=120_000)` inicia/agendada a captura e retorna imediatamente `CaptureHandle`.
- O handle oferece `status()`, `result(timeout_ms=None)` e `cancel()`.
- O script pode continuar executando enquanto a sessão nativa está ativa. Somente chamada explícita a `result()` aguarda, no worker Python, com prazo finito.
- O ciclo da sessão não reserva a fila serial de operações pontuais.
- `delay_ms`, duração B2 (15–300 s; padrão 120 s) e `timeout_ms` mantêm semânticas distintas.
- O resultado é correlacionado por UUID e atravessa a Bridge somente como JSON/tipos simples.
- A documentação normativa foi alterada em `P2_PYTHON_API.md` e `P2_ASYNC_PROTOCOL.md`.

Autorização registrada. A implementação nativa/Python e a verificação permanecem pendentes nesta fase; este registro não declara a API funcional.


## 3.22 P2.2-B3 — Implementação publicada para verificação — 2026-11-28

A implementação remota foi publicada na branch `feat/p2-accessibility-automation`, sem alterações na `main`. Foram usados 7 dos 8 commits autorizados para a execução de implementação; o oitavo é documental. A sincronização do Fedora continua adiada por decisão de Sam até a publicação da implementação.

**B3.1 — Núcleo de captura (implementação publicada):**
- O overlay B2 foi estendido para um painel de seleção em tela cheia, com toque para posicionar, campo de nome, adicionar ponto, desfazer último ponto, concluir e cancelar.
- Nomes vazios, maiores que 80 caracteres e duplicados (case-insensitive) são recusados.
- O registry mantém pontos somente em memória até a conclusão. O usuário pode desfazer o último ponto e selecionar novamente.
- O controlador preserva o timer monotônico B2, a fotografia do pacote-alvo e o lifecycle do overlay. O terminal callback distingue conclusão, cancelamento, expiração e falha.
- O teste JVM de controller ganhou caso de conclusão explícita; foi criado teste JVM do registry para estado ativo, validação de nomes, remoção do último ponto, serialização, cancelamento e estado de persistência.

**B3.2 — Persistência e gerenciamento (implementação publicada):**
- O `AndroidePyApplication` expõe o `CoordinateMapRepository` Room e o `CoordinateCaptureRegistry`.
- A conclusão do overlay transita para estado `saving`; o repositório é chamado em dispatcher IO e usa a transação existente `insertMapWithPoints`.
- Somente a transação completa publica o resultado terminal. Cancelamento antes de `saving` descarta pontos; depois que a persistência começa, o cancelamento é recusado para não prometer rollback de uma transação já iniciada.
- Listagem, consulta, exclusão e serialização dos metadados de display foram conectadas à Bridge.
- Contexto inclui dimensões, densidade, rotação e insets; em API 30+ usa `WindowMetrics/WindowInsets`, com fallback de insets zero em versões anteriores.
- `tap_point` valida pacote-alvo e rotação e reprojeta coordenadas normalizadas para as dimensões atuais antes de despachar `screen.tap` pelo coordenador existente.

**B3.3 — Android Bridge e API Python (implementação publicada):**
- A chamada `capture_coordinates()` retorna imediatamente um `CaptureHandle` com UUID; a sessão não ocupa a fila de operações pontuais.
- O handle fornece `status()`, `result(timeout_ms=None)` e `cancel()`. Somente `result()`, quando explicitamente chamado, aguarda no worker Python; a main thread nunca aguarda.
- A Bridge fornece início, status e cancelamento do handle, além das operações de gerenciamento e `tap_point`.
- `delay_ms`, prazo total `timeout_ms` e duração visual B2 (15–300 s, padrão 120 s) permanecem semânticas distintas.
- O catálogo `mobile.capabilities` permanece sem novos `screen.*` até testes aprovados.

**Limites de verificação:** publicação no GitHub e revisão estática não comprovam compilação nem execução. Nenhum Gradle/JVM/Python test foi executado nesta sessão; nenhum APK foi instalado; nenhuma validação física foi realizada. A implementação aguarda sincronização local e a fase integrada de testes/correções. A bateria física no Moto G06 continua reservada ao final e exige autorização explícita. Correções posteriores na fase de testes não consomem o teto de 8 commits da implementação.

**Commits B3 (7 commits de implementação + 1 documental; 8/8 no total):**
- `3d3fc8e` — checkpoints e decisões operacionais.
- `2cdbbff` — contrato assíncrono do handle na API e protocolo.
- `07e3c22` — fachada Python inicial e testes de contrato.
- `3f9134b` — seleção, registry, persistência e Bridge.
- `81f57c1` — testes de controller/registry.
- `86bb726` — correções de integração e timeout.
- `5838a26` — estado saving, cancelamento seguro, insets e tracker thread-safe.

## 3.23 P2.2-B3 — Resultados de verificação automatizada e empacotamento — 2026-11-28

A implementação B3 publicada na seção 3.22 foi sincronizada por Sam no Fedora e submetida à verificação automatizada. Esta seção atualiza o estado de verificação; a seção 3.22 permanece como registro histórico do estado existente no momento da publicação, quando os testes ainda estavam pendentes.

### Resultados reportados por Sam

**Testes Kotlin/JVM**

Comando executado em `android/`:

```bash
./gradlew :app:testDebugUnitTest --no-daemon
```

Resultado final: `BUILD SUCCESSFUL`; 31 tarefas acionáveis (4 executadas, 27 atualizadas). A saída compartilhada não incluiu a contagem total JUnit, por isso este relatório registra o resultado do Gradle sem inferir um número total de testes.

**Testes Python**

Comando executado em `android/`:

```bash
PYTHONPATH=app/src/main/python \
python3.13 -m unittest discover \
  -s app/src/test/python \
  -p 'test_*.py' \
  -v
```

Resultado após a atualização do catálogo: 28 testes executados, todos aprovados (`Ran 28 tests`; `OK`). A saída detalhada confirmou, entre outros, os testes da API de tela, do runner, da API mobile e do catálogo de capacidades.

**Build Android final**

Após a atualização de `mobile.capabilities.py`, Sam repetiu o build:

```bash
./gradlew :app:assembleDebug --no-daemon
```

Resultado: `BUILD SUCCESSFUL in 14s`; 48 tarefas acionáveis (8 executadas, 40 atualizadas). O APK debug resultante está em `android/app/build/outputs/apk/debug/app-debug.apk`. O APK foi gerado, mas não instalado.

### Correções feitas durante a fase de testes

As falhas iniciais de compilação foram corrigidas em commits separados:
- `db5a3a9` — rejeição de alvo ausente antes dos callbacks.
- `c97fdf2` — propriedade `EditText.isSingleLine`.
- `15a708b` — callback de aceitação do ponto com retorno booleano.

Uma falha em `CoordinateCaptureRegistryTest.removeLastPointSupportsCorrectionBeforeCompletion` foi atribuída a uma expectativa incorreta do teste, não à regra de produção: a implementação permite remover pontos até a lista ficar vazia e só rejeita a remoção seguinte. O teste foi ajustado e publicado em `77ff610`.

A revisão final encontrou divergência no catálogo: `mobile.screen` já estava implementada e testada, mas o catálogo ainda não anunciava as operações. O catálogo foi atualizado em `9f7be0e` e a cobertura correspondente foi acrescentada em `b87f92d`. As dez capacidades anunciadas são `screen.get_status`, `screen.tap`, `screen.type_text`, `screen.swipe`, `screen.scroll`, `screen.capture_coordinates`, `screen.list_coordinate_maps`, `screen.get_coordinate_map`, `screen.delete_coordinate_map` e `screen.tap_point`. Todas estão marcadas como implementadas e dependentes da Android Bridge; `get_status` não exige autorização do usuário, enquanto as operações de interação e mapas exigem.

### Separação entre implementação e correções de teste

Os sete commits de implementação B3 e o commit documental, registrados na seção 3.22, respeitaram o limite de oito commits autorizado para aquela execução. As correções de compilação, o ajuste do teste e o alinhamento do catálogo ocorreram posteriormente na fase de verificação e não foram contabilizados como commits da implementação original.

### Limites da evidência

A aprovação dos testes JVM/Python e do build comprova a compilação e os comportamentos cobertos pelos testes automatizados, mas não comprova o comportamento integrado no aparelho. Em particular:

- Os testes de `CoordinateMapRepository` usam DAO fake; não demonstram Room/SQLite real, aplicação da FK `ON DELETE CASCADE` ou rollback real.
- Overlay, seleção por toque, nomeação, undo, conclusão, cancelamento, persistência real, exclusão/cascata, lifecycle, gestos e `tap_point` ainda exigem validação física.
- O contrato `CaptureHandle` e a integração Bridge/Python precisam ser exercitados no Moto G06 como fluxo integrado.
- Nenhum APK foi instalado e nenhuma validação física foi realizada nesta etapa.

### Autorização de migração Room schema 2 → 3

Em 2026-11-28, Sam concedeu autorização explícita para a instalação do APK na etapa física seguinte, ciente de que o banco do aparelho está no schema 2 e a branch utiliza schema 3 com `fallbackToDestructiveMigration(true)`. Se acionada, a migração destrutiva poderá recriar `androide_py.db`, apagando scripts, versões, histórico de execução e demais registros locais. A autorização está registrada para essa operação; ela não significa que a instalação ou migração já tenha ocorrido. O risco deverá ser comunicado novamente imediatamente antes da instalação.

### Resultado

**B3 aprovada quanto à implementação publicada, testes automatizados JVM/Python e empacotamento debug final. Validação física integrada pendente no Moto G06.** Não houve instalação de APK, migração do banco, validação física ou merge em `main`.


## 3.24 P2.2-B3 — Validação física inicial e análise da falha — 2026-11-28

A validação física foi iniciada no Moto G06/Android 15 (API 35), com o APK do commit `163b890cd2185538e82776647fc66359c6897257`, SHA-256 `ec7b0b155a5c09372ac2471c48108a5de0e9ccd46155184c9170072b997275d4`.

**Resultados reportados por Sam:**
- Teste 1/15 — inicialização e conexão da Acessibilidade: PASS.
- Teste 2/15 — início da captura/overlay: FAIL. O script iniciou sem erro, o overlay/painel apareceram e os toques foram mapeados. O timer permaneceu em 2 minutos; os controles não concluíram as ações esperadas; Cancelar não removeu o overlay; a sessão permaneceu por aproximadamente dez minutos e exigiu reinicialização forçada.
- Recuperação: após reboot, overlay removido, aparelho operacional e estado do serviço novamente `Conectado`.
- Estado da bateria: 1 PASS, 1 FAIL e 13 testes não executados. O teste 2 permanece FAIL; eventual repetição será reteste do mesmo caso, sem exceder 15 testes.

A revisão estática dos arquivos `CaptureOverlayController.kt`, `CoordinateCaptureController.kt`, `AndroidePyAccessibilityService.kt`, `CoordinateCaptureRegistry.kt`, `AndroidBridgeAdapter.kt`, `mobile/screen.py` e testes associados identificou:
1. A janela full-screen interceptar toques fora do painel é comportamento previsto pelo contrato de seleção, não defeito isolado.
2. Os listeners dos controles estão conectados; Adicionar, Desfazer e Concluir possuem pré-condições. O callback de Cancelar também está presente, portanto sua falha física ainda não tem explicação conclusiva.
3. O timer do controller e o timeout global dependem da main Looper. Um bloqueio prolongado dessa thread é hipótese compatível com o conjunto de sintomas, mas não foi comprovado nem localizado na revisão atual.
4. Há divergência concreta de contrato: `timeout_ms` aceita até 300.000 ms, mas a integração sempre inicia o controller com a duração padrão de 120 segundos.
5. Os testes JVM usam overlay falso e não exercitam Views, WindowManager ou dispatch de toque real.

Nenhuma alteração de código foi feita nesta etapa. A causa raiz continua aberta; a validação física está bloqueada e os testes 3–15 não devem ser executados até correção e reteste controlado. Os detalhes, limitações de evidência e próximos passos estão em [P2_2B3_PHYSICAL_VALIDATION_REPORT.md](P2_2B3_PHYSICAL_VALIDATION_REPORT.md).


## 3.25 P2 — Validação automatizada do diagnóstico persistente — 2026-11-28

Sam sincronizou a branch `feat/p2-accessibility-automation` do commit `163b890` até `e9ce93f` com `git pull --ff-only` e executou os testes Python e o Gradle no Fedora.

- **Python:** `python3.13 -m unittest discover ...` — 32 testes aprovados, 0 falhas e 0 erros (`Ran 32 tests`; `OK`). Os quatro testes de `mobile.diagnostics` passaram, assim como os testes existentes de `mobile`, runner e `mobile.screen`.
- **JVM + build:** `./gradlew testDebugUnitTest assembleDebug` — `BUILD SUCCESSFUL in 36s`; 55 tarefas acionáveis (19 executadas, 36 atualizadas). `compileDebugKotlin`, `testDebugUnitTest` e `assembleDebug` concluíram sem falha.
- **Avisos:** depreciações de `Display.defaultDisplay` nas linhas 244/256 de `AndroidePyAccessibilityService.kt` e linha 296 de `AndroidBridgeAdapter.kt`, além de `recycle()` nas linhas 643/644 de `AndroidePyAccessibilityService.kt`. Não impediram o build.
- **Artefato:** o comando inclui `assembleDebug`; não foram fornecidos hash nem tamanho do APK nesta execução.

Os resultados comprovam testes automatizados e build no Fedora, mas não instalação ou execução no Moto G06, criação do documento MediaStore, gravação durante overlay nem recuperação após reboot. A validação física do módulo de diagnóstico permanece pendente. A falha física B3 registrada em 3.24 continua aberta e os testes físicos 3–15 permanecem bloqueados até correção e reteste controlado. Evidências completas em [P2_DIAGNOSTICS_VALIDATION_REPORT.md](P2_DIAGNOSTICS_VALIDATION_REPORT.md).

---

## Conferência documental formal — estado da P2.2 em 2026-11-29

- **P2.2-A:** implementação, testes automatizados/build aprovados; `type_text()` recebeu PASS físico no campo comum de busca do Chrome/Moto G06, conforme seção de validação física.
- **P2.2-B:** B1/B2/B3 fechadas operacionalmente. B3-PF-01, PF-02, PF-03 e PF-05 foram aprovados no Moto G06; PF-04 foi diferido e não é PASS. O Teste 2/15 original permanece FAIL histórico, com reteste posterior PASS separado.
- **P2.2-C:** API/Bridge/Room, gerenciamento de mapas e `tap_point` implementados. Testes JVM/Python host e build debug aprovados conforme relato de Sam; a suíte Python host B3 registrou 28/28 PASS. A validação física comprova captura/persistência/listagem/consulta, múltiplos pontos, rejeição de nomes duplicados, `tap_point` e exclusão funcional por `delete_coordinate_map()` (PASS). A validação física de contextos divergentes/reprojeção foi deferida como dívida técnica. P2.2-C está fechada operacionalmente no escopo aprovado.
- **Catálogo:** `mobile.capabilities` anuncia dez operações `screen.*`. Isso representa implementação disponível, não garantia de autorização/conexão nem suporte universal por aplicativo.
- **P2.3, P2.4 e P2.5:** permanecem pendentes/não iniciadas. P2.5 é a integração e validação final, não deve ser confundida com os testes de B3.

Dívidas preservadas: (1) B3-PF-04 — prova de cascata no SQLite real, diferida e não aprovada; (2) validação física de divergências de contexto/reprojeção, diferida e não aprovada. Os PASS físicos de `type_text()` e `delete_coordinate_map()` encerram somente seus cenários documentados. O fechamento da P2.2 não autoriza merge em `main` nem declara toda a P2 concluída.

Esta seção prevalece sobre registros anteriores deste relatório que descrevem B3 como bloqueada antes do reteste e da bateria física complementar; tais registros são mantidos como histórico cronológico.


## Atualização de escopo da validação física — 2026-11-29

Por decisão de Sam, a próxima bateria física fica restrita a dois casos ainda não aprovados:

1. **P2.2-A — `type_text()`:** no Instagram, abrir o aplicativo, executar dois `tap_point()` em pontos distintos previamente calibrados e, em seguida, executar `type_text()` com texto de teste. A operação substitui o conteúdo do campo focado; o teste deve usar campo comum, editável, habilitado e compatível com `ACTION_SET_TEXT`. Resultado ainda pendente.
2. **P2.2-C — `delete_coordinate_map()`:** excluir um mapa de teste pela API e verificar a ausência em `list_coordinate_maps()` e o erro `MAP_NOT_FOUND` em `get_coordinate_map()`. Resultado ainda pendente.

**Dívidas técnicas deferidas fora desta bateria:**
- B3-PF-04: comprovação de `ON DELETE CASCADE` inspecionando diretamente o SQLite real. Não equivale ao teste funcional da API de exclusão.
- Validação física de divergências de pacote, orientação e contexto de display, e de reprojeção de coordenadas.

Esses itens continuam não aprovados e não são bloqueadores da bateria autorizada agora. P2.2-A só poderá registrar `type_text()` como validado após execução observada; P2.2-C continua aberta até a exclusão funcional ser validada. Não houve autorização para merge em `main`.


## Atualização de validação física — P2.2-A / `type_text()` — 2026-11-29

Sam executou o teste físico no Moto G06 / Android 15 (API 35), utilizando o Google Chrome (`com.android.chrome`). O script abriu o Chrome, aguardou 10 segundos, chamou `tap_point("teste_type_text", "campo_de_texto")`, aguardou mais 10 segundos e executou `type_text("type_text() -> ok")`. O usuário confirmou que o ponto calibrado selecionou o campo de busca e que o texto exato foi inserido. **Resultado físico: PASS para o cenário testado.** O script verificou `completed is True` nos retornos das duas operações. O rótulo textual “Abrindo Instagram...” permaneceu no print, mas não corresponde ao alvo real; o pacote executado foi o Chrome.

A P2.2-A não deve ser descrita como universalmente compatível: o PASS cobre um campo de texto comum no Chrome, no dispositivo e contexto registrados. A validação física de `type_text()` deixa de ser pendência para esse escopo. A validação funcional de `delete_coordinate_map()` foi concluída com PASS no cenário documentado. As dívidas técnicas deferidas — inspeção da cascata SQLite real e divergências de contexto/reprojeção — continuam fora desta bateria e não são aprovadas por este resultado.


## Atualização de validação física — P2.2-C / `delete_coordinate_map()` — 2026-11-29

Sam executou o script de validação no ambiente físico e confirmou PASS. Antes da exclusão, o script consultou a listagem e recuperou o mapa pelo nome configurado. A exclusão foi executada pela API pública `delete_coordinate_map()`. Após a operação, Sam conferiu o registro/listagem e confirmou que os mapas excluídos não permaneciam registrados. Também limpou mapas de testes anteriores acumulados. Como teste negativo, forneceu um nome incorreto/inexistente; o script interrompeu a execução corretamente ao não encontrar o mapa selecionado. O resultado confirma o comportamento funcional de exclusão e a proteção contra prosseguir quando o mapa não existe.

**Limite da evidência:** a saída integral do console não foi anexada; este registro se baseia no relato explícito de Sam sobre a execução, a inspeção do registro e o comportamento observado. A validação não comprova diretamente `ON DELETE CASCADE` no SQLite real. B3-PF-04 permanece dívida técnica deferida e não aprovada. As divergências de contexto/reprojeção também permanecem deferidas.


## Fechamento operacional da P2.2 — 2026-11-29

A P2.2-A/B/C está **CONCLUÍDA no escopo operacional aprovado**, na branch `feat/p2-accessibility-automation`:

- P2.2-A: implementação, testes automatizados e build aprovados; operações físicas de interação/gestos anteriormente registradas e `type_text()` com PASS no campo comum de busca do Chrome/Moto G06 (Android 15/API 35).
- P2.2-B: B1/B2/B3 fechadas operacionalmente; B3-PF-01, PF-02, PF-03 e PF-05 aprovados. B3-PF-04 permanece diferido.
- P2.2-C: implementação, testes JVM/Python host e build debug aprovados; `delete_coordinate_map()` recebeu PASS funcional no cenário documentado, incluindo verificação de mapa inexistente.

**Dívidas técnicas não aprovadas e fora do gate:** (1) comprovação direta de `ON DELETE CASCADE` no SQLite real (B3-PF-04); (2) validação física de divergências de pacote/orientação/contexto e comportamento de reprojeção. O fechamento não converte esses itens em PASS e não implica compatibilidade universal.

Esta atualização é documental: nenhum teste/build foi executado e nenhum código de produção foi alterado nesta rodada. A branch permanece separada de `main`; nenhum merge foi realizado ou autorizado.

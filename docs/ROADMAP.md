# Roadmap de Desenvolvimento

**Projeto:** Androide PY  
**Status:** P0/P1 integradas em `main`. P2.0, P2.1-A/B/C e P2.2-A/B/C concluídas no escopo operacional aprovado, na branch `feat/p2-accessibility-automation`. `type_text()` e `delete_coordinate_map()` receberam PASS físico nos cenários documentados. Permanecem deferidas e não aprovadas: prova direta de `ON DELETE CASCADE` no SQLite real e validação física de divergências de contexto/reprojeção. P2.3, P2.4 e P2.5 ainda não iniciadas. Sem merge em `main`.
**Estratégia:** entregas incrementais, testes automatizados e validação física.

## Diretrizes

- Cada marco deve produzir um resultado demonstrável.
- Não avançar com base apenas em compilação: validar o comportamento em dispositivo físico.
- Registrar decisões técnicas em ADRs.
- Manter o escopo pequeno o suficiente para diagnosticar falhas.
- Tratar capacidades Android como adaptadores incrementais.
- Revisar arquitetura e documentação quando evidências invalidarem uma premissa.
- Decompor fases somente quando a separação for realmente necessária para organizar entregas, dependências, critérios de validação ou riscos; quando necessária, adotar a decomposição mínima suficiente e evitar subdivisões artificiais.

## P0 — Runtime Python e Android Bridge mínima

**Objetivo:** provar que um APK Android consegue executar Python e invocar capacidades Android por uma API própria.

### Escopo
- Projeto Android nativo com Kotlin e Jetpack Compose.
- Integração inicial do Chaquopy.
- Tela simples com editor/campo de código, Executar e console.
- Execução fora da thread principal.
- Captura de stdout, stderr e exceções.
- API Python inicial `mobile.device.get_info()`.
- API Python inicial `mobile.apps.launch(package_name)`.
- Persistência local do script de teste.

### Critérios de aceite
1. APK instala e abre no dispositivo de validação.
2. Runtime Python inicializa.
3. Um script Python é executado a partir da interface.
4. stdout e stderr aparecem no console.
5. Exceção Python é apresentada sem encerrar o aplicativo.
6. Python consulta informações básicas do dispositivo.
7. Python inicia um aplicativo instalado por uma API Android autorizada.
8. Script permanece salvo após fechar e reabrir a aplicação.

### Fora do P0
- Editor profissional completo.
- Execução em segundo plano.
- Acessibilidade.
- Shizuku/ADB/root.
- Múltiplos workers.
- Workflow visual.
- Sandbox para scripts não confiáveis.

**Estado:** concluída e integrada em `main` por Squash Merge (PR #1). Testes host Python 10/10 e JVM/Kotlin 31/31 foram reportados como aprovados; os critérios funcionais foram validados fisicamente no Moto G06 por relato do usuário. Consulte `docs/operations/P0_IMPLEMENTATION_REPORT.md`.

## P1 — Biblioteca e gerenciamento de scripts

**Objetivo:** transformar a prova de conceito em um ambiente utilizável de criação e execução.

Entregas:
- Biblioteca local com pesquisa e operações CRUD: criar, importar, renomear, duplicar e excluir.
- Importação/exportação de arquivos Python UTF-8 pelo Storage Access Framework, com limite de 1 MiB para importação.
- Editor Compose com numeração de linhas e realce lexical básico de Python; não é uma IDE/parser completo.
- Metadados: descrição, tags e parâmetros declarativos tipados.
- Passagem dos parâmetros resolvidos ao script pelo dicionário Python `params`.
- Histórico inicial de versões imutáveis e restauração como nova versão.
- Registro persistente de execuções, status, parâmetros, horários, saída e falhas.
- Console atual e histórico consultável por script.
- Manifesto de dependências por script, com validação sintática local e política explícita de compatibilidade Chaquopy.
- Biblioteca `mobile` versionada e catálogo de capacidades implementadas, sem anunciar módulos futuros como disponíveis.
- Schema Room versão 2; durante o desenvolvimento, fallback destrutivo em versões incompatíveis conforme ADR-0007 (dados locais podem ser descartados).

**Limites:** não há instalação dinâmica genérica de pacotes PyPI no aparelho. Dependências adicionais precisam de distribuição compatível com Chaquopy/Python 3.13/ABI arm64-v8a e inclusão controlada no build. O editor oferece realce lexical, não análise semântica, autocomplete ou depuração.

**Estado:** concluída e integrada em `main` por Squash Merge da PR #2 em 25/11/2026. Testes host Python 13/13, testes JVM, build APK e validação física do escopo acordado no Moto G06 foram reportados como aprovados. P1-TF13 e cenários adicionais (tipo inválido, fila cheia, falhas de persistência, manifesto/dependências, desempenho do editor e fallback destrutivo específico) permanecem diferidos, não aprovados nem bloqueadores por decisão explícita do usuário. Consulte o checklist e o relatório P1.

**Gate:** ciclo completo de criar/importar, editar, salvar, executar com parâmetros, consultar versões e histórico validado no Moto G06; comportamento do banco após atualização incompatível documentado; testes automatizados e build aprovados.

## P2 — Automação de interfaces Android

**Objetivo:** permitir automações geométricas e semânticas por meio de um AccessibilityService nativo, habilitado explicitamente pelo usuário, mantendo Python como API pública e Kotlin como integração Android.

**Estado atual:** P2.0, P2.1-A/B/C e P2.2-A/B/C concluídas no escopo operacional aprovado. `type_text()` recebeu PASS físico no campo comum de busca do Chrome/Moto G06; `delete_coordinate_map()` recebeu PASS funcional no cenário documentado. P2.2-B está fechada operacionalmente. Permanecem deferidas e não aprovadas a prova de `ON DELETE CASCADE` no SQLite real e a validação física de divergências de contexto/reprojeção. P2.3, P2.4 e P2.5 ainda não iniciadas. Trabalho na branch `feat/p2-accessibility-automation`; sem merge em `main`.

### P2.0 — Preparação, baseline e contratos
- Confirmar código/branch, SDKs e dispositivo real.
- Definir protocolo interno assíncrono Python → Kotlin → AccessibilityService → resultado.
- Definir API pública síncrona Python `mobile.screen`, incluindo `ScreenError`, estados, operações geométricas e Mapas de Coordenadas.
- Revisar privacidade, consentimento, retenção e riscos residuais.
- Formalizar ADR-0008 (serviço, gateway, lifecycle e Bridge) e ADR-0009 (consentimento sensível e retenção).
- Harmonizar visão, arquitetura, roadmap, índices e contratos sem declarar funcionalidade futura como implementada.

### P2.1 — Fundação nativa e autorização

A execução está limitada a três subetapas:
- **P2.1-A — Fundação nativa:** classe AccessibilityService, XML e manifesto, gateway application-scoped e lifecycle gerenciado pelo Android. Implementação e build debug local concluídos.
- **P2.1-B — Autorização e integração:** UI explicativa e acesso explícito às configurações Android, estados `not_enabled`/`disconnected`/`connected`, política mínima de eventos e erros estáveis. Implementação, revisão estática e build debug aprovados.
- **P2.1-C — Testes e validação:** testes JVM/host, revisão integrada, build local e validação física no Moto G06. Concluída no escopo acordado: testes JVM e Python host 13/13 PASS, build debug PASS, habilitação/revogação PASS e reinicialização normal PASS. Force stop documentado como revogação executada pelo Android.

A configuração inicial da P2.1 recebia somente `typeWindowStateChanged`. Na P2.2-A, `canPerformGestures` e `canRetrieveWindowContent` foram habilitados, mantendo eventos mínimos. O conteúdo da janela é consultado somente para o campo focado em `type_text`; operações `screen.*` permanecem fora do catálogo até aprovação dos testes correspondentes.

### P2.2 — Prioridade A: interação e Mapa de Coordenadas

A execução foi aprovada em três subetapas:

- **P2.2-A — Núcleo de interação (CONCLUÍDA):** capabilities Android necessárias, coordenador/fila e protocolo operacional; `get_status`, `tap`, `type_text`, `swipe` e `scroll`; serialização de gestos, timeout/cancelamento lógico, fachada Python e catálogo de capacidades. Testes JVM/Python host e build debug aprovados. `type_text()` recebeu PASS físico no campo comum de busca do Chrome/Moto G06; campos sensíveis ou ambíguos permanecem bloqueados.
- **P2.2-B — Captura e persistência dos mapas:** B1/B2/B3 fechadas operacionalmente em 2026-11-28 após revisão, testes automatizados, build e bateria física complementar. Captura múltipla, desfazer, nomes duplicados, persistência e `tap_point` foram exercitados no Moto G06. B3-PF-04 (prova física de `ON DELETE CASCADE` no SQLite real) foi diferido por decisão de Sam e permanece dívida técnica não aprovada. O risco de migração Room schema 2 → 3 foi comunicado antes da instalação e a autorização foi registrada.
- **P2.2-C — Reutilização e validação integrada (CONCLUÍDA no escopo aprovado):** operações de listar/obter/excluir mapas e `tap_point`, reprojeção e validação de contexto implementadas; testes JVM/Python host e build debug aprovados. Validação física confirma captura/persistência/listagem/consulta, nomes duplicados, `tap_point` e exclusão funcional por `delete_coordinate_map()`. A validação física de divergências de contexto/reprojeção foi deferida como dívida técnica não aprovada.

**Restrições transversais:** não criar outro worker Python ou banco; não bloquear a main thread; não solicitar `SYSTEM_ALERT_WINDOW`; não implementar screenshot/OCR, monitoramento contínuo ou leitura semântica ampla nesta etapa. O overlay intercepta intencionalmente os toques somente durante a captura.

### P2.3 — Prioridade B: consulta e coleta
- Consultar conteúdo comum sob demanda, limitado à operação e ao mínimo necessário.
- Converter resultados em estruturas simples serializáveis para Python e console.
- Tratar campos sensíveis como bloqueados por padrão, com consentimentos independentes de leitura e preenchimento/alteração, concedidos pela UI e limitados à execução e ao app.
- Definir/implementar saída para arquivo somente após contrato explícito de API, destino, autorização e limites; não presumir API Python de arquivos existente.

### P2.4 — Prioridade C: leitura e identificação
- Expandir leitura controlada da árvore de acessibilidade, com limites de profundidade/quantidade/tamanho.
- Localizar elementos por atributos e ações que o app de destino efetivamente exponha.
- Manter referências de nós temporárias, sem persistir snapshots/árvores.
- Documentar apps/componentes que não expõem conteúdo ou recusam ações.

### P2.5 — Integração, testes e validação
- Anunciar capacidades apenas depois de implementação e testes correspondentes.
- Executar testes host/JVM, build APK e validação física no Moto G06, registrando cada categoria separadamente.
- Validar consentimento, revogação, logs, retenção, mapas, backup/transferência e limitações.
- Atualizar documentação e revisar o diff antes de propor integração em `main`.

**Decisões transversais P2:** a API dos scripts é síncrona, Kotlin é assíncrono internamente e a espera ocorre somente no worker serial Python; conteúdo comum é consultado sob demanda; campos sensíveis são bloqueados por padrão; consentimentos de leitura e escrita são independentes; saídas de execuções com acesso sensível não são persistidas por padrão e exigem consentimento separado para retenção; scripts não possuem sandbox e podem usar rede; screenshots, OCR e notificações ficam fora do escopo inicial; mapas são mínimos, locais e não exportados/transmitidos automaticamente. Consulte ADR-0008, ADR-0009 e os contratos operacionais P2.

**Gate P2:** nenhuma capacidade é considerada concluída apenas por existir no contrato. Exigir implementação, testes, build e validação física conforme critérios da subetapa; documentar limitações por app/versão Android. P2.2-A/B/C estão fechadas operacionalmente no escopo aprovado; dívidas técnicas deferidas permanecem não aprovadas e rastreadas. P2.3–P2.5 ainda não iniciadas.


## P-UI-UX — Reestruturação da interface e experiência de uso

**Natureza:** fase paralela e independente da P2; não integra sua numeração, sequência ou critérios de conclusão.

**Objetivo:** reformular a interface e a experiência de uso do Androide-PY, melhorando clareza, consistência, navegação, acessibilidade e eficiência dos fluxos sem comprometer as funcionalidades existentes.

**Etapas aprovadas:**

1. **Diagnóstico e Planejamento:** inventariar telas e fluxos existentes, identificar problemas de interface/usabilidade e definir requisitos e prioridades da reforma.
2. **Arquitetura e Identidade Visual:** estabelecer a organização da navegação, hierarquia de informação, padrões visuais e componentes reutilizáveis para a nova experiência.
3. **Implementação e validação:** aplicar a nova interface, integrar os fluxos existentes e validar comportamento, usabilidade e apresentação no dispositivo Android de referência.

**Diretrizes:** priorizar usabilidade sobre decoração; projetar para uso mobile; manter consistência entre telas e componentes; contemplar estados de carregamento, vazio, erro e indisponibilidade; preservar contratos e comportamentos funcionais já existentes. A reforma deve considerar as necessidades de interface previstas para P2.3, sem antecipar ou alterar o escopo funcional dessa fase.

**Estado:** P-UI-UX.1 — Diagnóstico e Planejamento e P-UI-UX.2 — Arquitetura e Identidade Visual **CONCLUÍDAS documentalmente em 2026-11-29**. A P-UI-UX.2 registrou a arquitetura do shell e dos três destinos, navegação global, arbitragem de gestos, organização das telas, contrato de salvamento/rascunho/execução, reuso seletivo do My-CT e identidade Industrial Futurista com tokens iniciais. A avaliação do Sora Editor concluiu pela viabilidade técnica preliminar e aprovou uma prova de integração, sem declarar a biblioteca integrada ou validada. A próxima etapa é P-UI-UX.3 — Implementação e validação. A fase permanece paralela à sequência funcional P2 e não altera seus escopos ou gates.

**Documentos de planejamento:**
- `docs/ui-ux/UX_REQUIREMENTS.md` — requisitos de experiência consolidados na P-UI-UX.1.
- `docs/ui-ux/P-UI-UX.2-ARCHITECTURE.md` — arquitetura de interface, gestos, telas, salvamento, identidade e critérios de aceite.
- `docs/ui-ux/VISUAL_DIRECTION.md` — direção Industrial Futurista e tokens visuais.
- `docs/ui-ux/SORA_EDITOR_EVALUATION.md` — análise de compatibilidade, licenciamento e plano de prova do Sora.
- `docs/adr/0010-sora-editor.md` — decisão arquitetural condicional sobre o editor.

**Gate:** nova experiência implementada e validada nos fluxos acordados, com regressões funcionais verificadas e limitações documentadas.

## P3 — Notificações e eventos

**Objetivo:** permitir automações acionadas por eventos selecionados.

Entregas:
- NotificationListenerService.
- Registro e revogação da autorização.
- Filtros por pacote e condições.
- Normalização de eventos.
- API Python `mobile.notifications`.
- Roteamento de eventos para automações inscritas.

**Gate:** evento autorizado recebido, filtrado e processado sem depender da interface aberta.

## P4 — Agendamento e execução em segundo plano

**Objetivo:** executar trabalhos locais programados com mecanismos Android apropriados.

Entregas:
- Integração com WorkManager.
- Integração com AlarmManager quando aplicável.
- Foreground Service para tarefas prolongadas elegíveis.
- Recorrências e execução única.
- Política de retries.
- Recuperação de estado após reinicialização quando suportada.
- Interface de estado e diagnóstico de agendamentos.

**Gate:** cenários de agendamento validados com documentação de atrasos, permissões e restrições por versão do Android/fabricante.

## P5 — Workflow Engine

**Objetivo:** compor automações em fluxos reutilizáveis.

Entregas:
- Modelos de workflow e etapas.
- Dependências sequenciais.
- Condições de sucesso/falha.
- Passagem de dados entre etapas.
- Repetição configurável.
- Cancelamento e tratamento de falhas.
- Logs por etapa.
- Visualização inicial do fluxo.

**Gate:** fluxos sequenciais e condicionais testados, inclusive em cenários de falha e retomada.

## P6 — Integrações avançadas opcionais

**Objetivo:** ampliar capacidades em dispositivos e ambientes que ofereçam mecanismos adicionais.

Entregas possíveis:
- Adaptador Shizuku.
- Operações ADB autorizadas.
- Detecção de disponibilidade e estado de conexão.
- Adaptador root, somente se houver justificativa e ambiente de teste.
- Catálogo de capacidades e alternativas.

**Gate:** cada adaptador deve ter documentação de pré-requisitos, permissões, riscos e testes próprios. O núcleo deve continuar funcional sem eles.

## P7 — Segurança, robustez e refinamento

**Objetivo:** preparar a plataforma para uso mais confiável e demonstração técnica.

Entregas:
- Modelo de confiança para scripts importados.
- Controles de recursos e execução.
- Estratégia de isolamento avaliada.
- Proteção de credenciais.
- Backup e restauração.
- Observabilidade e diagnóstico.
- Otimização de bateria e memória.
- Testes de regressão e compatibilidade.
- Documentação de instalação e demonstração.

**Gate:** riscos conhecidos documentados, testes críticos aprovados e limitações transparentes.

## Dependências entre marcos

```text
P0 → P1 → P2 → P3 → P4 → P5
                  │           │
                  └──── P6 ───┘
                         │
                         P7
```

A sequência é orientativa. P6 pode ser desenvolvido em paralelo após a estabilização das interfaces da Android Bridge. P7 é transversal e deve receber melhorias desde os primeiros marcos, mesmo que seu gate final ocorra mais tarde.

## Política de conclusão

Um marco só será considerado concluído quando:
- o escopo estiver implementado;
- os critérios de aceite forem verificados;
- os testes relevantes estiverem registrados;
- a validação física necessária estiver concluída;
- a documentação refletir o comportamento real;
- limitações e débitos conhecidos estiverem registrados.


### Atualização de validação física — 2026-11-29

- **P2.2-A:** `type_text()` recebeu PASS físico no Moto G06 / Android 15 (API 35), com campo comum de busca do Google Chrome. O ponto persistido foi acionado por `tap_point()` e o texto de teste foi inserido. O PASS é limitado ao cenário observado.
- **P2.2-C:** `delete_coordinate_map()` recebeu PASS físico: exclusão confirmada no registro/listagem e cenário com nome inexistente interrompido corretamente. O resultado é limitado ao comportamento funcional observado.
- **Dívidas técnicas deferidas:** comprovação direta de `ON DELETE CASCADE` no SQLite real e validação de divergências de contexto/reprojeção permanecem não aprovadas e fora da bateria atual.


### Fechamento operacional da P2.2 — 2026-11-29

P2.2-A, P2.2-B e P2.2-C foram concluídas no escopo operacional aprovado, com implementação, testes/build registrados e validações físicas correspondentes aos critérios acordados. `type_text()` e `delete_coordinate_map()` receberam PASS nos cenários documentados no Moto G06.

Permanecem como dívidas técnicas deferidas e não aprovadas: (1) comprovação direta de `ON DELETE CASCADE` no SQLite real; (2) validação física de divergências de pacote/orientação/contexto e comportamento de reprojeção. Esses itens não foram convertidos em PASS nem bloqueiam o fechamento operacional atual por decisão de escopo registrada. P2.3–P2.5 continuam não iniciadas; nenhum merge em `main` foi realizado ou autorizado.


## P-UI-UX — Reestruturação da interface e experiência

**Fase paralela à P2; não altera os contratos, sequência ou critérios de P2.3–P2.5.**

- **P-UI-UX.1 — Diagnóstico e planejamento:** concluída documentalmente em 29/11/2026.
- **P-UI-UX.2 — Arquitetura e identidade visual:** concluída documentalmente em 29/11/2026. Decididos shell de três destinos, menu global, console inferior, painel de parâmetros à direita, salvamento manual, confirmação de descarte/execução e identidade Industrial Futurista.
- **P-UI-UX.3 — Implementação:** em andamento na branch `feat/p-ui-ux-implementation`, baseada em `feat/p2-accessibility-automation`. Shell, biblioteca, editor, configurações e integração Sora foram implementados em código. `testDebugUnitTest` e `assembleDebug` passaram no workflow Android; a adoção definitiva do Sora permanece condicionada a IME/Gboard, lifecycle, gestos e desempenho físico no Moto G06. A fase não está encerrada e não foi integrada em `main`.

Critérios restantes: build debug/release e testes JVM aprovados; revisão de diff/licenças; validação física de navegação/gestos, salvamento e execução, teclado/IME, gavetas, histórico e Sora em documentos pequenos/médios/próximos de 1 MiB; evidências e limitações registradas. Ver [P-UI-UX.3 implementation report](ui-ux/P-UI-UX.3-IMPLEMENTATION.md).

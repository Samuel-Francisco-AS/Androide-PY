# Androide PY

**Uma plataforma local de automação Android programável em Python.**

Androide PY é um projeto experimental de aplicativo Android que permite criar, editar, organizar, executar e orquestrar automações Python capazes de interagir com recursos do dispositivo e, mediante autorizações apropriadas, com interfaces de outros aplicativos.

O projeto adota uma arquitetura *Python-first* com integração Android nativa: Python concentra a lógica de automação e orquestração; Kotlin fornece a integração com o sistema operacional, os serviços Android e a interface do aplicativo.

> **Status:** P0 e P1 concluídas e integradas em `main`. P2.0 e P2.1-A/B/C concluídas. P2.2-A, P2.2-B e P2.2-C concluídas operacionalmente no escopo aprovado em 29/11/2026, com testes automatizados, build e validações físicas registradas conforme cada subetapa. Permanecem duas dívidas técnicas explicitamente deferidas: comprovação direta de `ON DELETE CASCADE` no SQLite real e validação física de divergências de contexto/reprojeção. P2.3–P2.5 ainda não iniciadas. A P2.2 está fechada operacionalmente, mas a branch `feat/p2-accessibility-automation` ainda não foi integrada em `main`. A fase paralela P-UI-UX está em andamento: P-UI-UX.1 — Diagnóstico e Planejamento e P-UI-UX.2 — Arquitetura e Identidade Visual foram concluídas documentalmente em 29/11/2026; P-UI-UX.3 — Implementação e validação é a próxima etapa. Consulte o [roadmap](docs/ROADMAP.md) e os relatórios/checklists para o estado detalhado e as evidências.

## Objetivos

- Oferecer um ambiente local para criação e gerenciamento de scripts Python.
- Executar automações sob demanda, por agendamento ou em resposta a eventos.
- Disponibilizar uma biblioteca Python própria para recursos Android.
- Compor scripts em fluxos com dependências, condições e tratamento de falhas.
- Registrar execuções, logs e arquivos produzidos.
- Evoluir por módulos, mantendo permissões e capacidades explícitas.

## Arquitetura em poucas palavras

- **Android:** Kotlin e Jetpack Compose.
- **Runtime Python:** Chaquopy 17.2.0 configurado para CPython 3.13; execução validada no Moto G06 durante P0.
- **Persistência:** Room 2.8.5 sobre SQLite, com repositórios Kotlin para scripts, versões e execuções; schema P1 versão 2. O fallback destrutivo de desenvolvimento pode descartar dados locais, conforme ADR-0007; nenhum acesso Python direto ao banco.
- **Integração:** Android Bridge implementa `mobile.device.get_info()` e `mobile.apps.launch(package_name)` na base P1. A branch P2 implementa a fachada `mobile.screen` e as operações de mapas de coordenadas aprovadas, mas capacidades só devem ser consideradas disponíveis conforme o catálogo e as evidências registrados no checklist P2. Shizuku/ADB/root permanecem opcionais e fora do núcleo.
- **Execução:** executor Python serial, parâmetros via `params`, console por execução e histórico persistido; execução em segundo plano permanece em fase posterior.

A arquitetura completa, suas fronteiras e suas limitações estão documentadas em [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Documentação

| Documento | Conteúdo |
|---|---|
| [Visão do projeto](docs/PROJECT_VISION.md) | Problema, proposta, objetivos, escopo e princípios |
| [Arquitetura](docs/ARCHITECTURE.md) | Componentes, responsabilidades, comunicação e segurança |
| [Roadmap](docs/ROADMAP.md) | Marcos, entregas e critérios de validação |
| [Decisões arquiteturais](docs/adr/README.md) | Índice dos Architecture Decision Records |
| [Checklist operacional P0](docs/operations/P0_EXECUTION_CHECKLIST.md) | Fases, subetapas e evidências |
| [Build e testes P0](docs/operations/P0_BUILD_AND_TEST.md) | Sincronização e build sem ADB |
| [Plano de integração P0](docs/operations/P0_INTEGRATION_TEST_PLAN.md) | Testes host/JVM e roteiro físico |
| [Relatório P0](docs/operations/P0_IMPLEMENTATION_REPORT.md) | Entregas, evidências e validações da fundação |
| [Checklist operacional P1](docs/operations/P1_EXECUTION_CHECKLIST.md) | Subetapas, critérios de aceite e evidências da biblioteca |
| [Relatório P1](docs/operations/P1_IMPLEMENTATION_REPORT.md) | Decisões, implementação, testes e limitações da P1 |
| [Checklist operacional P2](docs/operations/P2_EXECUTION_CHECKLIST.md) | Decomposição, prioridades, contratos e evidências da P2 |
| [Relatório P2](docs/operations/P2_IMPLEMENTATION_REPORT.md) | Estado, decisões, riscos e validações da P2 |
| [Contrato Python P2](docs/operations/P2_PYTHON_API.md) | API `mobile.screen` e Mapas de Coordenadas |
| [Protocolo assíncrono P2](docs/operations/P2_ASYNC_PROTOCOL.md) | Comunicação interna Python/Kotlin/AccessibilityService |
| [Revisão de segurança P2](docs/operations/P2_SECURITY_REVIEW.md) | Consentimento, minimização, retenção e riscos P2 |
| [Contrato da sessão B2](docs/operations/P2_2B2_CAPTURE_SESSION_CONTRACT.md) | Sessão de captura, overlay, timer, lifecycle e critérios de aceite |
| [Requisitos de UX](docs/ui-ux/UX_REQUIREMENTS.md) | Requisitos das três telas e navegação global |
| [Arquitetura UI/UX](docs/ui-ux/P-UI-UX.2-ARCHITECTURE.md) | Shell, gavetas, salvamento e sistema visual |
| [Implementação P-UI-UX.3](docs/ui-ux/P-UI-UX.3-IMPLEMENTATION.md) | Entregas, validações e pendências da implementação |
| [Requisitos de UX](docs/ui-ux/UX_REQUIREMENTS.md) | Estrutura das telas, fluxos, navegação e requisitos transversais |
| [Direção visual](docs/ui-ux/VISUAL_DIRECTION.md) | Identidade Industrial Futurista, paleta e tokens visuais |
| [Arquitetura P-UI-UX.2](docs/ui-ux/P-UI-UX.2-ARCHITECTURE.md) | Shell, navegação, gavetas, telas, salvamento e decisões de interface |
| [Avaliação Sora Editor](docs/ui-ux/SORA_EDITOR_EVALUATION.md) | Viabilidade, compatibilidade, licenças e prova técnica do editor |
| [ADR-0010 — Sora Editor](docs/adr/0010-sora-editor.md) | Decisão condicional de adoção do Sora Editor |
 
## Estado atual

A **P0** está integrada em `main`. O usuário reportou build APK, instalação e abertura no Moto G06, execução Python, stdout/stderr, tratamento de exceções, leitura de informações do aparelho, abertura de Configurações e persistência após reabertura. Os testes host Python e JVM/Kotlin foram reportados como aprovados. Consulte o [relatório P0](docs/operations/P0_IMPLEMENTATION_REPORT.md) para distinguir evidências automatizadas e relatos físicos.

A **P1** foi integrada em `main` por Squash Merge da PR #2 em 25/11/2026. O escopo acordado foi validado no Moto G06; P1-TF13 e cenários adicionais de tipo inválido, fila cheia, falhas de persistência, dependências e fallback destrutivo específico permanecem diferidos, sem serem declarados aprovados. Consulte o [checklist P1](docs/operations/P1_EXECUTION_CHECKLIST.md) e o [relatório P1](docs/operations/P1_IMPLEMENTATION_REPORT.md).

A **P2.1** foi concluída no escopo registrado. A **P2.2-A** implementou a fachada Python e a integração nativa para operações de interação; testes host/JVM e build foram aprovados, e a validação física de `type_text()` recebeu PASS no cenário documentado. A **P2.2-B** implementou captura e persistência dos Mapas de Coordenadas, com validações físicas de captura múltipla, desfazer, nomes duplicados, persistência e `tap_point()`. A **P2.2-C** implementou listagem, consulta, exclusão, reprojeção e validação de contexto; a exclusão funcional e os cenários documentados receberam validação física. As três subetapas foram fechadas operacionalmente em 29/11/2026. Isso não elimina as dívidas técnicas deferidas nem equivale à integração da branch P2 em `main`. Consulte o [roadmap](docs/ROADMAP.md), o [checklist P2](docs/operations/P2_EXECUTION_CHECKLIST.md) e o [relatório P2](docs/operations/P2_IMPLEMENTATION_REPORT.md).

A **P-UI-UX** é uma fase paralela e independente da sequência funcional P2. A P-UI-UX.1 — Diagnóstico e Planejamento foi concluída em 29/11/2026. A P-UI-UX.2 — Arquitetura e Identidade Visual foi concluída documentalmente em 29/11/2026: shell de três destinos, navegação global, arbitragem de gestos, estrutura das telas, contrato de salvamento/execução e identidade Industrial Futurista estão registrados. O Sora Editor foi aprovado como candidato prioritário, condicionado a prova técnica e de licenciamento; ainda não foi integrado. A próxima etapa é P-UI-UX.3 — Implementação e validação. Consulte [requisitos de UX](docs/ui-ux/UX_REQUIREMENTS.md), [arquitetura P-UI-UX.2](docs/ui-ux/P-UI-UX.2-ARCHITECTURE.md), [direção visual](docs/ui-ux/VISUAL_DIRECTION.md) e [avaliação Sora](docs/ui-ux/SORA_EDITOR_EVALUATION.md).

## Build e testes

O projeto usa Gradle Wrapper 8.14.8, Compose BOM 2026.06.01 e Python host 3.13. Não é necessário instalar Gradle globalmente nem usar ADB.

Para sincronizar a branch de implementação P2 e executar suas verificações, siga os comandos e critérios do [checklist operacional P2](docs/operations/P2_EXECUTION_CHECKLIST.md). Para consultar evidências e pendências anteriores, siga os checklists P0 e P1. Builds e validações físicas continuam sob responsabilidade do usuário no Fedora/Moto G06. O APK será transferido ao Moto G06 pelo fluxo manual já utilizado no My-CT.

## Segurança e limitações

Automações executam código e podem acessar recursos concedidos ao aplicativo. Scripts devem ser tratados como código confiável do usuário nesta primeira etapa. Acessibilidade, notificações, armazenamento, alarmes, execução em segundo plano, Shizuku e root possuem requisitos e limitações próprios. Nenhum mecanismo concede controle irrestrito sobre o Android.

Consulte a seção de segurança em [ARCHITECTURE.md](docs/ARCHITECTURE.md) antes de implementar novos adaptadores.

## Licença

A licença do projeto ainda não foi definida.


## P-UI-UX — Interface e experiência

P-UI-UX é uma fase paralela à P2. P-UI-UX.1 (diagnóstico) e P-UI-UX.2 (arquitetura/identidade) foram concluídas documentalmente em 29/11/2026. P-UI-UX.3 está em implementação na branch `feat/p-ui-ux-implementation`, baseada em `feat/p2-accessibility-automation`. A entrega atual introduz o shell global, identidade Industrial Futurista, biblioteca reorganizada, editor com salvamento explícito, painel de parâmetros, console, históricos, configurações e integração Sora 0.23.6 com gramática Python TextMate. `testDebugUnitTest` e `assembleDebug` passaram no workflow Android; IME/lifecycle/desempenho físico ainda dependem de validação no Moto G06. Consulte o [relatório P-UI-UX.3](docs/ui-ux/P-UI-UX.3-IMPLEMENTATION.md).

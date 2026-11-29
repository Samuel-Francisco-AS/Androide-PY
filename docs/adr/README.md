# Architecture Decision Records (ADRs)

Este diretório registra decisões arquiteturais relevantes do Androide PY.

ADRs preservam o contexto de uma escolha, alternativas consideradas, consequências e evidências que possam levar a uma revisão.

## Índice

| ID | Decisão | Estado |
|---|---|---|
| [ADR-0001](0001-android-native-host.md) | Aplicativo hospedeiro Android nativo com Kotlin e Compose | Aceito |
| [ADR-0002](0002-python-runtime-chaquopy.md) | Chaquopy como runtime Python inicial | Validado na P0; pacotes adicionais exigem validação |
| [ADR-0003](0003-local-persistence-room-sqlite.md) | Room sobre SQLite como persistência local | Validado na P0; schema P1 implementado; fallback destrutivo específico não validado |
| [ADR-0004](0004-capability-based-android-bridge.md) | Android Bridge baseada em capacidades e adaptadores | Aceito |
| [ADR-0005](0005-p0-toolchain-baseline.md) | Baseline de ferramentas e dependências da P0 | Validado |
| [ADR-0006](0006-script-library-versioning-and-execution-history.md) | Versionamento, parâmetros e histórico P1 | Implementado na P1; escopo acordado validado; itens diferidos documentados |
| [ADR-0007](0007-local-data-preservation-policy.md) | Preservação de dados locais durante o desenvolvimento | Aceito |
| [ADR-0008](0008-accessibility-service-bridge-and-lifecycle.md) | AccessibilityService, gateway e fronteira da Android Bridge | Aceito; P2.1 validada; P2.2-A e B1/B2 implementadas; 63 testes JVM e build debug aprovados; validação física integrada pendente para B3 |
| [ADR-0009](0009-sensitive-data-consent-and-retention.md) | Consentimento para dados sensíveis e retenção de saídas | Aceito para P2; implementação pendente |
| [ADR-0010](0010-sora-editor.md) | Sora Editor como componente de edição de código | Aceito para prova de integração; adoção definitiva condicionada |

## Modelo

Cada ADR deve conter:
- **Status:** Proposto, Aceito, Validado ou Substituído.
- **Contexto:** problema e forças que influenciam a decisão.
- **Decisão:** escolha adotada.
- **Alternativas:** opções relevantes consideradas.
- **Consequências:** benefícios, custos, riscos e limitações.
- **Validação:** evidências necessárias ou obtidas.

## Quando criar ou atualizar

Crie um ADR quando uma decisão:
- afeta a arquitetura ou uma fronteira entre componentes;
- introduz dependência estrutural relevante;
- possui consequências difíceis de reverter;
- define um contrato público ou modelo de segurança;
- substitui uma decisão registrada.

Não use ADR para registrar cada detalhe de implementação.

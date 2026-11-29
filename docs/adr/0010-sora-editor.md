# ADR-0010: Sora Editor como componente de edição de código

- **Status:** Integração implementada na branch `feat/p-ui-ux-implementation`; testes JVM e build debug aprovados em CI; validação física e revisão final de licenciamento pendentes.
- **Data:** 2026-11-29
- **Escopo:** superfície de edição Python da interface Android.
- **Relacionado:** P-UI-UX.2; [avaliação técnica do Sora](../ui-ux/SORA_EDITOR_EVALUATION.md).

## Contexto

O editor atual do Androide-PY é baseado em `BasicTextField`, com numeração de linhas e realce lexical simples. A direção de UX exige que o código seja o foco da tela e que a edição ofereça recursos mais adequados a um ambiente de desenvolvimento.

O My-CT já utiliza Sora Editor `0.23.6` e `language-textmate:0.23.6`, hospedados por `AndroidView`, com gramáticas e tema TextMate. O Androide-PY usa Jetpack Compose, minSdk 24 e Java 17. A documentação upstream do Sora informa minSdk 21 ou superior e Java 17, de modo que os requisitos básicos são compatíveis; a integração real com o conjunto de dependências atual ainda não foi testada.

O Sora é distribuído sob LGPL-2.1-or-later e seus componentes/gramáticas associados possuem avisos e licenças próprios.

## Decisão

1. Sora Editor será o candidato prioritário para substituir o editor atual.
2. A primeira prova usará as versões já conhecidas no My-CT:
   - `io.github.Rosemoe.sora-editor:editor:0.23.6`;
   - `io.github.Rosemoe.sora-editor:language-textmate:0.23.6`.
3. A integração será encapsulada em um componente próprio, usando `AndroidView`; as telas não dependerão diretamente das APIs Sora.
4. O estado persistível do documento permanece no modelo Kotlin do Androide-PY. O Sora será a View de edição, não a fonte de verdade da persistência/execução.
5. A primeira integração inclui gramática Python TextMate e tema próprio. LSP, Tree-sitter, Oniguruma nativo, servidores Python e autocomplete semântico ficam fora do escopo inicial.
6. As dependências foram adicionadas somente na branch isolada de prova/implementação. A integração não deve ser considerada aprovada nem mesclada à branch-base até passar pelos gates de build, IME, lifecycle, desempenho físico e licenciamento.
7. A adoção definitiva exige aprovação de build, IME/teclado, sincronização de buffer, foco, lifecycle, gestos, desempenho físico no Moto G06 e obrigações de licença.
8. Se os critérios críticos falharem, o editor atual permanece como fallback temporário enquanto outra alternativa é avaliada.

## Alternativas consideradas

- **Manter BasicTextField:** rejeitada como solução final porque não oferece os recursos de edição e extensibilidade necessários; aceita apenas como fallback temporário.
- **Sora Editor:** selecionado como candidato prioritário devido à implementação real no My-CT, recursos de edição e compatibilidade básica declarada com API 21/Java 17.
- **Outra biblioteca Android:** não selecionada sem evidência comparativa de integração, manutenção, licença e desempenho.
- **Editor WebView:** não selecionado por adicionar outra camada de runtime/integração sem benefício demonstrado para este caso.

## Consequências

### Positivas
- Reaproveita experiência técnica concreta já existente no My-CT.
- Eleva a capacidade de edição sem construir um editor próprio do zero.
- Encapsulamento reduz acoplamento e permite substituição futura.
- TextMate permite realce Python sem exigir um servidor de linguagem.

### Custos e riscos
- Integração View/Compose exige cuidado com foco, IME, seleção e lifecycle.
- Pode aumentar APK, consumo de memória e custo de carregamento.
- Compatibilidade com Kotlin/AGP/Chaquopy do Androide-PY ainda precisa de build real.
- Sora não fornece, por si só, inteligência semântica Python ou depuração.
- LGPL-2.1-or-later e licenças transitivas exigem avisos, fonte e possibilidade de modificação/substituição conforme os termos aplicáveis.

## Validação necessária

Consultar [SORA_EDITOR_EVALUATION.md](../ui-ux/SORA_EDITOR_EVALUATION.md) para a matriz de testes. A decisão muda para **Validado** somente depois da prova no Androide-PY, incluindo build e validação física no Moto G06. Este ADR não registra integração concluída.

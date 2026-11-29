# Avaliação técnica — Sora Editor no Androide-PY

**Projeto:** Androide-PY  
**Relacionado a:** P-UI-UX.2 e ADR-0010  
**Data da avaliação documental:** 2026-11-29  
**Estado:** integração Sora adicionada na branch P-UI-UX.3; testes JVM e build debug aprovados em CI; validação física ainda pendente.

## 1. Resumo executivo

**Conclusão atualizada:** Sora Editor 0.23.6 foi integrado em um componente isolado na branch `feat/p-ui-ux-implementation`, com gramática Python TextMate e tema próprio. A presença do código e das dependências não equivale à aprovação técnica: build, sincronização, IME, lifecycle, gestos, desempenho no Moto G06 e licenciamento ainda precisam passar pelos critérios abaixo.

O principal fundamento é a experiência concreta do My-CT: ele utiliza Sora Editor `0.23.6` com `language-textmate:0.23.6`, incorpora o `CodeEditor` por `AndroidView`, configura gramáticas TextMate e mantém o código-fonte e os avisos de terceiros documentados. Isso reduz a incerteza de integração e fornece um exemplo de ciclo de vida, tema e tratamento de teclado para análise.

A integração foi adicionada apenas na branch isolada P-UI-UX.3. A validação automatizada de JVM/build debug passou; a validação física permanece pendente. Não declarar a adoção definitiva até todos os critérios críticos serem aprovados.

## 2. Baseline técnico dos projetos

### 2.1 Androide-PY

Configuração lida na branch `docs/p-ui-ux-planning`:

| Item | Configuração atual |
|---|---|
| Android Gradle Plugin | 8.13.2 |
| Kotlin / Compose plugin | 2.4.21 |
| Chaquopy | 17.2.0 |
| Python | CPython 3.13 |
| compileSdk / targetSdk | 36 / 36 |
| minSdk | 24 |
| Java source/target | 17 |
| Kotlin JVM target | 17 |
| Compose BOM | 2026.06.01 |
| ABI | arm64-v8a |

O editor atual, `PythonCodeEditor.kt`, é um composable baseado em `BasicTextField`, com numeração de linhas, rolagem e transformação lexical simples. Ele não oferece o conjunto de recursos de edição que a nova experiência pretende oferecer.

### 2.2 My-CT

A implementação consultada usa:

- `io.github.Rosemoe.sora-editor:editor:0.23.6`;
- `io.github.Rosemoe.sora-editor:language-textmate:0.23.6`;
- `CodeEditor` hospedado por `AndroidView`;
- subclasse de `CodeEditor` para teclas/viewport;
- registro de gramáticas e tema TextMate carregados dos assets;
- nenhuma dependência Sora LSP ou Tree-sitter na configuração consultada;
- nenhuma inclusão do módulo nativo Oniguruma na configuração consultada.

O arquivo `android/IDE-LICENSES.md` do My-CT registra Sora LGPL-2.1-or-later, avisos dos componentes embutidos e a origem do código-fonte da versão `0.23.6`. Esse procedimento é uma referência útil, mas as obrigações devem ser cumpridas no próprio Androide-PY.

## 3. Compatibilidade: avaliação

### 3.1 Requisitos declarados pelo upstream

A documentação oficial de início do Sora informa:
- Gradle executado em JDK 17 ou superior;
- minSdk Android L/API 21 ou superior;
- compatibilidade Java source/target 17;
- distribuição em AAR, portanto o build deve processar dependências AAR.

O Androide-PY atende aos requisitos básicos documentados: minSdk 24 e Java 17. O uso de Jetpack Compose não impede a integração: o componente de edição é uma View Android e pode ser hospedado por `AndroidView`.

### 3.2 O que ainda não está comprovado

- Compatibilidade binária da versão escolhida com o Kotlin/AGP atuais do Androide-PY.
- Resolução completa das dependências transitivas com Chaquopy.
- Build debug e release do Androide-PY.
- Funcionamento de Gboard/IME, composição de texto, seleção, colagem e atalhos.
- Comportamento de foco e ciclo de vida ao abrir/fechar gavetas e navegar entre destinos.
- Memória, tempo de carregamento e fluidez no Moto G06.
- Tamanho adicional do APK.
- Comportamento com arquivos grandes dentro do limite de importação atual (1 MiB).

Esses pontos precisam de prova, não podem ser deduzidos apenas da compatibilidade declarada ou do funcionamento no My-CT.

## 4. Versão recomendada para a prova

### Baseline integrada na branch de implementação: Sora 0.23.6

Usar inicialmente as mesmas coordenadas e versões que já funcionam no My-CT:

```kotlin
implementation("io.github.Rosemoe.sora-editor:editor:0.23.6")
implementation("io.github.Rosemoe.sora-editor:language-textmate:0.23.6")
```

Razões:
- versão conhecida no projeto de referência;
- código de integração existente para inspeção;
- dependências e licenças já inventariadas no My-CT;
- evita misturar a prova com uma migração de versão/namespace.

O upstream informa que a partir de `0.23.7` houve migração do grupo Maven para `io.github.rosemoe` e renomeação do BOM para `editor-bom`. A documentação atual exemplifica a família `0.24.x`. Não misturar coordenadas antigas e novas. Uma atualização para versão estável posterior deve ser uma decisão separada, depois de uma prova reproduzível.

Não adotar automaticamente a versão mais recente ou uma versão pre-release durante a primeira integração.

## 5. Escopo mínimo de dependências

Para a primeira entrega, avaliar somente:
- módulo `editor`;
- módulo `language-textmate`;
- gramática Python TextMate;
- tema TextMate próprio do Androide-PY.

Não adicionar inicialmente:
- `editor-lsp`;
- Tree-sitter;
- Oniguruma nativo;
- servidores de linguagem Python;
- autocomplete remoto;
- downloads de gramáticas em runtime.

O Sora fornece infraestrutura de edição, realce incremental, indentação, undo/redo, busca/substituição e suporte a linguagens. A presença do Sora e da gramática TextMate **não** significa que o Androide-PY terá análise semântica Python, diagnóstico de tipos, autocomplete inteligente ou depuração. Esses recursos exigiriam módulos e serviços adicionais, fora do escopo da prova.

## 6. Integração proposta

### 6.1 Encapsulamento

Criar um componente Android/Compose dedicado (por exemplo, `SoraPythonEditor`) que:
- hospede o `CodeEditor` via `AndroidView`;
- configure a linguagem Python e o tema;
- exponha alterações do documento ao estado do editor;
- aceite texto inicial e atualizações externas sem sobrescrever alterações locais indevidamente;
- exponha operações necessárias de foco, seleção, busca e viewport por uma interface própria;
- remova listeners e libere a View no descarte.

As telas não devem manipular diretamente classes Sora. Isso reduz acoplamento e facilita substituir a biblioteca caso a prova falhe.

### 6.2 Fonte de verdade e ciclo de vida

O estado do documento do Androide-PY continua sendo a fonte de verdade para salvar e executar. O Sora é a superfície de edição, não o repositório.

A implementação deve evitar ciclos de atualização (buffer → estado → buffer), sobrescrita de texto durante recomposição e perda de seleção/cursor. A View não pode reter Activity, listener ou referência depois de descartada.

O editor deve manter foco e estado de IME durante abertura/recolhimento do console e do painel de parâmetros. Navegar entre telas não deve recriar o editor sem necessidade.

### 6.3 Tema e gramática

- Usar gramática Python TextMate compatível com a versão escolhida.
- Registrar origem e licença da gramática.
- Criar tema TextMate próprio com cores semânticas coerentes com a identidade Industrial Futurista.
- Não copiar assets do My-CT sem revisar a licença e a proveniência de cada arquivo.
- Não carregar gramáticas ou temas pela rede em runtime.

## 7. Licenciamento e distribuição

Sora Editor declara licença LGPL-2.1-or-later. O My-CT também registra essa licença para Sora `0.23.6`; os componentes TM4E embutidos possuem avisos próprios (incluindo EPL-2.0/MIT), e as gramáticas TextMate têm licenças/proveniências individuais.

Antes de distribuir APK com Sora:
1. incluir textos de licença e avisos de copyright da versão exata;
2. identificar versão, origem e modificações de componentes LGPL;
3. manter disponível o código-fonte correspondente da biblioteca e instruções reproduzíveis para reconstruí-la;
4. preservar meios técnicos e documentação para substituir/modificar a biblioteca e reconstruir o aplicativo, observadas as condições da LGPL;
5. não remover avisos, não declarar que o Sora está sob a licença do Androide-PY e não assumir que a licença do My-CT cobre a integração;
6. registrar separadamente licenças e proveniência da gramática Python e de dependências transitivas.

A adoção não impede, por si só, que o Androide-PY tenha licença própria diferente. Porém, o cumprimento da LGPL deve ser revisado antes de distribuição pública/comercial. Este registro técnico não substitui aconselhamento jurídico.

## 8. Plano de prova e critérios de aprovação

A prova deve ser pequena, isolada e removível. Não redesenhar a tela inteira durante o spike.

### Build e dependências
- [ ] Resolver os artefatos e dependências sem conflito com Chaquopy.
- [ ] Compilar debug e release.
- [ ] Registrar tamanho do APK antes/depois.
- [ ] Confirmar que não foi introduzido módulo nativo/NDK não necessário.

### Edição e IME
- [ ] Digitar texto comum, acentos, símbolos, aspas e caracteres Unicode.
- [ ] Validar composição do Gboard, backspace, seleção, copiar/colar e teclado.
- [ ] Validar indentação, quebra de linha e pares de delimitadores.
- [ ] Validar undo/redo e busca/substituição.
- [ ] Validar rolagem vertical/horizontal, cursor e seleção em arquivo longo.
- [ ] Confirmar sincronização sem perda entre buffer e estado Kotlin.

### Lifecycle e interação com UI
- [ ] Abrir/recolher console sem perder foco, cursor ou viewport.
- [ ] Abrir/recolher parâmetros sem perder estado do editor.
- [ ] Abrir menu global por gesto horizontal e confirmar que digitação/seleção/rolagem continuam funcionando.
- [ ] Navegar entre destinos e retornar ao mesmo script.
- [ ] Descartar editor e confirmar liberação de listeners/recursos.

### Desempenho físico
- [ ] Testar no Moto G06 com documento pequeno, médio e próximo do limite de 1 MiB.
- [ ] Observar tempo de abertura, digitação, rolagem e memória.
- [ ] Confirmar que console/execução não congelam a edição.
- [ ] Registrar versão Android, tamanho dos arquivos e observações.

### Licenças
- [ ] Incluir licenças/avisos do Sora e dependências.
- [ ] Registrar origem/licença da gramática Python.
- [ ] Documentar fonte e procedimento de reconstrução/substituição da biblioteca.

**Aprovação:** todos os critérios críticos de build, IME, sincronização, lifecycle e desempenho físico precisam passar. Falha crítica ou obrigação de licenciamento não atendida impede adoção definitiva.

## 9. Alternativas e fallback

1. **Sora Editor:** candidato prioritário, condicionado à prova.
2. **Manter temporariamente o editor atual:** fallback de segurança se a prova falhar; não satisfaz sozinho o objetivo de uma experiência de edição mais robusta.
3. **Outra biblioteca Android nativa:** considerar apenas após registrar comparação de manutenção, recursos, licença, integração Compose/IME e desempenho.
4. **Editor baseado em WebView:** não é a primeira alternativa; acrescentaria runtime web e outra camada de integração sem benefício comprovado para este aplicativo.

## 10. Referências

- [Sora Editor — repositório upstream](https://github.com/Rosemoe/sora-editor)
- [Sora Editor — documentação oficial / Getting Started](https://project-sora.github.io/sora-editor-docs/guide/getting-started)
- [Sora Editor — releases e migração de coordenadas a partir de 0.23.7](https://github.com/Rosemoe/sora-editor/releases)
- [Sora Editor 0.23.6 — metadados do artefato e LGPL-2.1](https://central.sonatype.com/artifact/io.github.Rosemoe.sora-editor/editor)
- My-CT `android/IDE-LICENSES.md`, `IdeScreen.kt`, `IdeEditorView.kt` e `IdeLanguages.kt`, branch `main`, consultados em 2026-11-29.
- Androide-PY `android/app/build.gradle.kts` e `PythonCodeEditor.kt`, branch `docs/p-ui-ux-planning`, consultados em 2026-11-29.

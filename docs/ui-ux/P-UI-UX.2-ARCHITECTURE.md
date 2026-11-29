# P-UI-UX.2 — Arquitetura de interface e sistema visual

**Projeto:** Androide-PY  
**Fase:** P-UI-UX — Reestruturação da interface e experiência de uso  
**Etapa:** P-UI-UX.2 — Arquitetura e Identidade Visual  
**Estado:** decisões documentais concluídas em 2026-11-29; P-UI-UX.3 em implementação na branch `feat/p-ui-ux-implementation`  
**Branch de planejamento:** `docs/p-ui-ux-planning`  
**Branch de implementação:** `feat/p-ui-ux-implementation`

## 1. Objetivo e fronteiras

Este documento transforma os requisitos de `UX_REQUIREMENTS.md` em decisões de arquitetura de interface, interação e identidade visual. Ele orienta a futura implementação sem autorizar alterações no runtime Python, persistência, Android Bridge ou contratos funcionais P1/P2.

A arquitetura deverá preservar os repositórios, serviços e gerenciadores application-scoped existentes. A reforma reorganiza a apresentação e a experiência; não deve recriar bancos, workers ou serviços de execução.

A implementação da interface constitui a etapa seguinte, P-UI-UX.3. A prova técnica do Sora é um gate técnico dessa implementação, não uma declaração de que o editor já foi substituído.

## 2. Decisões de arquitetura

### 2.1 Shell e destinos

O aplicativo terá um shell global único, responsável por:

- tema e superfícies globais;
- menu lateral e estado aberto/fechado;
- destino selecionado;
- apresentação do indicador resumido de estado;
- transições entre destinos;
- ação acessível para abrir o menu.

O shell hospeda três destinos, identificados por uma enumeração estável:

1. **Principal / Biblioteca**
2. **Editor**
3. **Configurações**

O destino Editor recebe o identificador do script selecionado. A seleção de destino e o script aberto são estados distintos: sair do Editor não deve apagar ou recriar dados do script por efeito colateral.

A arquitetura deverá separar o shell, as telas e seus estados de apresentação. A tela não deve concentrar navegação global, persistência, execução Python e todos os diálogos em um único composable.

### 2.2 Referência de implementação: My-CT

O My-CT será tratado como base de engenharia de interface e fonte de componentes testados, não como uma dependência de projeto nem como um pacote a ser importado integralmente.

| Elemento My-CT | Decisão para Androide-PY |
|---|---|
| `AppShell` / `ModalNavigationDrawer` | Reutilizar o padrão e adaptar a composição ao conjunto de três destinos |
| `AppSection` e navegação por seção | Reutilizar o conceito de destino explícito e estado de seleção |
| `DrawerOpeningGesture` | Reutilizar/adaptar a arbitragem de gesto, com testes específicos no editor e no Moto G06 |
| `MyCtTheme` / `MyCtGeometry` | Adaptar tokens e geometrias para a identidade aprovada |
| `MyCtButton`, `MyCtTextButton`, toggles e painéis | Reutilizar/adaptar seletivamente |
| `NavigationMotion` | Reutilizar a direção e a duração como referência; reduzir efeitos no editor |
| Componentes de telas operacionais | Reutilizar padrões de hierarquia, estado, diálogo e feedback; não transplantar telas de domínio |

Código copiado ou adaptado deve manter avisos de autoria/licença pertinentes e ser identificado como alterado quando aplicável. Não importar dependências do My-CT sem justificativa própria.

### 2.3 Estado e responsabilidades

- O shell é proprietário do destino atual, do estado do drawer e do identificador do script em edição.
- A biblioteca observa scripts pelo repositório existente e solicita operações ao repositório; não mantém uma segunda fonte de verdade.
- O editor mantém um rascunho de apresentação para os campos editáveis e deriva um estado `dirty` comparando o rascunho com o último estado persistido.
- O editor comunica salvar, executar, exportar e consultar históricos por contratos explícitos; não acessa DAOs diretamente.
- Console e histórico observam os fluxos existentes do executor e do repositório de execuções.
- Configurações consulta gateways/serviços existentes; não cria uma segunda instância do AccessibilityService ou do gateway.
- Estado efêmero de painéis (aberto/fechado, altura, aba selecionada) não deve ser persistido no Room.

A escolha entre `ViewModel` e um state holder Compose será feita na implementação após conferir os proprietários atuais dos estados. Não introduzir uma nova biblioteca de gerenciamento de estado apenas por preferência arquitetural.

## 3. Navegação e arbitragem de gestos

### 3.1 Menu lateral global

Adotar o padrão `ModalNavigationDrawer` do My-CT, adaptado ao Androide-PY:

- menu disponível nos três destinos;
- seleção de destino fecha o menu;
- toque no scrim, botão Voltar e gesto de fechamento fecham o menu;
- item selecionado possui destaque estável e sem deslocamento de layout;
- fornecer botão/ação semântica para abrir o menu, além do gesto.

### 3.2 Gesto de abertura pela borda esquerda

Baseline a reutilizar do My-CT:

- região inicial de 24 dp na borda esquerda;
- observar o caminho de toque existente, sem colocar uma camada transparente que capture todos os toques;
- esperar o touch slop;
- reconhecer abertura somente quando o deslocamento horizontal para dentro for pelo menos três vezes o deslocamento vertical absoluto;
- gesto vertical, diagonal, multitouch, toque consumido ou toque longo não abre o menu;
- a decisão é tomada uma vez por gesto; uma rolagem vertical não pode virar abertura depois.

O reconhecedor deve permitir que o filho (incluindo o AndroidView do editor) processe primeiro os movimentos. Só depois de um gesto horizontal inequívoco o shell assume o gesto. O gesto não pode interceptar digitação, seleção de texto, rolagem ou manipulação do cursor.

A exclusão de gesto do sistema Android deve ser mínima e validada no dispositivo. Não assumir que a área de borda estará sempre disponível: navegação por gestos do Android, fabricante e versão podem prevalecer. O acesso semântico/botão continua obrigatório.

### 3.3 Gavetas internas

- **Console:** gaveta inferior com alça explícita; abrir por toque e arraste para cima, recolher por arraste para baixo. Altura ajustável e limite aproximado de um terço da tela. O conteúdo do console continua recebendo atualizações quando recolhido.
- **Parâmetros:** painel lateral direito, aberto por controle visível e gesto iniciado na alça/área própria do painel. Não reivindicar toda a borda direita, para evitar conflito com o gesto Voltar do Android.
- As gavetas internas não podem competir com o gesto global da borda esquerda. A prioridade e a área de reconhecimento devem ser locais e explícitas.
- Abrir ou recolher painel não pode recriar o editor, perder seleção, cursor, rolagem ou conteúdo.

## 4. Estrutura das telas

### 4.1 Principal / Biblioteca

- Cabeçalho compacto com nome do aplicativo e ações principais.
- Pesquisa e ações de criar/importar visíveis.
- Lista de scripts com nome e metadados úteis, sem quatro botões permanentes em cada cartão.
- Ações secundárias em menu contextual por script: duplicar, exportar e excluir.
- Criação solicita nome antes de abrir o Editor.
- Estados vazios, pesquisa sem resultados, carregamento, erro e confirmação de exclusão são explícitos.
- Estado de acessibilidade e diagnóstico completo ficam em Configurações; a biblioteca não deve carregar um cartão operacional grande no topo.

### 4.2 Editor

O código é o conteúdo dominante da tela.

**Barra superior:**
- nome do script;
- Executar;
- Salvar;
- Mais opções (três pontos).

O menu Mais opções oferece histórico de versões e histórico de execuções. Exportar pode ficar nesse menu, sem ocupar a barra principal.

**Área central:**
- editor de código ocupando a maior área disponível;
- sem formulário de metadados antes do código;
- fonte monoespaçada e realce de sintaxe;
- manter seleção, cursor, viewport e estado do teclado durante a abertura/fechamento de painéis.

**Console:**
- inicia recolhido;
- abre automaticamente quando uma execução começa, sem bloquear a interação com o editor;
- saída permanece disponível ao recolher e reabrir;
- execução não é cancelada ao recolher o painel;
- suporta stdout, stderr, erro e estado da execução com hierarquia visual clara.

**Parâmetros:**
- painel auxiliar à direita;
- separar definição de parâmetros e valores da execução;
- usar controles tipados conforme os contratos existentes, em vez de exigir edição de JSON;
- validar entradas antes de solicitar execução;
- dependências e metadados secundários ficam em área de configuração do script, não no espaço permanente do código.

### 4.3 Configurações

Concentrar:
- estado geral do aplicativo;
- estado e explicação do AccessibilityService;
- atalho para configurações de acessibilidade do Android;
- diagnóstico e informações técnicas relevantes;
- preferências de interface que venham a existir.

Não duplicar o estado real dos serviços. Exibir estados observáveis fornecidos pelos gateways existentes.

## 5. Salvamento, rascunho e execução

O contrato atual precisa ser corrigido na implementação: o editor chama `saveCurrent()` ao voltar e antes de executar. Isso produz persistência implícita incompatível com o requisito de salvamento manual.

Decisão de UX:

1. **Salvar:** ação explícita. Só ela persiste alterações sem iniciar uma execução.
2. **Sair/trocar de script com alterações:** mostrar diálogo com **Salvar e sair**, **Descartar alterações** e **Cancelar**. Não salvar automaticamente ao pressionar Voltar ou trocar de destino.
3. **Executar sem alterações pendentes:** executar o estado persistido selecionado.
4. **Executar com alterações pendentes:** mostrar confirmação **Salvar e executar** ou **Cancelar**. A execução só começa após a confirmação e após o salvamento ter sido concluído com sucesso. Não executar uma versão persistida antiga enquanto a tela aparenta executar o rascunho atual.
5. Falha ao salvar impede o início da execução e mantém o rascunho intacto.
6. Exportar deve usar o conteúdo atualmente exibido no editor, deixando claro quando houver alterações ainda não salvas.

A opção de executar um rascunho sem persistir não faz parte da primeira implementação: o modelo atual de histórico associa execução ao script/versão persistidos. Essa capacidade exigiria evolução explícita do snapshot de execução e não deve ser improvisada na camada visual.

O estado `dirty` deve considerar todos os campos persistíveis do script (nome, descrição, tags, parâmetros, dependências e código), não apenas o código.

## 6. Editor de código: decisão de componente

O `BasicTextField` atual é insuficiente para a experiência planejada: oferece realce lexical simples e numeração de linhas, mas não fornece o conjunto de edição de código esperado (undo/redo robusto, busca/substituição, indentação, pares de delimitadores, minimapa ou extensibilidade de linguagem).

O Sora Editor é o candidato prioritário e sua avaliação está em [SORA_EDITOR_EVALUATION.md](SORA_EDITOR_EVALUATION.md), com decisão registrada no [ADR-0010](../adr/0010-sora-editor.md).

Decisões:
- hospedar o `CodeEditor` por `AndroidView`;
- manter o estado persistível do documento no modelo do Androide-PY e sincronizá-lo com o buffer do Sora;
- configurar linguagem Python e gramática TextMate;
- adotar tema próprio alinhado aos tokens Androide-PY;
- preservar teclado/IME, seleção, cursor, undo/redo e viewport;
- não adotar LSP, Tree-sitter, autocomplete remoto ou módulos adicionais nesta primeira integração;
- encapsular o Sora em um componente/adaptador do projeto, para evitar espalhar APIs da biblioteca pelas telas;
- liberar recursos/listeners do editor no descarte da View e impedir callbacks após liberação.

A dependência foi incorporada somente à branch isolada `feat/p-ui-ux-implementation` para executar a prova de integração. Não mesclar à branch-base até build, IME/Gboard, lifecycle, desempenho físico e licenciamento serem aprovados. Se o Sora falhar em critério crítico, manter o fallback Compose e reavaliar uma alternativa; não acoplar a arquitetura do aplicativo à API do Sora.

## 7. Identidade visual aprovada

### 7.1 Direção

**Industrial Futurista**, adaptada do sistema visual do My-CT. A antiga direção Matrix cinematográfico deixa de ser a identidade primária.

A identidade deve transmitir ferramenta técnica, precisão, robustez e foco. Preto profundo, superfícies escuras, dourado/bronze e geometria angular formam a assinatura. Verde neon deixa de ser a cor principal; estados de sucesso podem usar verde moderado.

Não copiar literalmente o nome, os elementos de marca ou as telas do My-CT. O Androide-PY terá assinatura própria.

### 7.2 Tokens iniciais

A paleta abaixo é a base aprovada para o primeiro sistema visual. Ela deriva da paleta efetivamente usada no My-CT, adaptada como tokens do Androide-PY. Os nomes semânticos devem ser usados na UI; evitar valores hexadecimais espalhados pelos composables.

| Token | Valor | Uso |
|---|---|---|
| `background` | `#070908` | fundo principal |
| `surface` | `#131613` | cartões e superfícies base |
| `surfaceElevated` | `#1C1E19` | painéis e menus elevados |
| `surfaceRaised` | `#25261F` | superfícies de maior elevação |
| `primary` | `#F0B83E` | ação primária, foco e seleção |
| `secondary` | `#D6A44C` | realces secundários |
| `bronze` | `#A97831` | contornos e detalhes |
| `onPrimary` | `#201707` | texto/ícone sobre dourado |
| `primaryContainer` | `#332714` | seleção e realce contido |
| `textPrimary` | `#F1EDE4` | texto principal |
| `textSecondary` | `#B9B2A5` | texto auxiliar |
| `outline` | `#383327` | divisores e contornos discretos |
| `success` | `#79C2A0` | sucesso/estado conectado |
| `warning` | `#E4B35A` | aviso/estado pendente |
| `error` | `#E38F83` | erro e ação destrutiva |

A cor dourada não deve ser aplicada a todos os textos. Preservar contraste e hierarquia, especialmente no código e no console. Contraste de texto, estados de foco e legibilidade devem ser verificados na implementação antes de declarar conformidade de acessibilidade.

### 7.3 Tipografia e geometria

- Interface: tipografia sans-serif do sistema, com pesos e espaçamentos consistentes.
- Código/console/dados técnicos: monoespaçada.
- Controles: geometria angular discreta, com cantos chanfrados.
- Baseline de geometria adaptada do My-CT: controles com corte de até 6 dp; painéis até 10 dp; gaveta com cantos externos arredondados até 12 dp.
- Alvos de toque devem respeitar pelo menos 48 dp quando aplicável.
- Não usar tipografia decorativa ou efeitos que prejudiquem leitura prolongada.

### 7.4 Movimento

- Transição entre destinos: baseline de 280 ms, easing suave, inspirada no My-CT.
- Gavetas: animação funcional e curta; não bloquear gestos nem atrasar ações.
- Editor: não animar texto, cursor, linhas ou viewport por decoração.
- Sem chuva permanente de caracteres, brilho pulsante constante ou partículas no fundo.
- Haptics são opcionais e devem respeitar as configurações do sistema.

## 8. Critérios de aceite da P-UI-UX.2

- [x] Estrutura de três destinos e responsabilidades do shell definidas.
- [x] Reuso/adaptação dos padrões My-CT delimitados.
- [x] Arbitragem do menu lateral e das gavetas definida.
- [x] Estrutura das três telas detalhada.
- [x] Contrato de salvamento, rascunho e execução definido.
- [x] Identidade visual e tokens iniciais registrados.
- [x] Editor Sora avaliado e decisão condicional registrada em documento próprio/ADR.
- [x] Fronteiras entre interface, repositórios, executor e serviços preservadas.
- [x] Critérios de validação física e riscos registrados.

## 9. Gate da etapa seguinte — P-UI-UX.3

A etapa de implementação deve:
1. construir o shell e os três destinos sem alterar contratos funcionais;
2. implementar o tema/tokens e componentes base;
3. implementar a biblioteca, o editor e Configurações;
4. realizar a prova de integração Sora antes de substituir definitivamente o editor atual;
5. validar salvar, descartar, executar, histórico, parâmetros e exportação;
6. validar gestos simultâneos com editor, console, gaveta de parâmetros e navegação Android;
7. executar testes automatizados/build e validação física no Moto G06;
8. registrar evidências, regressões e limitações antes de encerrar.

Este documento registra decisões de arquitetura; o estado real da implementação, as evidências e as pendências ficam no `P-UI-UX.3-IMPLEMENTATION.md`. A fase permanece independente dos gates funcionais de P2.

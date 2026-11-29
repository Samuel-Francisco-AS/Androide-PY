> **Implementação:** identidade Industrial Futurista aplicada ao tema Compose e ao tema TextMate na branch `feat/p-ui-ux-implementation`; a aprovação visual final depende de inspeção no Moto G06.

# P-UI-UX — Direção de identidade visual

**Projeto:** Androide-PY  
**Fase:** P-UI-UX — Reestruturação da interface e experiência de uso  
**Etapa:** P-UI-UX.2 — Arquitetura e Identidade Visual  
**Status:** direção Industrial Futurista aprovada em 2026-11-29  
**Especificação complementar:** [P-UI-UX.2 — Arquitetura de interface e sistema visual](P-UI-UX.2-ARCHITECTURE.md)

## 1. Direção aprovada

A identidade visual do Androide-PY será **Industrial Futurista**, adaptada dos padrões visuais do My-CT.

A direção Matrix cinematográfico registrada anteriormente deixa de ser a identidade primária. A escolha atual privilegia uma ferramenta técnica de aparência robusta, precisa e funcional, com preto profundo, superfícies escuras, dourado/bronze e geometria angular.

O My-CT é referência de engenharia visual e interação, mas o Androide-PY deve manter marca, hierarquia, conteúdo e assinatura próprios. Não reproduzir literalmente telas, nome ou elementos de marca do My-CT.

## 2. Paleta e tokens iniciais

Os valores abaixo formam a base aprovada do sistema visual. Foram derivados da paleta funcional do My-CT e adotados como tokens semânticos do Androide-PY. A implementação deve centralizar esses valores no tema; não espalhar cores hexadecimais pelos composables.

| Token | Valor | Aplicação |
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

A paleta não deve ser usada de forma literal e indiscriminada. Dourado é cor de ação/ênfase, não cor de todo texto. Verde moderado permanece disponível para estados de sucesso; verde neon deixa de ser a assinatura primária.

Contraste, foco, estados desabilitados e legibilidade devem ser verificados na implementação antes de declarar conformidade de acessibilidade.

## 3. Superfícies e geometria

- Preto profundo como fundo dominante; evitar aparência geral cinza.
- Superfícies em níveis escuros distintos para separar navegação, conteúdo e painéis.
- Controles com cantos chanfrados discretos, painéis com cortes mais amplos e gaveta com cantos externos suaves.
- Baseline adaptada do My-CT: cortes de até 6 dp em controles, até 10 dp em painéis e até 12 dp nos cantos externos da gaveta.
- Alvos de toque de pelo menos 48 dp quando aplicável.
- Contornos e divisores devem estruturar a tela sem criar ruído.

## 4. Tipografia

- Sans-serif do sistema para navegação, rótulos, mensagens e conteúdo geral.
- Monoespaçada para código, console e valores técnicos.
- Hierarquia baseada em peso, tamanho e espaçamento; evitar caixa alta excessiva.
- Não adotar fonte decorativa antes de provar legibilidade e suporte a caracteres.

## 5. Movimento e feedback

- Transições entre destinos: referência de 280 ms, com easing suave.
- Gavetas: movimento curto e funcional, sem atrasar ações.
- Editor: não animar texto, cursor, linhas ou viewport por decoração.
- Haptics opcionais, respeitando preferências do sistema.
- Não usar chuva permanente de caracteres/código, brilho pulsante ou partículas como fundo.

## 6. Princípio de equilíbrio

A identidade deve reforçar a natureza técnica do aplicativo sem competir com a tarefa principal. No Editor, o código é protagonista. A interface deve parecer um ambiente de desenvolvimento móvel funcional, não uma demonstração de efeitos visuais.

## 7. Decisões pendentes para implementação

- Ajustes finos dos tokens após teste de contraste no dispositivo.
- Aplicação detalhada de cores de sintaxe Python no tema TextMate.
- Densidade final de componentes e dimensões conforme os três destinos.
- Ajustes de animação após testes com gestos e desempenho.

Esses refinamentos não alteram a direção visual aprovada; devem ser feitos com evidência de legibilidade e uso real.

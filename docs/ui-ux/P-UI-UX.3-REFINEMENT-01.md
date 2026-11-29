# P-UI-UX.3 — Refinamento visual e ergonômico 01

**Data:** 29/11/2026 · **Branch:** `feat/p-ui-ux-implementation` · **Estado:** código publicado; build local e validação física pendentes.

## Diagnóstico
A inspeção no Moto G06 identificou gaveta larga e sem fechamento por gesto/toque externo, conteúdo sob as barras do Android, botão Menu encoberto, controles inferiores disputando espaço com a navegação, cards planos e superfícies sem hierarquia.

## Referências do My-CT
Foram consultados `AppShell.kt`, `MyCtTheme.kt` e `MainActivity.kt` do repositório My-CT para padrões de gaveta Material3, identidade geométrica, hierarquia visual e insets. A adaptação preserva marca, destinos, estado de acessibilidade e fluxos próprios do Androide-PY.

## Alterações
- Aplicação de `WindowInsets.safeDrawing` ao shell; insets internos da gaveta zerados.
- Gaveta limitada a 300 dp, com geometria própria e gestos Material3 habilitados enquanto aberta, permitindo toque no scrim e arraste inverso para fechar.
- Remoção de offsets superiores fixos nas telas e reposicionamento do botão Menu.
- Tema centraliza formas chanfradas e tipografia; cards da Biblioteca recebem superfície, contorno e elevação discreta.
- Runtime, persistência, Sora e contratos de execução não foram intencionalmente alterados.

## Validação pendente
1. `./gradlew :app:testDebugUnitTest --no-daemon`
2. `./gradlew :app:assembleDebug --no-daemon`
3. Instalar no Moto G06; testar Menu, insets, largura, toque no scrim, swipe-to-close e Back.
4. Verificar rolagem vertical próxima à borda, Gboard e controles inferiores.
5. Inspecionar Biblioteca, Editor, Configurações e diálogos.

**P-UI-UX.3 permanece em andamento.**


## Correção da regressão identificada no primeiro APK

A validação física mostrou duas falhas introduzidas pela primeira adaptação:
- as barras do sistema mantiveram cores claras herdadas do tema nativo, pois `enableEdgeToEdge()` foi chamado sem estilos explícitos e não havia uma `Surface` raiz pintando as áreas transparentes;
- os offsets superiores fixos foram removidos, embora o botão Menu continue sobreposto ao conteúdo. Isso fez o cabeçalho do Editor colidir com o botão.

Correção aplicada:
- `MainActivity` agora usa `SystemBarStyle.dark(Color.TRANSPARENT)` nas barras de status e navegação e envolve o app numa `Surface` com a cor de fundo do tema;
- o shell consome a união de `systemBars`, `displayCutout` e `ime`, seguindo o padrão já usado no My-CT, em vez de aplicar apenas `safeDrawing`;
- os espaçamentos superiores de 54 dp da Biblioteca e do Editor foram restaurados para reservar o espaço do botão Menu;
- o divisor obsoleto foi substituído por `HorizontalDivider`.

A primeira build desta rodada foi compilada, mas a captura no Moto G06 revelou a regressão. A correção acima ainda exige nova compilação e nova validação física. Não declarar a rodada aprovada antes dessa conferência.


## Correção de compilação — definição compartilhada de geometria

A compilação após a correção de edge-to-edge revelou que `AndroidePyGeometry` era referenciada pelo shell e pela Biblioteca, mas não estava definida no arquivo de tema publicado. A definição compartilhada foi adicionada ao `AndroidePyTheme.kt`, junto com as formas e tipografia industriais usadas pelo tema. Isso centraliza `Control`, `Panel` e `Drawer` e elimina as referências não resolvidas. A compilação local ainda precisa ser repetida; não há aprovação de build ou de validação física registrada para esta correção.

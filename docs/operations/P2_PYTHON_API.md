# P2.0.7 — Contrato público da API Python `mobile.screen`

**Estado (atualização em 2026-11-29):** API v1 implementada na branch; catálogo com dez capacidades `screen.*`. Testes JVM/Python host e build debug foram reportados como aprovados; suíte Python host B3: 28/28 PASS. Validação física de `type_text()` aprovada no Moto G06 para campo comum de busca do Chrome; exclusão funcional por `delete_coordinate_map()` aprovada no cenário físico documentado. Prova de `ON DELETE CASCADE` no SQLite real e divergências de contexto/reprojeção estão deferidas como dívidas técnicas, não aprovadas. Não houve merge em `main`.
**Branch:** `feat/p2-accessibility-automation`  
**Data:** 2026-11-25  
**Dependência:** `P2_ASYNC_PROTOCOL.md` (protocolo interno v1).

## 1. Objetivo e fronteira pública

A API `mobile.screen` oferece operações síncronas de curta duração para consultar estado/interagir geometricamente e uma captura de mapas iniciada de forma assíncrona por handle. O handle permite ao script continuar executando enquanto a sessão nativa coleta pontos.

A implementação Kotlin permanece assíncrona conforme o protocolo P2.0.6. Operações pontuais podem aguardar resultado somente no worker serial Python. A captura de mapa não aguarda: `capture_coordinates()` retorna imediatamente um `CaptureHandle` Python opaco, que expõe `status()`, `result(timeout_ms=...)` e `cancel()`. `result()` é a única operação explicitamente bloqueante do handle e só pode aguardar no worker Python; o script pode executar outras instruções antes de chamá-la. O handle não expõe objetos Android, futures Java, handlers ou detalhes do lifecycle.

Esta especificação define contratos públicos futuros. Na entrada da P2.2-A, nenhuma função estava implementada. A subetapa agora adiciona as cinco funções descritas neste documento, mas elas ainda não são anunciadas em `mobile.capabilities` enquanto os testes da branch não forem executados e aprovados.

## 2. Política de retorno e erros

- Sucesso: dicionários, listas e valores Python simples, serializáveis.
- Falhas operacionais: exceção pública `mobile.screen.ScreenError`, derivada de `RuntimeError`.
- Argumentos inválidos: `TypeError` para tipo incorreto e `ValueError` para valor fora do domínio/limites.
- Bridge ausente ou não configurada: `ScreenError(code="BRIDGE_NOT_CONFIGURED")`.
- `ScreenError` expõe os atributos `code` (identificador estável), `retryable` (booleano) e `request_id` (UUID ou `None` quando não houve solicitação).
- O texto de `str(error)` é explicativo; scripts devem tomar decisões pelo atributo `code`, nunca analisar a mensagem.
- A API legada `mobile.apps.launch()` mantém seu contrato atual de retorno estruturado com `ok`; P2 não o altera.

Exemplo de tratamento:

```python
from mobile.screen import ScreenError, tap

try:
    result = tap(500, 800)
except ScreenError as error:
    print(error.code, error.retryable)
```

## 3. Estado e disponibilidade

### `get_status() -> dict`

Consulta o estado atual sem abrir Configurações, solicitar autorização ou tentar reconectar o serviço.

Retorno:

```python
{
    "enabled": True,
    "connected": True,
    "state": "connected"
}
```

Estados estáveis:
- `not_enabled`: o usuário não habilitou o serviço nas configurações Android.
- `disconnected`: a autorização está habilitada, mas o Android ainda não vinculou uma instância operacional.
- `connected`: o serviço está conectado e o gateway pode encaminhar operações.

`enabled` representa autorização/configuração do sistema; `connected` representa conexão efetiva publicada pelo lifecycle. Um não deve ser inferido do outro. A consulta não garante que uma operação específica seja aceita pelo aplicativo de destino.

## 4. Interação geométrica

Todas as operações de interação são síncronas para o script, recebem timeout finito em milissegundos e retornam um dicionário com pelo menos:

```python
{
    "request_id": "uuid",
    "operation": "screen.tap",
    "completed": True
}
```

`completed` significa que a operação Android alcançou o estado terminal observável pelo adaptador (por exemplo, callback de gesto concluído ou ação de nó aceita). **Não significa que o aplicativo de destino realizou a intenção do usuário**, como abrir uma tela, enviar um formulário ou alterar um dado.

Timeout padrão de interação: `10_000` ms. Limite público: de 1 a 120.000 ms. O prazo inclui fila e execução, conforme P2.0.6.

### `tap(x, y, *, coordinate_space="pixels", timeout_ms=10_000) -> dict`

Executa um toque simples em uma posição da tela.

- `coordinate_space`: `"pixels"` ou `"normalized"`.
- Pixels: coordenadas de tela em pixels lógicos Android, com origem no canto superior esquerdo do display.
- Normalizadas: valores reais no intervalo inclusivo [0, 1], relativos à largura/altura total do display; 1.0 é convertido para o último pixel válido.
- Valores não finitos, negativos ou fora dos limites são rejeitados localmente.
- O alvo é geométrico; não há identificação semântica do elemento.

### `type_text(text, *, timeout_ms=10_000) -> dict`

Insere texto no campo editável atualmente focado.

- Exige campo editável focado e suporte do nó à ação Android `ACTION_SET_TEXT`.
- A operação substitui o conteúdo atual do campo; não promete anexar texto ao final.
- Não tenta descobrir o campo por coordenadas e não promete fallback universal por teclas.
- Campos sem foco, somente leitura, protegidos ou que não aceitem a ação podem produzir `ACTION_UNSUPPORTED` ou `ACTION_REJECTED`.
- Texto digitado não deve ser incluído em logs por padrão.
- A implementação inicial limita o texto a 10.000 caracteres e só aceita um nó focado, editável, habilitado, com `ACTION_SET_TEXT` e classificado como texto comum pela política conservadora de `inputType`.
- Campos marcados como senha/sensíveis, tipos numéricos e classificações desconhecidas/ambíguas são bloqueados. A classificação depende dos sinais fornecidos pelo Android/aplicativo e não é uma garantia universal de detecção de conteúdo sensível.
- Texto vazio é aceito pelo contrato da ação Android e pode limpar o campo; scripts devem usá-lo conscientemente.
- Na P2.2-A, `type_text()` será liberado somente para campos comuns com foco e ação de texto suportada. Campos identificados como sensíveis e campos ambíguos serão bloqueados por padrão; não haverá fallback que contorne a proteção.
- A futura exceção para preenchimento de campos sensíveis exigirá consentimento explícito e independente de escrita, concedido pela UI hospedeira e limitado à execução e ao aplicativo de destino, conforme ADR-0009. Essa concessão não faz parte da P2.2 inicial.

### `swipe(x1, y1, x2, y2, *, coordinate_space="pixels", duration_ms=350, timeout_ms=10_000) -> dict`

Executa um gesto de deslize entre dois pontos.

- Coordenadas seguem a mesma convenção de `tap`.
- `duration_ms` é inteiro positivo entre 1 e 10.000 ms.
- Gestos são serializados pelo coordenador nativo; novo despacho não pode cancelar inadvertidamente um gesto ainda ativo.
- O callback terminal informa conclusão/cancelamento do gesto, não o efeito semântico no app.

### `scroll(direction="down", *, distance=0.7, duration_ms=350, timeout_ms=10_000) -> dict`

Atalho geométrico de rolagem que executa um gesto vertical ou horizontal a partir do centro do display.

- `direction`: `"up"`, `"down"`, `"left"` ou `"right"`, indicando a direção em que o conteúdo deve se deslocar; o dedo percorre a direção oposta.
- `distance`: fração entre 0 e 1 (exclusive 0, inclusive 1) do eixo correspondente do display.
- `duration_ms`: mesmo limite de `swipe`.
- O centro do display é a âncora inicial; esta primeira versão não recebe seletor de contêiner nem garante rolagem de uma região específica.
- A implementação usa o mesmo mecanismo serializado de gestos. A confirmação de movimento real do conteúdo não é prometida.

## 5. Mapa de Coordenadas

O mapa é um perfil local persistente, com pontos nomeados e metadados de calibração. O overlay de seleção intercepta intencionalmente os toques enquanto estiver ativo. O script recebe apenas dados serializáveis.

Cada mapa contém:
- `schema_version`, `name` e data de criação;
- contexto de display: largura/altura em pixels, densidade e rotação;
- pacote do aplicativo em primeiro plano no momento da captura, quando identificável;
- lista de pontos nomeados, cada um com `x_px`, `y_px`, `x_normalized` e `y_normalized`.

Coordenadas normalizadas são calculadas em relação ao display completo. Elas permitem reprojeção para outra resolução, mas não corrigem mudanças de layout, conteúdo, barras do sistema ou escala do aplicativo.

### `capture_coordinates(name, *, delay_ms=30_000, timeout_ms=120_000) -> CaptureHandle`

Valida e agenda a captura de um mapa novo, retornando um handle sem aguardar a seleção dos pontos.

- `name` é obrigatório, não vazio após trim e limitado a 80 caracteres.
- `delay_ms` define a espera antes da ativação do overlay; zero inicia imediatamente. Limite: 0 a 120.000 ms. A espera é executada nativamente e não bloqueia o worker Python.
- `timeout_ms` é o prazo total da solicitação de captura, incluindo espera inicial, seleção e conclusão; limite: 1.000 a 300.000 ms. O tempo visível da seleção B3 é derivado do orçamento monotônico restante quando a espera inicial termina, de modo que não ultrapasse o prazo total. A sessão B2 independente mantém duração configurável de 15–300 s, padrão 120 s.
- Retorno imediato: objeto `CaptureHandle` Python com `capture_id` UUID. Não é uma operação de espera.
- O usuário pode selecionar vários pontos, atribuir nomes, substituir/refazer ou remover pontos, concluir ou cancelar.
- O nome de mapa já existente produz `ScreenError(code="MAP_ALREADY_EXISTS")`; a captura não sobrescreve mapas silenciosamente.
- Cancelamento, timeout ou falha antes da conclusão não persistem mapa parcial.
- A persistência ocorre exclusivamente pelo repositório Kotlin/Room após conclusão válida.

### `CaptureHandle.status() -> dict`

Consulta sem bloqueio o estado da captura: `scheduled`, `active`, `saving`, `completed`, `cancelled`, `expired` ou `failed`. `saving` indica que a seleção terminou e a transação Room está em andamento. Quando concluída, inclui o mapa serializável em `result`; falhas incluem `error_code` estável.

### `CaptureHandle.result(*, timeout_ms=None) -> dict`

Aguarda explicitamente a conclusão no worker Python e retorna o mapa completo. Um timeout local de espera não cancela a sessão nativa. Cancelamento, expiração ou falha terminal levantam `ScreenError` com o código correspondente. Nunca pode ser chamado na main thread Android.

### `CaptureHandle.cancel() -> dict`

Solicita cancelamento da sessão nativa e retorna `cancel_requested`; a confirmação terminal deve ser consultada por `status()`. Handles já terminais retornam seu estado sem alterá-lo. Durante `saving`, o cancelamento é recusado (`CAPTURE_ALREADY_COMPLETED`), pois a transação já foi iniciada. Cancelar antes da persistência descarta todos os pontos em memória.

O handle é um objeto Python local, não um objeto Java/Android. O `capture_id` pode ser serializado para diagnóstico, mas o objeto não é persistido entre execuções de script nem após reinício do processo.

### `list_coordinate_maps() -> list[dict]`

Lista mapas persistidos, retornando resumos com nome, data de criação e quantidade de pontos. Não inclui conteúdo de tela.

### `get_coordinate_map(name) -> dict`

Retorna o mapa completo pelo nome. Nome inexistente produz `ScreenError(code="MAP_NOT_FOUND")`.

### `delete_coordinate_map(name) -> dict`

Exclui o mapa pelo nome e retorna `{"name": name, "deleted": True}`. Nome inexistente produz `ScreenError(code="MAP_NOT_FOUND")`.

### `tap_point(map_name, point_name, *, timeout_ms=10_000) -> dict`

Executa toque usando as coordenadas normalizadas de um ponto salvo.

- Reprojeta o ponto para as dimensões atuais do display.
- Quando o contexto capturado estiver disponível, exige correspondência do pacote em primeiro plano e da orientação; divergência produz `ScreenError(code="MAP_CONTEXT_MISMATCH")`.
- Mudanças de layout dentro do mesmo aplicativo ainda podem invalidar o ponto; o mapa não é reconhecimento semântico.
- Mapa ou ponto inexistente produz `ScreenError(code="MAP_NOT_FOUND")` ou `ScreenError(code="MAP_POINT_NOT_FOUND")`.

## 6. Códigos de erro públicos

A fachada preserva os códigos do protocolo P2.0.6 e acrescenta os erros de domínio abaixo:

| Código | Significado |
|---|---|
| `BRIDGE_NOT_CONFIGURED` | Bridge não configurada no runtime |
| `SERVICE_NOT_ENABLED` | Serviço não habilitado pelo usuário |
| `SERVICE_DISCONNECTED` | Serviço autorizado, mas sem conexão operacional |
| `SERVICE_INTERRUPTED` | Serviço interrompido |
| `QUEUE_FULL` | Limite de solicitações pendentes atingido |
| `TIMEOUT` | Prazo da operação expirou |
| `CANCELLED` | Operação/captura cancelada |
| `ACTION_UNSUPPORTED` | Alvo não oferece a ação solicitada |
| `ACTION_REJECTED` | Android/alvo rejeitou a operação |
| `MAP_ALREADY_EXISTS` | Já existe mapa com o nome informado |
| `MAP_NOT_FOUND` | Mapa não encontrado |
| `MAP_POINT_NOT_FOUND` | Ponto não encontrado no mapa |
| `MAP_CONTEXT_MISMATCH` | Pacote/orientação não corresponde ao contexto capturado |
| `CAPTURE_NOT_FOUND` | Handle não encontrado no processo atual |
| `CAPTURE_ALREADY_ACTIVE` | Outra sessão de captura está ativa |
| `CAPTURE_ALREADY_COMPLETED` | Persistência já começou e não pode mais ser cancelada |
| `INVALID_MAP` | Dados do mapa não passaram pela validação |
| `INTERNAL_ERROR` | Falha nativa inesperada |

Erros de validação de argumentos ocorrem antes da solicitação e usam `TypeError`/`ValueError`, sem `request_id`.

## 7. Integração com a biblioteca `mobile`

- Módulo público: `mobile.screen`; exceção: `mobile.screen.ScreenError`.
- Identificadores planejados no catálogo de capacidades: `screen.get_status`, `screen.tap`, `screen.type_text`, `screen.swipe`, `screen.scroll`, `screen.capture_coordinates`, `screen.list_coordinate_maps`, `screen.get_coordinate_map`, `screen.delete_coordinate_map`, `screen.tap_point`. `CaptureHandle.status/result/cancel` são métodos do handle, não capacidades globais separadas.
- Essas capacidades só poderão ser anunciadas como implementadas no catálogo após cada operação existir e passar pelos testes correspondentes.
- A adição é compatível com `API_VERSION = 1`; não exige quebra do contrato existente. A versão da biblioteca só será alterada quando o módulo for efetivamente entregue.
- A API semântica (por exemplo, localizar/clicar elemento por texto ou atributo) permanece fora deste contrato e será definida na etapa correspondente à Prioridade C.

## 8. Limites de escopo e privacidade

Esta API inicial não captura screenshots, não faz OCR, não lê conteúdo de tela em lote e não monitora continuamente outros aplicativos. O Mapa de Coordenadas persiste somente posições e metadados mínimos de calibração; não persiste texto ou imagem da tela.

A revisão de privacidade P2.0.8 e os ADRs-0008/0009 foram concluídos e aceitos como direção para a implementação. A API pública aqui definida permanece estável; os controles de consentimento e retenção deverão ser implementados na UI hospedeira e na camada nativa, sem permitir que o script conceda a própria autorização.

## 9. Verificação e estado

- A API pública `mobile.screen` está implementada na branch, incluindo interação geométrica, captura assíncrona por `CaptureHandle`, gerenciamento de mapas e `tap_point`.
- O catálogo `mobile.capabilities` anuncia dez operações `screen.*`: `get_status`, `tap`, `type_text`, `swipe`, `scroll`, `capture_coordinates`, `list_coordinate_maps`, `get_coordinate_map`, `delete_coordinate_map` e `tap_point`. A disponibilidade em runtime depende da autorização/conexão do AccessibilityService e das limitações do aplicativo Android de destino.
- Verificação automatizada B3 reportada por Sam em 2026-11-28: testes Python host — 28/28 PASS; `:app:testDebugUnitTest` — `BUILD SUCCESSFUL` (sem total de testes preservado nesta evidência); `:app:assembleDebug` — `BUILD SUCCESSFUL`.
- Validação física registrada: overlay/timer/cancelamento/adição/desfazer/conclusão; persistência e recuperação de mapas; múltiplos pontos; rejeição de nomes duplicados e colisão de nome de mapa; execução de `tap_point` com pontos persistidos. Ver `P2_2B3_PHYSICAL_VALIDATION_REPORT.md`.
- Validações físicas funcionais concluídas na bateria autorizada: `type_text()` e `delete_coordinate_map()` (PASS nos cenários documentados). Dívidas técnicas deferidas, fora desta bateria: prova de `ON DELETE CASCADE` no SQLite real e testes físicos de divergências de pacote/orientação/contexto e reprojeção. Nenhum desses itens deferidos está aprovado.
- P2.2-A/B/C estão fechadas operacionalmente no escopo aprovado. `type_text()` e `delete_coordinate_map()` receberam PASS físico nos cenários documentados. Permanecem deferidas e não aprovadas a prova direta de `ON DELETE CASCADE` no SQLite real e a validação física de divergências de contexto/reprojeção. P2.3 e P2.4 definirão as capacidades de consulta e identificação semântica; não fazem parte desta API v1.

## 6. Diagnóstico persistente — `mobile.diagnostics`

O módulo `mobile.diagnostics` fornece introspecção do logger nativo iniciado junto ao processo Android:

- `get_status() -> dict`: estado do watchdog, resposta recente da main Looper, descartes e localização do documento persistente.
- `get_recent_events(limit=100) -> list[dict]`: eventos recentes mantidos em memória no processo atual; limite de 1 a 500.

O histórico durável é gravado em JSON Lines em `Documents/AndroidePY/diagnostics/androidepy-diagnostics.jsonl` no Android 10/API 29 ou superior. A escrita ocorre fora da main thread e cada linha é sincronizada. O documento permanece após reinicialização; eventos ainda enfileirados no instante de um desligamento forçado podem não chegar ao arquivo.

O módulo não registra texto digitado, coordenadas selecionadas, nomes de pontos ou mensagens de exceção. A capacidade é informativa e não interrompe nem corrige um bloqueio da main Looper. Ver [P2_DIAGNOSTICS_CONTRACT.md](P2_DIAGNOSTICS_CONTRACT.md) para o contrato detalhado.

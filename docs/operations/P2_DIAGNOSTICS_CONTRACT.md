# Androide PY — Diagnóstico persistente do runtime Android

**Estado:** implementação inicial na branch \`feat/p2-accessibility-automation\`.

## Persistência

- Android 10/API 29+: JSON Lines em \`Documents/AndroidePY/diagnostics/androidepy-diagnostics.jsonl\`, via MediaStore, sem permissão ampla de armazenamento.
- Android anterior à API 29: fallback em \`files/diagnostics/androidepy-diagnostics.jsonl\`, no armazenamento privado do app.
- URI do documento compartilhado e tamanho são persistidos em preferências para reabertura após reinício do processo/aparelho.
- Cada evento contém schema, horário civil, relógio monotônico, thread, evento e detalhe técnico limitado.
- Escrita em thread dedicada, com flush e sync por linha; fila limitada a 512 e contador de descartes.
- Rotação ao atingir 5 MiB; documentos anteriores não são removidos automaticamente.
- O arquivo compartilhado sobrevive a reinicializações. Desinstalar o app ou apagar o documento pode removê-lo.

## Monitoramento e privacidade

Watchdog em thread separada agenda heartbeats na main Looper. Atrasos acima de 2.500 ms geram \`main_looper.stalled\` com amostra limitada da stack principal. Não corrige o bloqueio nem prova a instrução causadora. Exceções não tratadas registram tipo, thread e frames limitados antes de delegar ao handler anterior.

A instrumentação cobre ciclo de vida do processo/AccessibilityService, início, timeout e cancelamento da captura, botões do overlay, toque de seleção e operações de anexação/remoção da janela. Não registra texto digitado, coordenadas, nomes de pontos nem mensagens de exceção.

## API Python

\`\`\`python
from mobile import diagnostics
status = diagnostics.get_status()
events = diagnostics.get_recent_events(limit=100)
print(status["log_directory"], status["log_file_name"])
\`\`\`

\`get_recent_events\` consulta o buffer em memória do processo atual. O histórico completo fica no documento JSONL compartilhado.

## Limites e validação

Em desligamento forçado, linhas já sincronizadas permanecem; eventos ainda na fila podem não ser gravados. Se MediaStore falhar, usa armazenamento privado. A validação de escrita, recuperação após reboot e visibilidade no gerenciador de arquivos ainda exige build e teste no Moto G06; esta implementação remota não é evidência física.

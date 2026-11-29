> **Implementação:** em andamento na branch `feat/p-ui-ux-implementation`. A matriz de requisitos continua sendo a fonte de aceite; itens de interação, IME, lifecycle e desempenho dependem de validação automatizada/física.

# P-UI-UX — Requisitos de experiência e organização da interface

**Projeto:** Androide-PY  
**Fase:** P-UI-UX — Reestruturação da interface e experiência de uso  
**Etapa:** P-UI-UX.1 — Diagnóstico e Planejamento  
**Status deste documento:** baseline de requisitos consolidada na P-UI-UX.1; arquitetura e identidade detalhadas na P-UI-UX.2 em 2026-11-29.  
**Branch de documentação:** `docs/p-ui-ux-planning`

## 1. Objetivo e limites

Reorganizar a experiência do Androide-PY em torno das atividades do usuário, reduzindo a aparência de formulário, evitando excesso de controles simultâneos e preservando as capacidades funcionais existentes.

P-UI-UX é uma fase paralela e independente da P2. Ela não altera a sequência, o escopo ou os critérios de aceite de P2.3–P2.5. A interface deve, contudo, acomodar capacidades futuras sem anunciá-las como já implementadas.

Esta documentação registra decisões de produto e requisitos de experiência. Não é uma especificação final de implementação, não aprova componentes ou bibliotecas e não autoriza alterações no código do aplicativo.

## 2. Estrutura principal: três telas

O aplicativo terá inicialmente três destinos principais, acessíveis pelo menu lateral:

1. **Principal / Biblioteca de scripts**
2. **Editor / Desenvolvimento Python**
3. **Configurações**

O menu lateral é o mecanismo principal de navegação e deve estar disponível em qualquer uma das três telas.

## 3. Navegação global

- A navegação entre as três telas ocorre pelo menu lateral, seguindo como referência os padrões de interação do My-CT.
- O menu deve poder ser aberto por gesto de arraste iniciado na borda/canto esquerdo da tela, independentemente da tela ou área funcional atualmente visível.
- O gesto de abertura não deve ser bloqueado pelo editor, console, gavetas ou outros conteúdos da tela.
- O comportamento deve contemplar abertura, fechamento, seleção da seção atual e transições entre telas.
- A implementação deverá avaliar a arbitragem com gestos do Android (incluindo navegação do sistema) sem abandonar o requisito de acesso global ao menu.
- Reaproveitar os padrões arquiteturais de navegação e transição do My-CT como referência, sem copiar indiscriminadamente sua estrutura ou sua identidade visual.

## 4. Tela 1 — Principal / Biblioteca de scripts

Responsabilidade: apresentar e gerenciar os scripts armazenados.

Requisitos:
- Exibir os scripts da biblioteca.
- Permitir criar um novo script.
- Permitir importar arquivos `.py`.
- Disponibilizar ações de gerenciamento de cada script por meio de um pequeno menu contextual próprio.
- Evitar poluição visual e excesso de botões ou ações permanentemente visíveis.
- A tela pode se inspirar na organização da tela de arquivos do My-CT, adaptada ao domínio e às operações do Androide-PY.

Fluxos de seleção e criação:
- Ao selecionar um script existente, abrir a Tela 2 com aquele script carregado.
- Ao iniciar a criação de um script, solicitar primeiro seu nome; depois da confirmação, abrir a Tela 2 com o novo script.
- Importar um arquivo deve incorporá-lo à biblioteca segundo o fluxo de importação existente; o destino posterior deverá manter a coerência com o fluxo de seleção/edição.

## 5. Tela 2 — Editor / Desenvolvimento Python

Responsabilidade: oferecer um ambiente de desenvolvimento de scripts, com o código como foco visual e funcional.

Estrutura:
- O editor ocupa quase toda a área disponível.
- O nome do script aparece na região superior.
- Na região superior direita ficam três ações: **Executar**, **Salvar** e **Mais opções** (três pontos verticais).
- O menu de mais opções dá acesso ao histórico de versões e ao histórico de execuções daquele script.
- O menu lateral global permanece acessível também nesta tela.

Console:
- O console inicia recolhido.
- Recolhido, pode permanecer representado por um elemento pequeno e discreto, semelhante à alça de uma gaveta, na parte inferior.
- Pode ser aberto pelo controle visual ou automaticamente quando um script for executado.
- A abertura ocorre de baixo para cima.
- A gaveta pode ocupar até aproximadamente um terço da tela e deve permitir ajuste de altura.
- Recolher o console não interrompe uma execução em andamento; a saída continua disponível para consulta quando reaberto.

Parâmetros:
- Definições e valores de parâmetros não devem ocupar permanentemente a área principal do editor.
- Devem ficar em uma gaveta/painel auxiliar acionável pelo editor e por gesto de arraste.
- A referência de posicionamento é uma gaveta que entra pelo lado direito da tela.
- O acesso deve ser discreto e não competir visualmente com o código.
- A interface deve distinguir parâmetros declarados pelo desenvolvedor dos valores fornecidos para uma execução.
- A apresentação deve aproveitar os contratos e validações existentes, evitando exigir que o usuário edite JSON diretamente.

Mais opções:
- Histórico de versões do script.
- Histórico de execuções do script.
- Informações e configurações específicas daquele script, quando necessário.
- Configurações gerais do aplicativo não pertencem a esse menu.

Salvamento e navegação:
- Salvar permanece uma ação explícita/manual por meio do botão.
- A interface deve indicar quando há alterações não salvas.
- Sair ou trocar de script sem alterações pendentes deve ser direto.
- Se houver alterações não salvas, o usuário deve receber proteção contra descarte acidental e uma escolha clara antes de perder o conteúdo.
- A estratégia técnica de proteção de rascunho/recuperação ainda será definida na etapa de arquitetura; não presumir salvamento automático a cada tecla.

## 6. Tela 3 — Configurações

Responsabilidade: concentrar configurações gerais, informações de estado e diagnóstico do aplicativo.

Requisitos:
- Disponibilizar informações completas sobre o status do Androide-PY.
- Incluir acesso à área de autorização de acessibilidade do Android, reaproveitando a função hoje disponível na tela principal.
- Organizar informações e ações de configuração sem misturá-las ao fluxo de edição.

Status e acesso rápido:
- O menu lateral pode exibir um indicador resumido do status do Androide-PY em sua região inferior.
- A tela Configurações continua sendo o local para consultar informações completas e acessar o gerenciamento/explicação das autorizações.
- O indicador no menu lateral é complementar; não substitui a tela de configurações.

## 7. Requisitos transversais

- Reduzir a aparência de formulário e organizar a experiência por atividade.
- Evitar excesso de botões, ícones, controles e informação simultânea.
- Manter o editor como foco da Tela 2.
- Usar painéis/gavetas para funções auxiliares, preservando área útil.
- Manter consistência de transições e feedbacks entre telas.
- Garantir que o menu lateral global continue acessível em todas as áreas.
- Preservar funcionalidades existentes: biblioteca, importação/exportação, metadados, parâmetros, dependências, editor, execução, console, histórico de versões e histórico de execuções.
- Não reimplementar nem alterar contratos de persistência/runtime/bridge como consequência incidental da reforma visual.
- Prever estados vazios, carregamento, erro, indisponibilidade e alterações não salvas.
- Validar a experiência em dispositivo Android real, considerando dimensões e gestos do dispositivo de referência.

## 8. Decisões detalhadas na P-UI-UX.2

A arquitetura e a identidade visual foram detalhadas nos seguintes documentos:

- [P-UI-UX.2-ARCHITECTURE.md](P-UI-UX.2-ARCHITECTURE.md) — shell, estado de navegação, gestos, gavetas, estrutura das três telas e contrato de salvamento/execução.
- [VISUAL_DIRECTION.md](VISUAL_DIRECTION.md) — identidade Industrial Futurista, paleta, tokens, tipografia, geometria e movimento.
- [SORA_EDITOR_EVALUATION.md](SORA_EDITOR_EVALUATION.md) — viabilidade, dependências, licenciamento e critérios da prova de integração do editor.

Permanecem para a implementação os ajustes que dependem de build, contraste real, interação e validação física. Eles não reabrem as decisões de arquitetura ou a direção visual sem evidência que justifique revisão.
 
## 9. Encerramento de P-UI-UX.1

P-UI-UX.1 — Diagnóstico e Planejamento foi concluída em 2026-11-29. A estrutura de três telas, fluxos principais, navegação global, comportamento das gavetas, responsabilidades de configurações, requisitos transversais e pontos reservados à P-UI-UX.2 foram registrados e revisados. A P-UI-UX.2 — Arquitetura e Identidade Visual foi concluída documentalmente em 2026-11-29. Suas decisões não alteram os requisitos funcionais aqui consolidados e estão registradas no documento de arquitetura dedicado. A implementação permanece reservada à P-UI-UX.3.

## 10. Critério de encerramento (referência)

A etapa pode ser encerrada quando:
- a estrutura de três telas e seus papéis estiver documentada;
- os fluxos principais de biblioteca, criação, seleção, edição e navegação estiverem definidos;
- o comportamento esperado do console e da gaveta de parâmetros estiver registrado;
- as responsabilidades da tela Configurações e do indicador de status estiverem claras;
- os requisitos transversais e os pontos deixados para P-UI-UX.2 estiverem identificados;
- a documentação estiver revisada e referenciada no roadmap.

Este documento consolida as decisões discutidas, mas seu status permanece como planejamento consolidado até a revisão final e o fechamento explícito da etapa.

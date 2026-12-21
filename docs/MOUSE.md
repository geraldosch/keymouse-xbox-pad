# Como o mouse vira analógico

Mouse e analógico funcionam de jeitos opostos:

- O **mouse** diz *quanto andou*. Andou 2 cm, a câmera deve girar o equivalente a 2 cm.
- O **analógico** diz *a que velocidade girar*. Inclinado, a câmera continua girando até você soltar.
- O analógico é **redondo**, e os jogos têm uma **zona morta** no meio (inclinações pequenas são ignoradas) e uma **curva** (pouca inclinação gira muito devagar, muita inclinação gira muito rápido).

O TecladoPad resolve as três coisas.

## Modo "Mouse de verdade" (padrão)

Cada pedaço que o mouse anda vira uma "dívida de giro". A cada 10 ms o app inclina o analógico na direção dessa dívida, no tanto certo para o jogo girar a câmera exatamente aquela distância, e vai abatendo a dívida. Quando ela acaba, o analógico volta ao centro e a câmera para.

Na prática:

- **Andou o dobro, gira o dobro.** Devagar ou rápido, a mesma distância de mouse dá o mesmo giro.
- **Parou o mouse, a câmera para.** Não precisa empurrar e segurar.
- **Diagonais certas.** A direção sai do vetor (x, y) do mouse e cai dentro do círculo do analógico, então a diagonal não fica mais forte nem mais fraca.
- **Zona morta pulada.** Até um movimento mínimo do mouse passa da zona morta e mexe a câmera.
- **Curva desfeita.** O app aplica o contrário da curva do jogo, para a resposta ficar proporcional.

**Limite físico:** o analógico tem uma velocidade máxima de giro. Um puxão muito rápido e muito longo (virar 180° num golpe) fica um pouco mais curto que o pedido, porque o app descarta o excesso em vez de deixar a câmera girando sozinha por mais de um terço de segundo. Para viradas grandes, aumente a sensibilidade.

## Modo "Segurar o analógico"

O analógico fica onde o mouse deixou. Empurrou para o lado, a câmera continua girando até você trazer o mouse de volta. Dá para escolher depois de quanto tempo parado ele volta ao centro (ou nunca).

## Ajustes

| Ajuste | Quando mexer |
|---|---|
| Sensibilidade | Quanto a câmera gira por centímetro de mouse |
| Zona morta do jogo | Suba se movimentos pequenos não mexem a câmera. Desça se a câmera pula ou treme |
| Curva do jogo | Suba se o mouse devagar gira quase nada e rápido gira demais. Desça se for o contrário |
| Inverter cima e baixo | Inverte o eixo vertical (vale também para o manche do avião) |
| Voltar ao centro com o mouse parado | Só no modo "Segurar": depois de quanto tempo parado o analógico volta ao meio (ou nunca) |

Se o jogo tiver ajuste de zona morta do controle, deixe no mínimo.

## Calibração guiada (Ajustes → Calibrar no GTA)

Precisa estar conectado na TV. Leva uns 2 minutos e usa só a barra de Espaço:

1. **Zona morta:** a câmera começa a girar bem devagar. Aperte Espaço no instante em que ela começar a se mexer.
2. **Volta rápida:** olhe para um objeto fixo (um poste, uma placa). Aperte Espaço para a câmera girar no máximo e de novo quando o objeto passar pelo meio da tela outra vez (uma volta).
3. **Volta média:** o mesmo, com o analógico na metade.

A razão entre os dois tempos dá a curva do jogo (`curva = log(tempo_rápido / tempo_médio) / log(0,5)`). O app mostra o resultado e só salva se você tocar em **Salvar**. Depois disso, ajuste só a sensibilidade.

**Limite conhecido:** em jogos com curva muito acentuada, a câmera começa a se mexer tão devagar que o olho demora a perceber, e a zona morta medida sai um pouco alta. Se depois da calibração movimentos bem pequenos derem um pulo na câmera, baixe a zona morta uns pontos à mão.

## Créditos das ideias

A conversão segue o princípio de "tradução 1 para 1" estudado por anos no projeto [GIMX](https://github.com/matlo/GIMX), que leva teclado e mouse a consoles a partir de um PC. Nenhum código do GIMX foi copiado: o TecladoPad é uma implementação própria, feita para rodar no celular.

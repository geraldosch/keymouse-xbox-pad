<h1 align="center">TecladoPad</h1>

<p align="center">
  <b>Teclado e mouse no Xbox Cloud Gaming da TV Samsung, com GTA 6 pronto.</b><br>
  Sem PC. Sem adaptador pago. Só o seu celular Android e um cabo OTG.
</p>

<p align="center">
  <a href="https://github.com/geraldosch/keymouse-xbox-pad/releases/latest"><img src="https://img.shields.io/github/v/release/geraldosch/keymouse-xbox-pad?label=vers%C3%A3o" alt="versão"></a>
  <a href="https://github.com/geraldosch/keymouse-xbox-pad/releases"><img src="https://img.shields.io/github/downloads/geraldosch/keymouse-xbox-pad/total?label=downloads" alt="downloads"></a>
  <img src="https://img.shields.io/badge/Android-9%2B-3DDC84" alt="Android 9+">
  <img src="https://img.shields.io/badge/internet-n%C3%A3o%20usa-blue" alt="não usa internet">
</p>

<p align="center">
  <a href="https://github.com/geraldosch/keymouse-xbox-pad/releases/latest"><b>⬇️ Baixar o APK</b></a> ·
  <a href="#instalação-em-5-passos">Instalar em 5 passos</a> ·
  <a href="README.en.md">🇺🇸 English</a>
</p>

<p align="center">
  <img src="docs/img/demo.gif" width="760" alt="Demonstração: teclas e mouse acendendo os botões do controle nos modos a pé, carro e avião">
</p>

<p align="center"><sub>🎬 Vídeo: <a href="docs/video/demo-horizontal.mp4">horizontal</a> · <a href="docs/video/demo-vertical.mp4">vertical (celular)</a></sub></p>

O TecladoPad é um app Android que faz o celular aparecer para a TV como um **controle Bluetooth**. Você liga um teclado e um mouse no celular pelo cabo OTG, e cada tecla vira um botão do controle. O mouse vira a câmera.

```
 Teclado ─┐
          ├─ cabo/hub OTG ─► CELULAR ─── Bluetooth ───► TV Samsung (app Xbox)
 Mouse ───┘                (TecladoPad)                "vê um controle"
```

> 🔒 **Não usa internet.** O app só pede permissão de Bluetooth e não envia nada para lugar nenhum. Código aberto, e cada versão traz o SHA-256 do APK para você conferir.

## Funciona / não funciona

| ✅ Funciona | ❌ Não funciona |
|---|---|
| App Xbox nas **TVs Samsung de 2021 em diante** (o GTA 6 chegou ao Xbox Cloud Gaming nessas TVs em dezembro de 2026, com o Brasil na lista) | Direto no console Xbox Series ou no PS5 |
| Jogos do Xbox Cloud Gaming que aceitam controle | GTA 6 em aparelhos onde a Microsoft não libera o jogo na nuvem |
| Celular Android 9+ com OTG e o recurso de controle Bluetooth | Celulares em que o fabricante desligou esse recurso ([como saber](docs/PERGUNTAS.md#meu-celular-funciona)) |

Você precisa ter o jogo (ou o plano) na sua conta Xbox. O TecladoPad só substitui o controle.

## Por que usar

| | **TecladoPad** | reWASD | XIM / Cronus | GIMX |
|---|---|---|---|---|
| Preço | **Grátis** | a partir de US$ 39,99 | hardware pago | grátis + adaptador |
| Precisa de PC | **Não** | Sim | Não | Sim |
| Funciona na TV, sem console | **Sim** | Não | Não | Não |

- **Qualquer tecla em qualquer botão**: toque no botão desenhado na tela e aperte a tecla.
- **Mouse como câmera, de verdade**: a distância que o mouse anda vira o mesmo giro, em qualquer direção. O app pula a zona morta do jogo e desfaz a curva do analógico. [Como funciona](docs/MOUSE.md)
- **Calibração guiada**: em uns 2 minutos, só com a barra de Espaço, o app mede a zona morta e a curva do jogo e sugere o ajuste.
- **3 conjuntos de teclas (GTA 6)**: a pé, carro e avião, com as teclas do GTA V no PC. **1**, **2** e **3** trocam na hora; **F** entra no carro e já troca sozinho.
- **Bipe na troca**: 1 bipe a pé, 2 no carro, 3 no avião. Você sabe o modo sem tirar o olho da TV.
- **Avião com o mouse no manche**, como no GTA V do PC.
- **Botão especial**: a bolinha do mouse aperta L3 + R3 juntos.
- **Reconecta sozinho** (com o app aberto) quando a TV cai ou é ligada depois.

## Do que você precisa

| Item | Detalhe |
|---|---|
| Celular Android 9+ | Com OTG e o recurso de controle Bluetooth. [Como saber](docs/PERGUNTAS.md#meu-celular-funciona) |
| Adaptador OTG | USB-C (ou micro-USB) para USB-A |
| Hub USB, se teclado e mouse forem separados | Ou um **kit teclado + mouse sem fio com um receptor só**, que ocupa uma porta |
| TV Samsung 2021+ com o app Xbox | Pelo Gaming Hub (ou o app Xbox, em alguns modelos de 2021) |

Cabos, hubs e combinações que funcionam: **[Guia de conexões](docs/CONEXOES.md)**.

## Instalação em 5 passos

1. **Instale o APK** no celular ([baixar](https://github.com/geraldosch/keymouse-xbox-pad/releases/latest)). Baixe **só daqui**: cópias em outros sites podem ter vírus. O Android vai pedir para permitir "instalar apps desconhecidos": permita só para o navegador ou o gerenciador de arquivos que você usou.
2. **Ligue teclado e mouse** no celular pelo OTG. No topo do app aparece "Teclado ligado · Mouse ligado".
3. Toque em **Conectar** → **Parear com a TV**. Aceite a permissão de Bluetooth e toque em **Permitir** no aviso para deixar o celular visível. Ele fica visível por 5 minutos.
4. **Na TV**, abra a lista de dispositivos Bluetooth e escolha **Xbox Wireless Controller** (é o celular). Aceite o pedido que aparecer no celular.
5. Abra o jogo na TV e toque em **Jogar** no app. Pronto. **Parar** solta o mouse.

Da segunda vez em diante, é só abrir o app: ele reconecta na TV sozinho.

👉 Na primeira partida, rode **Ajustes → Calibrar no GTA**.

> O nome "Xbox Wireless Controller" é só o nome Bluetooth que o celular usa durante o pareamento, para a TV reconhecer como controle. O nome original volta quando você sai do app. Dá para desligar isso na tela Conectar.

## Teclas principais (GTA 6, a pé)

| Tecla | Faz |
|---|---|
| W A S D | andar |
| Mouse | câmera |
| Clique esquerdo / direito | atirar / mirar |
| Espaço / Shift / Ctrl | pular / correr / agachar |
| F | entrar no carro (e troca para o modo carro) |
| E | interagir (não troca o modo) |
| 1 / 2 / 3 | modo a pé / carro / avião |
| Bolinha do mouse | especial (L3 + R3) |

Carro, avião e todas as teclas: **[docs/TECLAS.md](docs/TECLAS.md)**.

## Telas do app

| A pé | Avião | Ajustes |
|---|---|---|
| <img src="docs/img/a-pe.png" width="300" alt="Modo a pé"> | <img src="docs/img/aviao.png" width="300" alt="Modo avião"> | <img src="docs/img/ajustes.png" width="180" alt="Ajustes"> |

## Documentação

- [Guia de conexões (OTG, hub, teclado sem fio)](docs/CONEXOES.md)
- [Todas as teclas: a pé, carro e avião](docs/TECLAS.md)
- [Como o mouse vira analógico e a calibração](docs/MOUSE.md)
- [Problemas e perguntas frequentes](docs/PERGUNTAS.md)
- [Como compilar o APK](docs/COMPILAR.md)
- [Histórico de versões](CHANGELOG.md)

## Avisos

- **Online:** em modos online, usar teclado e mouse como controle pode ir contra as regras de alguns jogos. Use por sua conta e risco, de preferência no modo história.
- **Compatibilidade:** testado em TV Samsung com o app Xbox. O funcionamento depende do celular e da TV.
- Projeto independente, **sem ligação com Microsoft, Xbox, Samsung, Sony, Rockstar Games ou Take-Two**. As marcas citadas pertencem aos donos e aparecem só para indicar compatibilidade.

## Contribua

Testou em outro celular ou TV, achou um bug ou montou teclas para outro jogo? Abra uma [issue](https://github.com/geraldosch/keymouse-xbox-pad/issues) com o modelo do celular, o modelo e o ano da TV e o que aconteceu. Fotos e vídeos ajudam muito.

Se o projeto te ajudou, deixe uma ⭐: isso ajuda outras pessoas a encontrarem.

---

<p align="center">Desenvolvido por <b>G-Dev Studio</b> · <a href="https://play.google.com/store/apps/dev?id=5746445276587244354">Google Play</a> (em breve)</p>

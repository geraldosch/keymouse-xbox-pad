# Guia de conexões

O celular faz duas coisas ao mesmo tempo:

1. **Recebe** o teclado e o mouse, pela porta USB (OTG).
2. **Envia** os comandos para a TV, pelo Bluetooth, como se fosse um controle.

```
 Teclado ─┐
          ├─ OTG ─► CELULAR ── Bluetooth ──► TV
 Mouse ───┘
```

## 1. Teclado e mouse no celular

### O que é OTG

OTG (On-The-Go) é o recurso que deixa o celular usar aparelhos USB, como pendrive, teclado e mouse. Quase todo Android moderno tem. Para conferir, ligue o teclado: se o celular aceitar, aparece "Teclado ligado" no topo do TecladoPad.

### Combinações que funcionam

| Montagem | Precisa de | Observação |
|---|---|---|
| **Kit sem fio com um receptor só** (teclado + mouse 2,4 GHz) | 1 adaptador OTG | ⭐ O mais simples: um receptor USB pequeno serve para os dois |
| Teclado e mouse com fio | Hub USB OTG (ou adaptador OTG + hub USB comum) | Use um hub com pelo menos 2 portas USB-A |
| Hub com entrada de carregador (PD) | Hub USB-C com porta de energia | Pode carregar o celular enquanto joga (depende do celular: alguns não carregam com OTG ativo) |
| Teclado/mouse Bluetooth no celular | Nada | **Não testado.** O mesmo Bluetooth atenderia o teclado e a TV ao mesmo tempo, o que pode dar atraso |

### Cabos e adaptadores

- **Celular USB-C** (a maioria): adaptador **USB-C macho → USB-A fêmea**.
- **Celular micro-USB** (mais antigos): adaptador **micro-USB macho → USB-A fêmea**.
- **Hub USB-C** com várias portas USB-A: substitui o adaptador e já liga teclado e mouse juntos.

### Dicas

- Teclados com muita luz RGB podem pedir mais energia do que o celular entrega. Se o teclado piscar ou cair, use um hub com fonte (energia).
- Mouse com DPI muito alto deixa a câmera nervosa. Comece com 800 a 1600 DPI e ajuste a sensibilidade no app.
- Jogar consome bateria (tela, Bluetooth e USB ligados). Para partidas longas, um hub com porta de carregador pode ajudar, se o seu celular carregar com OTG ativo.

## 2. Celular na TV (Bluetooth)

### Primeira vez

1. No app: **Conectar → Parear com a TV**. Aceite a permissão de Bluetooth ("Dispositivos próximos", no Android 12+).
2. Toque em **Permitir** no aviso do Android para deixar o celular visível. Ele fica visível por 5 minutos.
3. Na TV Samsung, abra a lista de dispositivos Bluetooth:
   - pelo **Gaming Hub**, na opção de conectar controle; ou
   - pelas **Configurações** da TV, em Conexão → Lista de dispositivos Bluetooth (o caminho muda um pouco conforme o modelo).
4. Escolha **Xbox Wireless Controller** (é o celular) e aceite o pedido que aparecer no celular. Se você desmarcou essa opção na tela Conectar, procure pelo nome do celular.
5. O topo do app mostra **Conectado em (nome da TV)**.

### Próximas vezes

Abra o app. Com ele aberto, ele tenta a TV salva a cada poucos segundos: se a TV cair, desligar ou for ligada depois do app, a conexão volta sozinha. Para o app esquecer a TV, toque em **Conectar → Desconectar** enquanto estiver conectado.

### Botões trocados na TV?

Em **Ajustes**, marque **Formato alternativo do controle (XInput)**, apague o celular da lista de Bluetooth da TV e pareie de novo.

## 3. Durante o jogo

- Toque em **Jogar** no app. O mouse fica "preso" no app e passa a mexer a câmera. Toque em **Parar** para soltar.
- Deixe o app **aberto na tela**. Se você trocar de app, o controle solta todos os botões e, conforme o celular, pode desconectar.
- A tela do app mostra os botões acendendo em tempo real, bom para conferir se uma tecla está chegando.

## Aparelhos

| Aparelho | Situação |
|---|---|
| TV Samsung 2021+ com app Xbox (Gaming Hub) | ✅ Testado pelo autor |
| Outras TVs, Android TV, PC, celulares que aceitam controle Bluetooth | ❔ Devem funcionar, não testados. Conte nas [issues](../../../issues) |
| Console Xbox Series | ❌ Não aceita controle Bluetooth genérico |
| PS5 | ❌ Exige o controle oficial (DualSense) nos jogos de PS5 |

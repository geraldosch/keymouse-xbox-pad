# Como compilar o APK

O projeto não usa Gradle: o `app/build.sh` chama direto as ferramentas do SDK do Android. Leva poucos segundos.

## Precisa de

- Linux ou macOS (no Windows, use o WSL)
- Java 17 ou mais novo (`javac`, `keytool` e `jar`)
- SDK do Android com:
  - `platforms;android-34`
  - `build-tools;36.0.0`

Instalando o SDK pela linha de comando:

```bash
# baixe as "command line tools" em https://developer.android.com/studio#command-tools
sdkmanager --sdk_root="$HOME/android-sdk" "platforms;android-34" "build-tools;36.0.0"
export ANDROID_HOME="$HOME/android-sdk"
```

## Compilar

```bash
cd app
ANDROID_HOME=$HOME/android-sdk ./build.sh
```

Sai o `app/TecladoPad.apk`, já assinado.

## Assinatura

Na primeira vez o script cria a chave `app/chave.jks`. **Guarde essa chave e não a publique:** o Android só aceita atualizar o app por cima se a nova versão for assinada com a mesma chave. A chave está no `.gitignore`. A senha padrão do script é só para testes locais. Para distribuir, crie a chave com uma senha sua: `KS_PASS=suasenha ./build.sh`.

## Estrutura do código

| Arquivo | O que faz |
|---|---|
| `MainActivity.java` | Tela, teclado, mouse preso ao app, ajustes, calibração, conexão |
| `Engine.java` | Junta teclado, mouse e toque e calcula o estado do controle a cada 10 ms; perfis a pé / carro / avião |
| `MouseStick.java` | Converte o mouse em analógico ("mouse de verdade" e "segurar") |
| `Mapping.java` | Liga teclas a botões; teclas padrão de cada perfil |
| `Pad.java` | Botões do controle e o pacote HID enviado pelo Bluetooth |
| `HidLink.java` | Perfil Bluetooth "HID Device": registro, pareamento, reconexão |
| `PadView.java` | Desenho do controle na tela |
| `Keys.java` | Nomes das teclas em português |

## Como o controle aparece para a TV

O app usa a API `BluetoothHidDevice` (Android 9+), se registra como **gamepad HID** e envia pacotes de 15 bytes: dois analógicos de 16 bits, dois gatilhos de 10 bits, direcional (hat) e 11 botões (num campo de 15 posições, na numeração do controle Xbox por Bluetooth). Há um segundo formato (XInput) para aparelhos que leem a ordem dos botões de outro jeito.

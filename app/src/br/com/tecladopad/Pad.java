package br.com.tecladopad;

/** Botões do controle, estado atual e tradução para o pacote HID enviado por Bluetooth. */
final class Pad {
    static final int A = 0, B = 1, X = 2, Y = 3, LB = 4, RB = 5, LT = 6, RT = 7, VIEW = 8, MENU = 9,
            GUIDE = 10, LS = 11, RS = 12, DU = 13, DD = 14, DL = 15, DR = 16,
            LUP = 17, LDOWN = 18, LLEFT = 19, LRIGHT = 20, RUP = 21, RDOWN = 22, RLEFT = 23, RRIGHT = 24;
    /** Botão do app que aperta L3 e R3 juntos (o especial do jogo). Não aparece no desenho. */
    static final int SPECIAL = 25;
    /** Botão do app que solta o manche do mouse no meio (avião). Não aparece no desenho. */
    static final int RECENTER = 26;
    static final int COUNT = 27, DRAWN = 25;

    static final String[] NAME = {"A", "B", "X", "Y", "LB", "RB", "LT", "RT", "View", "Menu", "Guia", "LS", "RS",
            "Direcional cima", "Direcional baixo", "Direcional esquerda", "Direcional direita",
            "Analógico esquerdo: cima", "Analógico esquerdo: baixo", "Analógico esquerdo: esquerda", "Analógico esquerdo: direita",
            "Analógico direito: cima", "Analógico direito: baixo", "Analógico direito: esquerda", "Analógico direito: direita",
            "Especial (L3 + R3)", "Centralizar manche"};

    /** O que o botão faz no GTA 6 (esquema Default), a pé, no carro e no avião. */
    static final String[] HINT_FOOT = {"pular / escalar", "agachar (segurar: descansar)", "soco / corpo a corpo",
            "interagir / entrar no veículo", "guardar arma (segurar: roda de armas)", "cobertura", "mirar", "atirar",
            "mapa", "pausa", "botão Xbox", "correr", "olhar para trás", "celular", "objetivo / minimapa",
            "rádio", "detonar explosivos", "andar para frente", "andar para trás", "andar para a esquerda",
            "andar para a direita", "olhar para cima (o mouse já faz)", "olhar para baixo (o mouse já faz)",
            "olhar para a esquerda (o mouse já faz)", "olhar para a direita (o mouse já faz)",
            "especial: aperta e segura L3 e R3 juntos", "só funciona no avião"};
    static final String[] HINT_CAR = {"freio de mão", "farol (segurar: abaixar no banco)", "soco",
            "sair do veículo", "sem função fixa", "atirar da janela", "frear / ré", "acelerar",
            "mapa", "pausa", "botão Xbox", "buzina / nitro", "olhar para trás", "celular", "objetivo / minimapa",
            "rádio / seta esquerda", "seta direita", "inclinar moto para frente", "inclinar moto para trás",
            "virar à esquerda", "virar à direita", "câmera (o mouse já faz)", "câmera (o mouse já faz)",
            "câmera (o mouse já faz)", "câmera (o mouse já faz)",
            "especial: aperta e segura L3 e R3 juntos", "só funciona no avião"};
    static final String[] HINT_PLANE = {"abrir paraquedas (depois de pular)", "leme: nariz para a direita",
            "leme: nariz para a esquerda", "sair do avião", "sem função fixa", "atirar (avião armado)",
            "diminuir motor / frear", "acelerar motor", "mapa", "pausa", "botão Xbox", "trem de pouso",
            "olhar para trás", "celular", "objetivo / minimapa", "rádio", "sem função fixa",
            "nariz para baixo", "nariz para cima", "inclinar para a esquerda", "inclinar para a direita",
            "câmera", "câmera", "câmera", "câmera",
            "especial: aperta e segura L3 e R3 juntos", "solta o manche do mouse no meio"};

    /** Formato igual ao do controle Xbox por Bluetooth. */
    static final int LAYOUT_XBOX = 0;
    /** Formato XInput do Linux (mesma ordem de eixos e botões do controle com fio). */
    static final int LAYOUT_XINPUT = 1;

    static final int REPORT_ID = 1;
    static final int REPORT_LEN = 15;

    /** Posição (número HID) de cada botão de A até RS; 0 = não é botão digital. */
    private static final int[] USAGE = {1, 2, 4, 5, 7, 8, 0, 0, 11, 12, 13, 14, 15};
    /** Ordem compacta usada no formato XInput. */
    private static final int[] XORDER = {A, B, X, Y, LB, RB, VIEW, MENU, GUIDE, LS, RS};

    static final class State {
        final boolean[] on = new boolean[COUNT];
        float lx, ly, rx, ry; // -1..1, y positivo = para baixo
    }

    static byte[] descriptor(int layout) {
        Bytes d = new Bytes();
        d.add(0x05, 0x01, 0x09, 0x05, 0xA1, 0x01, 0x85, REPORT_ID);
        if (layout == LAYOUT_XBOX) {
            stick(d, 0x30, 0x31);          // X, Y
            stick(d, 0x32, 0x35);          // Z, Rz = analógico direito
            d.add(0x05, 0x02);
            trigger(d, 0xC5);              // Brake = LT
            trigger(d, 0xC4);              // Accelerator = RT
        } else {
            stick(d, 0x30, 0x31);          // X, Y
            stick(d, 0x33, 0x34);          // Rx, Ry = analógico direito
            trigger(d, 0x32);              // Z = LT
            trigger(d, 0x35);              // Rz = RT
        }
        // direcional (hat)
        d.add(0x05, 0x01, 0x09, 0x39, 0x15, 0x01, 0x25, 0x08, 0x35, 0x00, 0x46, 0x3B, 0x01, 0x66, 0x14, 0x00,
                0x75, 0x04, 0x95, 0x01, 0x81, 0x42,
                0x75, 0x04, 0x95, 0x01, 0x15, 0x00, 0x25, 0x00, 0x35, 0x00, 0x45, 0x00, 0x65, 0x00, 0x81, 0x03);
        d.add(0x05, 0x09);
        int bits;
        if (layout == LAYOUT_XBOX) {
            d.add(0x19, 0x01, 0x29, 0x0F);
            bits = 15;
        } else {
            for (int b : XORDER) d.add(0x09, USAGE[b]);
            bits = XORDER.length;
        }
        d.add(0x15, 0x00, 0x25, 0x01, 0x75, 0x01, 0x95, bits, 0x81, 0x02);
        d.add(0x75, 0x01, 0x95, 16 - bits, 0x81, 0x03);
        d.add(0xC0);
        return d.get();
    }

    private static void stick(Bytes d, int u1, int u2) {
        d.add(0x09, 0x01, 0xA1, 0x00, 0x09, u1, 0x09, u2, 0x15, 0x00, 0x27, 0xFF, 0xFF, 0x00, 0x00,
                0x95, 0x02, 0x75, 0x10, 0x81, 0x02, 0xC0);
    }

    private static void trigger(Bytes d, int usage) {
        d.add(0x09, usage, 0x15, 0x00, 0x26, 0xFF, 0x03, 0x95, 0x01, 0x75, 0x0A, 0x81, 0x02,
                0x15, 0x00, 0x25, 0x00, 0x75, 0x06, 0x95, 0x01, 0x81, 0x03);
    }

    static byte[] report(State s, int layout) {
        byte[] r = new byte[REPORT_LEN];
        put16(r, 0, axis(s.lx));
        put16(r, 2, axis(s.ly));
        put16(r, 4, axis(s.rx));
        put16(r, 6, axis(s.ry));
        put16(r, 8, s.on[LT] ? 1023 : 0);
        put16(r, 10, s.on[RT] ? 1023 : 0);
        r[12] = (byte) hat(s.on[DU], s.on[DD], s.on[DL], s.on[DR]);
        int bits = 0;
        if (layout == LAYOUT_XBOX) {
            for (int i = 0; i < USAGE.length; i++) if (USAGE[i] > 0 && s.on[i]) bits |= 1 << (USAGE[i] - 1);
        } else {
            for (int i = 0; i < XORDER.length; i++) if (s.on[XORDER[i]]) bits |= 1 << i;
        }
        put16(r, 13, bits);
        return r;
    }

    private static int axis(float v) {
        v = Math.max(-1f, Math.min(1f, v));
        return v < 0 ? Math.round(32768 + v * 32768) : Math.round(32768 + v * 32767);
    }

    static int hat(boolean u, boolean d, boolean l, boolean r) {
        int y = (d ? 1 : 0) - (u ? 1 : 0), x = (r ? 1 : 0) - (l ? 1 : 0);
        if (y < 0) return x < 0 ? 8 : x > 0 ? 2 : 1;
        if (y > 0) return x < 0 ? 6 : x > 0 ? 4 : 5;
        return x < 0 ? 7 : x > 0 ? 3 : 0;
    }

    private static void put16(byte[] r, int at, int v) {
        r[at] = (byte) v;
        r[at + 1] = (byte) (v >> 8);
    }

    private static final class Bytes {
        private final java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        void add(int... v) { for (int b : v) o.write(b); }
        byte[] get() { return o.toByteArray(); }
    }
}

package br.com.tecladopad;

/**
 * Transforma movimento do mouse em inclinação do analógico direito.
 *
 * Modo MOUSE (recomendado): cada pedaço que o mouse anda vira uma "dívida" de giro da câmera.
 * O app inclina o analógico na direção dessa dívida e vai pagando ela aos poucos, no máximo que o
 * analógico aguenta. Resultado: a câmera gira a distância que o mouse andou, em linha reta, e para
 * sozinha. Não precisa empurrar e segurar. Como a direção sai do vetor (x, y), o círculo do
 * analógico nunca corta as diagonais.
 *
 * Modo SEGURAR: o analógico fica onde o mouse deixou (empurrou para o lado, fica no lado).
 *
 * Nos dois modos a inclinação passa por uma "curva inversa": os jogos fazem o analógico fraco
 * girar bem devagar e o forte bem rápido (curva). Aqui fazemos o contrário, para que o dobro de
 * mouse dê o dobro de giro.
 */
final class MouseStick {
    static final int MOUSE = 0, HOLD = 1;
    static final int NEVER = -1;
    /** Tempo (s) em que a dívida de giro vai sendo paga: menor = mais rápido, maior = mais suave. */
    private static final float TAU = 0.04f;

    int mode = MOUSE;
    /** 0..100: quanto maior, menos precisa mexer o mouse. */
    int sensitivity = 50;
    /** 0..40 (%): zona morta do jogo; abaixo disso o jogo ignora o analógico. */
    int minPush = 18;
    /** 10..30 = curva do jogo de 1,0 a 3,0 (1,0 = reta). */
    int curve = 15;
    boolean invertY;
    /** Modo segurar: milissegundos parado até voltar ao centro. */
    int returnPosition = NEVER;

    private float debtX, debtY, px, py;
    private long lastMove;
    float outX, outY;

    void step(float dx, float dy, long now) {
        if (invertY) dy = -dy;
        boolean moved = dx != 0 || dy != 0;
        if (moved) lastMove = now;
        if (mode == MOUSE) track(dx, dy);
        else hold(dx, dy, moved, !moved && returnPosition != NEVER && now - lastMove >= returnPosition);
    }

    /** Pontos de mouse por segundo que equivalem ao analógico no máximo. */
    private float fullSpeed() {
        return (float) (6000 * Math.pow(400.0 / 6000.0, sensitivity / 100.0));
    }

    private void track(float dx, float dy) {
        float full = fullSpeed();
        debtX += dx;
        debtY += dy;
        float d = (float) Math.hypot(debtX, debtY);
        float cap = full * 0.35f; // giro máximo guardado: um puxão enorme não fica girando por segundos
        if (d > cap) { debtX *= cap / d; debtY *= cap / d; d = cap; }
        if (d < 0.3f) { debtX = debtY = 0; outX = outY = 0; return; }
        float n = Math.min(1f, d / TAU / full);            // velocidade pedida, 0..1
        float paid = n * full * Engine.STEP_MS / 1000f;    // quanto esse passo gira
        float keep = Math.max(0f, (d - paid) / d);
        float ux = debtX / d, uy = debtY / d, mag = shape(n);
        debtX *= keep;
        debtY *= keep;
        outX = ux * mag;
        outY = uy * mag;
    }

    private void hold(float dx, float dy, boolean moved, boolean idle) {
        if (moved) {
            float full = fullSpeed() * 0.4f; // pontos para ir do centro até a borda
            px += dx / full;
            py += dy / full;
            float m = (float) Math.hypot(px, py);
            if (m > 1) { px /= m; py /= m; }
        } else if (idle) {
            px *= .8f;
            py *= .8f;
        }
        float m = (float) Math.hypot(px, py);
        if (m < .03f) {
            if (idle) px = py = 0;
            outX = outY = 0;
            return;
        }
        float mag = shape(m);
        outX = px / m * mag;
        outY = py / m * mag;
    }

    /** 0..1 desejado -> inclinação: pula a zona morta e desfaz a curva do jogo. */
    private float shape(float n) {
        if (n <= 0) return 0;
        float dz = minPush / 100f;
        return dz + (1 - dz) * (float) Math.pow(Math.min(1f, n), 10.0 / curve);
    }

    /** Volta o analógico ao centro na hora. */
    void reset() {
        debtX = debtY = px = py = outX = outY = 0;
    }
}

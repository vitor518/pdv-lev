package app.plataforma.common;

import java.security.SecureRandom;
import java.util.UUID;

/** UUID versao 7 (ordenavel por tempo). Necessario para IDs gerados offline nos dispositivos (ADR-003). */
public final class UuidV7 {
    private static final SecureRandom RNG = new SecureRandom();

    private UuidV7() {}

    public static UUID next() {
        return next(System.currentTimeMillis());
    }

    static UUID next(long epochMillis) {
        byte[] r = new byte[10];
        RNG.nextBytes(r);
        long rand12 = ((r[0] & 0x0FL) << 8) | (r[1] & 0xFFL);
        long msb = ((epochMillis & 0xFFFFFFFFFFFFL) << 16) | 0x7000L | rand12;
        long rnd = 0;
        for (int i = 2; i < 10; i++) {
            rnd = (rnd << 8) | (r[i] & 0xFFL);
        }
        long lsb = (rnd & 0x3FFFFFFFFFFFFFFFL) | 0x8000000000000000L;
        return new UUID(msb, lsb);
    }
}

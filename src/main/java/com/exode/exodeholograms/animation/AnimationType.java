package com.exode.exodeholograms.animation;

import java.util.Locale;

public enum AnimationType {

    /** Ítems orbitando que se fusionan gráficamente con el ítem central (libro encantado). */
    FUSION,
    /** Ítems girando en órbita constante alrededor del núcleo. */
    ORBIT,
    /** El núcleo gira sobre sí mismo con inclinación dinámica. */
    SPIN,
    /** Flotación suave con rotación lenta. */
    FLOAT,
    /** Pulso de escala con partículas de portal. */
    PULSE;

    public static AnimationType from(String s) {
        if (s == null) return null;
        try {
            return valueOf(s.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static String names() {
        StringBuilder sb = new StringBuilder();
        for (AnimationType t : values()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(t.name());
        }
        return sb.toString();
    }
}

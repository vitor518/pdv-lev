package app.plataforma.common;

/** Normalizacao e validacao de CPF e CNPJ (inclui o CNPJ alfanumerico: valor do caractere = ASCII - 48). */
public final class Documento {
    private Documento() {}

    /** Remove pontuacao e converte para maiusculas. */
    public static String normalizar(String valor) {
        if (valor == null) return null;
        String n = valor.replaceAll("[.\\-/\\s]", "").toUpperCase();
        return n.isEmpty() ? null : n;
    }

    public static boolean valido(String valor) {
        String n = normalizar(valor);
        if (n == null) return false;
        return n.length() == 11 ? cpfValido(n) : n.length() == 14 && cnpjValido(n);
    }

    static boolean cpfValido(String n) {
        if (!n.matches("\\d{11}") || todosIguais(n)) return false;
        return n.charAt(9) - '0' == dvCpf(n, 9) && n.charAt(10) - '0' == dvCpf(n, 10);
    }

    private static int dvCpf(String n, int len) {
        int soma = 0;
        for (int i = 0; i < len; i++) {
            soma += (n.charAt(i) - '0') * (len + 1 - i);
        }
        int resto = (soma * 10) % 11;
        return resto == 10 ? 0 : resto;
    }

    static boolean cnpjValido(String n) {
        if (!n.matches("[0-9A-Z]{12}\\d{2}") || todosIguais(n)) return false;
        return n.charAt(12) - '0' == dvCnpj(n, 12) && n.charAt(13) - '0' == dvCnpj(n, 13);
    }

    private static int dvCnpj(String n, int len) {
        int soma = 0;
        int peso = 2;
        for (int i = len - 1; i >= 0; i--) {
            soma += (n.charAt(i) - '0') * peso;
            peso = peso == 9 ? 2 : peso + 1;
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    private static boolean todosIguais(String n) {
        return n.chars().distinct().count() == 1;
    }
}

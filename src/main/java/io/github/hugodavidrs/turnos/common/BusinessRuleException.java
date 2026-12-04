package io.github.hugodavidrs.turnos.common;

/**
 * La petición es válida en forma pero rompe una regla del negocio
 * (fecha fuera de rango, hueco que no existe, etc.). Se responde con 422.
 */
public class BusinessRuleException extends RuntimeException {

    private final String code;

    public BusinessRuleException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}

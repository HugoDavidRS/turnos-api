package io.github.hugodavidrs.turnos.common;

/** La petición choca con el estado actual (correo ya registrado, horario ocupado...). Se responde con 409. */
public class ConflictException extends RuntimeException {

    private final String code;

    public ConflictException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}

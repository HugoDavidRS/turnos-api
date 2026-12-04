package io.github.hugodavidrs.turnos.common;

/** El recurso pedido no existe (o no es visible para quien lo pide). Se responde con 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String resource, Object id) {
        super(resource + " " + id + " no existe");
    }
}

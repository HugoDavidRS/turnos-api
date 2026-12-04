package io.github.hugodavidrs.turnos.professional;

import java.time.DayOfWeek;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Guarda {@link DayOfWeek} con la numeración ISO (1 = lunes) en lugar del ordinal de Java
 * (0 = lunes), para que la columna se lea igual desde SQL.
 */
@Converter
class IsoDayOfWeekConverter implements AttributeConverter<DayOfWeek, Short> {

    @Override
    public Short convertToDatabaseColumn(DayOfWeek day) {
        return day == null ? null : (short) day.getValue();
    }

    @Override
    public DayOfWeek convertToEntityAttribute(Short value) {
        return value == null ? null : DayOfWeek.of(value);
    }
}

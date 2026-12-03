package org.ebi.sportbets.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class TippModusTotoDto extends TippModusDto {
    public String getDescription() {
        return """
                \
                1 = Sieg der Heimmannschaft (erstgenannter Verein)\s
                0 = Unentschieden\s
                2 = Sieg der Gastmannschaft (zweitgenannter Verein)""";
    }
}

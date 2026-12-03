package org.ebi.sportbets.dto;

import jakarta.validation.constraints.PositiveOrZero;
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
public class TippModusPointDto extends TippModusDto {

    @PositiveOrZero
    private Integer totalPoints;
    private String description=
     "Verteilungspunkte: Sie bestimmen eine Anzahl von Punkten, die fei nach Wahl auf Heimsieg, Auswärtssieg oder unentschieden verteilt werden. " +
                "Ist die Anzahl der Verteilungspunkte z. B. auf 4 festgelegt, können diese 4 Punkte in allen möglichen Variationen verteilt werden( z.B. 4:0:0, 0:0:4 oder auch 1:0:3 oder 2:2:0 ";
    public String getDescription() {
        return "Verteilungspunkte: Sie bestimmen eine Anzahl von Punkten, die fei nach Wahl auf Heimsieg, Auswärtssieg oder unentschieden verteilt werden. " +
                "Ist die Anzahl der Verteilungspunkte z. B. auf 4 festgelegt, können diese 4 Punkte in allen möglichen Variationen verteilt werden( z.B. 4:0:0, 0:0:4 oder auch 1:0:3 oder 2:2:0 ";
    }
}

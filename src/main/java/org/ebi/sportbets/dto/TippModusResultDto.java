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
public class TippModusResultDto extends TippModusDto {

    @PositiveOrZero
    private Integer tendencyPoints;

    @PositiveOrZero
    private Integer bonusPoints;

    public String getDescription() {
        return "Tendenz-Punkte: Sie tippen lediglich, welches Team gewinnt (Heimsieg, Auswärtssieg) oder ob es unentschieden ausgeht. \n " +
                "Bonus-Punkte: für das exakte Ergebnis:\n" +
                "Der Tipp stimmt exakt mit dem tatsächlichen Spielergebnis überein (Bsp: Sie tippen 2:1, das Spiel endet 2:1). ";
    }
}

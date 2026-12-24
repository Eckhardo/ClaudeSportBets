package org.ebi.sportbets.rowObject;

import java.time.LocalDateTime;

public record EmptyTippRow(Long spielId, LocalDateTime anpfiffdate, Integer heimtore,
                           Integer gasttore, boolean stattgefunden, String heimName,
                           String gastName, Integer spieltagNumber, String roundName,
                           String competitionName) {
}

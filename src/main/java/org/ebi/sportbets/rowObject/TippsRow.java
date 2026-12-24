package org.ebi.sportbets.rowObject;

import java.time.LocalDateTime;

public record TippsRow(Long spielId, LocalDateTime anpfiffdate, Integer heimtore,
                       Integer gasttore, String username, String heimName,
                       String gastName, String roundName, Long tippId, Integer heimTipp,
                       Integer remisTipp, Integer gastTipp, Integer winPoints) {
}

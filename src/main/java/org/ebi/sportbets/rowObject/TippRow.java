package org.ebi.sportbets.rowObject;

import java.time.LocalDateTime;
import java.util.List;

public record TippRow(Long spielId, LocalDateTime anpfiffdate, Integer heimtore,
                      Integer gasttore, Boolean stattgefunden, String heimName,
                      String gastName, Integer spieltagNumber, String roundName,
                      String competitionName, Long tippId, Integer heimTipp,
                      Integer remisTipp, Integer gastTipp, Integer winPoints,
                      Long commMembId) {


}

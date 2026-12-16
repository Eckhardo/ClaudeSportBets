package org.ebi.sportbets.rowObject;

import lombok.Builder;

@Builder(toBuilder = true)
public record TippConfigRow(Long id, String competitionName, Long compMembId, String roundName, Long tippModusId,
                            String tippModusName, Long spieltagId, int spieltagNumber)
{ }




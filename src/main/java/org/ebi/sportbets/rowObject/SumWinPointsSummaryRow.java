package org.ebi.sportbets.rowObject;

public record SumWinPointsSummaryRow(String username, Integer sumWinPoints,
                                     Integer position, Integer positionLast,Integer diffAbsolute,Integer diffRelative) {
}

package org.ebi.sportbets.rowObject;

public record SumWinPointsSummaryRow(String username, Integer sumWinPoints,
                                     Integer position, Integer positionLast,Integer diffAbsolute,Integer diffRelative) {
    public SumWinPointsSummaryRow withDiffAbsolute(Integer diffAbsolute) {
        return new SumWinPointsSummaryRow(this.username,this.sumWinPoints,this.position,this.positionLast,diffAbsolute,this.diffRelative);
    }
    public SumWinPointsSummaryRow withDiffRelative(Integer diffRelative) {
        return new SumWinPointsSummaryRow(this.username,this.sumWinPoints,this.position,this.positionLast,this.diffAbsolute,diffRelative);
    }

    public SumWinPointsSummaryRow withSumWinPoints(int sumWinPoints) {
        return new SumWinPointsSummaryRow(this.username,sumWinPoints,this.position,this.positionLast,this.diffAbsolute,this.diffRelative);

    }

    public SumWinPointsSummaryRow withPosition(int position) {
        return new SumWinPointsSummaryRow(this.username,this.sumWinPoints,position,this.positionLast,this.diffAbsolute,this.diffRelative);
    }
}

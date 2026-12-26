package org.ebi.sportbets.rowObject;

import java.util.List;

public record TippRowsContainer(List<TippRow> tippRows, boolean isUpdate, Long commMembId, Long matchdayId) {
}

package org.ebi.sportbets.service;

import org.ebi.sportbets.entity.Tipper;
import org.ebi.sportbets.repository.TippRepository;
import org.ebi.sportbets.repository.TipperRepository;
import org.ebi.sportbets.rowObject.SumWinPointsRow;
import org.ebi.sportbets.rowObject.SumWinPointsSummaryRow;
import org.ebi.sportbets.rowObject.TippVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class TippTableServiceTest {

    private static final Long COMM_ID = 7L;
    private static final Long COMP_ID = 3L;

    @Mock
    private TippRepository tippRepository;

    @Mock
    private TipperRepository tipperRepository;

    @InjectMocks
    private TippTableService tippTableService;

    private static TippVO matchdays(int start, int stop) {
        return new TippVO(COMP_ID, null, null, COMM_ID, null, start, stop);
    }

    private static SumWinPointsRow sum(String username, Long points) {
        return new SumWinPointsRow(username, points);
    }

    private static SumWinPointsSummaryRow row(String username, int points, int position, int positionLast,
                                              int diffAbsolute, int diffRelative) {
        return new SumWinPointsSummaryRow(username, points, position, positionLast, diffAbsolute, diffRelative);
    }

    private void givenPoints(int start, int stop, SumWinPointsRow... rows) {
        given(tippRepository.findSumWinPointsRowsForMatchdays(start, stop, COMM_ID, COMP_ID)).willReturn(Arrays.asList(rows));
    }

    private void givenMembers(String... usernames) {
        given(tipperRepository.findByCommunityId(COMM_ID)).willReturn(Arrays.stream(usernames)
                .map(username -> Tipper.builder().username(username).build())
                .toList());
    }

    @Test
    void should_listEveryTipper_when_tableIsForFirstMatchday() {
        // Arrange
        givenPoints(1, 1, sum("anna", 3L), sum("bert", 5L));
        givenMembers("anna", "bert", "carl");

        // Act
        List<SumWinPointsSummaryRow> result = tippTableService.retrieveTippTable(matchdays(1, 1));

        // Assert
        assertThat(result).containsExactly(
                row("bert", 5, 1, 1, 0, 0),
                row("anna", 3, 2, 1, -2, -2),
                row("carl", 0, 3, 1, -5, -3));
    }

    @Test
    void should_showCurrentPointsAndBothPositions_when_tableSpansSeveralMatchdays() {
        // Arrange
        givenPoints(1, 2, sum("anna", 4L), sum("bert", 9L));
        givenPoints(1, 1, sum("anna", 4L), sum("bert", 2L));
        givenMembers("anna", "bert");

        // Act
        List<SumWinPointsSummaryRow> result = tippTableService.retrieveTippTable(matchdays(1, 2));

        // Assert
        assertThat(result).containsExactly(
                row("bert", 9, 1, 2, 0, 0),
                row("anna", 4, 2, 1, -5, -5));
    }

    @Test
    void should_keepPointsWithTheirTipper_when_tipperHasNoPointsBefore() {
        // Arrange
        givenPoints(1, 2, sum("anna", 6L), sum("bert", 2L));
        givenPoints(1, 1, sum("bert", 1L));
        givenMembers("anna", "bert");

        // Act
        List<SumWinPointsSummaryRow> result = tippTableService.retrieveTippTable(matchdays(1, 2));

        // Assert
        assertThat(result).containsExactly(
                row("anna", 6, 1, 2, 0, 0),
                row("bert", 2, 2, 1, -4, -4));
    }

    @Test
    void should_shareAndSkipPositions_when_severalGroupsAreTied() {
        // Arrange
        givenPoints(1, 1, sum("anna", 10L), sum("bert", 10L), sum("carl", 8L), sum("dora", 8L), sum("emil", 7L));
        givenMembers("anna", "bert", "carl", "dora", "emil");

        // Act
        List<SumWinPointsSummaryRow> result = tippTableService.retrieveTippTable(matchdays(1, 1));

        // Assert
        assertThat(result)
                .extracting(SumWinPointsSummaryRow::position)
                .containsExactly(1, 1, 3, 3, 5);
    }

    @Test
    void should_countZeroPoints_when_noTippHasBeenEvaluated() {
        // Arrange
        givenPoints(3, 3, sum("anna", null));
        givenMembers("anna");

        // Act
        List<SumWinPointsSummaryRow> result = tippTableService.retrieveTippTable(matchdays(3, 3));

        // Assert
        assertThat(result).containsExactly(row("anna", 0, 1, 1, 0, 0));
    }
}

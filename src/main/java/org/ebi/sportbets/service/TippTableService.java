package org.ebi.sportbets.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ebi.sportbets.entity.Tipper;
import org.ebi.sportbets.repository.TippRepository;
import org.ebi.sportbets.repository.TipperRepository;
import org.ebi.sportbets.rowObject.SumWinPointsRow;
import org.ebi.sportbets.rowObject.SumWinPointsSummaryRow;
import org.ebi.sportbets.rowObject.TippVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TippTableService {
    private final TippRepository tippRepo;
    private final TipperRepository tipperRepo;

    /**
     * The table of a community in one competition for the matchdays startSpieltag to stopSpieltag, best tipper first.
     * positionLast is the position without the stopSpieltag, diffAbsolute the distance to the leader and
     * diffRelative the distance to the row above.
     */
    public List<SumWinPointsSummaryRow> retrieveTippTable(TippVO tippVO) {
        log.info("retrieveTippTable TippVO:: {}", tippVO);

        Map<String, Integer> points = sumPoints(tippVO, tippVO.stopSpieltag());
        // Nothing comes before the first matchday of the range, so everybody starts level
        Map<String, Integer> pointsBefore = tippVO.stopSpieltag() > tippVO.startSpieltag()
                ? sumPoints(tippVO, tippVO.stopSpieltag() - 1)
                : Map.of();

        // Members without any Tipp are listed with 0 points
        Set<String> usernames = new TreeSet<>(points.keySet());
        tipperRepo.findByCommunityId(tippVO.commId()).stream()
                .map(Tipper::getUsername)
                .forEach(usernames::add);

        return toTable(usernames, points, pointsBefore);
    }

    private Map<String, Integer> sumPoints(TippVO tippVO, int stopSpieltag) {
        // The sum is null if none of the Tipps has been evaluated yet
        return tippRepo.findSumWinPointsRowsForMatchdays(
                        tippVO.startSpieltag(), stopSpieltag, tippVO.commId(), tippVO.compId()).stream()
                .collect(Collectors.toMap(SumWinPointsRow::username,
                        row -> row.sumWinPoints() == null ? 0 : row.sumWinPoints().intValue()));
    }

    private List<SumWinPointsSummaryRow> toTable(Set<String> usernames, Map<String, Integer> points,
                                                 Map<String, Integer> pointsBefore) {
        List<String> ranking = new ArrayList<>(usernames);
        // The sort is stable, so tippers with equal points stay in alphabetical order
        ranking.sort(Comparator.comparing((String username) -> points.getOrDefault(username, 0)).reversed());

        List<SumWinPointsSummaryRow> rows = new ArrayList<>();
        for (String username : ranking) {
            int sum = points.getOrDefault(username, 0);
            int leader = points.getOrDefault(ranking.getFirst(), 0);
            int above = rows.isEmpty() ? sum : rows.getLast().sumWinPoints();
            rows.add(new SumWinPointsSummaryRow(username, sum,
                    position(username, usernames, points),
                    position(username, usernames, pointsBefore),
                    sum - leader,
                    sum - above));
        }
        return rows;
    }

    // Tippers with equal points share a position, and the following positions are skipped (1, 1, 3)
    private int position(String username, Set<String> usernames, Map<String, Integer> points) {
        int own = points.getOrDefault(username, 0);
        return 1 + (int) usernames.stream()
                .filter(other -> points.getOrDefault(other, 0) > own)
                .count();
    }
}

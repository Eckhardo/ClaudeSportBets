package org.ebi.sportbets.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ebi.sportbets.entity.Tipper;
import org.ebi.sportbets.repository.CommunityMembershipRepository;
import org.ebi.sportbets.repository.TippRepository;
import org.ebi.sportbets.repository.TipperRepository;
import org.ebi.sportbets.rowObject.SumWinPointsRow;
import org.ebi.sportbets.rowObject.SumWinPointsSummaryRow;
import org.ebi.sportbets.rowObject.TippVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TippTableService {
    private final TippRepository tippRepo;
    private final TipperRepository tipperRepo;

    public List<SumWinPointsSummaryRow> retrieveTippTable(TippVO tippVO) {
        log.info("retrieveTippTable TippVO:: {}", tippVO);

        assert tippVO != null;
        assert tippVO.commId() != null;
        assert tippVO.startSpieltag() != null;
        assert tippVO.stopSpieltag() != null;
        List<String> usernames = new ArrayList<>();
        if (tippVO.stopSpieltag() == 1) {
            return fillTippTableForMatchdayOne(tippVO.commId(), tippVO.startSpieltag(), tippVO.stopSpieltag());
        }


        // fill summary rows with data from matchday before
        List<SumWinPointsSummaryRow> result = preFillTippTable(tippVO, usernames);

        fillTippTable(tippVO, result);
        result.sort(Comparator.comparing(SumWinPointsSummaryRow::sumWinPoints).reversed());
        log.info(" postFill size:: {}", result.size());
        log.debug("");
        return result;
    }


    private List<SumWinPointsSummaryRow> fillTippTableForMatchdayOne(Long commId, Integer startSpieltag, Integer stopSpieltag) {
        log.info("fillTippTableForMatchdayOne:");
        List<SumWinPointsSummaryRow> tippTableRows = new ArrayList<>();
        List<SumWinPointsRow> sumWinPointsRows = tippRepo.findSumWinPointsRowsForMatchdays(startSpieltag, stopSpieltag, commId);

        List<String> usernames = new ArrayList<>();
        if (!sumWinPointsRows.isEmpty()) {
            sumWinPointsRows.sort(Comparator.comparing(SumWinPointsRow::sumWinPoints).reversed());
            int winPointsFirst = 0;
            int winPointsNow = 0;
            int winPointsLatest = 0;
            int position = 1;
            int samePosition = 0;
            boolean firstRow = true;
            for (SumWinPointsRow sumRow : sumWinPointsRows) {
                if (firstRow) {
                    winPointsFirst = sumRow.sumWinPoints()==null?0: sumRow.sumWinPoints().intValue();
                    winPointsLatest =sumRow.sumWinPoints()==null?0: sumRow.sumWinPoints().intValue();
                    SumWinPointsSummaryRow summary = new SumWinPointsSummaryRow(sumRow.username(), winPointsFirst, position, 1,0,0);

                    tippTableRows.add(summary);
                } else {
                    winPointsNow =sumRow.sumWinPoints()==null?0: sumRow.sumWinPoints().intValue();
                    if (winPointsNow < winPointsLatest) {
                        position = ++position + samePosition;
                    } else if (winPointsNow == winPointsLatest) {
                        ++samePosition;
                    }
                    log.info("winPointsLatest {} winPointsNow {}", winPointsLatest, winPointsNow);
                    SumWinPointsSummaryRow summaryRow = new SumWinPointsSummaryRow(sumRow.username(), winPointsNow, position, 1,winPointsNow - winPointsFirst,winPointsNow - winPointsLatest);
                    tippTableRows.add(summaryRow);
                    winPointsLatest = winPointsNow;
                }
                firstRow = false;
                usernames.add(sumRow.username());
                return tippTableRows;
            }
        }

        List<Tipper> tippers = tipperRepo.findByCommunityId(commId);
        for (Tipper tipper : tippers) {
            String username = tipper.getUsername();
            if (!usernames.contains(username)) {
                tippTableRows.add(new SumWinPointsSummaryRow(username, 0, 1, 1,0,0));
                usernames.add(username);

            }
        }
        for (SumWinPointsSummaryRow sumWinPointsRow : tippTableRows) {
            log.info("sumWinPointsRows: {}", sumWinPointsRow);
        }
        return tippTableRows;
    }

    private void fillTippTable(TippVO tippVO, List<SumWinPointsSummaryRow> sumRows) {
        // fill result rows with data from matchday now (just one field)
        List<SumWinPointsRow> latest = tippRepo.findSumWinPointsRowsForMatchdays(tippVO.startSpieltag(), tippVO.stopSpieltag(), tippVO.commId());
        log.info("sumWinPoints size : {}", latest.size());
        latest.sort(Comparator.comparing(SumWinPointsRow::username));
        Iterator<SumWinPointsRow> nowIterator = latest.iterator();
        sumRows.sort(Comparator.comparing(SumWinPointsSummaryRow::username));
        Iterator<SumWinPointsSummaryRow> resultIterator = sumRows.iterator();
        int winPointsFirst = 0;
        int winPointsNow = 0;
        int winPointsLatest = 0;
        boolean isFirstRow = true;
        while (nowIterator.hasNext() && resultIterator.hasNext()) {
            SumWinPointsRow winPointsRow = nowIterator.next();
            log.debug("winPointsRow  : {}", winPointsRow);
            SumWinPointsSummaryRow sumWinPointsSummaryRow = resultIterator.next();
            if (isFirstRow) {
                winPointsFirst = winPointsRow.sumWinPoints()==null?0:winPointsRow.sumWinPoints().intValue();
                winPointsLatest = winPointsRow.sumWinPoints()==null?0:winPointsRow.sumWinPoints().intValue();

                sumWinPointsSummaryRow=   sumWinPointsSummaryRow.withSumWinPoints(winPointsFirst);
                sumWinPointsSummaryRow= sumWinPointsSummaryRow.withDiffAbsolute(0);
                sumWinPointsSummaryRow= sumWinPointsSummaryRow.withDiffRelative(0);
                isFirstRow = false;
            } else {
                winPointsNow= winPointsRow.sumWinPoints().intValue();
                sumWinPointsSummaryRow= sumWinPointsSummaryRow.withSumWinPoints(winPointsNow);
                sumWinPointsSummaryRow=  sumWinPointsSummaryRow.withDiffAbsolute(winPointsNow - winPointsFirst);
                sumWinPointsSummaryRow=  sumWinPointsSummaryRow.withDiffRelative(winPointsNow - winPointsLatest);
                winPointsLatest = winPointsNow;
            }


        }
        sumRows.sort(Comparator.comparing(SumWinPointsSummaryRow::sumWinPoints).reversed());
        winPointsLatest = 0;
        int position = 1;
        int samePosition = 0;
        isFirstRow = true;
        for (SumWinPointsSummaryRow sumRow : sumRows) {
            if (isFirstRow) {
                sumRow.withPosition(position);
                isFirstRow = false;
                winPointsLatest=sumRow.sumWinPoints();
            }
            else {
                winPointsNow = sumRow.sumWinPoints();
                if (winPointsNow < winPointsLatest) {
                    position = ++position + samePosition;
                } else if (winPointsNow == winPointsLatest) {
                    ++samePosition;
                }
                sumRow.withPosition(position);
                winPointsLatest = winPointsNow;
            }
        }


    }


    private List<SumWinPointsSummaryRow> preFillTippTable(TippVO tippVO, List<String> usernames) {
        log.info("preFillTippTable tippVO:: {}", tippVO);
        List<SumWinPointsSummaryRow> tippTableRows = new ArrayList<>();
        List<SumWinPointsRow> latestMinusOne = tippRepo.findSumWinPointsRowsForMatchdays(tippVO.startSpieltag(), tippVO.stopSpieltag() - 1, tippVO.commId());
        latestMinusOne.sort(Comparator.comparing(SumWinPointsRow::sumWinPoints).reversed());

        boolean isFirstRow = true;
        int winPointsNow = 1;
        int winPointsBefore = 1;
        int position = 1;
        for (SumWinPointsRow sumRow : latestMinusOne) {
            SumWinPointsSummaryRow row = null;
            if (isFirstRow) {
                winPointsNow = sumRow.sumWinPoints()==null? 0:sumRow.sumWinPoints().intValue();
                winPointsBefore = sumRow.sumWinPoints()==null? 0:sumRow.sumWinPoints().intValue();
                row = new SumWinPointsSummaryRow(sumRow.username(), winPointsNow, 0, position,0,0);
                isFirstRow = false;
                tippTableRows.add(row);
                usernames.add(sumRow.username());
            } else {
                winPointsNow = sumRow.sumWinPoints().intValue();
                int latestPosition = calculatePosition(winPointsNow, winPointsBefore, position);
                row = new SumWinPointsSummaryRow(sumRow.username(), winPointsNow, 0, latestPosition,0,0);
                tippTableRows.add(row);
                winPointsBefore = sumRow.sumWinPoints().intValue();
                position = latestPosition;
                usernames.add(sumRow.username());
            }

        }
        log.debug("finished preFillTippTable tippVO");
        return tippTableRows;
    }
    private int calculatePosition(int winPointsNow, int winPointsBefore, int position) {
        if (winPointsNow == winPointsBefore) {
            return position;
        } else {
            return position + 1;
        }
    }
}

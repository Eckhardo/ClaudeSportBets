package org.ebi.sportbets.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ebi.sportbets.rowObject.*;
import org.ebi.sportbets.service.TippService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/tippRows")
class TippRowsController {
    private final TippService tippService;

    @GetMapping()
    public List<TippsRow> findTippRowsForCommunity(@ModelAttribute TippVO tippVO) {
        log.debug(":findTippRowsForCommunity tippVO::{}", tippVO);
        return tippService.findTippsRowsForCommunity(tippVO.spieltagId(), tippVO.commId());

    }
    @GetMapping("/container")
    public TippRowsContainer findTippContainerForTipper(@RequestParam() Long commMembId,
                                                        @RequestParam() Long matchdayId) {
        log.info(":findTippContainerForTipper r::{} {}", matchdayId, commMembId);
        TippRowsContainer container;
        List<TippRow> updateableRows = tippService.findTippRowsForTipper(matchdayId, commMembId);
        log.debug(":updateableRows:: {}",updateableRows.size());
        if (updateableRows.isEmpty()) {
            log.info(":empty::{} {}", matchdayId, commMembId);
            List<EmptyTippRow> rows = tippService.findEmptyTippRowsForTipper(matchdayId);
            log.info(":emptyRows:: {}",rows.size());
           List<TippRow> tippRows=this.toTippRows(rows,commMembId);
            container = new TippRowsContainer(tippRows, false, commMembId, matchdayId);
        } else {
            container = new TippRowsContainer(updateableRows, true, commMembId, matchdayId);
            log.debug(":full::{} {}", container.tippRows().size(), container.isUpdate());
        }
        return container;
    }

    public  List<TippRow> toTippRows(List<EmptyTippRow> emptyRows, Long commMembId) {
        return emptyRows.stream().map(e -> new TippRow(e.spielId(),e.anpfiffdate(),
                e.heimtore(),e.gasttore(),e.stattgefunden(),e.heimName(),e.gastName(),e.spieltagNumber(),e.roundName(),e.competitionName(),
                null,0,0,0,0,commMembId)).toList();
    }
}

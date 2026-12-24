package org.ebi.sportbets.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ebi.sportbets.rowObject.TippVO;
import org.ebi.sportbets.rowObject.TippsRow;
import org.ebi.sportbets.service.TippModusService;
import org.ebi.sportbets.service.TippService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

}

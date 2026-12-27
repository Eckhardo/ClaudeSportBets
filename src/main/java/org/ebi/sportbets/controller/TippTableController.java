package org.ebi.sportbets.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ebi.sportbets.rowObject.SumWinPointsSummaryRow;
import org.ebi.sportbets.rowObject.TippVO;
import org.ebi.sportbets.service.TippTableService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/v1/tippTable")
class TippTableController {
    private final TippTableService tippTableService;
    @GetMapping()
    public List<SumWinPointsSummaryRow> retrieveTippTable(@Valid @ModelAttribute TippVO tippVO){
        log.debug(":retrieveTippTable tippVO::{}", tippVO);
        return tippTableService.retrieveTippTable(tippVO);
    }
}

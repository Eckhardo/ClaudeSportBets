package org.ebi.sportbets.controller;


import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ebi.sportbets.dto.SpieltagDto;
import org.ebi.sportbets.dto.TippConfigDto;
import org.ebi.sportbets.rowObject.TippConfigRow;
import org.ebi.sportbets.service.TippConfigService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/tippConfig")
public class TippConfigController {

    private final TippConfigService tippConfigService;


    @GetMapping()
    public ResponseEntity<TippConfigDto> findByMatchdayAndCompMemb(@RequestParam(required = false) Long matchdayId,
                                                                   @RequestParam(required = false) Long compMembId) {
        log.debug(":findByMatchdayAndCompMemb::{} {}", matchdayId, compMembId);
        TippConfigDto dto = tippConfigService.findByMatchdayAndCompMemb(matchdayId, compMembId);
        return ResponseEntity.ok(dto);
    }


    @GetMapping("/rows/{id}")
    public ResponseEntity<List<TippConfigRow>> findRowsByCompMembId(@PathVariable Long id) {
        log.debug(":findRows::{}", id);
        List<TippConfigRow> rows = tippConfigService.findTippConfigRows(id);
        return ResponseEntity.ok(rows);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<TippConfigDto> post(@RequestBody @Valid TippConfigDto newDto) {
        log.debug("save tipp config  {}", newDto);
        TippConfigDto created = tippConfigService.save(newDto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }


    @PutMapping("/{id}")
    public ResponseEntity<TippConfigDto> update(@PathVariable Long id, @RequestBody @Valid TippConfigRow dto) {
        log.debug("update tipp config  {}", dto);
        TippConfigDto updated = tippConfigService.update(id, dto);
        log.info("updated spieltag {}", updated.getId());
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping(value = "/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        log.debug(".delete::{}", id);

        tippConfigService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}

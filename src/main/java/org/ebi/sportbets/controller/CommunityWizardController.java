package org.ebi.sportbets.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ebi.sportbets.dto.CommunityWizardRecord;
import org.ebi.sportbets.dto.CompetitionMembershipDto;
import org.ebi.sportbets.service.CommunityWizardService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/v1/commWizard")
class CommunityWizardController {
    private final CommunityWizardService wizardService;

    @PostMapping()
    @ResponseStatus(HttpStatus.CREATED)
    public CompetitionMembershipDto post(@RequestBody @Valid CommunityWizardRecord communityWizardRecord) {
        log.debug("save CommunityWizardRecord {}", communityWizardRecord);

        return wizardService.save(communityWizardRecord);
    }

}

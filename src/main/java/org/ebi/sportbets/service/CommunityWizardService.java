package org.ebi.sportbets.service;

import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ebi.sportbets.dto.CommunityWizardRecord;
import org.ebi.sportbets.dto.CommunityWizardTippModusRecord;
import org.ebi.sportbets.dto.CompetitionMembershipDto;
import org.ebi.sportbets.entity.*;
import org.ebi.sportbets.enums.TippModusType;
import org.ebi.sportbets.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommunityWizardService {


    private final TipperRepository tipperRepository;
    private final CommunityRepository communityRepository;
    private final CompetitionRepository competitionRepository;
    private final CommunityMembershipRepository commMembRepo;
    private final CompetitionMembershipRepository compMembRepo;
    private final SpieltagRepository spieltagRepository;
    private final TippModusRepository modusRepo;
    private final TippConfigRepository configRepo;


    @Transactional
    public CompetitionMembershipDto save(CommunityWizardRecord record) {
        log.debug("save CommunityWizardRecord {}", record);
        // retrieve existing objects
        Tipper adminTipper = tipperRepository.findByUsername(record.tipperUserName()).orElseThrow(() -> new EntityNotFoundException("adminTipper not found"));
        Competition savedComp = competitionRepository.findById(record.compId()).orElseThrow(() -> new EntityNotFoundException("Competition not found"));
        Optional<Community> community = communityRepository.findByName(record.commName());
        if (community.isPresent()) {
            throw new EntityExistsException("Community already exist with given name:" + record.commName());

        }
        // prepare new community
log.info("save Community ");
        Community savedComm = communityRepository.save( Community.builder()
                .name(record.commName())
                .description(record.commDescription())
                .build());
        CommunityRole role =CommunityRole.builder()
                .name(savedComm.getName()).description(savedComm.getDescription())
                .community(savedComm)
                .build();
        adminTipper.setDefaultCompetitionId(savedComp.getId());
        adminTipper.setDefaultCommunityId(savedComm.getId());
        TipperRole communityAdmin = TipperRole.builder().tipper(adminTipper).role(role).build();

        tipperRepository.save(adminTipper);
        log.info("save AdminTipper ");
        // prepare community membership
        commMembRepo.save(CommunityMembership.builder()
                .community(savedComm)
                .tipper(adminTipper)
                .build());
        CompetitionMembership savedCompMemb = compMembRepo.save( CompetitionMembership.builder()
                .community(savedComm)
                .competition(savedComp)
                .build());
        log.info("save CompetitionMembership ");
        List<CommunityWizardTippModusRecord> modi = record.tippModi();
        List<TippModus> tippModi = new ArrayList<>();
        for (CommunityWizardTippModusRecord modusRecord : modi) {
            final TippModus entity = convertToEntity(modusRecord, savedComm);
            log.info("save TippModus ");
            tippModi.add(modusRepo.save(entity));
        }
        List<Spieltag> matchdays = spieltagRepository.findAllByCompId(record.compId());
        for (Spieltag spieltag : matchdays) {
            log.info("save TippConfig ");
            configRepo.save(TippConfig.builder()
                    .competitionMembership(savedCompMemb)
                    .spieltag(spieltag)
                    .tippModus(tippModi.getFirst())
                    .build());
        }
        // set admin state:


        List<Tipper> memberTippers = tipperRepository.findBySpecificIds(record.tipperIds());
        for (Tipper tipper : memberTippers) {
            if(tipper.getUsername().equals(adminTipper.getUsername())) {
                continue;
            }
            tipper.setDefaultCommunityId(savedComm.getId());
            tipper.setDefaultCompetitionId(savedComp.getId());
            commMembRepo.save(CommunityMembership.builder()
                    .community(savedComm)
                    .tipper(tipper)
                    .build());
        }

        return toCompMembDto(savedCompMemb);

    }

    private TippModus convertToEntity(CommunityWizardTippModusRecord record, Community community) {
        TippModus entity;
        if (record.type().equals(TippModusType.fromEnum(TippModusType.TIPPMODUS_TOTO))) {
            entity = TippModusToto.builder().name(record.name()).deadline(record.deadline()).community(community).build();
        } else if (record.type().equals(TippModusType.fromEnum(TippModusType.TIPPMODUS_POINT))) {
            entity =  TippModusPoint.builder().name(record.name()).deadline(record.deadline()).community(community).totalPoints(record.totalPoints()).build();
        } else if (record.type().equals(TippModusType.fromEnum(TippModusType.TIPPMODUS_RESULT))) {
            entity =  TippModusResult.builder().name(record.name()).deadline(record.deadline()).community(community).tendencyPoints(record.tendencyPoints()).bonusPoints(record.bonusPoints()).build();
        } else {
            throw new RuntimeException("Unknown tippModus type " + record.type());
        }
        return entity;
    }



    private CompetitionMembershipDto toCompMembDto(CompetitionMembership membership) {
        return CompetitionMembershipDto.builder()
                .id(membership.getId())
                // getId() on the lazy proxies does not trigger a load of community or competition
                .communityId(membership.getCommunity().getId())
                .competitionId(membership.getCompetition().getId())
                .createdOn(membership.getCreatedOn())
                .build();
    }
}

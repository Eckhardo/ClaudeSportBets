package org.ebi.sportbets.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ebi.sportbets.dto.CommunityWizardRecord;
import org.ebi.sportbets.dto.CommunityWizardTippModusRecord;
import org.ebi.sportbets.dto.CompetitionMembershipDto;
import org.ebi.sportbets.entity.Community;
import org.ebi.sportbets.entity.CommunityMembership;
import org.ebi.sportbets.entity.CommunityRole;
import org.ebi.sportbets.entity.Competition;
import org.ebi.sportbets.entity.CompetitionMembership;
import org.ebi.sportbets.entity.Spieltag;
import org.ebi.sportbets.entity.Tipper;
import org.ebi.sportbets.entity.TipperRole;
import org.ebi.sportbets.entity.TippConfig;
import org.ebi.sportbets.entity.TippModus;
import org.ebi.sportbets.entity.TippModusPoint;
import org.ebi.sportbets.entity.TippModusResult;
import org.ebi.sportbets.entity.TippModusToto;
import org.ebi.sportbets.enums.TippModusType;
import org.ebi.sportbets.exception.BusinessRuleException;
import org.ebi.sportbets.exception.DuplicateResourceException;
import org.ebi.sportbets.exception.ResourceNotFoundException;
import org.ebi.sportbets.repository.CommunityMembershipRepository;
import org.ebi.sportbets.repository.CommunityRepository;
import org.ebi.sportbets.repository.CompetitionMembershipRepository;
import org.ebi.sportbets.repository.CompetitionRepository;
import org.ebi.sportbets.repository.RoleRepository;
import org.ebi.sportbets.repository.SpieltagRepository;
import org.ebi.sportbets.repository.TipperRepository;
import org.ebi.sportbets.repository.TippConfigRepository;
import org.ebi.sportbets.repository.TippModusRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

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
    private final RoleRepository roleRepository;


    @Transactional
    public CompetitionMembershipDto save(CommunityWizardRecord record) {
        log.debug("save CommunityWizardRecord {}", record);
        // retrieve existing objects
        Tipper adminTipper = tipperRepository.findByUsername(record.tipperUserName())
                .orElseThrow(() -> new ResourceNotFoundException("Tipper with username " + record.tipperUserName() + " not found"));
        Competition savedComp = competitionRepository.findById(record.compId())
                .orElseThrow(() -> new ResourceNotFoundException("Competition", record.compId()));
        if (communityRepository.findByName(record.commName()).isPresent()) {
            throw new DuplicateResourceException("Community already exists with name: " + record.commName());
        }
        // prepare new community
log.info("save Community ");
        Community savedComm = communityRepository.save( Community.builder()
                .name(record.commName())
                .description(record.commDescription())
                .build());
        // admin role of the new community, assigned to the admin tipper (both sides of every association set)
        CommunityRole adminRole = CommunityRole.builder()
                .name(savedComm.getName())
                .description(savedComm.getDescription())
                .community(savedComm)
                .build();
        savedComm.getRoles().add(adminRole);
        TipperRole adminTipperRole = TipperRole.builder().tipper(adminTipper).role(adminRole).build();
        adminRole.getTipperRoles().add(adminTipperRole);
        adminTipper.getTipperRoles().add(adminTipperRole);
        // persisting the role cascades to its TipperRole
        roleRepository.save(adminRole);
        log.info("save CommunityRole ");

        adminTipper.setDefaultCompetitionId(savedComp.getId());
        adminTipper.setDefaultCommunityId(savedComm.getId());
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
        TippModusType type = TippModusType.fromString(record.type());
        if (type == null) {
            throw new BusinessRuleException("Unknown tippModus type " + record.type());
        }
        TippModus entity = switch (type) {
            case TIPPMODUS_TOTO -> TippModusToto.builder().build();
            case TIPPMODUS_POINT -> TippModusPoint.builder().totalPoints(record.totalPoints()).build();
            case TIPPMODUS_RESULT -> TippModusResult.builder()
                    .tendencyPoints(record.tendencyPoints())
                    .bonusPoints(record.bonusPoints())
                    .build();
        };
        entity.setName(record.name());
        entity.setType(type);
        entity.setDeadline(record.deadline());
        entity.setCommunity(community);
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

package org.ebi.sportbets.service;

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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
class CommunityWizardServiceTest {

    private static final String ADMIN_USERNAME = "admin";
    private static final String COMM_NAME = "Kickers";
    private static final String COMM_DESCRIPTION = "Office betting group";
    private static final Long COMP_ID = 4L;
    private static final Long COMM_ID = 2L;
    private static final Long COMP_MEMB_ID = 7L;
    private static final Long ADMIN_ID = 10L;
    private static final Long MEMBER_ID = 11L;

    @Mock
    private TipperRepository tipperRepository;

    @Mock
    private CommunityRepository communityRepository;

    @Mock
    private CompetitionRepository competitionRepository;

    @Mock
    private CommunityMembershipRepository commMembRepo;

    @Mock
    private CompetitionMembershipRepository compMembRepo;

    @Mock
    private SpieltagRepository spieltagRepository;

    @Mock
    private TippModusRepository modusRepo;

    @Mock
    private TippConfigRepository configRepo;

    @Mock
    private RoleRepository roleRepository;

    @InjectMocks
    private CommunityWizardService communityWizardService;

    private static Tipper admin() {
        return Tipper.builder().id(ADMIN_ID).username(ADMIN_USERNAME).build();
    }

    private static Tipper member() {
        return Tipper.builder().id(MEMBER_ID).username("member").build();
    }

    private static Competition competition() {
        return Competition.builder().id(COMP_ID).build();
    }

    private static Community savedCommunity() {
        return Community.builder().id(COMM_ID).name(COMM_NAME).description(COMM_DESCRIPTION).build();
    }

    private static CommunityWizardTippModusRecord totoModus() {
        return CommunityWizardTippModusRecord.builder()
                .name("Toto")
                .type(TippModusType.fromEnum(TippModusType.TIPPMODUS_TOTO))
                .deadline(30)
                .build();
    }

    private static CommunityWizardTippModusRecord pointModus() {
        return CommunityWizardTippModusRecord.builder()
                .name("Points")
                .type(TippModusType.fromEnum(TippModusType.TIPPMODUS_POINT))
                .deadline(15)
                .totalPoints(10)
                .build();
    }

    private static CommunityWizardTippModusRecord resultModus() {
        return CommunityWizardTippModusRecord.builder()
                .name("Result")
                .type(TippModusType.fromEnum(TippModusType.TIPPMODUS_RESULT))
                .deadline(60)
                .tendencyPoints(1)
                .bonusPoints(3)
                .build();
    }

    private static CommunityWizardRecord request(List<Long> tipperIds,
                                                 List<CommunityWizardTippModusRecord> modi) {
        return CommunityWizardRecord.builder()
                .commName(COMM_NAME)
                .commDescription(COMM_DESCRIPTION)
                .compId(COMP_ID)
                .compName("Bundesliga 2026")
                .tipperUserName(ADMIN_USERNAME)
                .tipperIds(tipperIds)
                .tippModi(modi)
                .build();
    }

    /**
     * Stubs the lookups and the community/competition-membership saves of the happy path.
     */
    private void givenHappyPathLookups(Tipper admin, CompetitionMembership savedCompMemb) {
        given(tipperRepository.findByUsername(ADMIN_USERNAME)).willReturn(Optional.of(admin));
        given(competitionRepository.findById(COMP_ID)).willReturn(Optional.of(competition()));
        given(communityRepository.findByName(COMM_NAME)).willReturn(Optional.empty());
        given(communityRepository.save(any(Community.class))).willReturn(savedCommunity());
        given(compMembRepo.save(any(CompetitionMembership.class))).willReturn(savedCompMemb);
        given(modusRepo.save(any(TippModus.class))).willAnswer(invocation -> invocation.getArgument(0));
    }

    private static CompetitionMembership savedCompMemb() {
        return CompetitionMembership.builder()
                .id(COMP_MEMB_ID)
                .community(savedCommunity())
                .competition(competition())
                .build();
    }

    @Test
    void should_returnCompetitionMembershipDto_when_wizardSaved() {
        // Arrange
        LocalDateTime createdOn = LocalDateTime.of(2026, 8, 1, 12, 0);
        CompetitionMembership savedCompMemb = savedCompMemb();
        savedCompMemb.setCreatedOn(createdOn);
        givenHappyPathLookups(admin(), savedCompMemb);
        given(spieltagRepository.findAllByCompId(COMP_ID)).willReturn(List.of());
        given(tipperRepository.findBySpecificIds(List.of(ADMIN_ID))).willReturn(List.of(admin()));

        // Act
        CompetitionMembershipDto result = communityWizardService.save(request(List.of(ADMIN_ID), List.of(totoModus())));

        // Assert
        assertThat(result).isEqualTo(CompetitionMembershipDto.builder()
                .id(COMP_MEMB_ID).communityId(COMM_ID).competitionId(COMP_ID).createdOn(createdOn).build());
    }

    @Test
    void should_saveCommunityWithNameAndDescription_when_wizardSaved() {
        // Arrange
        givenHappyPathLookups(admin(), savedCompMemb());
        given(spieltagRepository.findAllByCompId(COMP_ID)).willReturn(List.of());
        given(tipperRepository.findBySpecificIds(List.of(ADMIN_ID))).willReturn(List.of(admin()));
        ArgumentCaptor<Community> captor = ArgumentCaptor.forClass(Community.class);

        // Act
        communityWizardService.save(request(List.of(ADMIN_ID), List.of(totoModus())));

        // Assert
        then(communityRepository).should().save(captor.capture());
        assertThat(captor.getValue())
                .extracting(Community::getName, Community::getDescription)
                .containsExactly(COMM_NAME, COMM_DESCRIPTION);
    }

    @Test
    void should_setAdminDefaultsToNewCommunityAndCompetition_when_wizardSaved() {
        // Arrange
        Tipper admin = admin();
        givenHappyPathLookups(admin, savedCompMemb());
        given(spieltagRepository.findAllByCompId(COMP_ID)).willReturn(List.of());
        given(tipperRepository.findBySpecificIds(List.of(ADMIN_ID))).willReturn(List.of(admin));

        // Act
        communityWizardService.save(request(List.of(ADMIN_ID), List.of(totoModus())));

        // Assert
        then(tipperRepository).should().save(admin);
        assertThat(admin)
                .extracting(Tipper::getDefaultCommunityId, Tipper::getDefaultCompetitionId)
                .containsExactly(COMM_ID, COMP_ID);
    }

    @Test
    void should_saveCompetitionMembershipForNewCommunity_when_wizardSaved() {
        // Arrange
        givenHappyPathLookups(admin(), savedCompMemb());
        given(spieltagRepository.findAllByCompId(COMP_ID)).willReturn(List.of());
        given(tipperRepository.findBySpecificIds(List.of(ADMIN_ID))).willReturn(List.of(admin()));
        ArgumentCaptor<CompetitionMembership> captor = ArgumentCaptor.forClass(CompetitionMembership.class);

        // Act
        communityWizardService.save(request(List.of(ADMIN_ID), List.of(totoModus())));

        // Assert
        then(compMembRepo).should().save(captor.capture());
        assertThat(captor.getValue())
                .extracting(m -> m.getCommunity().getId(), m -> m.getCompetition().getId())
                .containsExactly(COMM_ID, COMP_ID);
    }

    @Test
    void should_createMembershipsForAdminAndOtherTippers_when_wizardSaved() {
        // Arrange
        Tipper admin = admin();
        Tipper member = member();
        givenHappyPathLookups(admin, savedCompMemb());
        given(spieltagRepository.findAllByCompId(COMP_ID)).willReturn(List.of());
        given(tipperRepository.findBySpecificIds(List.of(ADMIN_ID, MEMBER_ID))).willReturn(List.of(admin(), member));
        ArgumentCaptor<CommunityMembership> captor = ArgumentCaptor.forClass(CommunityMembership.class);

        // Act
        communityWizardService.save(request(List.of(ADMIN_ID, MEMBER_ID), List.of(totoModus())));

        // Assert
        then(commMembRepo).should(times(2)).save(captor.capture());
        assertThat(captor.getAllValues())
                .extracting(m -> m.getTipper().getUsername(), m -> m.getCommunity().getId())
                .containsExactly(
                        tuple(ADMIN_USERNAME, COMM_ID),
                        tuple("member", COMM_ID));
    }

    @Test
    void should_setMemberDefaultsToNewCommunityAndCompetition_when_wizardSaved() {
        // Arrange
        Tipper member = member();
        givenHappyPathLookups(admin(), savedCompMemb());
        given(spieltagRepository.findAllByCompId(COMP_ID)).willReturn(List.of());
        given(tipperRepository.findBySpecificIds(List.of(MEMBER_ID))).willReturn(List.of(member));

        // Act
        communityWizardService.save(request(List.of(MEMBER_ID), List.of(totoModus())));

        // Assert
        assertThat(member)
                .extracting(Tipper::getDefaultCommunityId, Tipper::getDefaultCompetitionId)
                .containsExactly(COMM_ID, COMP_ID);
    }

    @Test
    void should_saveTippModusSubclassPerType_when_wizardSaved() {
        // Arrange
        givenHappyPathLookups(admin(), savedCompMemb());
        given(spieltagRepository.findAllByCompId(COMP_ID)).willReturn(List.of());
        given(tipperRepository.findBySpecificIds(List.of(ADMIN_ID))).willReturn(List.of(admin()));
        ArgumentCaptor<TippModus> captor = ArgumentCaptor.forClass(TippModus.class);

        // Act
        communityWizardService.save(request(List.of(ADMIN_ID), List.of(totoModus(), pointModus(), resultModus())));

        // Assert
        then(modusRepo).should(times(3)).save(captor.capture());
        List<TippModus> saved = captor.getAllValues();
        assertThat(saved.get(0)).isInstanceOf(TippModusToto.class)
                .extracting(TippModus::getName, TippModus::getDeadline, m -> m.getCommunity().getId())
                .containsExactly("Toto", 30, COMM_ID);
        assertThat(saved.get(1)).isInstanceOf(TippModusPoint.class)
                .extracting(TippModus::getName, TippModus::getDeadline, m -> ((TippModusPoint) m).getTotalPoints())
                .containsExactly("Points", 15, 10);
        assertThat(saved.get(2)).isInstanceOf(TippModusResult.class)
                .extracting(TippModus::getName,
                        m -> ((TippModusResult) m).getTendencyPoints(),
                        m -> ((TippModusResult) m).getBonusPoints())
                .containsExactly("Result", 1, 3);
    }

    @Test
    void should_setTippModusTypeMatchingSubclass_when_wizardSaved() {
        // Arrange
        givenHappyPathLookups(admin(), savedCompMemb());
        given(spieltagRepository.findAllByCompId(COMP_ID)).willReturn(List.of());
        given(tipperRepository.findBySpecificIds(List.of(ADMIN_ID))).willReturn(List.of(admin()));
        ArgumentCaptor<TippModus> captor = ArgumentCaptor.forClass(TippModus.class);

        // Act
        communityWizardService.save(request(List.of(ADMIN_ID), List.of(totoModus(), pointModus(), resultModus())));

        // Assert
        then(modusRepo).should(times(3)).save(captor.capture());
        assertThat(captor.getAllValues())
                .extracting(TippModus::getType)
                .containsExactly(TippModusType.TIPPMODUS_TOTO, TippModusType.TIPPMODUS_POINT,
                        TippModusType.TIPPMODUS_RESULT);
    }

    @Test
    void should_createTippConfigWithFirstModusForEverySpieltag_when_wizardSaved() {
        // Arrange
        CompetitionMembership savedCompMemb = savedCompMemb();
        Spieltag spieltag1 = Spieltag.builder().id(100L).spieltagNumber(1).build();
        Spieltag spieltag2 = Spieltag.builder().id(101L).spieltagNumber(2).build();
        givenHappyPathLookups(admin(), savedCompMemb);
        given(spieltagRepository.findAllByCompId(COMP_ID)).willReturn(List.of(spieltag1, spieltag2));
        given(tipperRepository.findBySpecificIds(List.of(ADMIN_ID))).willReturn(List.of(admin()));
        ArgumentCaptor<TippConfig> captor = ArgumentCaptor.forClass(TippConfig.class);

        // Act
        communityWizardService.save(request(List.of(ADMIN_ID), List.of(pointModus(), totoModus())));

        // Assert
        then(configRepo).should(times(2)).save(captor.capture());
        assertThat(captor.getAllValues())
                .allSatisfy(config -> {
                    assertThat(config.getCompetitionMembership()).isSameAs(savedCompMemb);
                    assertThat(config.getTippModus()).isInstanceOf(TippModusPoint.class);
                })
                .extracting(TippConfig::getSpieltag)
                .containsExactly(spieltag1, spieltag2);
    }

    @Test
    void should_saveCommunityRoleForNewCommunity_when_wizardSaved() {
        // Arrange
        givenHappyPathLookups(admin(), savedCompMemb());
        given(spieltagRepository.findAllByCompId(COMP_ID)).willReturn(List.of());
        given(tipperRepository.findBySpecificIds(List.of(ADMIN_ID))).willReturn(List.of(admin()));
        ArgumentCaptor<CommunityRole> captor = ArgumentCaptor.forClass(CommunityRole.class);

        // Act
        communityWizardService.save(request(List.of(ADMIN_ID), List.of(totoModus())));

        // Assert
        then(roleRepository).should().save(captor.capture());
        CommunityRole role = captor.getValue();
        assertThat(role)
                .extracting(CommunityRole::getName, CommunityRole::getDescription, r -> r.getCommunity().getId())
                .containsExactly(COMM_NAME, COMM_DESCRIPTION, COMM_ID);
        assertThat(role.getCommunity().getRoles()).containsExactly(role);
    }

    @Test
    void should_assignCommunityRoleToAdminTipper_when_wizardSaved() {
        // Arrange
        Tipper admin = admin();
        givenHappyPathLookups(admin, savedCompMemb());
        given(spieltagRepository.findAllByCompId(COMP_ID)).willReturn(List.of());
        given(tipperRepository.findBySpecificIds(List.of(ADMIN_ID))).willReturn(List.of(admin));
        ArgumentCaptor<CommunityRole> captor = ArgumentCaptor.forClass(CommunityRole.class);

        // Act
        communityWizardService.save(request(List.of(ADMIN_ID), List.of(totoModus())));

        // Assert
        then(roleRepository).should().save(captor.capture());
        CommunityRole role = captor.getValue();
        assertThat(admin.getTipperRoles())
                .singleElement()
                .satisfies(tipperRole -> {
                    assertThat(tipperRole.getTipper()).isSameAs(admin);
                    assertThat(tipperRole.getRole()).isSameAs(role);
                    assertThat(role.getTipperRoles()).containsExactly(tipperRole);
                });
    }

    @Test
    void should_throwResourceNotFound_when_adminTipperUnknown() {
        // Arrange
        given(tipperRepository.findByUsername(ADMIN_USERNAME)).willReturn(Optional.empty());

        // Act
        Throwable thrown = catchThrowable(() ->
                communityWizardService.save(request(List.of(ADMIN_ID), List.of(totoModus()))));

        // Assert
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);
        then(communityRepository).should(never()).save(any());
    }

    @Test
    void should_throwResourceNotFound_when_competitionUnknown() {
        // Arrange
        given(tipperRepository.findByUsername(ADMIN_USERNAME)).willReturn(Optional.of(admin()));
        given(competitionRepository.findById(COMP_ID)).willReturn(Optional.empty());

        // Act
        Throwable thrown = catchThrowable(() ->
                communityWizardService.save(request(List.of(ADMIN_ID), List.of(totoModus()))));

        // Assert
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);
        then(communityRepository).should(never()).save(any());
    }

    @Test
    void should_throwDuplicateResource_when_communityNameTaken() {
        // Arrange
        given(tipperRepository.findByUsername(ADMIN_USERNAME)).willReturn(Optional.of(admin()));
        given(competitionRepository.findById(COMP_ID)).willReturn(Optional.of(competition()));
        given(communityRepository.findByName(COMM_NAME)).willReturn(Optional.of(savedCommunity()));

        // Act
        Throwable thrown = catchThrowable(() ->
                communityWizardService.save(request(List.of(ADMIN_ID), List.of(totoModus()))));

        // Assert
        assertThat(thrown).isInstanceOf(DuplicateResourceException.class).hasMessageContaining(COMM_NAME);
        then(communityRepository).should(never()).save(any());
    }

    @Test
    void should_throwBusinessRule_when_tippModusTypeUnknown() {
        // Arrange
        given(tipperRepository.findByUsername(ADMIN_USERNAME)).willReturn(Optional.of(admin()));
        given(competitionRepository.findById(COMP_ID)).willReturn(Optional.of(competition()));
        given(communityRepository.findByName(COMM_NAME)).willReturn(Optional.empty());
        given(communityRepository.save(any(Community.class))).willReturn(savedCommunity());
        given(compMembRepo.save(any(CompetitionMembership.class))).willReturn(savedCompMemb());
        CommunityWizardTippModusRecord unknown = totoModus().toBuilder().type("FooTipp").build();

        // Act
        Throwable thrown = catchThrowable(() ->
                communityWizardService.save(request(List.of(ADMIN_ID), List.of(unknown))));

        // Assert
        assertThat(thrown).isInstanceOf(BusinessRuleException.class).hasMessageContaining("FooTipp");
        then(modusRepo).should(never()).save(any());
    }
}

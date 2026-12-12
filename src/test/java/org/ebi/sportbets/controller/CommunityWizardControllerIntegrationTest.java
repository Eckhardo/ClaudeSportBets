package org.ebi.sportbets.controller;

import org.assertj.core.api.InstanceOfAssertFactories;
import org.assertj.core.groups.Tuple;
import org.ebi.sportbets.dto.CommunityWizardRecord;
import org.ebi.sportbets.dto.CommunityWizardTippModusRecord;
import org.ebi.sportbets.dto.CompetitionMembershipDto;
import org.ebi.sportbets.entity.Community;
import org.ebi.sportbets.entity.CommunityMembership;
import org.ebi.sportbets.entity.CommunityRole;
import org.ebi.sportbets.entity.Competition;
import org.ebi.sportbets.entity.CompetitionFamily;
import org.ebi.sportbets.entity.CompetitionMembership;
import org.ebi.sportbets.entity.CompetitionRound;
import org.ebi.sportbets.entity.Spieltag;
import org.ebi.sportbets.entity.Tipper;
import org.ebi.sportbets.entity.TipperRole;
import org.ebi.sportbets.entity.TippConfig;
import org.ebi.sportbets.entity.TippModus;
import org.ebi.sportbets.entity.TippModusPoint;
import org.ebi.sportbets.entity.TippModusResult;
import org.ebi.sportbets.entity.TippModusToto;
import org.ebi.sportbets.enums.TippModusType;
import org.ebi.sportbets.repository.CommunityMembershipRepository;
import org.ebi.sportbets.repository.CommunityRepository;
import org.ebi.sportbets.repository.CompetitionFamilyRepository;
import org.ebi.sportbets.repository.CompetitionMembershipRepository;
import org.ebi.sportbets.repository.CompetitionRepository;
import org.ebi.sportbets.repository.CompetitionRoundRepository;
import org.ebi.sportbets.repository.SpieltagRepository;
import org.ebi.sportbets.repository.TipperRepository;
import org.ebi.sportbets.repository.TipperRoleRepository;
import org.ebi.sportbets.repository.TippConfigRepository;
import org.ebi.sportbets.repository.TippModusRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("it")
class CommunityWizardControllerIntegrationTest {

    private static final String RESOURCE = "/v1/commWizard";
    private static final String ADMIN_USERNAME = "admin";
    private static final String MEMBER_USERNAME = "member";
    private static final String COMM_NAME = "Stammtisch";
    private static final String COMM_DESCRIPTION = "Tipprunde Stammtisch";

    @LocalServerPort
    private int port;

    @Value("${server.servlet.context-path}")
    private String contextPath;

    @Autowired
    private TipperRepository tipperRepository;

    @Autowired
    private TipperRoleRepository tipperRoleRepository;

    @Autowired
    private CommunityRepository communityRepository;

    @Autowired
    private CommunityMembershipRepository communityMembershipRepository;

    @Autowired
    private CompetitionMembershipRepository competitionMembershipRepository;

    @Autowired
    private TippModusRepository tippModusRepository;

    @Autowired
    private TippConfigRepository tippConfigRepository;

    @Autowired
    private SpieltagRepository spieltagRepository;

    @Autowired
    private CompetitionRoundRepository competitionRoundRepository;

    @Autowired
    private CompetitionRepository competitionRepository;

    @Autowired
    private CompetitionFamilyRepository competitionFamilyRepository;

    private WebTestClient client;

    @BeforeEach
    void setUp() {
        client = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port + contextPath + RESOURCE)
                .build();
    }

    // The server runs in its own thread, so there is no test transaction to roll back.
    // Tippers and communities cascade to memberships, roles, tipp modi and tipp configs;
    // families cascade to competitions, rounds and Spieltage.
    @AfterEach
    void tearDown() {
        tipperRepository.deleteAll();
        communityRepository.deleteAll();
        competitionFamilyRepository.deleteAll();
    }

    @Test
    void should_return201WithCompetitionMembership_when_postWithValidRequest() {
        // Arrange
        Tipper admin = saveTipper(ADMIN_USERNAME);
        Competition competition = saveCompetition();
        CommunityWizardRecord request = wizardRequest(competition, List.of(admin.getId()), List.of(totoModus()));

        // Act
        WebTestClient.ResponseSpec response = postWizard(request);

        // Assert
        CompetitionMembershipDto created = response
                .expectStatus().isCreated()
                .expectBody(CompetitionMembershipDto.class)
                .returnResult()
                .getResponseBody();
        Community community = communityRepository.findByName(COMM_NAME).orElseThrow();
        assertThat(created).isNotNull();
        assertThat(created.getId()).isNotNull();
        assertThat(created.getCommunityId()).isEqualTo(community.getId());
        assertThat(created.getCompetitionId()).isEqualTo(competition.getId());
        assertThat(created.getCreatedOn()).isNotNull();
        assertThat(community.getDescription()).isEqualTo(COMM_DESCRIPTION);
        assertThat(competitionMembershipRepository.findByCommunityId(community.getId()))
                .extracting(CompetitionMembership::getId)
                .containsExactly(created.getId());
    }

    @Test
    void should_createMembershipsAndSetDefaults_when_postWithAdminAndMember() {
        // Arrange
        Tipper admin = saveTipper(ADMIN_USERNAME);
        Tipper member = saveTipper(MEMBER_USERNAME);
        Competition competition = saveCompetition();
        CommunityWizardRecord request = wizardRequest(competition,
                List.of(admin.getId(), member.getId()), List.of(totoModus()));

        // Act
        WebTestClient.ResponseSpec response = postWizard(request);

        // Assert
        response.expectStatus().isCreated();
        Long communityId = communityRepository.findByName(COMM_NAME).orElseThrow().getId();
        assertThat(communityMembershipRepository.findByCommunityId(communityId))
                .extracting(membership -> membership.getTipper().getId())
                .containsExactlyInAnyOrder(admin.getId(), member.getId());
        assertThat(tipperRepository.findAllById(List.of(admin.getId(), member.getId())))
                .extracting(Tipper::getDefaultCommunityId, Tipper::getDefaultCompetitionId)
                .containsOnly(tuple(communityId, competition.getId()));
    }

    @Test
    void should_persistTippModusSubclassPerType_when_postWithAllModusTypes() {
        // Arrange
        Tipper admin = saveTipper(ADMIN_USERNAME);
        Competition competition = saveCompetition();
        CommunityWizardRecord request = wizardRequest(competition, List.of(admin.getId()),
                List.of(totoModus(), pointModus(), resultModus()));

        // Act
        WebTestClient.ResponseSpec response = postWizard(request);

        // Assert
        response.expectStatus().isCreated();
        Long communityId = communityRepository.findByName(COMM_NAME).orElseThrow().getId();
        List<TippModus> tippModi = tippModusRepository.findByCommunityId(communityId);
        assertThat(tippModi)
                .extracting(TippModus::getName, TippModus::getType, TippModus::getDeadline)
                .containsExactlyInAnyOrder(
                        tuple("Toto", TippModusType.TIPPMODUS_TOTO, 30),
                        tuple("Points", TippModusType.TIPPMODUS_POINT, 15),
                        tuple("Result", TippModusType.TIPPMODUS_RESULT, 60));
        assertThat(tippModi).filteredOn(TippModusToto.class::isInstance).hasSize(1);
        assertThat(tippModi).filteredOn(TippModusPoint.class::isInstance)
                .singleElement()
                .extracting(modus -> ((TippModusPoint) modus).getTotalPoints())
                .isEqualTo(10);
        assertThat(tippModi).filteredOn(TippModusResult.class::isInstance)
                .singleElement()
                .extracting(modus -> ((TippModusResult) modus).getTendencyPoints(),
                        modus -> ((TippModusResult) modus).getBonusPoints())
                .containsExactly(1, 3);
    }

    @Test
    void should_createTippConfigWithFirstModusForEverySpieltag_when_postWithValidRequest() {
        // Arrange
        Tipper admin = saveTipper(ADMIN_USERNAME);
        Competition competition = saveCompetition();
        List<Spieltag> spieltage = saveSpieltage(competition, 3);
        CommunityWizardRecord request = wizardRequest(competition, List.of(admin.getId()),
                List.of(pointModus(), totoModus()));

        // Act
        CompetitionMembershipDto created = postWizard(request)
                .expectStatus().isCreated()
                .expectBody(CompetitionMembershipDto.class)
                .returnResult()
                .getResponseBody();

        // Assert
        assertThat(created).isNotNull();
        Long pointModusId = tippModusRepository.findByCommunityIdAndName(created.getCommunityId(), "Points")
                .getFirst().getId();
        List<TippConfig> configs = tippConfigRepository.findByCompetitionMembershipId(created.getId());
        assertThat(configs)
                .extracting(config -> config.getSpieltag().getId(), config -> config.getTippModus().getId())
                .containsExactlyInAnyOrder(spieltage.stream()
                        .map(spieltag -> tuple(spieltag.getId(), pointModusId))
                        .toArray(Tuple[]::new));
    }

    @Test
    void should_assignCommunityAdminRoleToAdminTipper_when_postWithValidRequest() {
        // Arrange
        Tipper admin = saveTipper(ADMIN_USERNAME);
        Tipper member = saveTipper(MEMBER_USERNAME);
        Competition competition = saveCompetition();
        CommunityWizardRecord request = wizardRequest(competition,
                List.of(admin.getId(), member.getId()), List.of(totoModus()));

        // Act
        WebTestClient.ResponseSpec response = postWizard(request);

        // Assert
        response.expectStatus().isCreated();
        Long communityId = communityRepository.findByName(COMM_NAME).orElseThrow().getId();
        assertThat(tipperRoleRepository.findWithRoleByTipperId(admin.getId()))
                .extracting(TipperRole::getRole)
                .singleElement()
                .isInstanceOfSatisfying(CommunityRole.class, role -> {
                    assertThat(role.getName()).isEqualTo(COMM_NAME);
                    assertThat(role.getDescription()).isEqualTo(COMM_DESCRIPTION);
                    assertThat(role.getCommunity().getId()).isEqualTo(communityId);
                });
        assertThat(tipperRoleRepository.findByTipperId(member.getId())).isEmpty();
    }

    @Test
    void should_return400WithFieldErrorsAndPersistNothing_when_postWithInvalidRequest() {
        // Arrange
        String invalidRequest = """
                {"commName": "Kick", "tippModi": [{"deadline": -5}]}
                """;

        // Act
        WebTestClient.ResponseSpec response = client.post()
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(invalidRequest)
                .exchange();

        // Assert
        response.expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.path").isEqualTo(contextPath + RESOURCE)
                .jsonPath("$.fieldErrors[*].field").value(fields -> assertThat(fields)
                        .asInstanceOf(InstanceOfAssertFactories.LIST)
                        .containsExactlyInAnyOrder(
                                "commName", "commDescription", "compId", "compName", "tipperUserName", "tipperIds",
                                "tippModi[0].name", "tippModi[0].type", "tippModi[0].deadline"));
        assertThat(communityRepository.count()).isZero();
    }

    @Test
    void should_return404AndPersistNothing_when_postWithUnknownAdminTipper() {
        // Arrange
        Competition competition = saveCompetition();
        CommunityWizardRecord request = wizardRequest(competition, List.of(1L), List.of(totoModus()));

        // Act
        WebTestClient.ResponseSpec response = postWizard(request);

        // Assert
        response.expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.message").isEqualTo("Tipper with username admin not found");
        assertThat(communityRepository.count()).isZero();
    }

    @Test
    void should_return404AndPersistNothing_when_postWithUnknownCompetition() {
        // Arrange
        Tipper admin = saveTipper(ADMIN_USERNAME);
        CommunityWizardRecord request = wizardRequest(Competition.builder().id(999L).build(),
                List.of(admin.getId()), List.of(totoModus()));

        // Act
        WebTestClient.ResponseSpec response = postWizard(request);

        // Assert
        response.expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.message").isEqualTo("Competition with id 999 not found");
        assertThat(communityRepository.count()).isZero();
    }

    @Test
    void should_return409AndPersistNothing_when_postWithExistingCommunityName() {
        // Arrange
        Tipper admin = saveTipper(ADMIN_USERNAME);
        Competition competition = saveCompetition();
        communityRepository.save(Community.builder().name(COMM_NAME).build());
        CommunityWizardRecord request = wizardRequest(competition, List.of(admin.getId()), List.of(totoModus()));

        // Act
        WebTestClient.ResponseSpec response = postWizard(request);

        // Assert
        response.expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.message").isEqualTo("Community already exists with name: " + COMM_NAME);
        assertThat(communityRepository.count()).isEqualTo(1);
    }

    @Test
    void should_return422AndRollBack_when_postWithUnknownTippModusType() {
        // Arrange
        Tipper admin = saveTipper(ADMIN_USERNAME);
        Competition competition = saveCompetition();
        CommunityWizardTippModusRecord unknownModus = totoModus().toBuilder().type("FooTipp").build();
        CommunityWizardRecord request = wizardRequest(competition, List.of(admin.getId()), List.of(unknownModus));

        // Act
        WebTestClient.ResponseSpec response = postWizard(request);

        // Assert
        // The community, role and memberships were saved before the TippModus failed: all must be rolled back
        response.expectStatus().isEqualTo(422)
                .expectBody()
                .jsonPath("$.message").isEqualTo("Unknown tippModus type FooTipp");
        assertThat(communityRepository.count()).isZero();
        assertThat(competitionMembershipRepository.count()).isZero();
        assertThat(tipperRoleRepository.count()).isZero();
        assertThat(tipperRepository.findById(admin.getId()).orElseThrow().getDefaultCommunityId()).isNull();
    }

    private WebTestClient.ResponseSpec postWizard(CommunityWizardRecord request) {
        return client.post()
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange();
    }

    private Tipper saveTipper(String username) {
        return tipperRepository.save(Tipper.builder()
                .username(username)
                .firstname(username)
                .lastname("Mustermann")
                .passwort("geheim")
                .build());
    }

    private Competition saveCompetition() {
        CompetitionFamily family = competitionFamilyRepository.save(CompetitionFamily.builder()
                .name("Bundesliga")
                .hasClubs(true)
                .hasLigaModus(true)
                .build());
        return competitionRepository.save(Competition.builder()
                .name("Bundesliga 2026/27")
                .winMultiplicator(3)
                .remisMultiplicator(1)
                .competitionFamily(family)
                .build());
    }

    private List<Spieltag> saveSpieltage(Competition competition, int count) {
        CompetitionRound round = competitionRoundRepository.save(CompetitionRound.builder()
                .name("Hinrunde")
                .roundNumber(1)
                .firstMatchday(1)
                .matchdaysSize(count)
                .teamsSize(18)
                .competition(competition)
                .build());
        return IntStream.rangeClosed(1, count)
                .mapToObj(number -> spieltagRepository.save(Spieltag.builder()
                        .spieltagNumber(number)
                        .competitionRound(round)
                        .build()))
                .toList();
    }

    private static CommunityWizardRecord wizardRequest(Competition competition, List<Long> tipperIds,
                                                       List<CommunityWizardTippModusRecord> modi) {
        return CommunityWizardRecord.builder()
                .commName(COMM_NAME)
                .commDescription(COMM_DESCRIPTION)
                .compId(competition.getId())
                .compName("Bundesliga 2026/27")
                .tipperUserName(ADMIN_USERNAME)
                .tipperIds(tipperIds)
                .tippModi(modi)
                .build();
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
}

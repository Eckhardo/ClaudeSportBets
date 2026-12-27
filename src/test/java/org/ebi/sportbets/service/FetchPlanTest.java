package org.ebi.sportbets.service;

import jakarta.persistence.EntityManager;
import org.ebi.sportbets.dto.CompetitionTeamDto;
import org.ebi.sportbets.dto.TippDto;
import org.ebi.sportbets.entity.Community;
import org.ebi.sportbets.entity.CommunityMembership;
import org.ebi.sportbets.entity.Competition;
import org.ebi.sportbets.entity.CompetitionFamily;
import org.ebi.sportbets.entity.CompetitionRound;
import org.ebi.sportbets.entity.CompetitionTeam;
import org.ebi.sportbets.entity.Spiel;
import org.ebi.sportbets.entity.Spieltag;
import org.ebi.sportbets.entity.Team;
import org.ebi.sportbets.entity.TippModus;
import org.ebi.sportbets.entity.TippModusToto;
import org.ebi.sportbets.entity.Tipper;
import org.ebi.sportbets.enums.TippModusType;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// Counts SQL statements, so that they do not grow with the number of teams or Tipps beyond the writes
@DataJpaTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("it")
@Import({SpielService.class, CompetitionTeamService.class, TippService.class})
class FetchPlanTest {

    @Autowired
    private SpielService spielService;

    @Autowired
    private CompetitionTeamService competitionTeamService;

    @Autowired
    private TippService tippService;

    @Autowired
    private EntityManager entityManager;

    private Long spieltagId;
    private Long competitionId;

    @BeforeEach
    void setUp() {
        CompetitionFamily family = CompetitionFamily.builder().name("Bundesliga").hasClubs(true).build();
        entityManager.persist(family);
        Competition competition = Competition.builder().name("2026/27").competitionFamily(family).build();
        entityManager.persist(competition);
        CompetitionRound round = CompetitionRound.builder().name("Liga").competition(competition).build();
        entityManager.persist(round);
        Spieltag spieltag = Spieltag.builder().spieltagNumber(1).competitionRound(round).build();
        entityManager.persist(spieltag);
        for (int match = 1; match <= 3; match++) {
            Team heim = team(competition, "Heim" + match);
            Team gast = team(competition, "Gast" + match);
            entityManager.persist(Spiel.builder().spielNumber(match).spieltag(spieltag)
                    .heimTeam(heim).gastTeam(gast).build());
        }
        spieltagId = spieltag.getId();
        competitionId = competition.getId();
        entityManager.flush();
        entityManager.clear();
    }

    private Team team(Competition competition, String name) {
        Team team = Team.builder().name(name).acronym(name).hasClub(true).build();
        entityManager.persist(team);
        entityManager.persist(CompetitionTeam.builder().competition(competition).team(team).build());
        return team;
    }

    // One new Tipp of the same member for each of the three Spiele
    private List<TippDto> newTipps() {
        Community community = Community.builder().name("Stammtisch").build();
        entityManager.persist(community);
        Tipper tipper = Tipper.builder().username("anna").firstname("Anna").lastname("A").passwort("x").build();
        entityManager.persist(tipper);
        CommunityMembership membership = CommunityMembership.builder().community(community).tipper(tipper).build();
        entityManager.persist(membership);
        TippModus modus = TippModusToto.builder().name("Toto").type(TippModusType.TIPPMODUS_TOTO)
                .community(community).build();
        entityManager.persist(modus);
        List<Long> spielIds = entityManager.createQuery("select s.id from Spiel s", Long.class).getResultList();
        entityManager.flush();
        entityManager.clear();
        return spielIds.stream()
                .map(spielId -> TippDto.builder().communityMembershipId(membership.getId()).spielId(spielId)
                        .tippModusId(modus.getId()).remisTipp(1).build())
                .toList();
    }

    private Statistics statistics() {
        Statistics statistics = entityManager.getEntityManagerFactory()
                .unwrap(SessionFactory.class)
                .getStatistics();
        statistics.clear();
        return statistics;
    }

    @Test
    void should_loadReferencesOnce_when_savingNewTipps() {
        // Arrange
        List<TippDto> request = newTipps();
        Statistics statistics = statistics();

        // Act
        tippService.saveAll(request);
        entityManager.flush();

        // Assert: memberships, Spiele, tipp modes and existing Tipps, then one insert per Tipp
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(4L + 3L);
    }

    @Test
    void should_loadReferencesOnce_when_updatingTippsById() {
        // Arrange
        List<TippDto> request = tippService.saveAll(newTipps());
        request.forEach(tipp -> tipp.setRemisTipp(2));
        entityManager.flush();
        entityManager.clear();
        Statistics statistics = statistics();

        // Act
        tippService.saveAll(request);
        entityManager.flush();

        // Assert: the four lookups above plus the Tipps by id, then one batched statement for all updates
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(5L + 1L);
    }

    @Test
    void should_loadTeamsOnce_when_persistingCompetitionTeams() {
        // Arrange: two registered teams are removed and two new ones added
        List<CompetitionTeamDto> removed = competitionTeamService.find(null, competitionId).subList(0, 2);
        List<CompetitionTeamDto> added = List.of(newTeam("Neu1"), newTeam("Neu2"));
        entityManager.flush();
        entityManager.clear();
        Statistics statistics = statistics();

        // Act
        competitionTeamService.persist(added, removed);
        entityManager.flush();

        // Assert: CompetitionTeams, teams and competition, then one insert per new team and one batched delete
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(3L + 2L + 1L);
    }

    private CompetitionTeamDto newTeam(String name) {
        Team team = Team.builder().name(name).acronym(name).hasClub(true).build();
        entityManager.persist(team);
        return CompetitionTeamDto.builder().competitionId(competitionId).teamId(team.getId()).build();
    }

    @Test
    void should_useOneStatement_when_findingSpieleOfSpieltag() {
        // Arrange
        Statistics statistics = statistics();

        // Act
        List<?> result = spielService.findBySpieltagId(spieltagId);

        // Assert
        assertThat(List.of((long) result.size(), statistics.getPrepareStatementCount())).containsExactly(3L, 1L);
    }

    @Test
    void should_useOneStatement_when_findingAllSpiele() {
        // Arrange
        Statistics statistics = statistics();

        // Act
        List<?> result = spielService.findAll();

        // Assert
        assertThat(List.of((long) result.size(), statistics.getPrepareStatementCount())).containsExactly(3L, 1L);
    }

    @Test
    void should_useOneStatement_when_findingTeamsOfCompetition() {
        // Arrange
        Statistics statistics = statistics();

        // Act
        List<?> result = competitionTeamService.find(null, competitionId);

        // Assert
        assertThat(List.of((long) result.size(), statistics.getPrepareStatementCount())).containsExactly(6L, 1L);
    }

    @Test
    void should_useOneStatement_when_findingAllCompetitionTeams() {
        // Arrange
        Statistics statistics = statistics();

        // Act
        List<?> result = competitionTeamService.find(null, null);

        // Assert
        assertThat(List.of((long) result.size(), statistics.getPrepareStatementCount())).containsExactly(6L, 1L);
    }
}

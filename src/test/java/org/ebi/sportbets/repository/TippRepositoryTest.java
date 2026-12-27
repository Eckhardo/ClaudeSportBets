package org.ebi.sportbets.repository;

import jakarta.persistence.EntityManager;
import org.ebi.sportbets.entity.Community;
import org.ebi.sportbets.entity.CommunityMembership;
import org.ebi.sportbets.entity.Competition;
import org.ebi.sportbets.entity.CompetitionFamily;
import org.ebi.sportbets.entity.CompetitionRound;
import org.ebi.sportbets.entity.Spiel;
import org.ebi.sportbets.entity.Spieltag;
import org.ebi.sportbets.entity.Team;
import org.ebi.sportbets.entity.Tipp;
import org.ebi.sportbets.entity.TippModus;
import org.ebi.sportbets.entity.TippModusToto;
import org.ebi.sportbets.entity.Tipper;
import org.ebi.sportbets.enums.TippModusType;
import org.ebi.sportbets.rowObject.SumWinPointsRow;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("it")
class TippRepositoryTest {

    @Autowired
    private TippRepository tippRepository;

    @Autowired
    private EntityManager entityManager;

    private <T> T persist(T entity) {
        entityManager.persist(entity);
        return entity;
    }

    // One evaluated Tipp on matchday 1 of a new competition
    private Competition tippInCompetition(String name, CommunityMembership membership, TippModus modus, int winPoints) {
        CompetitionFamily family = persist(CompetitionFamily.builder().name(name).build());
        Competition competition = persist(Competition.builder().name(name).competitionFamily(family).build());
        CompetitionRound round = persist(CompetitionRound.builder().name(name).competition(competition).build());
        Spieltag spieltag = persist(Spieltag.builder().spieltagNumber(1).competitionRound(round).build());
        Team heim = persist(Team.builder().name(name + " Heim").acronym(name + "H").build());
        Team gast = persist(Team.builder().name(name + " Gast").acronym(name + "G").build());
        Spiel spiel = persist(Spiel.builder().spieltag(spieltag).heimTeam(heim).gastTeam(gast).build());
        persist(Tipp.builder().communityMembership(membership).spiel(spiel).tippModus(modus)
                .winPoints(winPoints).build());
        return competition;
    }

    @Test
    void should_sumOnlyPointsOfCompetition_when_communityPlaysSeveralCompetitions() {
        // Arrange
        Community community = persist(Community.builder().name("Stammtisch").build());
        Tipper tipper = persist(Tipper.builder().username("anna").firstname("Anna").lastname("A")
                .passwort("x").build());
        CommunityMembership membership = persist(CommunityMembership.builder()
                .community(community).tipper(tipper).build());
        TippModus modus = persist(TippModusToto.builder().name("Toto").type(TippModusType.TIPPMODUS_TOTO)
                .community(community).build());
        Competition liga = tippInCompetition("Liga", membership, modus, 3);
        tippInCompetition("Pokal", membership, modus, 5);

        // Act
        List<SumWinPointsRow> result = tippRepository.findSumWinPointsRowsForMatchdays(
                1, 1, community.getId(), liga.getId());

        // Assert
        assertThat(result).containsExactly(new SumWinPointsRow("anna", 3L));
    }
}

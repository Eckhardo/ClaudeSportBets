package org.ebi.sportbets.repository;

import org.ebi.sportbets.entity.Spiel;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SpielRepository extends JpaRepository<Spiel, Long> {

    // The DTO needs the team acronyms, so both teams are fetched with the Spiele
    @Override
    @EntityGraph(attributePaths = {"heimTeam", "gastTeam"})
    List<Spiel> findAll();

    @EntityGraph(attributePaths = {"heimTeam", "gastTeam"})
    List<Spiel> findBySpieltagIdOrderBySpielNumberAsc(Long spieltagId);

    List<Spiel> findByCompetitionGroupId(Long competitionGroupId);

    boolean existsByHeimTeamIdOrGastTeamId(Long heimTeamId, Long gastTeamId);
}

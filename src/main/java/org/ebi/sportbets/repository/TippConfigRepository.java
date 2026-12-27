package org.ebi.sportbets.repository;

import org.ebi.sportbets.entity.TippConfig;
import org.ebi.sportbets.rowObject.TippConfigRow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface TippConfigRepository extends JpaRepository<TippConfig, Long> {

    @Query(" select new org.ebi.sportbets.rowObject.TippConfigRow"
            + " ("
            + " tc.id, c.name, cm.id, cr.name,tm.id, tm.name, sp.id, sp.spieltagNumber"
            + ") "
            + " from TippConfig tc  join tc.competitionMembership cm join tc.spieltag sp " +
            "  join sp.competitionRound cr join cr.competition c join tc.tippModus tm"
            + " where cm.id= :compMembId order by tc.id ")
    List<TippConfigRow> findTippConfigRows(Long compMembId);


    @Query(" select new org.ebi.sportbets.rowObject.TippConfigRow"
            + " ("
            + " tc.id, c.name, cm.id, cr.name,tm.id, tm.name, sp.id, sp.spieltagNumber"
            + ") "
            + " from TippConfig tc  join tc.competitionMembership cm join tc.spieltag sp " +
            "  join sp.competitionRound cr join cr.competition c join tc.tippModus tm"
            + " where cm.id= :compMembId and cr.id=:compRoundId order by tc.id ")
    List<TippConfigRow> findAllForRound(Long compRoundId, Long compMembId);

    @Query(" select new org.ebi.sportbets.rowObject.TippConfigRow"
            + " ("
            + " tc.id, c.name, cm.id, cr.name,tm.id, tm.name, sp.id, sp.spieltagNumber"
            + ") "
            + " from TippConfig tc  join tc.competitionMembership cm join tc.spieltag sp " +
            "  join sp.competitionRound cr join cr.competition c join tc.tippModus tm"
            + " where cm.id= :compMembId and sp.id=:spieltagId ")
    Optional<TippConfigRow> findTippConfig(Long spieltagId, Long compMembId);


    @Query("select tc from TippConfig tc"
            + " join  tc.competitionMembership cm join tc.spieltag"
            + " where tc.competitionMembership.id=:compMembId"
            + " and tc.spieltag.id=:spieltagId")
    Optional<TippConfig> findByMatchdayAndCompMemb(Long spieltagId,Long compMembId);

    @Query("select tc from TippConfig tc"
            + " join  tc.competitionMembership cm join tc.spieltag"
            + " where tc.competitionMembership.id=:compMembId and tc.tippModus.id= :tippModusId"
            + " and tc.spieltag.id=:spieltagId")
    Optional<TippConfig> findByParents(Long compMembId, Long tippModusId, Long spieltagId);

    List<TippConfig> findByCompetitionMembershipId(Long competitionMembershipId);

    boolean existsByCompetitionMembershipId(Long competitionMembershipId);

    Optional<TippConfig> findByCompetitionMembershipIdAndSpieltagId(Long competitionMembershipId, Long spieltagId);
}

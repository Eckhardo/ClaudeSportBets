package org.ebi.sportbets.repository;

import org.ebi.sportbets.entity.Tipp;
import org.ebi.sportbets.rowObject.EmptyTippRow;
import org.ebi.sportbets.rowObject.SumWinPointsRow;
import org.ebi.sportbets.rowObject.TippRow;
import org.ebi.sportbets.rowObject.TippsRow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface TippRepository extends JpaRepository<Tipp, Long> {


    @Query("select t from Tipp t"
            + " join  t.communityMembership cm join t.tippModus join t.spiel"
            + " where t.communityMembership.id=:commMembId and t.tippModus.id= :tippModusId"
            + " and t.spiel.id=:spielId")
    Optional<Tipp> findByParents(Long commMembId, Long tippModusId, Long spielId);


    @Query("select new org.ebi.sportbets.rowObject.EmptyTippRow"
            + " ("
            + "   s.id,s.anpfiffDate,s.heimTore,s.gastTore,s.stattgefunden, ht.acronym, gt.acronym,st.spieltagNumber, cr.name, c.name "
            + ") "
            + " from Spiel s join s.spieltag st join s.heimTeam ht  join s.gastTeam gt   "
            + " join st.competitionRound cr  join cr.competition c  "
            + "  where st.id=:spieltagId   order by s.id asc  ")
    List<EmptyTippRow> findEmptyTippRowsForTipper(Long spieltagId);


    @Query("select new org.ebi.sportbets.rowObject.TippRow"
            + " ("
            + "   s.id,s.anpfiffDate,s.heimTore,s.gastTore,s.stattgefunden, ht.acronym, gt.acronym,st.spieltagNumber, cr.name, c.name, "
            + " t.id, t.heimTipp, t.remisTipp, t.gastTipp,t.winPoints, cm.id "
            + ") "
            + " from Tipp t join t.spiel s join t.communityMembership cm join cm.tipper ti "
            + " join cm.community comm join s.spieltag st join s.heimTeam ht  join s.gastTeam gt   "
            + " join st.competitionRound cr  join cr.competition c "
            + "  where st.id=:spieltagId  and cm.id=:commMembId order by s.id asc  ")
    List<TippRow> findTippRowsForTipper(Long spieltagId, Long commMembId);


    @Query("select new org.ebi.sportbets.rowObject.TippsRow"
            + " ("
            + "   s.id, s.anpfiffDate, s.heimTore, s.gastTore, ti.username, ht.acronym, gt.acronym, cr.name, "
            + " t.id, t.heimTipp, t.remisTipp, t.gastTipp, t.winPoints "
            + ") "
            + " from Tipp t join t.spiel s join t.communityMembership cm join cm.tipper ti "
            + " join cm.community comm join s.spieltag st join s.heimTeam ht  join s.gastTeam gt   "
            + " join st.competitionRound cr  join cr.competition c "
            + "  where st.id=:spieltagId  and comm.id=:commId order by s.id asc  ")
    List<TippsRow> findTippsRowsForCommunity(Long spieltagId, Long commId);


    @Query("select new org.ebi.sportbets.rowObject.SumWinPointsRow"
            + " ("
            + "  ti.username, sum( t.winPoints)"
            + ") "
            + " from Tipp t join t.spiel s join t.communityMembership cm join cm.tipper ti "
            + " join cm.community comm join s.spieltag st join s.heimTeam ht  join s.gastTeam gt   "
            + " join st.competitionRound cr  join cr.competition c "
            + "  where st.id=:spieltagId  and comm.id  = :commId group by ti.username order by s.id asc  ")
    List<SumWinPointsRow> findSumWinPointsRows(Long spieltagId, Long commId);


    @Query("select new org.ebi.sportbets.rowObject.SumWinPointsRow"
            + " ("
            + "  ti.username, sum( t.winPoints)"
            + ") "
            + " from Tipp t join t.spiel s join t.communityMembership cm join cm.tipper ti "
            + " join cm.community comm join s.spieltag  st join s.heimTeam ht  join s.gastTeam gt   "
            + " join st.competitionRound cr  join cr.competition c "
            + "  where st.spieltagNumber between :startSpieltag and :stopSpieltag   and comm.id  = :commId group by ti.username order by s.id asc  ")
    List<SumWinPointsRow> findSumWinPointsRowsForMatchdays(Integer startSpieltag,Integer stopSpieltag,  Long commId);


    List<Tipp> findByCommunityMembershipId(Long communityMembershipId);

    List<Tipp> findBySpielId(Long spielId);

    List<Tipp> findByCommunityMembershipIdAndSpielId(Long communityMembershipId, Long spielId);

    Optional<Tipp> findByCommunityMembershipIdAndSpielIdAndTippModusId(Long communityMembershipId, Long spielId, Long tippModusId);
}

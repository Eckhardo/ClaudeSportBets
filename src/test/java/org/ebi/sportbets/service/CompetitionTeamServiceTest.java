package org.ebi.sportbets.service;

import org.ebi.sportbets.dto.CompetitionTeamDto;
import org.ebi.sportbets.entity.Competition;
import org.ebi.sportbets.entity.CompetitionTeam;
import org.ebi.sportbets.entity.Team;
import org.ebi.sportbets.exception.DuplicateResourceException;
import org.ebi.sportbets.exception.ResourceNotFoundException;
import org.ebi.sportbets.repository.CompetitionRepository;
import org.ebi.sportbets.repository.CompetitionTeamRepository;
import org.ebi.sportbets.repository.TeamRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class CompetitionTeamServiceTest {

    @Mock
    private CompetitionTeamRepository competitionTeamRepository;

    @Mock
    private TeamRepository teamRepository;

    @Mock
    private CompetitionRepository competitionRepository;

    @InjectMocks
    private CompetitionTeamService competitionTeamService;

    private static CompetitionTeam registered() {
        return CompetitionTeam.builder()
                .id(7L)
                .team(Team.builder().id(3L).build())
                .competition(Competition.builder().id(4L).build())
                .build();
    }

    private static CompetitionTeamDto dto(Long id, Long teamId) {
        return CompetitionTeamDto.builder().id(id).teamId(teamId).competitionId(4L).build();
    }

    @Test
    void should_removeStoredCompetitionTeam_when_unregisteredDtoHasNoId() {
        // Arrange
        CompetitionTeam stored = registered();
        given(competitionTeamRepository.findByCompetitionIdIn(Set.of(4L))).willReturn(List.of(stored));

        // Act
        competitionTeamService.persist(List.of(), List.of(dto(null, 3L)));

        // Assert
        then(competitionTeamRepository).should().deleteAll(List.of(stored));
    }

    @Test
    void should_keepTeam_when_itIsInBothLists() {
        // Arrange
        given(competitionTeamRepository.findByCompetitionIdIn(Set.of(4L))).willReturn(List.of(registered()));

        // Act
        competitionTeamService.persist(List.of(dto(7L, 3L)), List.of(dto(7L, 3L)));

        // Assert
        then(competitionTeamRepository).should().deleteAll(List.of());
    }

    @Test
    void should_throwDuplicateResource_when_addingRegisteredTeam() {
        // Arrange
        CompetitionTeam stored = registered();
        given(competitionTeamRepository.findByCompetitionIdIn(Set.of(4L))).willReturn(List.of(stored));
        given(teamRepository.findAllById(Set.of(3L))).willReturn(List.of(stored.getTeam()));
        given(competitionRepository.findAllById(Set.of(4L))).willReturn(List.of(stored.getCompetition()));

        // Act
        Throwable thrown = catchThrowable(() -> competitionTeamService.persist(List.of(dto(null, 3L)), List.of()));

        // Assert
        assertThat(thrown).isInstanceOf(DuplicateResourceException.class);
        then(competitionTeamRepository).should(never()).saveAll(any());
    }

    @Test
    void should_throwResourceNotFound_when_addingUnknownTeam() {
        // Arrange
        given(competitionTeamRepository.findByCompetitionIdIn(Set.of(4L))).willReturn(List.of());

        // Act
        Throwable thrown = catchThrowable(() -> competitionTeamService.persist(List.of(dto(null, 99L)), List.of()));

        // Assert
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("Team");
    }
}

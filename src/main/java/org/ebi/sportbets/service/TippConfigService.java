package org.ebi.sportbets.service;

import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ebi.sportbets.dto.SpielDto;
import org.ebi.sportbets.dto.TippConfigDto;
import org.ebi.sportbets.entity.Spiel;
import org.ebi.sportbets.entity.Tipp;
import org.ebi.sportbets.entity.TippConfig;
import org.ebi.sportbets.exception.ResourceNotFoundException;
import org.ebi.sportbets.repository.CompetitionMembershipRepository;
import org.ebi.sportbets.repository.SpieltagRepository;
import org.ebi.sportbets.repository.TippConfigRepository;
import org.ebi.sportbets.repository.TippModusRepository;
import org.ebi.sportbets.rowObject.TippConfigRow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class TippConfigService {
    private final TippConfigRepository tippConfigRepo;

    private final CompetitionMembershipRepository compMembRepo;
    private final SpieltagRepository spieltagRepo;
    private final TippModusRepository tippModusRepo;

    @Transactional
    public TippConfigDto save(TippConfigDto dto) {
        log.debug("save dto: {}", dto.getTippModusId());

        Optional<TippConfig> entity = tippConfigRepo.findByParents(dto.getCompetitionMembershipId(), dto.getTippModusId(), dto.getSpieltagId());
        if (entity.isPresent()) {
            throw new EntityExistsException("Entity with id:" + dto.getId() + " already exists");
        }
        TippConfig tippConfig = TippConfig.builder().build();
        applyChanges(tippConfig, dto);
        return toDto(tippConfigRepo.save(tippConfig));


    }
    @Transactional
    public TippConfigDto update(Long id, TippConfigRow tippConfigDto) {
        TippConfig tippConfig = tippConfigRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TippConfig", id));
        // The path id wins over any id in the body; createdOn is never changed
        applyChanges(tippConfig, tippConfigDto);
        // Managed entity: changes are flushed on commit, no save() needed
        return toDto(tippConfig);
    }
    private void applyChanges(TippConfig tippConfig, TippConfigRow dto ) {

        // All references are optional: a null id clears the reference, an unknown id is a 404
        tippConfig.setSpieltag(findOptional(spieltagRepo, "Spieltag", dto.spieltagId()));
        tippConfig.setCompetitionMembership(findOptional(compMembRepo, "CompetitionMembership", dto.compMembId()));
        tippConfig.setTippModus(findOptional(tippModusRepo, "TippModus", dto.tippModusId()));
    }
    private void applyChanges(TippConfig tippConfig, TippConfigDto dto ) {

        // All references are optional: a null id clears the reference, an unknown id is a 404
        tippConfig.setSpieltag(findOptional(spieltagRepo, "Spieltag", dto.getSpieltagId()));
        tippConfig.setCompetitionMembership(findOptional(compMembRepo, "CompetitionMembership", dto.getCompetitionMembershipId()));
        tippConfig.setTippModus(findOptional(tippModusRepo, "TippModus", dto.getTippModusId()));
    }

    private <T> T findOptional(JpaRepository<T, Long> repository, String resourceName, Long id) {
        if (id == null) {
            return null;
        }
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(resourceName, id));
    }

    public List<TippConfigRow> findAllForRound(Long compRoundId, Long compMembId) {
        return tippConfigRepo.findAllForRound(compRoundId, compMembId);
    }

    public List<TippConfigRow> findTippConfigRows(Long compMembId) {
        return tippConfigRepo.findTippConfigRows(compMembId);
    }

    public Optional<TippConfigRow> findTippConfig(Long spieltagId, Long compMembId) {
        return tippConfigRepo.findTippConfig(spieltagId, compMembId);
    }


    public TippConfigDto findByParents(Long compMembId, Long tippModusId, Long spieltagId) {
        return tippConfigRepo.findByParents(compMembId, tippModusId, spieltagId).map(this::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("TippModus", compMembId));
    }


    @Transactional(readOnly = true)
    public TippConfigDto findByMatchdayAndCompMemb(Long spieltagId, Long compMembId) {
        return tippConfigRepo.findByMatchdayAndCompMemb(spieltagId, compMembId).map(this::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("TippModus", spieltagId));
    }


    @Transactional
    public void deleteById(Long id) {
        if (tippConfigRepo.existsById(id)) {
            tippConfigRepo.deleteById(id);
        }
    }

    private TippConfigDto toDto(TippConfig tippConfig) {
        return TippConfigDto.builder()
                .id(tippConfig.getId())
                .competitionMembershipId(tippConfig.getCompetitionMembership().getId())
                .spieltagId(tippConfig.getSpieltag().getId())
                .tippModusId(tippConfig.getTippModus().getId())
                .createdOn(tippConfig.getCreatedOn())
                .build();
    }
}

package org.ebi.sportbets.service;

import lombok.RequiredArgsConstructor;
import org.ebi.sportbets.dto.TippDto;
import org.ebi.sportbets.entity.CommunityMembership;
import org.ebi.sportbets.entity.Spiel;
import org.ebi.sportbets.entity.Tipp;
import org.ebi.sportbets.entity.TippModus;
import org.ebi.sportbets.exception.BusinessRuleException;
import org.ebi.sportbets.exception.DuplicateResourceException;
import org.ebi.sportbets.exception.ResourceNotFoundException;
import org.ebi.sportbets.repository.CommunityMembershipRepository;
import org.ebi.sportbets.repository.SpielRepository;
import org.ebi.sportbets.repository.TippModusRepository;
import org.ebi.sportbets.repository.TippRepository;
import org.ebi.sportbets.rowObject.EmptyTippRow;
import org.ebi.sportbets.rowObject.TippRow;
import org.ebi.sportbets.rowObject.TippsRow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TippService {

    private final TippRepository tippRepository;
    private final CommunityMembershipRepository communityMembershipRepository;
    private final SpielRepository spielRepository;
    private final TippModusRepository tippModusRepository;

    public List<TippRow> findTippRowsForTipper(Long spieltagId, Long commMembId) {
        return tippRepository.findTippRowsForTipper(spieltagId, commMembId);
    }

    public List<TippsRow> findTippsRowsForCommunity(Long spieltagId, Long commId) {
        return tippRepository.findTippsRowsForCommunity(spieltagId, commId);
    }

    public List<EmptyTippRow> findEmptyTippRowsForTipper(Long spieltagId) {
        return tippRepository.findEmptyTippRowsForTipper(spieltagId);
    }
    // Both filters are optional; null means "do not filter by this"
    public List<TippDto> find(Long communityMembershipId, Long spielId) {
        List<Tipp> tipps;
        if (communityMembershipId != null && spielId != null) {
            tipps = tippRepository.findByCommunityMembershipIdAndSpielId(communityMembershipId, spielId);
        } else if (communityMembershipId != null) {
            tipps = tippRepository.findByCommunityMembershipId(communityMembershipId);
        } else if (spielId != null) {
            tipps = tippRepository.findBySpielId(spielId);
        } else {
            tipps = tippRepository.findAll();
        }
        return tipps.stream()
                .map(this::toDto)
                .toList();
    }

    public TippDto findById(Long id) {
        return tippRepository.findById(id)
                .map(this::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("Tipp", id));
    }

    @Transactional
    public TippDto create(TippDto tippDto) {
        Tipp tipp = Tipp.builder().build();
        applyChanges(tipp, tippDto, null, new RepositoryLookup());
        // id and createdOn from the request are ignored; both are generated on insert
        return toDto(tippRepository.save(tipp));
    }

    @Transactional
    public TippDto update(Long id, TippDto tippDto) {
        Tipp tipp = tippRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tipp", id));
        // The path id wins over any id in the body; createdOn is never changed
        applyChanges(tipp, tippDto, id, new RepositoryLookup());
        // Managed entity: changes are flushed on commit, no save() needed
        return toDto(tipp);
    }

    /**
     * Persists or updates all given Tipps in one transaction: if one item fails, nothing is saved.
     * An item with an id updates that Tipp; an item without an id updates the member's existing Tipp
     * for the same Spiel and TippModus, or creates a new one if there is none.
     */
    @Transactional
    public List<TippDto> saveAll(List<TippDto> tippDtos) {
        ensureUniqueKeysInRequest(tippDtos);
        // Everything is loaded up front, so the number of queries does not grow with the number of Tipps
        BatchLookup lookup = loadBatch(tippDtos);
        return tippDtos.stream()
                .map(tippDto -> save(tippDto, lookup))
                .toList();
    }

    @Transactional
    public void delete(Long id) {
        Tipp tipp = tippRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tipp", id));
        tippRepository.delete(tipp);
    }

    private BatchLookup loadBatch(List<TippDto> tippDtos) {
        Set<Long> membershipIds = idsOf(tippDtos, TippDto::getCommunityMembershipId);
        Set<Long> spielIds = idsOf(tippDtos, TippDto::getSpielId);
        // The references are loaded before the Tipps, so the Tipps resolve to them without further queries
        Map<Long, CommunityMembership> memberships = communityMembershipRepository.findAllById(membershipIds)
                .stream().collect(Collectors.toMap(CommunityMembership::getId, Function.identity()));
        Map<Long, Spiel> spiele = spielRepository.findAllById(spielIds)
                .stream().collect(Collectors.toMap(Spiel::getId, Function.identity()));
        Map<Long, TippModus> tippModi = tippModusRepository.findAllById(idsOf(tippDtos, TippDto::getTippModusId))
                .stream().collect(Collectors.toMap(TippModus::getId, Function.identity()));

        Set<Long> tippIds = idsOf(tippDtos, TippDto::getId);
        Map<Long, Tipp> tippsById = tippIds.isEmpty()
                ? new HashMap<>()
                : tippRepository.findAllById(tippIds).stream()
                        .collect(Collectors.toMap(Tipp::getId, Function.identity()));
        // Legacy data may hold several Tipps for one key; any of them marks the key as taken
        Map<TippKey, Tipp> tippsByKey = tippRepository
                .findByCommunityMembershipIdInAndSpielIdIn(membershipIds, spielIds).stream()
                .collect(Collectors.toMap(TippKey::of, Function.identity(), (first, second) -> first, HashMap::new));
        return new BatchLookup(memberships, spiele, tippModi, tippsById, tippsByKey);
    }

    private static Set<Long> idsOf(List<TippDto> tippDtos, Function<TippDto, Long> id) {
        return tippDtos.stream()
                .map(id)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private TippDto save(TippDto tippDto, BatchLookup lookup) {
        Tipp tipp;
        if (tippDto.getId() != null) {
            tipp = Optional.ofNullable(lookup.tippsById().get(tippDto.getId()))
                    .orElseThrow(() -> new ResourceNotFoundException("Tipp", tippDto.getId()));
        } else {
            tipp = Optional.ofNullable(lookup.tippsByKey().get(TippKey.of(tippDto)))
                    .orElseGet(() -> Tipp.builder().build());
        }
        boolean isNew = tipp.getId() == null;
        TippKey keyBefore = isNew ? null : TippKey.of(tipp);
        applyChanges(tipp, tippDto, tipp.getId(), lookup);
        // Managed Tipps are flushed on commit, only new ones need a save()
        Tipp saved = isNew ? tippRepository.save(tipp) : tipp;
        // Later items of the request must see this change
        if (keyBefore != null) {
            lookup.tippsByKey().remove(keyBefore, saved);
        }
        lookup.tippsByKey().put(TippKey.of(saved), saved);
        return toDto(saved);
    }

    // Two items for the same member, Spiel and TippModus would silently overwrite each other
    private void ensureUniqueKeysInRequest(List<TippDto> tippDtos) {
        Set<TippKey> keys = new HashSet<>();
        for (TippDto tippDto : tippDtos) {
            TippKey key = new TippKey(tippDto.getCommunityMembershipId(), tippDto.getSpielId(), tippDto.getTippModusId());
            if (!keys.add(key)) {
                throw new BusinessRuleException("Request contains more than one Tipp of CommunityMembership "
                        + key.communityMembershipId() + " for Spiel " + key.spielId()
                        + " and TippModus " + key.tippModusId());
            }
        }
    }

    private record TippKey(Long communityMembershipId, Long spielId, Long tippModusId) {

        static TippKey of(TippDto tippDto) {
            return new TippKey(tippDto.getCommunityMembershipId(), tippDto.getSpielId(), tippDto.getTippModusId());
        }

        static TippKey of(Tipp tipp) {
            // getId() on the lazy proxies does not trigger a load of the referenced entities
            return new TippKey(tipp.getCommunityMembership().getId(), tipp.getSpiel().getId(),
                    tipp.getTippModus().getId());
        }
    }

    // Where applyChanges() finds the referenced entities: the repositories, or the data loaded for a batch
    private interface Lookup {
        Optional<CommunityMembership> membership(Long id);

        Optional<Spiel> spiel(Long id);

        Optional<TippModus> tippModus(Long id);

        Optional<Tipp> tippByKey(TippKey key);
    }

    private record BatchLookup(Map<Long, CommunityMembership> memberships, Map<Long, Spiel> spiele,
                               Map<Long, TippModus> tippModi, Map<Long, Tipp> tippsById,
                               Map<TippKey, Tipp> tippsByKey) implements Lookup {
        @Override
        public Optional<CommunityMembership> membership(Long id) {
            return Optional.ofNullable(memberships.get(id));
        }

        @Override
        public Optional<Spiel> spiel(Long id) {
            return Optional.ofNullable(spiele.get(id));
        }

        @Override
        public Optional<TippModus> tippModus(Long id) {
            return Optional.ofNullable(tippModi.get(id));
        }

        @Override
        public Optional<Tipp> tippByKey(TippKey key) {
            return Optional.ofNullable(tippsByKey.get(key));
        }
    }

    // Single-item requests query the repositories directly
    private final class RepositoryLookup implements Lookup {
        @Override
        public Optional<CommunityMembership> membership(Long id) {
            return communityMembershipRepository.findById(id);
        }

        @Override
        public Optional<Spiel> spiel(Long id) {
            return spielRepository.findById(id);
        }

        @Override
        public Optional<TippModus> tippModus(Long id) {
            return tippModusRepository.findById(id);
        }

        @Override
        public Optional<Tipp> tippByKey(TippKey key) {
            return tippRepository.findByCommunityMembershipIdAndSpielIdAndTippModusId(
                    key.communityMembershipId(), key.spielId(), key.tippModusId());
        }
    }

    // All checks run before the entity is touched, so a rejected request leaves it unchanged
    private void applyChanges(Tipp tipp, TippDto tippDto, Long ownId, Lookup lookup) {
        CommunityMembership communityMembership = lookup.membership(tippDto.getCommunityMembershipId())
                .orElseThrow(() -> new ResourceNotFoundException("CommunityMembership", tippDto.getCommunityMembershipId()));
        Spiel spiel = lookup.spiel(tippDto.getSpielId())
                .orElseThrow(() -> new ResourceNotFoundException("Spiel", tippDto.getSpielId()));
        TippModus tippModus = lookup.tippModus(tippDto.getTippModusId())
                .orElseThrow(() -> new ResourceNotFoundException("TippModus", tippDto.getTippModusId()));
        ensureSameCommunity(communityMembership, tippModus);
        ensureNoOtherTipp(new TippKey(communityMembership.getId(), spiel.getId(), tippModus.getId()), ownId, lookup);

        tipp.setCommunityMembership(communityMembership);
        tipp.setSpiel(spiel);
        tipp.setTippModus(tippModus);
        tipp.setHeimTipp(tippDto.getHeimTipp());
        tipp.setGastTipp(tippDto.getGastTipp());
        tipp.setRemisTipp(tippDto.getRemisTipp());
        tipp.setWinPoints(tippDto.getWinPoints());
    }

    // A member may only tipp with a tipp mode of their own community
    private void ensureSameCommunity(CommunityMembership communityMembership, TippModus tippModus) {
        // getId() on the lazy proxies does not trigger a load of the communities
        if (!communityMembership.getCommunity().getId().equals(tippModus.getCommunity().getId())) {
            throw new BusinessRuleException("TippModus " + tippModus.getId()
                    + " does not belong to the community of CommunityMembership " + communityMembership.getId());
        }
    }

    // One Tipp per member, Spiel and tipp mode; ownId excludes the Tipp being updated
    private void ensureNoOtherTipp(TippKey key, Long ownId, Lookup lookup) {
        lookup.tippByKey(key)
                .filter(existing -> !existing.getId().equals(ownId))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Tipp of CommunityMembership " + key.communityMembershipId()
                            + " for Spiel " + key.spielId() + " and TippModus " + key.tippModusId()
                            + " already exists");
                });
    }

    private TippDto toDto(Tipp tipp) {
        // getId() on the lazy proxies does not trigger a load of the referenced entities
        return TippDto.builder()
                .id(tipp.getId())
                .communityMembershipId(tipp.getCommunityMembership().getId())
                .spielId(tipp.getSpiel().getId())
                .tippModusId(tipp.getTippModus().getId())
                .heimTipp(tipp.getHeimTipp())
                .gastTipp(tipp.getGastTipp())
                .remisTipp(tipp.getRemisTipp())
                .winPoints(tipp.getWinPoints())
                .createdOn(tipp.getCreatedOn())
                .build();
    }
}

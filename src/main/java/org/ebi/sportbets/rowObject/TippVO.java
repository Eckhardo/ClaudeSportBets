package org.ebi.sportbets.rowObject;

import jakarta.validation.constraints.NotNull;

// The constraints apply only where a controller validates the request with @Valid
public record TippVO(@NotNull Long compId, Long roundId, Long spieltagId, @NotNull Long commId, Long commMembId, @NotNull Integer startSpieltag, @NotNull Integer stopSpieltag) {
}

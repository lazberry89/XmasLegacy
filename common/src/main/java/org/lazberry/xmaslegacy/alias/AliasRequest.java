package org.lazberry.xmaslegacy.alias;

import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * One row of alias_requests.
 * @param approved the alias that was applied; differs from requested when an admin changed it on approval
 * @param reason   rejection reason, blank when none was given
 */
public record AliasRequest(long id, UUID uniqueId, String name, String requested, @Nullable String approved,
                           AliasStatus status, @Nullable String reason) {
}

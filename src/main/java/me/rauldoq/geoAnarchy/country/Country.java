package me.rauldoq.geoAnarchy.country;

import java.util.Set;
import java.util.UUID;

/**
 * A country, as far as alerts care: its plain name (no colour tags: it goes into Discord), its leader and its members.
 * @param founder the country's leader, who gets its alerts
 * @param members every member, the leader included
 */
public record Country(String id, String name, UUID founder, Set<UUID> members) {
}

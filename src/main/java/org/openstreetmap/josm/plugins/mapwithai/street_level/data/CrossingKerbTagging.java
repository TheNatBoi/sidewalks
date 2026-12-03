// License: GPL. For details, see LICENSE file.
package org.openstreetmap.josm.plugins.mapwithai.street_level.data;

import static java.util.function.Predicate.not;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.openstreetmap.josm.command.ChangePropertyCommand;
import org.openstreetmap.josm.command.Command;
import org.openstreetmap.josm.data.osm.Node;
import org.openstreetmap.josm.data.osm.Way;
import org.openstreetmap.josm.spi.preferences.Config;

/**
 * Create undoable commands to add or remove kerb tags at crossing endpoints.
 */
public final class CrossingKerbTagging {
    private static final String HIGHWAY = "highway";

    private CrossingKerbTagging() {
        // Hide the constructor.
    }

    /**
     * Add commands that update endpoint kerb tags for a continuous-state change.
     *
     * @param originalWay the path the crossing was created from
     * @param crossingWay the crossing way to update
     * @param continuous true to remove all tags from kerb endpoints, false to add kerb tags
     * @param commands destination command collection
     */
    public static void addCommands(Way originalWay, Way crossingWay, boolean continuous, Collection<Command> commands) {
        final var endpoints = Stream.of(crossingWay.firstNode(), crossingWay.lastNode())
                .filter(Objects::nonNull).distinct()
                .filter(node -> continuous || !inMiddleOfPath(originalWay, crossingWay, node)).toList();
        if (continuous) {
            for (Node node : endpoints) {
                if (!node.hasTag("barrier", "kerb")) {
                    continue;
                }
                final Map<String, String> tagsToRemove = new TreeMap<>();
                node.getKeys().keySet().forEach(key -> tagsToRemove.put(key, null));
                if (!tagsToRemove.isEmpty()) {
                    commands.add(new ChangePropertyCommand(Collections.singleton(node), tagsToRemove));
                }
            }
        } else if (!endpoints.isEmpty() && Config.getPref().getBoolean("sidewalk.crossing.kerb", true)) {
            final Map<String, String> kerbTags = Config.getPref().getListOfMaps("sidewalk.crossing.kerb.tags").stream()
                    .map(Map::entrySet).flatMap(Collection::stream)
                    .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (old, value) -> value,
                            TreeMap::new));
            kerbTags.putIfAbsent("barrier", "kerb");
            final var nodesNeedingTags = endpoints.stream()
                    .filter(node -> kerbTags.entrySet().stream()
                            .anyMatch(entry -> !Objects.equals(entry.getValue(), node.get(entry.getKey()))))
                    .toList();
            if (!nodesNeedingTags.isEmpty()) {
                commands.add(new ChangePropertyCommand(nodesNeedingTags, kerbTags));
            }
        }
    }

    private static boolean inMiddleOfPath(Way originalWay, Way crossingWay, Node node) {
        final var paths = node.getParentWays().stream().filter(not(crossingWay::equals))
                .filter(not(originalWay::equals)).filter(CrossingKerbTagging::isPath).toList();
        if (paths.isEmpty()) {
            return false;
        } else if (paths.size() >= 2) {
            return true;
        }
        final Way path = paths.get(0);
        return path.isClosed() || path.isInnerNode(node);
    }

    private static boolean isPath(Way way) {
        return way.hasTag(HIGHWAY, "footway", "cycleway", "path");
    }
}

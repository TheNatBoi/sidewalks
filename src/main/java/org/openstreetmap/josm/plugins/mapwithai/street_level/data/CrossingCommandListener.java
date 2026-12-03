// License: GPL. For details, see LICENSE file.
package org.openstreetmap.josm.plugins.mapwithai.street_level.data;

import static org.openstreetmap.josm.tools.I18n.tr;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.openstreetmap.josm.command.ChangePropertyCommand;
import org.openstreetmap.josm.command.Command;
import org.openstreetmap.josm.command.SequenceCommand;
import org.openstreetmap.josm.data.UndoRedoHandler;
import org.openstreetmap.josm.data.osm.Node;
import org.openstreetmap.josm.data.osm.OsmPrimitive;
import org.openstreetmap.josm.data.osm.Way;
import org.openstreetmap.josm.spi.preferences.Config;

/**
 * Synchronize crossing way and crossing node tags
 */
public class CrossingCommandListener implements UndoRedoHandler.CommandQueuePreciseListener {
    private static final String HIGHWAY = "highway";
    private static final String FOOTWAY = "footway";
    private static final String CROSSING = "crossing";
    private static final String[] COMMON_TAGS = new String[] { "bicycle", CROSSING, "crossing:continuous",
            "crossing:island",
            "crossing:markings", "crossing:signals", "crossing_ref", "cycleway", "flashing_lights", FOOTWAY, HIGHWAY,
            "horse", "path", "railway", "segregated", "traffic_signals:sound", "traffic_signals:vibration", };

    @Override
    public void commandAdded(UndoRedoHandler.CommandAddedEvent e) {
        final boolean syncTags = Config.getPref().getBoolean("sidewalk.crossing.sync", true);
        final Command command;
        if (e.getCommand()instanceof ChangePropertyCommand changePropertyCommand) {
            command = processChangePropertyCommand(changePropertyCommand, syncTags);
        } else if (e.getCommand()instanceof SequenceCommand sequenceCommand) {
            final var commands = sequenceCommand.getChildren().stream().filter(ChangePropertyCommand.class::isInstance)
                    .map(ChangePropertyCommand.class::cast)
                    .map(change -> processChangePropertyCommand(change, syncTags))
                    .filter(Objects::nonNull).toList();
            command = commands.isEmpty() ? null
                    : SequenceCommand.wrapIfNeeded(tr("Synchronize crossing tags"), commands);
        } else {
            return;
        }
        if (command != null) {
            UndoRedoHandler.getInstance().add(command);
        }
    }

    private static Command processChangePropertyCommand(ChangePropertyCommand changePropertyCommand,
            boolean syncTags) {
        final List<Command> commands = new ArrayList<>();
        final var newTags = getCommonCrossingTags(changePropertyCommand.getTags());
        if (syncTags && !newTags.isEmpty() && changePropertyCommand.getParticipatingPrimitives().size() == 1) {
            final var changed = changePropertyCommand.getParticipatingPrimitives().iterator().next();
            newTags.putAll(getCommonCrossingTags(changed.getKeys()));
			// --- NEW: Inject crossing:markings=no if crossing=unmarked ---
            boolean addMarkingsNoToOriginal = false;
            if ("unmarked".equals(newTags.get(CROSSING))) {
                newTags.put("crossing:markings", "no"); // Applies to linked primitive
                if (!changed.hasTag("crossing:markings", "no")) {
                    addMarkingsNoToOriginal = true; // Applies to the one you clicked
                }
            }
            final Collection<OsmPrimitive> linked;
            if (changed instanceof Way footway) {
                linked = processWay(newTags, footway);
            } else if (changed instanceof Node crossing) {
                linked = processNode(newTags, crossing);
            } else {
                // Relations are not supported for syncing crossing tags
                linked = Collections.emptySet();
            }
			// Don't let the sync code remove highway=crossing from crossing nodes.
			// This listener's job is to sync "crossing details" but it should not rewrite the node's highway tag.
			if (linked.stream().anyMatch(Node.class::isInstance)) {
				newTags.remove(HIGHWAY);
			}
            if (!newTags.entrySet().stream().allMatch(
                    entry -> linked.stream().allMatch(link -> link.hasTag(entry.getKey(), entry.getValue())))) {
                if (!linked.isEmpty()) {
                    commands.add(new ChangePropertyCommand(linked, newTags));
                }
            }
        }
        commands.addAll(processContinuityChange(changePropertyCommand));
        return commands.isEmpty() ? null : SequenceCommand.wrapIfNeeded(tr("Synchronize crossing tags"), commands);
    }

    private static List<Command> processContinuityChange(ChangePropertyCommand changePropertyCommand) {
        final String continuous = changePropertyCommand.getTags().get("crossing:continuous");
        if (!"yes".equals(continuous) && !"no".equals(continuous)) {
            return Collections.emptyList();
        }

        final var crossingWays = new LinkedHashSet<Way>();
        for (OsmPrimitive primitive : changePropertyCommand.getParticipatingPrimitives()) {
            if (primitive instanceof Way way && isCrossingWay(way)) {
                crossingWays.add(way);
            } else if (primitive instanceof Node node) {
                node.getParentWays().stream().filter(CrossingCommandListener::isCrossingWay)
                        .forEach(crossingWays::add);
            }
        }

        final List<Command> commands = new ArrayList<>();
        for (Way way : crossingWays) {
            CrossingKerbTagging.addCommands(way, way, "yes".equals(continuous), commands);
        }
        return commands;
    }

    private static boolean isCrossingWay(Way way) {
        return (way.hasTag(HIGHWAY, "footway") && way.hasTag(FOOTWAY, CROSSING))
                || (way.hasTag(HIGHWAY, "cycleway") && way.hasTag("cycleway", CROSSING))
                || (way.hasTag(HIGHWAY, "path") && way.hasTag("path", CROSSING));
    }

    private static Collection<OsmPrimitive> processWay(Map<String, String> newTags, Way footway) {
        if (newTags.containsKey(FOOTWAY)) {
            newTags.put(HIGHWAY, newTags.remove(FOOTWAY));
        } else {
            newTags.remove(HIGHWAY); // Don't copy the highway tag over
        }
        return footway.getNodes().stream().filter(node -> node.hasTag(HIGHWAY, CROSSING)).collect(Collectors.toSet());
    }

    private static Collection<OsmPrimitive> processNode(Map<String, String> newTags, Node crossing) {
        if (newTags.containsKey(HIGHWAY))
            newTags.put(FOOTWAY, newTags.remove(HIGHWAY));
        return crossing.getParentWays().stream()
                .filter(way -> way.hasTag(HIGHWAY, FOOTWAY) && way.hasTag(FOOTWAY, CROSSING))
                .collect(Collectors.toSet());
    }

	private static Map<String, String> getCommonCrossingTags(Map<String, String> object) {
		final var crossingMap = new TreeMap<String, String>();
		for (var key : COMMON_TAGS) {
			if (object.containsKey(key)) {
				final String value = object.get(key);
				// Don't sync cycleway=crossing between crossing ways and crossing nodes.
				// (Keep syncing other cycleway=* values, e.g. cycleway=shared_lane.)
				if ("cycleway".equals(key) && "crossing".equals(value)) {
					continue;
				}
				crossingMap.put(key, value);
			}
		}
		return crossingMap;
	}

    @Override
    public void cleaned(UndoRedoHandler.CommandQueueCleanedEvent e) {
        // Don't care
    }

    @Override
    public void commandUndone(UndoRedoHandler.CommandUndoneEvent e) {
        // Don't care
    }

    @Override
    public void commandRedone(UndoRedoHandler.CommandRedoneEvent e) {
        // Don't care
    }
}

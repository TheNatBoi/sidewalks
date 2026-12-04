// License: GPL. For details, see LICENSE file.
package org.openstreetmap.josm.plugins.mapwithai.street_level.actions;

import static org.openstreetmap.josm.tools.I18n.tr;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import org.openstreetmap.josm.actions.JosmAction;
import org.openstreetmap.josm.command.ChangePropertyCommand;
import org.openstreetmap.josm.data.UndoRedoHandler;
import org.openstreetmap.josm.data.osm.DataSet;
import org.openstreetmap.josm.data.osm.OsmPrimitive;
import org.openstreetmap.josm.data.osm.Way;
import org.openstreetmap.josm.gui.MainApplication;
import org.openstreetmap.josm.tools.Shortcut;

/**
 * Mark selected crossing ways and their crossing nodes as unmarked.
 */
public class MarkCrossingUnmarkedAction extends JosmAction {
    private static final String HIGHWAY = "highway";
    private static final String CROSSING = "crossing";
    private static final String CROSSING_MARKINGS = "crossing:markings";

    /**
     * Create an action to mark crossings as unmarked.
     */
    public MarkCrossingUnmarkedAction() {
        super(tr("Mark crossing unmarked"), null,
                tr("Set crossing=unmarked and crossing:markings=no on selected crossing ways and nodes."),
                Shortcut.registerShortcut("sidewalks:mark_crossing_unmarked",
                        tr("Sidewalks: Mark crossing unmarked"), KeyEvent.VK_F, Shortcut.SHIFT),
                true);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        final DataSet dataSet = MainApplication.getLayerManager().getActiveDataSet();
        if (dataSet == null) {
            return;
        }

        final Set<Way> crossingWays = new LinkedHashSet<>();
        dataSet.getSelectedWays().stream().filter(MarkCrossingUnmarkedAction::isCrossingWay)
                .forEach(crossingWays::add);
        dataSet.getSelectedNodes().stream().filter(node -> node.hasTag(HIGHWAY, CROSSING))
                .flatMap(node -> node.getParentWays().stream())
                .filter(MarkCrossingUnmarkedAction::isCrossingWay)
                .forEach(crossingWays::add);

        final Set<OsmPrimitive> crossingPrimitives = new LinkedHashSet<>();
        for (Way way : crossingWays) {
            crossingPrimitives.add(way);
            way.getNodes().stream().filter(node -> node.hasTag(HIGHWAY, CROSSING))
                    .forEach(crossingPrimitives::add);
        }
        if (!crossingPrimitives.isEmpty()) {
            UndoRedoHandler.getInstance().add(new ChangePropertyCommand(crossingPrimitives,
                    Map.of(CROSSING, "unmarked", CROSSING_MARKINGS, "no")));
        }
    }

    private static boolean isCrossingWay(Way way) {
        return (way.hasTag(HIGHWAY, "footway") && way.hasTag("footway", CROSSING))
                || (way.hasTag(HIGHWAY, "cycleway") && way.hasTag("cycleway", CROSSING))
                || (way.hasTag(HIGHWAY, "path") && way.hasTag("path", CROSSING));
    }
}

// License: GPL. For details, see LICENSE file.
package org.openstreetmap.josm.plugins.mapwithai.street_level.actions;

import static org.openstreetmap.josm.tools.I18n.tr;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import javax.swing.JOptionPane;

import org.openstreetmap.josm.actions.JosmAction;
import org.openstreetmap.josm.command.ChangePropertyCommand;
import org.openstreetmap.josm.command.Command;
import org.openstreetmap.josm.command.SequenceCommand;
import org.openstreetmap.josm.data.UndoRedoHandler;
import org.openstreetmap.josm.data.osm.DataSet;
import org.openstreetmap.josm.data.osm.Node;
import org.openstreetmap.josm.data.osm.Way;
import org.openstreetmap.josm.gui.MainApplication;
import org.openstreetmap.josm.plugins.mapwithai.street_level.data.CrossingKerbTagging;
import org.openstreetmap.josm.tools.Shortcut;

/**
 * Toggle continuous crossing tagging on selected crossing ways.
 */
public class ToggleCrossingContinuityAction extends JosmAction {
    private static final String HIGHWAY = "highway";
    private static final String CROSSING = "crossing";
    private static final String CONTINUOUS = "crossing:continuous";

    /**
     * Create a new action to toggle crossing continuity.
     */
    public ToggleCrossingContinuityAction() {
        super(tr("Toggle crossing continuity"), null,
                tr("Toggle crossing:continuous on selected crossing ways and update kerb nodes."),
                Shortcut.registerShortcut("sidewalks:toggle_crossing_continuity",
                        tr("Sidewalks: Toggle crossing continuity"), KeyEvent.VK_T, Shortcut.CTRL_SHIFT),
                true);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        final DataSet dataSet = MainApplication.getLayerManager().getActiveDataSet();
        if (dataSet == null) {
            return;
        }

        final List<Way> crossingWays = dataSet.getSelectedWays().stream()
                .filter(ToggleCrossingContinuityAction::isCrossingWay).toList();
        if (crossingWays.isEmpty()) {
            JOptionPane.showMessageDialog(MainApplication.getMainFrame(),
                    tr("Select one or more crossing ways first."), tr("No crossing ways selected"),
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        final List<Command> commands = new ArrayList<>();
        for (Way way : crossingWays) {
            final boolean makeContinuous = !way.hasTag(CONTINUOUS, "yes");
            final String value = makeContinuous ? "yes" : "no";
            commands.add(new ChangePropertyCommand(Collections.singleton(way), CONTINUOUS, value));

            final List<Node> crossingNodes = way.getNodes().stream()
                    .filter(node -> node.hasTag(HIGHWAY, CROSSING) || node.hasTag("railway", CROSSING)).toList();
            if (!crossingNodes.isEmpty()) {
                commands.add(new ChangePropertyCommand(crossingNodes, CONTINUOUS, value));
            }

            CrossingKerbTagging.addCommands(way, way, makeContinuous, commands);
        }

        UndoRedoHandler.getInstance()
                .add(SequenceCommand.wrapIfNeeded(tr("Toggle crossing continuity"), commands));
    }

    private static boolean isCrossingWay(Way way) {
        return (way.hasTag(HIGHWAY, "footway") && way.hasTag("footway", CROSSING))
                || (way.hasTag(HIGHWAY, "cycleway") && way.hasTag("cycleway", CROSSING))
                || (way.hasTag(HIGHWAY, "path") && way.hasTag("path", CROSSING));
    }
}

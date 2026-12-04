// License: GPL. For details, see LICENSE file.
package org.openstreetmap.josm.plugins.mapwithai.street_level.actions;

import static org.openstreetmap.josm.tools.I18n.tr;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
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
import org.openstreetmap.josm.tools.Shortcut;

/**
 * Toggle tactile paving tags on kerb nodes at selected crossings.
 */
public class ToggleCrossingKerbTactilePavingAction extends JosmAction {
    private static final String HIGHWAY = "highway";
    private static final String CROSSING = "crossing";
    private static final String TACTILE_PAVING = "tactile_paving";

    /**
     * Create an action to cycle tactile paving tags on crossing kerbs.
     */
    public ToggleCrossingKerbTactilePavingAction() {
        super(tr("Toggle tactile paving on crossing kerbs"), null,
                tr("Cycle tactile_paving on kerb nodes of selected crossing ways."),
                Shortcut.registerShortcut("sidewalks:toggle_crossing_kerb_tactile_paving",
                        tr("Sidewalks: Toggle tactile paving on crossing kerbs"), KeyEvent.VK_T, Shortcut.SHIFT),
                true);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        final DataSet dataSet = MainApplication.getLayerManager().getActiveDataSet();
        if (dataSet == null) {
            return;
        }

        final List<Way> crossingWays = dataSet.getSelectedWays().stream()
                .filter(ToggleCrossingKerbTactilePavingAction::isCrossingWay).toList();
        if (crossingWays.isEmpty()) {
            JOptionPane.showMessageDialog(MainApplication.getMainFrame(),
                    tr("Select one or more crossing ways first."), tr("No crossing ways selected"),
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        final Map<String, List<Node>> nodesByValue = crossingWays.stream()
                .flatMap(way -> Stream.of(way.firstNode(), way.lastNode()))
                .filter(node -> node != null && node.hasTag("barrier", "kerb"))
                .distinct()
                .collect(Collectors.groupingBy(node -> node.hasTag(TACTILE_PAVING, "yes") ? "no" : "yes"));

        if (nodesByValue.isEmpty()) {
            return;
        }

        final List<Command> commands = new ArrayList<>();
        nodesByValue.forEach((value, nodes) ->
                commands.add(new ChangePropertyCommand(nodes, TACTILE_PAVING, value)));
        UndoRedoHandler.getInstance()
                .add(SequenceCommand.wrapIfNeeded(tr("Toggle tactile paving on crossing kerbs"), commands));
    }

    private static boolean isCrossingWay(Way way) {
        return (way.hasTag(HIGHWAY, "footway") && way.hasTag("footway", CROSSING))
                || (way.hasTag(HIGHWAY, "cycleway") && way.hasTag("cycleway", CROSSING))
                || (way.hasTag(HIGHWAY, "path") && way.hasTag("path", CROSSING));
    }
}

// License: GPL. For details, see LICENSE file.
package org.openstreetmap.josm.plugins.mapwithai.street_level.actions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.openstreetmap.josm.plugins.mapwithai.street_level.testutils.SidewalkTestUtils.newWay;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.openstreetmap.josm.data.UndoRedoHandler;
import org.openstreetmap.josm.data.osm.DataSet;
import org.openstreetmap.josm.data.osm.Way;
import org.openstreetmap.josm.gui.MainApplication;
import org.openstreetmap.josm.gui.layer.OsmDataLayer;
import org.openstreetmap.josm.testutils.annotations.BasicPreferences;
import org.openstreetmap.josm.testutils.annotations.Main;
import org.openstreetmap.josm.testutils.annotations.Projection;

@BasicPreferences
@Projection
class ToggleCrossingKerbTactilePavingActionTest {
    @RegisterExtension
    static Main.MainExtension mainExtension = new Main.MainExtension();

    private Way crossingWay;

    @BeforeEach
    void setUp() {
        UndoRedoHandler.getInstance().clean();
        final DataSet dataSet = new DataSet();
        MainApplication.getLayerManager().addLayer(new OsmDataLayer(dataSet, "tactile-paving-test", null));
        crossingWay = newWay("highway=footway footway=crossing tactile_paving=yes",
                39.1693132, -108.7186835, 39.1693101, -108.7175632, 39.1693223, -108.7166861);
        crossingWay.firstNode().put("barrier", "kerb");
        crossingWay.getNode(1).put("highway", "crossing");
        crossingWay.lastNode().put("barrier", "kerb");
        crossingWay.lastNode().put("tactile_paving", "yes");
        dataSet.addPrimitiveRecursive(crossingWay);
        dataSet.setSelected(crossingWay);
    }

    @Test
    void testCyclesOnlyKerbNodeTagsAndLeavesWayUntouched() {
        final var action = new ToggleCrossingKerbTactilePavingAction();

        action.actionPerformed(null);

        assertEquals("yes", crossingWay.firstNode().get("tactile_paving"));
        assertEquals("no", crossingWay.lastNode().get("tactile_paving"));
        assertFalse(crossingWay.getNode(1).hasKey("tactile_paving"));
        assertTrue(crossingWay.hasTag("tactile_paving", "yes"));

        action.actionPerformed(null);

        assertEquals("no", crossingWay.firstNode().get("tactile_paving"));
        assertEquals("yes", crossingWay.lastNode().get("tactile_paving"));
        assertFalse(crossingWay.getNode(1).hasKey("tactile_paving"));
        assertTrue(crossingWay.hasTag("tactile_paving", "yes"));
    }
}

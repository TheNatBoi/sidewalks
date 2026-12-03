// License: GPL. For details, see LICENSE file.
package org.openstreetmap.josm.plugins.mapwithai.street_level.actions;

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
import org.openstreetmap.josm.spi.preferences.Config;
import org.openstreetmap.josm.testutils.annotations.BasicPreferences;
import org.openstreetmap.josm.testutils.annotations.Main;
import org.openstreetmap.josm.testutils.annotations.Projection;

@BasicPreferences
@Projection
class ToggleCrossingContinuityActionTest {
    @RegisterExtension
    static Main.MainExtension mainExtension = new Main.MainExtension();

    private DataSet dataSet;
    private Way crossingWay;

    @BeforeEach
    void setUp() {
        UndoRedoHandler.getInstance().clean();
        Config.getPref().putBoolean("sidewalk.crossing.kerb", true);
        dataSet = new DataSet();
        MainApplication.getLayerManager().addLayer(new OsmDataLayer(dataSet, "continuity-test", null));
        crossingWay = newWay("highway=footway footway=crossing crossing:continuous=no",
                39.1693132, -108.7186835, 39.1693101, -108.7175632, 39.1693223, -108.7166861);
        crossingWay.firstNode().put("barrier", "kerb");
        crossingWay.getNode(1).put("highway", "crossing");
        crossingWay.lastNode().put("barrier", "kerb");
        dataSet.addPrimitiveRecursive(crossingWay);
        dataSet.setSelected(crossingWay);
    }

    @Test
    void testToggleUpdatesWayCrossingNodeAndKerbs() {
        final var action = new ToggleCrossingContinuityAction();

        action.actionPerformed(null);

        assertTrue(crossingWay.hasTag("crossing:continuous", "yes"));
        assertTrue(crossingWay.getNode(1).hasTag("crossing:continuous", "yes"));
        assertFalse(crossingWay.firstNode().hasKeys());
        assertFalse(crossingWay.lastNode().hasKeys());

        action.actionPerformed(null);

        assertTrue(crossingWay.hasTag("crossing:continuous", "no"));
        assertTrue(crossingWay.getNode(1).hasTag("crossing:continuous", "no"));
        assertTrue(crossingWay.firstNode().hasTag("barrier", "kerb"));
        assertTrue(crossingWay.lastNode().hasTag("barrier", "kerb"));
    }
}

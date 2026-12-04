// License: GPL. For details, see LICENSE file.
package org.openstreetmap.josm.plugins.mapwithai.street_level.actions;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.openstreetmap.josm.plugins.mapwithai.street_level.testutils.SidewalkTestUtils.newWay;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.openstreetmap.josm.data.UndoRedoHandler;
import org.openstreetmap.josm.data.osm.DataSet;
import org.openstreetmap.josm.data.osm.OsmPrimitive;
import org.openstreetmap.josm.data.osm.Way;
import org.openstreetmap.josm.gui.MainApplication;
import org.openstreetmap.josm.gui.layer.OsmDataLayer;
import org.openstreetmap.josm.testutils.annotations.BasicPreferences;
import org.openstreetmap.josm.testutils.annotations.Main;
import org.openstreetmap.josm.testutils.annotations.Projection;

@BasicPreferences
@Projection
class MarkCrossingUnmarkedActionTest {
    @RegisterExtension
    static Main.MainExtension mainExtension = new Main.MainExtension();

    private DataSet dataSet;
    private Way crossingWay;

    @BeforeEach
    void setUp() {
        UndoRedoHandler.getInstance().clean();
        dataSet = new DataSet();
        MainApplication.getLayerManager().addLayer(new OsmDataLayer(dataSet, "unmarked-crossing-test", null));
        crossingWay = newWay("highway=footway footway=crossing",
                39.1693132, -108.7186835, 39.1693101, -108.7175632, 39.1693223, -108.7166861);
        crossingWay.getNode(1).put("highway", "crossing");
        dataSet.addPrimitiveRecursive(crossingWay);
    }

    @Test
    void testSelectedWayUpdatesWayAndCrossingNode() {
        dataSet.setSelected(crossingWay);

        new MarkCrossingUnmarkedAction().actionPerformed(null);

        assertIsUnmarked(crossingWay);
        assertIsUnmarked(crossingWay.getNode(1));
    }

    @Test
    void testSelectedCrossingNodeUpdatesWayAndNode() {
        dataSet.setSelected(crossingWay.getNode(1));

        new MarkCrossingUnmarkedAction().actionPerformed(null);

        assertIsUnmarked(crossingWay);
        assertIsUnmarked(crossingWay.getNode(1));
    }

    private static void assertIsUnmarked(OsmPrimitive primitive) {
        assertTrue(primitive.hasTag("crossing", "unmarked"));
        assertTrue(primitive.hasTag("crossing:markings", "no"));
    }
}

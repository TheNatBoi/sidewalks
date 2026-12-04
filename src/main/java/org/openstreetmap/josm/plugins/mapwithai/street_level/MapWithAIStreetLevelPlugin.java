// License: GPL. For details, see LICENSE file.
package org.openstreetmap.josm.plugins.mapwithai.street_level;
import org.openstreetmap.josm.plugins.mapwithai.street_level.actions.MarkCrossingUnmarkedAction;
import org.openstreetmap.josm.plugins.mapwithai.street_level.actions.SetSidepathOfNameFromClickedRoadAction;
import org.openstreetmap.josm.plugins.mapwithai.street_level.actions.TagRoadSidewalkSidesFromSelectedSidewalksAction;
import org.openstreetmap.josm.plugins.mapwithai.street_level.actions.ToggleCrossingKerbTactilePavingAction;
import org.openstreetmap.josm.plugins.mapwithai.street_level.actions.ToggleCrossingContinuityAction;

import javax.swing.JMenu;
import javax.swing.JMenuItem;

import java.awt.Component;

import org.openstreetmap.josm.data.UndoRedoHandler;
import org.openstreetmap.josm.data.osm.AbstractPrimitive;
import org.openstreetmap.josm.gui.IconToggleButton;
import org.openstreetmap.josm.gui.MainApplication;
import org.openstreetmap.josm.gui.MainMenu;
import org.openstreetmap.josm.gui.MapFrame;
import org.openstreetmap.josm.plugins.Plugin;
import org.openstreetmap.josm.plugins.PluginInformation;
import org.openstreetmap.josm.plugins.mapwithai.street_level.actions.ParallelSidewalkCreationAction;
import org.openstreetmap.josm.plugins.mapwithai.street_level.actions.mapmode.SidewalkMode;
import org.openstreetmap.josm.plugins.mapwithai.street_level.data.CrossingCommandListener;
import org.openstreetmap.josm.plugins.mapwithai.street_level.data.preferences.MapWithAIStreetLevelConfig;
import org.openstreetmap.josm.plugins.mapwithai.street_level.data.preferences.MapWithAIStreetLevelUrls;
import org.openstreetmap.josm.tools.Destroyable;

/**
 * The POJO for StreetLevel AI detections
 *
 * @author Taylor Smock
 */
public class MapWithAIStreetLevelPlugin extends Plugin implements Destroyable {
    private CrossingCommandListener crossingCommandListener;

    /**
     * Creates the plugin
     *
     * @param info the plugin information describing the plugin.
     */
    public MapWithAIStreetLevelPlugin(PluginInformation info) {
        super(info);
        final JMenu dataMenu = MainApplication.getMenu().dataMenu;
        MainMenu.add(dataMenu, new ParallelSidewalkCreationAction());
		MainMenu.add(dataMenu, new SetSidepathOfNameFromClickedRoadAction());
		MainMenu.add(dataMenu, new ToggleCrossingContinuityAction());
		MainMenu.add(dataMenu, new ToggleCrossingKerbTactilePavingAction());
		MainMenu.add(dataMenu, new MarkCrossingUnmarkedAction());
		dataMenu.add(new TagRoadSidewalkSidesFromSelectedSidewalksAction());
        MapWithAIStreetLevelConfig.setUrls(new MapWithAIStreetLevelUrls());
        AbstractPrimitive.getDiscardableKeys().add("suggestion-id");
    }

    @Override
    public void mapFrameInitialized(MapFrame oldFrame, MapFrame newFrame) {
        super.mapFrameInitialized(oldFrame, newFrame);
        if (newFrame != null) {
            this.crossingCommandListener = new CrossingCommandListener();
            UndoRedoHandler.getInstance().addCommandQueuePreciseListener(this.crossingCommandListener);
            newFrame.addMapMode(new IconToggleButton(new SidewalkMode()));
        } else if (this.crossingCommandListener != null) {
            UndoRedoHandler.getInstance().removeCommandQueuePreciseListener(this.crossingCommandListener);
        }
    }

    @Override
    public void destroy() {
        final JMenu dataMenu = MainApplication.getMenu().dataMenu;
        for (Component menuComponent : dataMenu.getMenuComponents()) {
            if (menuComponent instanceof JMenuItem jMenu && jMenu.getAction() != null && jMenu.getAction().getClass()
                    .getPackage().getName().contains(this.getClass().getPackage().getName())) {
                dataMenu.remove(jMenu);
            }
        }
    }
}

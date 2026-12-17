package com.eerussianguy.blazemap.feature.waypoints;

import com.eerussianguy.blazemap.feature.waypoints.service.LocalState;
import com.eerussianguy.blazemap.feature.waypoints.service.WaypointGroup;
import com.eerussianguy.blazemap.lib.Helpers;
import com.eerussianguy.blazemap.lib.ObjHolder;
import com.eerussianguy.blazemap.lib.gui.components.SectionLabel;
import com.eerussianguy.blazemap.lib.gui.components.TextButton;
import com.eerussianguy.blazemap.lib.gui.components.TitleLabel;
import com.eerussianguy.blazemap.lib.gui.components.VanillaComponents;
import com.eerussianguy.blazemap.lib.gui.core.VolatileContainer;
import com.eerussianguy.blazemap.lib.gui.fragment.BaseFragment;
import com.eerussianguy.blazemap.lib.gui.fragment.FragmentContainer;

import net.minecraft.network.chat.TextComponent;

public class WaypointGroupEditorFragment extends BaseFragment {
    private final WaypointGroup group;

    // TODO: Set up properly. This is temporary for testing
    private String mapVisText;
    private String worldVisText;


    public WaypointGroupEditorFragment(WaypointGroup group) {
        super(Helpers.translate("blazemap.gui.waypoint_group_editor.title"), true, false);
        this.group = group;

        // TODO: TMP for testing
        mapVisText = String.format("Map: %s", this.group.getState().getMapVisibility());
        worldVisText = String.format("World: %s", this.group.getState().getInWorldVisibility());
    }

    @Override
    public void compose(FragmentContainer container, VolatileContainer volatiles) {
        container.setBaseWidth(160);

        if(container.titleConsumer.isPresent()) {
            container.titleConsumer.get().accept(getTitle());
        } else {
            container.addRow(new TitleLabel(getTitle()));
        }

        // BASIC INFORMATION ===========================================================================================
        ObjHolder<String> name = new ObjHolder<>(group.getNameString());
        container.addRow(VanillaComponents.makeTextField(font, 160, name)).fill();


        // VISIBILITY ===========================================================================================
        container.addRow(new SectionLabel("Visibility")).fill();


        // TODO: TextComponent -> Helpers.translate
        TextButton mapVis = new TextButton(new TextComponent(mapVisText), button -> {
            LocalState state = group.getState();
            state.setMapVisibility(Helpers.cycle(state.getMapVisibility(), 1));
            mapVisText = String.format("Map: %s", group.getState().getMapVisibility());
            // mapVis.updateText(new TextComponent(mapVisText));
        });

        // TODO: TextComponent -> Helpers.translate
        TextButton worldVis = new TextButton(new TextComponent(worldVisText), button -> {
            LocalState state = group.getState();
            state.setInWorldVisibility(Helpers.cycle(state.getInWorldVisibility(), 1));
            worldVisText = String.format("World: %s", this.group.getState().getInWorldVisibility());
        });

        container.addRow(mapVis, worldVis).setRelativeWidths(0.5f, 0.5f);


        // SUBMIT ======================================================================================================
        TextButton submit = new TextButton(Helpers.translate("blazemap.gui.button.save"), button -> {
            group.setUserGivenName(name.get());
            container.dismiss();
        });
        container.addRow(submit.setSize(80, 20)).shouldCenter();


        container.finalise();
    }
}

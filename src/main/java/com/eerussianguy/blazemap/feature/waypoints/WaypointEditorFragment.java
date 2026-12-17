package com.eerussianguy.blazemap.feature.waypoints;

import java.util.function.Function;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import com.eerussianguy.blazemap.BlazeMap;
import com.eerussianguy.blazemap.api.BlazeMapReferences;
import com.eerussianguy.blazemap.feature.waypoints.service.LocalState;
import com.eerussianguy.blazemap.feature.waypoints.service.Waypoint;
import com.eerussianguy.blazemap.feature.waypoints.service.WaypointGroup;
import com.eerussianguy.blazemap.feature.waypoints.service.WaypointServiceClient;
import com.eerussianguy.blazemap.lib.*;
import com.eerussianguy.blazemap.lib.gui.components.*;
import com.eerussianguy.blazemap.lib.gui.components.selection.DropdownList;
import com.eerussianguy.blazemap.lib.gui.components.selection.SelectionGrid;
import com.eerussianguy.blazemap.lib.gui.core.GuiConst;
import com.eerussianguy.blazemap.lib.gui.core.DynamicContainer;
import com.eerussianguy.blazemap.lib.gui.core.VolatileContainer;
import com.eerussianguy.blazemap.lib.gui.fragment.BaseFragment;
import com.eerussianguy.blazemap.lib.gui.fragment.FragmentContainer;

public class WaypointEditorFragment extends BaseFragment {
    private final Waypoint waypoint;
    private final boolean creating;
    private WaypointGroup defaultGroup = null;

    // TODO: Set up properly. This is temporary for testing
    private String mapVisText;
    private String worldVisText;

    public WaypointEditorFragment() {
        this(Minecraft.getInstance().player.blockPosition());
    }

    public WaypointEditorFragment(BlockPos pos) {
        this(pos, null);
    }

    public WaypointEditorFragment(BlockPos pos, WaypointGroup defaultGroup) {
        this(new Waypoint(BlazeMap.resource("waypoint/"+System.nanoTime()), Minecraft.getInstance().level.dimension(), pos, "New Waypoint", BlazeMapReferences.Icons.WAYPOINT, Colors.randomBrightColor()), true);
        this.defaultGroup = defaultGroup;
    }

    public WaypointEditorFragment(Waypoint waypoint) {
        this(waypoint, false);
    }

    private WaypointEditorFragment(Waypoint waypoint, boolean creating) {
        super(Helpers.translate("blazemap.gui.waypoint_editor.title"));
        this.waypoint = waypoint;
        this.creating = creating;

        // TODO: TMP for testing
        mapVisText = String.format("Map: %s", this.waypoint.getState().getMapVisibility());
        worldVisText = String.format("World: %s", this.waypoint.getState().getInWorldVisibility());
    }

    @Override
    public void compose(FragmentContainer container, VolatileContainer volatiles) {
        container.setBaseWidth(160);

        if(container.titleConsumer.isPresent()) {
            container.titleConsumer.get().accept(getTitle());
        } else {
            container.addRow(new TitleLabel(getTitle()).preceedsSectionLabel(true));
        }


        // BASIC INFORMATION ===========================================================================================
        container.addRow(new SectionLabel("Basic Information")).fill();

        ObjHolder<String> name = new ObjHolder<>(waypoint.getName().getString());
        container.addRow(VanillaComponents.makeTextField(font, 160, name));

        var pos = waypoint.getPosition();
        IntHolder posX = new IntHolder(pos.getX()), posY = new IntHolder(pos.getY()), posZ = new IntHolder(pos.getZ());
        container.addRow(
            VanillaComponents.makeIntField(font, 58, posX), 
            VanillaComponents.makeIntField(font, 38, posY), 
            VanillaComponents.makeIntField(font, 58, posZ)
        );

        DropdownList<ResourceKey<Level>> dimensions = new DropdownList<>(volatiles, d -> new Label(d.location().toString()));
        var dimensionsModel = dimensions.getModel();
        dimensionsModel.setElements(RegistryHelper.getAllDimensions());
        dimensionsModel.setSelected(waypoint.getDimension());
        container.addRow(dimensions).fill();

        DropdownList<WaypointGroup> groups = new DropdownList<>(volatiles, g -> new Label(g.getName()));
        var groupsModel = groups.getModel();
        ArraySet<WaypointGroup> groupSet = new ArraySet<>();
        dimensionsModel.addSelectionListener(dimension -> {
            groupSet.clear();
            WaypointServiceClient.instance().getPools().forEach(pool -> {
                pool.getGroups(dimension).stream().filter(g -> g.management.canCreateChild).forEach(groupSet::add);
            });
            groupsModel.setElements(groupSet);
            if(groupsModel.getSelected() == null) {
                if(defaultGroup != null && groupSet.contains(defaultGroup)) {
                    groupsModel.setSelected(defaultGroup);
                } else {
                    groupsModel.selectFirst();
                }
            }
        });
        container.addRow(groups).fill();

        // APPEARANCE ==================================================================================================
        container.addRow(new SectionLabel("Appearance")).fill();
        
        IntHolder color = new IntHolder(waypoint.getColor());
        float[] hsb = Colors.RGB2HSB(color.get());

        SelectionGrid<ResourceLocation> icons = new SelectionGrid<>(Function.identity(), 16, 1, BlazeMapReferences.Icons.ALL_WAYPOINTS).setSize(160, 0).setInitialValue(waypoint.getIcon());
        container.addRow(icons);

        ImageDisplay display = new ImageDisplay().setSize(48, 48).setImageSize(32, 32).setColor(color::get);
        icons.setListener(display::setImage);

        Slider hue = new HueSlider().setSize(58, 14).setValue(hsb[0]);
        Label hex = new Label(String.format("#%06X", color.get() & ~Colors.ALPHA)).setColor(Colors.UNFOCUSED);

        TextButton reserved = new TextButton(new TextComponent("Reserved"), $ -> {}).setSize(58, 14);
        reserved.setEnabled(false);
        reserved.addTooltip(new TextComponent("Reserved for a cool feature later,"), new TextComponent("it does nothing yet."));

        DynamicContainer middleColumn = new DynamicContainer(0, GuiConst.DEFAULT_MARGIN);
        middleColumn.setBaseHeight(display.getHeight());
        middleColumn.addRow(hue);
        middleColumn.addRow(hex);
        middleColumn.addBottomRow(reserved);
        middleColumn.finalise();

        SBPicker sbPicker = new SBPicker().setSize(48, 48).setHue(hsb[0]).setValue(hsb[1], hsb[2]);

        container.addRow(display, middleColumn, sbPicker);

        hue.setListener(h -> {
            hsb[0] = h;
            color.set(Colors.HSB2RGB(hsb));
            hex.setText(String.format("#%06X", color.get() & ~Colors.ALPHA));
            sbPicker.setHue(h);
        });

        sbPicker.setListener((s, b) -> {
            hsb[1] = s;
            hsb[2] = b;
            color.set(Colors.HSB2RGB(hsb));
            hex.setText(String.format("#%06X", color.get() & ~Colors.ALPHA));
        });


        // VISIBILITY ===========================================================================================
        container.addRow(new SectionLabel("Visibility")).fill();


        // TODO: TextComponent -> Helpers.translate
        TextButton mapVis = new TextButton(new TextComponent(mapVisText), button -> {
            LocalState state = waypoint.getState();
            state.setMapVisibility(Helpers.cycle(state.getMapVisibility(), 1));
            mapVisText = String.format("Map: %s", waypoint.getState().getMapVisibility());
            // mapVis.updateText(new TextComponent(mapVisText));
        });

        // TODO: TextComponent -> Helpers.translate
        TextButton worldVis = new TextButton(new TextComponent(worldVisText), button -> {
            LocalState state = waypoint.getState();
            state.setInWorldVisibility(Helpers.cycle(state.getInWorldVisibility(), 1));
            worldVisText = String.format("World: %s", this.waypoint.getState().getInWorldVisibility());
        });

        container.addRow(mapVis, worldVis).setRelativeWidths(0.5f, 0.5f);

        // SUBMIT ======================================================================================================
        TextButton submit = new TextButton(Helpers.translate("blazemap.gui.button.save"), button -> {
            waypoint.setName(name.get());
            waypoint.setPosition(new BlockPos(posX.get(), posY.get(), posZ.get()));
            waypoint.setDimension(dimensions.getModel().getSelected());
            waypoint.setIcon(icons.getValue());
            waypoint.setColor(color.get());
            WaypointGroup group = groupsModel.getSelected();
            if(creating) {
                group.add(waypoint);
            }
            container.dismiss();
        });
        container.addRow(submit.setSize(80, 20)).shouldCenter();

        container.finalise();
    }
}
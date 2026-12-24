package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.compound.ui.element.Button;
import com.tridevmc.compound.ui.element.Grid;
import com.tridevmc.compound.ui.element.TextInput;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.common.LanguageEntries;
import com.tridevmc.davincisvessels.common.entity.VesselAssemblyInteractor;
import com.tridevmc.davincisvessels.common.network.HelmClientAction;
import com.tridevmc.davincisvessels.common.network.message.HelmActionMessage;
import com.tridevmc.davincisvessels.common.network.message.RenameVesselMessage;
import com.tridevmc.davincisvessels.common.tileentity.TileHelm;
import com.tridevmc.movingworld.common.chunk.assembly.AssembleResult.ResultType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Locale;
import java.util.function.Supplier;

public class GuiHelm extends ComposedUIContainer<ContainerHelm> {
    public final TileHelm helm;

    private final Button btnUndo = new Button(false);
    private final Button btnMount = new Button(false);
    private boolean busyCompiling;

    public GuiHelm(ContainerHelm container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.helm = container.helm;
    }

    @Override
    public void containerTick() {
        super.containerTick();
        btnUndo.setEnabled(helm.getPrevAssembleResult() != null && helm.getPrevAssembleResult().getType() != ResultType.RESULT_NONE);
        btnMount.setEnabled(helm.getAssembleResult() != null && helm.getAssembleResult().isOK());
        if (getResultType() != ResultType.RESULT_NONE) {
            busyCompiling = false;
        }
    }

    @Override
    protected void compose(ICompositionScope scope) {
        boolean compact = width < 360;
        TextInput txtVesselName = new TextInput(helm.getInfo().getName()).setMaxLength(127)
                .setTextShadow(false).setTextColor(0xFF202020).setTextColorUneditable(0xFF404040)
                .setBordered(false).setEditable(false);
        txtVesselName.setOnCommit(value -> {
            if (txtVesselName.isEditable() && txtVesselName.isFocused()) {
                rename(txtVesselName);
            }
        });
        VesselPanel.open(scope, frame -> {
            if (!compact) {
                frame.column(1, buttons -> actions(buttons, txtVesselName, false));
            }
            frame.column(0, stack -> {
                stack.panel(report -> {
                    report.label(() -> Component.translatable(LanguageEntries.GUI_STATUS_TITLE));
                    report.body().e(new Grid(2, 8, 3), grid -> {
                        VesselPanel fields = new VesselPanel(grid);
                        fields.label(() -> Component.translatable(LanguageEntries.GUI_STATUS_NAME));
                        grid.e(txtVesselName, field -> field.layout().fixedSize(114, 14));
                        row(fields, LanguageEntries.GUI_STATUS_COMPILERESULT, this::getResultText);
                        row(fields, LanguageEntries.GUI_STATUS_VESSELTYPE, this::getVesselType);
                        row(fields, LanguageEntries.GUI_STATUS_COUNTBLOCK, () -> Component.literal(String.valueOf(getBlockCount())));
                        row(fields, LanguageEntries.GUI_STATUS_COUNTBALLOON, () -> Component.literal(
                                getBalloonCount() + " (" + (int) (getBalloonRatio() * 100F) + "%)"));
                        row(fields, LanguageEntries.GUI_STATUS_COUNTTILE, () -> Component.literal(String.valueOf(
                                helm.getAssembleResult() == null ? 0 : helm.getAssembleResult().getTileEntityCount())));
                        row(fields, LanguageEntries.GUI_STATUS_MASS, () -> Component.literal(String.format(Locale.ROOT, "%.1f ",
                                helm.getAssembleResult() == null ? 0F : helm.getAssembleResult().getMass()))
                                .append(Component.translatable(LanguageEntries.GUI_STATUS_MASSUNIT)));
                    });
                    if (compact) {
                        report.row(1, buttons -> actions(buttons, txtVesselName, true));
                    }
                });
                stack.panel(inventory -> inventory.inventorySlots(getMenu(), 0));
            });
        });
    }

    private void actions(VesselPanel buttons, TextInput txtVesselName, boolean compact) {
        buttons.button(compact ? 88 : 100, new Button(), () -> Component.translatable(txtVesselName.isEditable()
                ? LanguageEntries.GUI_STATUS_DONE : LanguageEntries.GUI_STATUS_RENAME), () -> rename(txtVesselName));
        buttons.button(compact ? 90 : 100, LanguageEntries.GUI_STATUS_COMPILE, () -> {
            new HelmActionMessage(helm, HelmClientAction.ASSEMBLE).sendToServer();
            helm.setAssembleResult(null);
            busyCompiling = true;
        });
        buttons.button(compact ? 37 : 100, btnUndo, () -> Component.translatable(LanguageEntries.GUI_STATUS_UNDO),
                () -> new HelmActionMessage(helm, HelmClientAction.UNDOCOMPILE).sendToServer());
        buttons.button(compact ? 74 : 100, btnMount, () -> Component.translatable(LanguageEntries.GUI_STATUS_MOUNT),
                () -> new HelmActionMessage(helm, HelmClientAction.MOUNT).sendToServer());
    }

    private void rename(TextInput txtVesselName) {
        if (txtVesselName.isEditable()) {
            helm.getInfo().setName(txtVesselName.getValue());
            new RenameVesselMessage(helm, helm.getInfo().getName()).sendToServer();
            txtVesselName.setEditable(false).setBordered(false);
            if (txtVesselName.isFocused()) {
                txtVesselName.getNode().getTree().requestFocus(null);
            }
        } else {
            txtVesselName.setEditable(true).setBordered(true);
            txtVesselName.getNode().getTree().requestFocus(txtVesselName.getNode());
        }
    }

    private void row(VesselPanel fields, String key, Supplier<Component> value) {
        fields.label(() -> Component.translatable(key));
        fields.label(value);
    }

    private ResultType getResultType() {
        return helm.getAssembleResult() == null ? ResultType.RESULT_NONE : helm.getAssembleResult().getType();
    }

    private Component getResultText() {
        ResultType type = getResultType();
        if (type == ResultType.RESULT_NONE && busyCompiling) {
            type = ResultType.RESULT_BUSY_COMPILING;
        }
        return switch (type) {
            case RESULT_NONE -> Component.translatable(LanguageEntries.GUI_STATUS_RESULT_NONE);
            case RESULT_OK -> result(LanguageEntries.GUI_STATUS_RESULT_OKAY, 0x40A000);
            case RESULT_OK_WITH_WARNINGS -> result(LanguageEntries.GUI_STATUS_RESULT_OKAYWARN, 0xFFAA00);
            case RESULT_MISSING_MARKER -> result(LanguageEntries.GUI_STATUS_RESULT_MISSINGMARKER, 0xB00000);
            case RESULT_BLOCK_OVERFLOW -> result(LanguageEntries.GUI_STATUS_RESULT_OVERFLOW, 0xB00000);
            case RESULT_ERROR_OCCURED -> result(LanguageEntries.GUI_STATUS_RESULT_ERROR, 0xB00000);
            case RESULT_BUSY_COMPILING -> Component.translatable(LanguageEntries.GUI_STATUS_RESULT_BUSY);
            case RESULT_INCONSISTENT -> result(LanguageEntries.GUI_STATUS_RESULT_INCONSISTENT, 0xB00000);
        };
    }

    private static Component result(String key, int color) {
        return Component.translatable(key).withColor(color);
    }

    private int getBlockCount() {
        return helm.getAssembleResult() == null ? 0 : helm.getAssembleResult().getBlockCount();
    }

    private int getBalloonCount() {
        return helm.getAssembleResult() != null && helm.getAssembleResult().assemblyInteractor instanceof VesselAssemblyInteractor interactor
                ? interactor.getBalloonCount() : 0;
    }

    private float getBalloonRatio() {
        return getBlockCount() == 0 ? 0F : (float) getBalloonCount() / getBlockCount();
    }

    private Component getVesselType() {
        if (getBlockCount() == 0) {
            return Component.translatable(LanguageEntries.GUI_STATUS_TYPEUNKNOWN);
        }
        return Component.translatable(getBalloonRatio() >= DavincisVesselsMod.CONFIG.flyBalloonRatio
                ? LanguageEntries.GUI_STATUS_TYPEAIRVESSEL : LanguageEntries.GUI_STATUS_TYPEBOAT);
    }
}

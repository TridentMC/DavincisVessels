package com.tridevmc.davincisvessels.common.tileentity;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.client.gui.ContainerHelm;
import com.tridevmc.davincisvessels.common.IElementProvider;
import com.tridevmc.davincisvessels.common.VesselAdvancement;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import com.tridevmc.davincisvessels.common.entity.VesselAssemblyInteractor;
import com.tridevmc.davincisvessels.common.network.message.AssembleResultMessage;
import com.tridevmc.movingworld.common.chunk.MovingWorldAssemblyInteractor;
import com.tridevmc.movingworld.common.chunk.assembly.AssembleResult;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import com.tridevmc.movingworld.common.entity.MovingWorldInfo;
import com.tridevmc.movingworld.common.tile.TileMovingMarkingBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class TileHelm extends TileMovingMarkingBlock implements IElementProvider<ContainerHelm> {

    public boolean submerge;
    private VesselAssemblyInteractor interactor;
    private EntityVessel activeVessel;
    private MovingWorldInfo info;
    private BlockPos chunkPos;

    public TileHelm(BlockPos pos, BlockState state) {
        super(DavincisVesselsMod.CONTENT.tileHelm, pos, state);
        activeVessel = null;
    }

    @Override
    public void assembledMovingWorld(Player player, boolean returnVal) {
        if (player instanceof ServerPlayer pilot) {
            var advancement = getAssembleResult().isOK() ? VesselAdvancement.ASSEMBLE : VesselAdvancement.FAILURE;
            advancement.award(pilot);
        }
        sendAssembleResult(player, false);
        sendAssembleResult(player, true);
    }

    @Override
    public void setParentMovingWorld(EntityMovingWorld movingWorld, BlockPos chunkPos) {
        this.chunkPos = chunkPos;
        activeVessel = (EntityVessel) movingWorld;
    }

    @Override
    public EntityVessel getParentMovingWorld() {
        return activeVessel;
    }

    @Override
    public void setParentMovingWorld(EntityMovingWorld entityMovingWorld) {
        setParentMovingWorld(entityMovingWorld, BlockPos.ZERO);
    }

    @Override
    public BlockPos getChunkPos() {
        return chunkPos;
    }

    @Override
    public void setChunkPos(BlockPos chunkPos) {
        this.chunkPos = chunkPos;
    }

    @Override
    public void tick(MobileChunk mobileChunk) {
        // No implementation
    }

    @Override
    public MovingWorldAssemblyInteractor getInteractor() {
        if (interactor == null) {
            interactor = new VesselAssemblyInteractor();
        }
        return interactor;
    }

    @Override
    public void setInteractor(MovingWorldAssemblyInteractor interactor) {
        this.interactor = (VesselAssemblyInteractor) interactor;
    }

    @Override
    public MovingWorldInfo getInfo() {
        if (this.info == null)
            this.info = new MovingWorldInfo();
        return info;
    }

    @Override
    public void setInfo(MovingWorldInfo info) {
        this.info = info;
    }

    @Override
    public int getMaxBlocks() {
        return DavincisVesselsMod.CONFIG.maxVesselChunkBlocks;
    }

    @Override
    public EntityMovingWorld getMovingWorld(Level worldObj) {
        return new EntityVessel(worldObj);
    }

    @Override
    public void mountedMovingWorld(Player player, EntityMovingWorld movingWorld, MountStage stage) {
        if (stage == MountStage.PREMSG) {
            sendAssembleResult(player, false);
        }
    }

    @Override
    public void undoCompilation(Player player) {
        super.undoCompilation(player);
        sendAssembleResult(player, false);
        sendAssembleResult(player, true);
    }

    @Override
    public MovingWorldAssemblyInteractor getNewAssemblyInteractor() {
        return new VesselAssemblyInteractor();
    }

    public void sendAssembleResult(Player player, boolean sendPrev) {
        if (!level.isClientSide()) {
            AssembleResult res;
            if (sendPrev) {
                res = getPrevAssembleResult();
            } else {
                res = getAssembleResult();
            }

            if (res == null) {
                res = new AssembleResult(AssembleResult.ResultType.RESULT_NONE, null);
                res.assemblyInteractor = this.getNewAssemblyInteractor();
            }

            new AssembleResultMessage(this, res, sendPrev).sendToAllTracking(this);
        }
    }

    @Override
    public CompoundTag write(CompoundTag tag) {
        tag = super.write(tag);
        tag.putBoolean("submergeVesselOnAssemble", submerge);
        return tag;
    }

    @Override
    public void read(CompoundTag tag) {
        super.read(tag);
        submerge = tag.getBooleanOr("submergeVesselOnAssemble", false);
    }

    @Override
    public AbstractContainerMenu createMenu(int window, Inventory playerInventory, Player player) {
        return new ContainerHelm(window, this, player);
    }
}

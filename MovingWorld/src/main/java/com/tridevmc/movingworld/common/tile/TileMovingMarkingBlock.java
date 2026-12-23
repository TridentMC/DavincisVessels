package com.tridevmc.movingworld.common.tile;

import com.mojang.serialization.MapCodec;
import com.tridevmc.movingworld.api.IMovingTile;
import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.chunk.MovingWorldAssemblyInteractor;
import com.tridevmc.movingworld.common.chunk.assembly.AssembleResult;
import com.tridevmc.movingworld.common.chunk.assembly.ChunkAssembler;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import com.tridevmc.movingworld.common.entity.MovingWorldInfo;
import com.tridevmc.movingworld.common.util.LocatedBlockList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.UUID;
import javax.annotation.Nonnull;

public abstract class TileMovingMarkingBlock extends BlockEntity implements IMovingTile {

    public LocatedBlockList removedFluidBlocks; // A list of fluid blocks that were destroyed last disassemble, used to fill back in when we reassemble.
    private AssembleResult assembleResult, prevResult;

    public TileMovingMarkingBlock(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.setParentMovingWorld(null);
        this.assembleResult = this.prevResult = null;
    }

    @Nonnull
    public abstract MovingWorldAssemblyInteractor getInteractor();

    public abstract void setInteractor(@Nonnull MovingWorldAssemblyInteractor interactor);

    @Nonnull
    public abstract MovingWorldInfo getInfo();

    public abstract void setInfo(@Nonnull MovingWorldInfo info);

    public abstract int getMaxBlocks();

    public AssembleResult getPrevAssembleResult() {
        return this.prevResult;
    }

    public void setPrevAssembleResult(AssembleResult result) {
        this.prevResult = result;
    }

    public AssembleResult getAssembleResult() {
        return this.assembleResult;
    }

    public void setAssembleResult(AssembleResult assembleResult) {
        this.assembleResult = assembleResult;
    }

    /**
     * For getting a new INSTANCE of your movingWorld type to create.
     */
    public abstract EntityMovingWorld getMovingWorld(Level worldObj);

    public boolean assembleMovingWorld(Player player) {
        boolean returnVal = false;

        if (!this.level.isClientSide()) {
            this.prevResult = this.assembleResult;
            ChunkAssembler assembler = new ChunkAssembler(this.level, this.worldPosition, this.getMaxBlocks());
            MovingWorldAssemblyInteractor interactor = this.getNewAssemblyInteractor();
            this.assembleResult = assembler.doAssemble(interactor);

            this.assembledMovingWorld(player, returnVal);
            this.setInteractor(interactor);

            Component c;
            switch (this.assembleResult.getType()) {
                case RESULT_OK:
                    c = Component.literal("Assembled " + this.getInfo().getName() + "!");
                    player.sendOverlayMessage(c);
                    break;
                case RESULT_OK_WITH_WARNINGS:
                    returnVal = true;
                case RESULT_BLOCK_OVERFLOW:
                    c = Component.literal(
                            "Cannot create moving world with more than " + this.getMaxBlocks() + " blocks");
                    player.sendOverlayMessage(c);
                    break;
                case RESULT_MISSING_MARKER:
                    c = Component.literal("Cannot create moving world with no moving world marker");
                    player.sendOverlayMessage(c);
                    break;
                case RESULT_ERROR_OCCURED:
                    c = Component.literal("An error occurred while assembling moving world. See console log for details.");
                    player.sendOverlayMessage(c);
                    break;
                case RESULT_NONE:
                    c = Component.literal("Nothing was assembled");
                    player.sendOverlayMessage(c);
                    break;
                default:
            }
        }
        return returnVal;
    }

    public void assembledMovingWorld(Player player, boolean returnVal) {
        //No Implementation.
    }

    public boolean mountMovingWorld(Player player, EntityMovingWorld movingWorld) {
        if (!this.level.isClientSide()) {
            if (this.assembleResult != null && this.assembleResult.isOK()) {
                this.assembleResult.checkConsistent(this.level);
                this.mountedMovingWorld(player, movingWorld, MountStage.PREMSG);
                if (this.assembleResult.getType() == AssembleResult.ResultType.RESULT_INCONSISTENT) {
                    return false;
                }
                if (this.assembleResult.getType() == AssembleResult.ResultType.RESULT_OK_WITH_WARNINGS) {
                    Component c = Component.literal("Moving world contains changes");
                    player.sendOverlayMessage(c);
                }

                this.mountedMovingWorld(player, movingWorld, MountStage.PRERIDE);

                AssembleResult result = this.assembleResult;
                this.assembleResult = this.prevResult = null; // The result shouldn't be saved aboard the moving world.
                EntityMovingWorld entity = result.getEntity(this.level, movingWorld);
                if (entity != null) {
                    entity.setInfo(this.getInfo());
                    if (this.level.addFreshEntity(entity)) {
                        player.startRiding(entity);
                        return true;
                    }
                }
                this.assembleResult = result;
                this.mountedMovingWorld(player, entity, MountStage.POSTRIDE);
            }
        }
        return false;
    }

    public void undoCompilation(Player player) {
        this.assembleResult = this.prevResult;
        this.prevResult = null;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag compound = super.getUpdateTag(registries);
        this.writeNBTForSending(compound);
        return compound;
    }

    public abstract MovingWorldAssemblyInteractor getNewAssemblyInteractor();

    /**
     * Called during/after mountMovingWorld();
     *
     * @param stage can be 1, 2, or 3 this represents the stage of the method we're at. more information can be viewed
     *              at the github repo to see when your code will be executed. http://github.com/elytra/MovingWorld
     */
    public void mountedMovingWorld(Player player, EntityMovingWorld movingWorld, MountStage stage) {
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.read(input.read(MapCodec.assumeMapUnsafe(CompoundTag.CODEC)).orElseGet(CompoundTag::new));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store(MapCodec.assumeMapUnsafe(CompoundTag.CODEC), this.write(new CompoundTag()));
    }

    public void read(CompoundTag tag) {
        this.getInfo().setName(tag.getStringOr("name", ""));
        if (tag.contains("owner")) {
            this.getInfo().setOwner(UUID.fromString(tag.getStringOr("owner", "")));
        }
        if (tag.contains("movingWorld") && this.level != null) {
            int id = tag.getIntOr("movingWorld", 0);
            Entity entity = this.level.getEntity(id);
            if (entity instanceof EntityMovingWorld) {
                this.setParentMovingWorld((EntityMovingWorld) entity);
            }
        }
        if (tag.contains("res")) {
            this.assembleResult = new AssembleResult(tag.getCompoundOrEmpty("res"), this.level);
            this.assembleResult.assemblyInteractor = this.getNewAssemblyInteractor().fromNBT(tag.getCompoundOrEmpty("res"), this.level);
        }
        if (tag.contains("removedFluidCompounds")) {
            this.removedFluidBlocks = new LocatedBlockList();
            CompoundTag removedFluidCompound = tag.getCompoundOrEmpty("removedFluidCompounds");
            int tagIndex = 0;

            while (removedFluidCompound.contains("block#" + tagIndex)) {
                CompoundTag lbTag = removedFluidCompound.getCompoundOrEmpty("block#" + tagIndex);
                LocatedBlock locatedBlock = new LocatedBlock(lbTag, this.level);

                this.removedFluidBlocks.add(locatedBlock);
                tagIndex++;
            }
        }
    }

    public CompoundTag write(CompoundTag tag) {
        tag.putString("name", this.getInfo().getName());
        if (this.getInfo().getOwner() != null) {
            tag.putString("owner", this.getInfo().getOwner().toString());
        }

        tag.putString("name", this.getInfo().getName());
        if (this.getParentMovingWorld() != null && !this.getParentMovingWorld().isRemoved()) {
            tag.putInt("movingWorld", this.getParentMovingWorld().getId());
        }
        if (this.assembleResult != null) {
            CompoundTag comp = new CompoundTag();
            this.assembleResult.writeNBTFully(comp);
            this.assembleResult.assemblyInteractor.writeNBTFully(comp);
            tag.put("res", comp);
            // Where the hell did this go in the transition to MovingWorld? Lost to the ether I suppose.
        }
        if (this.removedFluidBlocks != null && !this.removedFluidBlocks.isEmpty()) {
            CompoundTag removedFluidCompound = new CompoundTag();
            for (int i = 0; i < this.removedFluidBlocks.size(); i++) {
                LocatedBlock locatedBlock = this.removedFluidBlocks.get(i);
                CompoundTag lbTag = new CompoundTag();
                locatedBlock.writeToNBT(lbTag);

                removedFluidCompound.put("block#" + i, lbTag);
            }
            tag.put("removedFluidCompounds", removedFluidCompound);
        }

        return tag;
    }

    public void writeNBTForSending(CompoundTag tag) {
        tag.putString("name", this.getInfo().getName());

        if (this.getParentMovingWorld() != null && !this.getParentMovingWorld().isRemoved()) {
            tag.putInt("movingWorld", this.getParentMovingWorld().getId());
        }

        if (this.assembleResult != null) {
            CompoundTag comp = new CompoundTag();
            this.assembleResult.writeNBTMetadata(comp);
            this.assembleResult.assemblyInteractor.writeNBTMetadata(comp);
            tag.put("res", comp);
        }
    }

    public enum MountStage {
        PREMSG, PRERIDE, POSTRIDE
    }

}

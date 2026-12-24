package com.tridevmc.davincisvessels.common.tileentity;

import com.tridevmc.davincisvessels.common.LanguageEntries;
import com.tridevmc.davincisvessels.common.util.NBTTagUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class AnchorInstance {
    /**
     * A unique identifier for this anchor, essentially a verification check for dimensions.
     */
    private UUID identifier;
    private InstanceType type;
    private boolean changed;
    /**
     * The anchors related to our INSTANCE, stores their position in world as well as their
     * UUID, used for checking if we're in range as well as notifying an anchor if one is
     * removed from the world.
     **/
    private Map<UUID, BlockLocation> relatedAnchors;

    public AnchorInstance() {
        this.identifier = UUID.randomUUID();
        this.type = InstanceType.LAND;
        this.relatedAnchors = new HashMap<>();
        changed = false;
    }

    public static boolean isOnItem(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().contains("INSTANCE");
    }

    public static AnchorInstance fromItem(ItemStack stack) {
        AnchorInstance instance = new AnchorInstance();
        instance.deserializeNBT(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompoundOrEmpty("INSTANCE"));
        return instance;
    }

    public void writeToItem(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put("INSTANCE", this.serializeNBT()));
    }

    public boolean hasChanged() {
        return changed;
    }

    public void setChanged(boolean changed) {
        this.changed = changed;
    }

    public UUID getIdentifier() {
        return identifier;
    }

    public void setIdentifier(UUID identifier) {
        this.identifier = identifier;
        changed = true;
    }

    public InstanceType getType() {
        return type;
    }

    public void setType(InstanceType type) {
        this.type = type;
        changed = true;
    }

    public Map<UUID, BlockLocation> getRelatedAnchors() {
        return relatedAnchors;
    }

    public void setRelatedAnchors(Map<UUID, BlockLocation> relatedAnchors) {
        this.relatedAnchors = relatedAnchors;
        changed = true;

    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AnchorInstance that = (AnchorInstance) o;
        return Objects.equals(getIdentifier(), that.getIdentifier()) &&
                getType() == that.getType() &&
                Objects.equals(getRelatedAnchors(), that.getRelatedAnchors());
    }

    @Override
    public int hashCode() {
        return Objects.hash(identifier, type, relatedAnchors);
    }

    public void addRelation(UUID identifier, BlockLocation location) {
        relatedAnchors.put(identifier, location);
        changed = true;

    }

    @Override
    public String toString() {
        return "AnchorInstance{" +
                "identifier=" + identifier +
                ", type=" + type +
                ", relatedAnchors=" + relatedAnchors +
                '}';
    }

    public void clearRelations() {
        relatedAnchors.clear();
        changed = true;

    }

    public void removeRelation(UUID identifier) {
        relatedAnchors.remove(identifier);
        changed = true;

    }

    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();

        tag.putBoolean("INSTANCE", true);
        tag.putBoolean("type", type == InstanceType.VESSEL);
        tag.store("identifier", UUIDUtil.CODEC, identifier);

        if (!relatedAnchors.isEmpty()) {
            ListTag relatedAnchorsTagList = new ListTag();

            for (Map.Entry<UUID, BlockLocation> e : relatedAnchors.entrySet()) {
                CompoundTag entry = new CompoundTag();
                entry.store("identifier", UUIDUtil.CODEC, e.getKey());
                entry.store("dim", Level.RESOURCE_KEY_CODEC, e.getValue().getDim());
                NBTTagUtils.writeVec3iToNBT(entry, "related", e.getValue().getPos());
                relatedAnchorsTagList.add(entry);
            }

            tag.put("relatedAnchorsTagList", relatedAnchorsTagList);
        }

        return tag;
    }

    public void deserializeNBT(CompoundTag tag) {
        if (!tag.contains("INSTANCE"))
            throw new IllegalArgumentException("NBT provided for deserialization is not valid for an anchor point! " + tag);

        this.type = tag.getBooleanOr("type", false) ? InstanceType.VESSEL : InstanceType.LAND;
        this.identifier = tag.read("identifier", UUIDUtil.CODEC).orElseGet(UUID::randomUUID);

        for (CompoundTag entryCompound : tag.getListOrEmpty("relatedAnchorsTagList").compoundStream().toList()) {
            BlockPos entryPos = NBTTagUtils.readVec3iFromNBT(entryCompound, "related");
            entryCompound.read("identifier", UUIDUtil.CODEC).ifPresent(entryIdentifier ->
                    entryCompound.read("dim", Level.RESOURCE_KEY_CODEC).ifPresent(entryDim ->
                            relatedAnchors.put(entryIdentifier, new BlockLocation(entryPos, entryDim))));
        }
    }


    public enum InstanceType {
        VESSEL, LAND;

        public MutableComponent getDisplayName() {
            return Component.translatable(this == VESSEL ? LanguageEntries.GUI_ANCHOR_MODE_VESSEL : LanguageEntries.GUI_ANCHOR_MODE_WORLD);
        }

        public InstanceType opposite() {
            return this == LAND ? VESSEL : LAND;
        }
    }
}

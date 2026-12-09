package com.syaru.advancedassemblycomputing.item;

import com.syaru.advancedassemblycomputing.config.AACConfig;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

public final class GlintBlockItem extends BlockItem {
    public enum Role {
        CONTROLLER,
        PARALLEL_CORE,
        WORKER
    }

    private final Role role;

    public GlintBlockItem(Block block, Properties properties, Role role) {
        super(block, properties);
        this.role = role;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            @Nullable Level level,
            List<Component> tooltip,
            TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);

        // 並列コアは実際の Common Config 値を表示し、固定値との表示ずれを避ける。
        if (role == Role.PARALLEL_CORE) {
            tooltip.add(Component.translatable(
                            "tooltip.advanced_assembly_computing.crafter_parallel",
                            AACConfig.crafterParallel(),
                            AACConfig.overclockedCrafterParallel())
                    .withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(Component.translatable(
                        "tooltip.advanced_assembly_computing." + role.name().toLowerCase(Locale.ROOT))
                .withStyle(ChatFormatting.GRAY));
    }
}

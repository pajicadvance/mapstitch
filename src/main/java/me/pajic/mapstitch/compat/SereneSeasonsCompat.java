package me.pajic.mapstitch.compat;

import me.pajic.mapstitch.detail.BlockAppearance;
import net.minecraft.client.Minecraft;
import sereneseasons.api.season.ISeasonState;
import sereneseasons.api.season.SeasonHelper;

public class SereneSeasonsCompat {

    private static int lastSeason = -1;

    public static void tick(Minecraft mc) {
        int season = -1;
        if (mc.level != null) {
            ISeasonState state = SeasonHelper.getSeasonState(mc.level);
            season = state.getSubSeason().ordinal() << 8 | state.getTropicalSeason().ordinal();
        }
        if (season == lastSeason) return;
        lastSeason = season;
        BlockAppearance.invalidateTints();
    }
}

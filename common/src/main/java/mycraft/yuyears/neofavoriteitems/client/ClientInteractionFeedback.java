package mycraft.yuyears.neofavoriteitems.client;

import mycraft.yuyears.neofavoriteitems.ConfigManager;
import mycraft.yuyears.neofavoriteitems.FavoritesManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

public final class ClientInteractionFeedback {
    private static long lastDenial;

    private ClientInteractionFeedback() {}

    public static void toggled(int index) {
        var player = Minecraft.getMinecraft().player;
        if (player == null || !ConfigManager.getInstance().getConfig().feedback.showVisualFeedback) return;
        boolean locked = FavoritesManager.getInstance().isSlotFavorite(index);
        var message = new TextComponentTranslation(locked
            ? "text.neo_favorite_items.slot_marked" : "text.neo_favorite_items.slot_unmarked");
        message.getStyle().setColor(locked ? TextFormatting.GOLD : TextFormatting.GRAY);
        player.sendStatusMessage(message, true);
    }

    public static void playDeniedSound() {
        var feedback = ConfigManager.getInstance().getConfig().feedback;
        long now = Minecraft.getSystemTime();
        if (!feedback.playSoundFeedback || now - lastDenial < 80) return;
        lastDenial = now;
        play(soundId(feedback.feedbackSound), feedback.feedbackPitch, feedback.feedbackVolume);
    }

    static ResourceLocation soundId(String name) {
        if (name == null || name.isBlank()) return null;
        try {
            ResourceLocation id = new ResourceLocation(name.trim());
            return ForgeRegistries.SOUND_EVENTS.containsKey(id) ? id : null;
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    static ISound play(ResourceLocation id, float pitch, float volume) {
        if (id == null) return null;
        SoundEvent event = ForgeRegistries.SOUND_EVENTS.getValue(id);
        if (event == null) return null;
        ISound sound = PositionedSoundRecord.getRecord(event, Math.clamp(pitch, 0f, 2f), Math.clamp(volume, 0f, 1f));
        Minecraft.getMinecraft().getSoundHandler().playSound(sound);
        return sound;
    }
}

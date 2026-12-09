package me.pajic.mapstitch.mixin.client;

//? >26.3 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.pajic.mapstitch.keybind.AtlasBundleMouseActions;
import net.minecraft.client.gui.BundleMouseActions;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SlotWidget.class)
public abstract class SlotWidgetMixin {

	@ModifyExpressionValue(
			method = "<init>",
			at = @At(
					value = "NEW",
					target = "net/minecraft/client/gui/BundleMouseActions"
			)
	)
	private BundleMouseActions addAtlasMouseAction(BundleMouseActions original) {
		return new AtlasBundleMouseActions(original);
	}
}
//?}

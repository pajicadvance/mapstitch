package me.pajic.mapstitch.keybind;

//? >26.3 {
import me.pajic.mapstitch.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.BundleMouseActions;
import net.minecraft.client.gui.ItemSlotMouseAction;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public class AtlasBundleMouseActions extends BundleMouseActions {

	private final ItemSlotMouseAction atlas = new AtlasMouseActions();
	private final BundleMouseActions delegate;

	public AtlasBundleMouseActions(BundleMouseActions delegate) {
		super(Minecraft.getInstance());
		this.delegate = delegate;
	}

	@Override
	public boolean matches(@NotNull Slot slot) {
		return atlas.matches(slot) || delegate.matches(slot);
	}

	@Override
	public boolean onMouseScrolled(double scrollX, double scrollY, int slotIndex, @NotNull ItemStack itemStack) {
		if (itemStack.is(ModItems.ATLAS)) return atlas.onMouseScrolled(scrollX, scrollY, slotIndex, itemStack);
		return delegate.onMouseScrolled(scrollX, scrollY, slotIndex, itemStack);
	}

	@Override
	public void onStopHovering(@NotNull Slot hoveredSlot) {
		if (atlas.matches(hoveredSlot)) atlas.onStopHovering(hoveredSlot);
		else delegate.onStopHovering(hoveredSlot);
	}

	@Override
	public void onSlotClicked(@NotNull Slot slot, @NotNull ContainerInput containerInput) {
		if (atlas.matches(slot)) atlas.onSlotClicked(slot, containerInput);
		else delegate.onSlotClicked(slot, containerInput);
	}

	@Override
	public void unselectedBundleItem(@NotNull ItemStack bundle, int slotIndex) {
		delegate.unselectedBundleItem(bundle, slotIndex);
	}
}
//?}

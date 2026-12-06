package dev.deathcam;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Shows what a container held when you last opened it. In Second Chance, clicking a stack takes it (local only). */
public final class ContainerPeekScreen extends Screen {
	private final ContainerMemory.Seen seen;
	private int left, top, panelBottom;
	private final int cols = 9;

	public ContainerPeekScreen(ContainerMemory.Seen seen) {
		super(Component.literal(seen.title));
		this.seen = seen;
	}

	@Override
	protected void init() {
		int rows = Math.max(1, (seen.items.length + cols - 1) / cols);
		left = this.width / 2 - cols * 9;
		top = Math.max(4, this.height / 2 - (rows * 18 + 60) / 2);
		panelBottom = top + 22 + rows * 18 + 28;
		this.addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
				.bounds(this.width / 2 - 50, panelBottom + 6, 100, 20).build());
	}

	private int slotX(int i) { return left + (i % cols) * 18; }
	private int slotY(int i) { return top + 18 + (i / cols) * 18; }

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		g.fill(left - 8, top - 6, left + cols * 18 + 8, panelBottom, 0xC0101018);
		g.text(this.font, seen.title, left, top + 2, 0xFFA8C0FF, true);

		ItemStack hovered = ItemStack.EMPTY;
		for (int i = 0; i < seen.items.length; i++) {
			int x = slotX(i), y = slotY(i);
			boolean over = mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18;
			ItemStack st = seen.items[i];
			g.fill(x, y, x + 18, y + 18, over ? 0xFF7A8AD0 : 0xFF3A4570);
			g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF141824);
			if (st != null && !st.isEmpty()) {
				g.item(st, x + 1, y + 1);
				g.itemDecorations(this.font, st, x + 1, y + 1);
				if (over) hovered = st;
			}
		}
		String footer = !hovered.isEmpty()
				? hovered.getHoverName().getString() + (hovered.getCount() > 1 ? " x" + hovered.getCount() : "")
				: (canTake() ? "Last seen contents - click a stack to take it (only on your screen)"
				              : "Last seen contents (read only)");
		g.text(this.font, footer, left, panelBottom - 14, 0xFFFFFFFF, true);
	}

	private static boolean canTake() { return DeathCam.canReceiveItems(); }

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0 && canTake()) {
			double mx = event.x(), my = event.y();
			for (int i = 0; i < seen.items.length; i++) {
				if (mx >= slotX(i) && mx < slotX(i) + 18 && my >= slotY(i) && my < slotY(i) + 18) {
					ItemStack st = seen.items[i];
					if (st != null && !st.isEmpty()) DeathCam.giveLocal(st); // what does not fit stays in the chest
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean shouldCloseOnEsc() { return true; }

	@Override
	public void onClose() { Minecraft.getInstance().gui.setScreen(null); }
}

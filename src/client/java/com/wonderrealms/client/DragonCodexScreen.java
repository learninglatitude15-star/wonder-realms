package com.wonderrealms.client;

import com.wonderrealms.WonderRealms;
import com.wonderrealms.dragon.DragonCodex;
import com.wonderrealms.dragon.DragonElement;
import com.wonderrealms.dragon.Dragons;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * The Dragon Codex, open: a two-page spread. The contents show every kind as its egg (a "?" until one has been seen);
 * click one to read its page: a portrait, where it lives and what it eats on the left, its breath, gift to its rider and
 * power on the right. Unmet kinds show a silhouette and only where to look. What has been seen, tamed and ridden comes
 * from the codex itself, which the server fills in (see {@link DragonCodex}).
 */
public class DragonCodexScreen extends Screen {
	private static final Identifier SPREAD = WonderRealms.id("textures/gui/dragon_codex.png");
	/** The spread, drawn one to one. */
	private static final int W = 296, H = 196;
	/** Each page's text area: from these x offsets, this wide. */
	private static final int LEFT_PAGE = 18, RIGHT_PAGE = 156, PAGE_WIDTH = 122, TOP = 14;
	/** The portraits are drawn at this size, from textures twice as big. */
	private static final int PORTRAIT_W = 122, PORTRAIT_H = 60;
	/** The contents' grid of eggs. */
	private static final int CELL = 20, COLUMNS = 6, LEFT_ROWS = 7;
	private static final int INK = 0xFF3A2A1A, HEADING = 0xFF7A2E1A, FAINT = 0xFF8A7A66, DONE = 0xFF2E7A2A, SLOT = 0x33000000;

	private final InteractionHand hand;
	/** The kind whose page is open, or null for the contents. */
	private DragonElement entry;
	private int left, top;
	private PageButton back, forward;
	private Button contents;

	public DragonCodexScreen(InteractionHand hand) {
		super(Component.translatable("item.wonderrealms.dragon_codex"));
		this.hand = hand;
	}

	@Override
	protected void init() {
		this.left = (this.width - W) / 2;
		this.top = Math.max(2, (this.height - H - 26) / 2);
		this.back = this.addRenderableWidget(new PageButton(this.left + 20, this.top + H - 22, false, button -> this.turn(-1), true));
		this.forward = this.addRenderableWidget(new PageButton(this.left + W - 20 - 23, this.top + H - 22, true, button -> this.turn(1), true));
		this.contents = this.addRenderableWidget(Button.builder(Component.translatable("codex.wonderrealms.contents"), button -> this.open(null))
			.bounds(this.width / 2 - 102, this.top + H + 4, 100, 20).build());
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
			.bounds(this.width / 2 + 2, this.top + H + 4, 100, 20).build());
		this.updateButtons();
	}

	private void open(DragonElement kind) {
		this.entry = kind;
		this.updateButtons();
	}

	private void turn(int by) {
		DragonElement[] kinds = DragonElement.values();
		this.open(kinds[Math.floorMod(this.entry.ordinal() + by, kinds.length)]);
	}

	private void updateButtons() {
		boolean reading = this.entry != null;
		this.back.visible = reading;
		this.forward.visible = reading;
		this.contents.active = reading;
	}

	private DragonCodex.Pages pages() {
		ItemStack stack = this.minecraft.player == null ? ItemStack.EMPTY : this.minecraft.player.getItemInHand(this.hand);
		return stack.getOrDefault(DragonCodex.PAGES, DragonCodex.Pages.EMPTY);
	}

	@Override
	public boolean isInGameUi() {
		return true;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		graphics.blit(RenderPipelines.GUI_TEXTURED, SPREAD, this.left, this.top, 0F, 0F, W, H, W, H);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		DragonCodex.Pages pages = this.pages();
		if (this.entry == null) {
			this.drawContents(graphics, pages, mouseX, mouseY);
		} else {
			this.drawEntry(graphics, pages, this.entry);
		}
	}

	// ---- The contents ---------------------------------------------------------------------------------------

	/** Where each kind's egg sits in the contents: x, y on screen. */
	private int[] cell(DragonElement kind) {
		int i = kind.ordinal();
		int firstHybrid = DragonElement.HYBRIDS[0].ordinal();
		int x, y;
		if (i < COLUMNS * LEFT_ROWS) {
			x = this.left + LEFT_PAGE + 2 + (i % COLUMNS) * CELL;
			y = this.top + TOP + 26 + (i / COLUMNS) * CELL;
		} else if (i < firstHybrid) {
			int j = i - COLUMNS * LEFT_ROWS;
			x = this.left + RIGHT_PAGE + 2 + (j % COLUMNS) * CELL;
			y = this.top + TOP + (j / COLUMNS) * CELL;
		} else {
			int j = i - firstHybrid;
			int naturalRows = (firstHybrid - COLUMNS * LEFT_ROWS + COLUMNS - 1) / COLUMNS;
			x = this.left + RIGHT_PAGE + 2 + (j % COLUMNS) * CELL;
			y = this.top + TOP + naturalRows * CELL + 14 + (j / COLUMNS) * CELL;
		}
		return new int[] {x, y};
	}

	private void drawContents(GuiGraphicsExtractor graphics, DragonCodex.Pages pages, int mouseX, int mouseY) {
		int lx = this.left + LEFT_PAGE, rx = this.left + RIGHT_PAGE;
		this.centered(graphics, Component.translatable("codex.wonderrealms.title"), lx, this.top + TOP, HEADING);
		int seen = 0;
		for (DragonElement kind : DragonElement.values()) {
			seen += pages.hasSeen(kind) ? 1 : 0;
		}
		this.centered(graphics, Component.translatable("codex.wonderrealms.found", seen, DragonElement.values().length), lx, this.top + TOP + 11, FAINT);

		int firstHybrid = DragonElement.HYBRIDS[0].ordinal();
		int naturalRows = (firstHybrid - COLUMNS * LEFT_ROWS + COLUMNS - 1) / COLUMNS;
		graphics.text(this.font, Component.translatable("codex.wonderrealms.hybrids"), rx + 2, this.top + TOP + naturalRows * CELL + 3, HEADING, false);

		DragonElement hovered = null;
		for (DragonElement kind : DragonElement.values()) {
			int[] at = this.cell(kind);
			graphics.fill(at[0], at[1], at[0] + 18, at[1] + 18, SLOT);
			if (pages.hasSeen(kind)) {
				graphics.item(Dragons.eggOf(kind), at[0] + 1, at[1] + 1);
				if (pages.hasTamed(kind)) {
					graphics.fill(at[0] + 14, at[1] + 1, at[0] + 17, at[1] + 4, DONE); // a little green mark: tamed
				}
			} else {
				graphics.centeredText(this.font, Component.literal("?"), at[0] + 9, at[1] + 5, FAINT);
			}
			if (mouseX >= at[0] && mouseX < at[0] + 18 && mouseY >= at[1] && mouseY < at[1] + 18) {
				hovered = kind;
				graphics.outline(at[0], at[1], 18, 18, HEADING);
			}
		}
		int hintY = this.cell(DragonElement.HYBRIDS[DragonElement.HYBRIDS.length - 1])[1] + CELL + 6;
		this.wrapped(graphics, Component.translatable("codex.wonderrealms.breeding"), rx, hintY, FAINT);
		if (hovered != null) {
			graphics.setTooltipForNextFrame(this.font, pages.hasSeen(hovered) ? this.name(hovered) : Component.translatable("codex.wonderrealms.unknown"),
				mouseX, mouseY);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		if (this.entry == null) {
			for (DragonElement kind : DragonElement.values()) {
				int[] at = this.cell(kind);
				if (event.x() >= at[0] && event.x() < at[0] + 18 && event.y() >= at[1] && event.y() < at[1] + 18) {
					this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1F));
					this.open(kind);
					return true;
				}
			}
		}
		return false;
	}

	// ---- A kind's page --------------------------------------------------------------------------------------

	private void drawEntry(GuiGraphicsExtractor graphics, DragonCodex.Pages pages, DragonElement kind) {
		boolean known = pages.hasSeen(kind);
		int lx = this.left + LEFT_PAGE, rx = this.left + RIGHT_PAGE;
		Identifier portrait = WonderRealms.id("textures/gui/codex/" + kind.id + ".png");
		graphics.blit(RenderPipelines.GUI_TEXTURED, portrait, lx, this.top + TOP, 0F, 0F, PORTRAIT_W, PORTRAIT_H, PORTRAIT_W * 2, PORTRAIT_H * 2,
			PORTRAIT_W * 2, PORTRAIT_H * 2, known ? 0xFFFFFFFF : 0xFF000000);
		int y = this.top + TOP + PORTRAIT_H + 4;
		this.centered(graphics, known ? this.name(kind) : Component.translatable("codex.wonderrealms.unknown"), lx, y, HEADING);
		y += 11;
		// Seen, tamed, ridden: green once done.
		Component[] marks = {Component.translatable("codex.wonderrealms.seen"), Component.translatable("codex.wonderrealms.tamed"),
			Component.translatable("codex.wonderrealms.ridden")};
		boolean[] done = {known, pages.hasTamed(kind), pages.hasRidden(kind)};
		int total = 0;
		for (Component mark : marks) {
			total += this.font.width(mark);
		}
		int x = lx + (PAGE_WIDTH - total - 2 * 8) / 2;
		for (int i = 0; i < marks.length; i++) {
			graphics.text(this.font, marks[i], x, y, done[i] ? DONE : FAINT, false);
			x += this.font.width(marks[i]) + 8;
		}
		y += 14;
		y = this.section(graphics, "lives", kind, lx, y);
		if (!known) {
			this.wrapped(graphics, Component.translatable("codex.wonderrealms.not_found"), rx, this.top + TOP, FAINT);
			return;
		}
		int ry = this.top + TOP;
		ry = this.section(graphics, "eats", kind, rx, ry);
		ry = this.section(graphics, "breath", kind, rx, ry);
		ry = this.section(graphics, "gift", kind, rx, ry);
		this.section(graphics, "power", kind, rx, ry);
	}

	/** A heading and its text; returns where the next one goes. */
	private int section(GuiGraphicsExtractor graphics, String part, DragonElement kind, int x, int y) {
		graphics.text(this.font, Component.translatable("codex.wonderrealms." + part), x, y, HEADING, false);
		String key = "codex.wonderrealms." + kind.id + "." + switch (part) {
			case "lives" -> kind == DragonElement.ENDER && !this.pages().hasSeen(kind) ? "secret" : "home"; // a secret until it's found
			case "eats" -> "food";
			default -> part;
		};
		return this.wrapped(graphics, Component.translatable(key), x, y + 10, INK) + 5;
	}

	/** Text wrapped to the page's width; returns the y below it. */
	private int wrapped(GuiGraphicsExtractor graphics, Component text, int x, int y, int color) {
		List<FormattedCharSequence> lines = this.font.split(text, PAGE_WIDTH);
		for (FormattedCharSequence line : lines) {
			graphics.text(this.font, line, x, y, color, false);
			y += 9;
		}
		return y;
	}

	private void centered(GuiGraphicsExtractor graphics, Component text, int pageX, int y, int color) {
		graphics.text(this.font, text, pageX + (PAGE_WIDTH - this.font.width(text)) / 2, y, color, false);
	}

	private Component name(DragonElement kind) {
		return Dragons.TYPES.get(kind).getDescription();
	}
}

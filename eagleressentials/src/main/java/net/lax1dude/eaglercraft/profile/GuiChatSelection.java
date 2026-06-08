package net.lax1dude.eaglercraft.profile;

import net.lax1dude.eaglercraft.backend.BackendHttpClient;
import net.lax1dude.eaglercraft.backend.BackendAuthSession;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.text.TextFormatting;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.io.IOException;

public class GuiChatSelection extends GuiScreen {

	private final GuiScreen parent;
	private List<String> friends = new ArrayList<>();
	private String selectedFriend = null;

	public GuiChatSelection(GuiScreen parent) {
		this.parent = parent;
	}

	public void initGui() {
		this.buttonList.clear();
		this.buttonList.add(new GuiButton(0, this.width - 100, 10, 90, 20, "Back"));
		this.buttonList.add(new GuiButton(1, this.width - 100, 35, 90, 20, "Open Chat"));

		loadFriends();
	}

	private void loadFriends() {
		JSONObject result = BackendHttpClient.getFriendInfo();
		if (result != null) {
			friends.clear();
			JSONArray friendsArray = result.optJSONArray("friends");
			if (friendsArray != null) {
				for (int i = 0; i < friendsArray.length(); i++) {
					friends.add(friendsArray.getString(i));
				}
			}
		}
	}

	protected void actionPerformed(GuiButton button) {
		if (button.id == 0) {
			this.mc.displayGuiScreen(this.parent);
			return;
		}

		if (button.id == 1) {
			if (selectedFriend == null) {
				return;
			}
			this.mc.displayGuiScreen(new GuiChat(this, selectedFriend));
			return;
		}
	}

	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);

		int listY = 70;
		int itemHeight = 20;
		int listWidth = this.width - 120;

		if (mouseX > 10 && mouseX < 10 + listWidth && mouseY > listY && mouseY < listY + 150) {
			int relativeY = mouseY - listY;
			int index = relativeY / itemHeight;
			if (index >= 0 && index < friends.size()) {
				selectedFriend = friends.get(index);
			}
		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();

		String username = BackendAuthSession.getUsername();
		this.drawCenteredString(this.fontRendererObj, TextFormatting.BOLD + "Chat", this.width / 2, 10, 16777215);
		this.drawString(this.fontRendererObj, "Logged in as: " + (username != null ? username : "Unknown"), 10, 35, 8355711);

		int listY = 70;
		int itemHeight = 20;
		int listWidth = this.width - 120;

		this.drawString(this.fontRendererObj, TextFormatting.BOLD + "Friends (" + friends.size() + ")", 10, listY - 20, 16777215);
		drawRect(10, listY, 10 + listWidth, listY + 150, -6250336);

		for (int i = 0; i < friends.size(); i++) {
			int y = listY + i * itemHeight;
			if (y >= listY + 150) break;
			String friend = friends.get(i);
			int color = friend.equals(selectedFriend) ? 16776960 : 8355711;
			this.drawString(this.fontRendererObj, "→ " + friend, 15, y + 3, color);
		}

		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	public boolean doesGuiPauseGame() {
		return false;
	}
}

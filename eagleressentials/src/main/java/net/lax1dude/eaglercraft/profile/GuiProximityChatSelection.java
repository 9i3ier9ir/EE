package net.lax1dude.eaglercraft.profile;

import net.lax1dude.eaglercraft.backend.BackendHttpClient;
import net.lax1dude.eaglercraft.backend.BackendAuthSession;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.text.TextFormatting;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;

import java.util.ArrayList;
import java.util.List;

public class GuiProximityChatSelection extends GuiScreen {

	private final GuiScreen parent;
	private final String serverName;
	private final double playerX;
	private final double playerY;
	private final double playerZ;
	private List<NearbyPlayer> nearbyPlayers = new ArrayList<>();
	private NearbyPlayer selectedPlayer = null;
	private String statusMessage = "";
	private int statusColor = 16777215;
	private int statusTimer = 0;

	private static class NearbyPlayer {
		String username;
		int distance;

		NearbyPlayer(String username, int distance) {
			this.username = username;
			this.distance = distance;
		}
	}

	public GuiProximityChatSelection(GuiScreen parent, String serverName, double x, double y, double z) {
		this.parent = parent;
		this.serverName = serverName;
		this.playerX = x;
		this.playerY = y;
		this.playerZ = z;
	}

	public void initGui() {
		this.buttonList.clear();
		this.buttonList.add(new GuiButton(0, this.width - 100, 10, 90, 20, "Back"));
		this.buttonList.add(new GuiButton(1, this.width - 100, 35, 90, 20, "Chat"));

		loadNearby();
	}

	private void loadNearby() {
		BackendHttpClient.joinServer(serverName, playerX, playerY, playerZ);
		JSONObject result = BackendHttpClient.getNearbyPlayers(serverName, playerX, playerY, playerZ, 64);
		if (result != null) {
			nearbyPlayers.clear();
			JSONArray nearbyArray = result.optJSONArray("nearby");
			if (nearbyArray != null) {
				for (int i = 0; i < nearbyArray.length(); i++) {
					JSONObject player = nearbyArray.getJSONObject(i);
					String username = player.optString("username", "Unknown");
					int distance = player.optInt("distance", 0);
					nearbyPlayers.add(new NearbyPlayer(username, distance));
				}
			}
			nearbyPlayers.sort((a, b) -> Integer.compare(a.distance, b.distance));
		}
	}

	public void updateScreen() {
		if (statusTimer > 0) {
			statusTimer--;
		}
	}

	protected void actionPerformed(GuiButton button) {
		if (button.id == 0) {
			this.mc.displayGuiScreen(this.parent);
			return;
		}

		if (button.id == 1) {
			if (selectedPlayer == null) {
				setStatus(TextFormatting.RED + "Select a player first", 16711680);
				return;
			}
			this.mc.displayGuiScreen(new GuiProximityChat(this.parent, selectedPlayer.username, serverName, playerX, playerY, playerZ));
			return;
		}
	}

	private void setStatus(String message, int color) {
		this.statusMessage = message;
		this.statusColor = color;
		this.statusTimer = 60;
	}

	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);

		int listY = 70;
		int itemHeight = 20;
		int listWidth = this.width - 120;

		if (mouseX > 10 && mouseX < 10 + listWidth && mouseY > listY && mouseY < listY + 150) {
			int relativeY = mouseY - listY;
			int index = relativeY / itemHeight;
			if (index >= 0 && index < nearbyPlayers.size()) {
				selectedPlayer = nearbyPlayers.get(index);
			}
		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();

		String username = BackendAuthSession.getUsername();
		this.drawCenteredString(this.fontRendererObj, TextFormatting.BOLD + "Nearby Players", this.width / 2, 10, 16777215);
		this.drawString(this.fontRendererObj, "Server: " + serverName + " | Range: 64 blocks", 10, 35, 8355711);
		this.drawString(this.fontRendererObj, "Pos: " + (int)playerX + ", " + (int)playerY + ", " + (int)playerZ, 10, 45, 8355711);

		int listY = 70;
		int itemHeight = 20;
		int listWidth = this.width - 120;

		this.drawString(this.fontRendererObj, TextFormatting.BOLD + "Players (" + nearbyPlayers.size() + ")", 10, listY - 20, 16777215);
		drawRect(10, listY, 10 + listWidth, listY + 150, -6250336);

		for (int i = 0; i < nearbyPlayers.size(); i++) {
			int y = listY + i * itemHeight;
			if (y >= listY + 150) break;
			NearbyPlayer p = nearbyPlayers.get(i);
			int color = p.equals(selectedPlayer) ? 16776960 : 8355711;
			this.drawString(this.fontRendererObj, "→ " + p.username + " (" + p.distance + "m)", 15, y + 3, color);
		}

		if (statusTimer > 0) {
			this.drawCenteredString(this.fontRendererObj, statusMessage, this.width / 2, this.height - 30, statusColor);
		}

		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	public boolean doesGuiPauseGame() {
		return false;
	}
}

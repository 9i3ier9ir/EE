package net.lax1dude.eaglercraft.profile;

import net.lax1dude.eaglercraft.backend.BackendHttpClient;
import net.lax1dude.eaglercraft.backend.BackendAuthSession;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.text.TextFormatting;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.io.IOException;

public class GuiFriendsList extends GuiScreen {

	private final GuiScreen parent;
	private List<String> friends = new ArrayList<>();
	private List<String> incomingRequests = new ArrayList<>();
	private GuiTextField addFriendField;
	private int scrollOffsetFriends = 0;
	private int scrollOffsetRequests = 0;
	private String statusMessage = "";
	private int statusColor = 16777215;
	private int statusTimer = 0;
	private String selectedFriend = null;
	private String selectedRequest = null;

	public GuiFriendsList(GuiScreen parent) {
		this.parent = parent;
	}

	public void initGui() {
		this.buttonList.clear();
		this.buttonList.add(new GuiButton(0, this.width - 100, 10, 90, 20, "Back"));
		this.buttonList.add(new GuiButton(1, this.width - 100, 35, 90, 20, "Logout"));
		this.buttonList.add(new GuiButton(6, this.width - 100, 60, 90, 20, "Chat"));
		this.buttonList.add(new GuiButton(7, this.width - 100, 85, 90, 20, "Proximity"));
		this.buttonList.add(new GuiButton(2, this.width / 2 + 110, this.height - 30, 90, 20, "Add Friend"));
		this.buttonList.add(new GuiButton(3, this.width / 2 - 190, this.height - 30, 90, 20, "Remove"));
		this.buttonList.add(new GuiButton(4, this.width / 2 - 90, this.height - 30, 90, 20, "Accept"));
		this.buttonList.add(new GuiButton(5, this.width / 2 + 10, this.height - 30, 90, 20, "Deny"));

		this.addFriendField = new GuiTextField(0, this.fontRendererObj, this.width / 2 - 100, this.height - 60, 190, 20);
		this.addFriendField.setMaxStringLength(32);
		this.addFriendField.setEnableBackgroundDrawing(true);

		loadFriends();
	}

	private void loadFriends() {
		JSONObject result = BackendHttpClient.getFriendInfo();
		if (result != null) {
			friends.clear();
			incomingRequests.clear();
			JSONArray friendsArray = result.optJSONArray("friends");
			if (friendsArray != null) {
				for (int i = 0; i < friendsArray.length(); i++) {
					friends.add(friendsArray.getString(i));
				}
			}
			JSONArray requestsArray = result.optJSONArray("incomingRequests");
			if (requestsArray != null) {
				for (int i = 0; i < requestsArray.length(); i++) {
					incomingRequests.add(requestsArray.getString(i));
				}
			}
		}
	}

	public void updateScreen() {
		this.addFriendField.updateCursorCounter();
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
			BackendAuthSession.clearAuth();
			this.mc.displayGuiScreen(this.parent);
			return;
		}

		if (button.id == 6) {
			this.mc.displayGuiScreen(new GuiChatSelection(this));
			return;
		}

		if (button.id == 7) {
			if (this.mc.player == null || this.mc.getCurrentServerData() == null) {
				setStatus(TextFormatting.RED + "You must be in a server", 16711680);
				return;
			}
			String serverName = this.mc.getCurrentServerData().serverName;
			double x = this.mc.player.posX;
			double y = this.mc.player.posY;
			double z = this.mc.player.posZ;
			if (!BackendHttpClient.joinServer(serverName, x, y, z)) {
				setStatus(TextFormatting.RED + "Failed to register on server: " + BackendHttpClient.getLastError(), 16711680);
				return;
			}
			this.mc.displayGuiScreen(new GuiProximityChatSelection(this, serverName, x, y, z));
			return;
		}

		if (button.id == 2) {
			String friendName = this.addFriendField.getText().trim();
			if (friendName.isEmpty()) {
				setStatus(TextFormatting.RED + "Enter a username", 16711680);
				return;
			}
			if (friends.contains(friendName)) {
				setStatus(TextFormatting.RED + "Already friends with " + friendName, 16711680);
				return;
			}
			if (BackendHttpClient.sendFriendRequest(friendName)) {
				setStatus(TextFormatting.GREEN + "Friend request sent to " + friendName, 65280);
				this.addFriendField.setText("");
			} else {
				setStatus(TextFormatting.RED + "Failed: " + BackendHttpClient.getLastError(), 16711680);
			}
			return;
		}

		if (button.id == 3) {
			if (selectedFriend == null) {
				setStatus(TextFormatting.RED + "Select a friend first", 16711680);
				return;
			}
			if (BackendHttpClient.removeFriend(selectedFriend)) {
				setStatus(TextFormatting.GREEN + "Removed " + selectedFriend, 65280);
				loadFriends();
				selectedFriend = null;
			} else {
				setStatus(TextFormatting.RED + "Failed to remove friend", 16711680);
			}
			return;
		}

		if (button.id == 4) {
			if (selectedRequest == null) {
				setStatus(TextFormatting.RED + "Select a request first", 16711680);
				return;
			}
			if (BackendHttpClient.respondToFriendRequest(selectedRequest, true)) {
				setStatus(TextFormatting.GREEN + "Added " + selectedRequest + " as friend", 65280);
				loadFriends();
				selectedRequest = null;
			} else {
				setStatus(TextFormatting.RED + "Failed to accept request", 16711680);
			}
			return;
		}

		if (button.id == 5) {
			if (selectedRequest == null) {
				setStatus(TextFormatting.RED + "Select a request first", 16711680);
				return;
			}
			if (BackendHttpClient.respondToFriendRequest(selectedRequest, false)) {
				setStatus(TextFormatting.GREEN + "Denied " + selectedRequest, 65280);
				loadFriends();
				selectedRequest = null;
			} else {
				setStatus(TextFormatting.RED + "Failed to deny request", 16711680);
			}
			return;
		}
	}

	private void setStatus(String message, int color) {
		this.statusMessage = message;
		this.statusColor = color;
		this.statusTimer = 80;
	}

	protected void keyTyped(char typedChar, int keyCode) {
		this.addFriendField.textboxKeyTyped(typedChar, keyCode);
	}

	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		this.addFriendField.mouseClicked(mouseX, mouseY, mouseButton);

		int friendListY = 70;
		int itemHeight = 18;
		int friendListWidth = this.width / 2 - 20;

		if (mouseX > 10 && mouseX < 10 + friendListWidth && mouseY > friendListY && mouseY < friendListY + 120) {
			int relativeY = mouseY - friendListY;
			int index = (relativeY / itemHeight) + scrollOffsetFriends;
			if (index >= 0 && index < friends.size()) {
				selectedFriend = friends.get(index);
				selectedRequest = null;
			}
		}

		int requestsListX = this.width / 2 + 10;
		if (mouseX > requestsListX && mouseX < requestsListX + friendListWidth && mouseY > friendListY && mouseY < friendListY + 120) {
			int relativeY = mouseY - friendListY;
			int index = (relativeY / itemHeight) + scrollOffsetRequests;
			if (index >= 0 && index < incomingRequests.size()) {
				selectedRequest = incomingRequests.get(index);
				selectedFriend = null;
			}
		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();

		String username = BackendAuthSession.getUsername();
		this.drawCenteredString(this.fontRendererObj, TextFormatting.BOLD + "Friends & Requests", this.width / 2, 10, 16777215);
		this.drawString(this.fontRendererObj, "Logged in as: " + (username != null ? username : "Unknown"), 10, 30, 8355711);

		int friendListY = 70;
		int itemHeight = 18;
		int friendListWidth = this.width / 2 - 20;
		int listHeight = 120;

		this.drawString(this.fontRendererObj, TextFormatting.BOLD + "Friends (" + friends.size() + ")", 10, friendListY - 20, 16777215);
		drawRect(10, friendListY, 10 + friendListWidth, friendListY + listHeight, -6250336);

		for (int i = 0; i < friends.size(); i++) {
			int y = friendListY + (i - scrollOffsetFriends) * itemHeight;
			if (y < friendListY || y >= friendListY + listHeight) continue;
			String friend = friends.get(i);
			int color = friend.equals(selectedFriend) ? 16776960 : 8355711;
			this.drawString(this.fontRendererObj, "• " + friend, 15, y + 2, color);
		}

		int requestsListX = this.width / 2 + 10;
		this.drawString(this.fontRendererObj, TextFormatting.BOLD + "Requests (" + incomingRequests.size() + ")", requestsListX, friendListY - 20, 16777215);
		drawRect(requestsListX, friendListY, requestsListX + friendListWidth, friendListY + listHeight, -6250336);

		for (int i = 0; i < incomingRequests.size(); i++) {
			int y = friendListY + (i - scrollOffsetRequests) * itemHeight;
			if (y < friendListY || y >= friendListY + listHeight) continue;
			String request = incomingRequests.get(i);
			int color = request.equals(selectedRequest) ? 16776960 : 8355711;
			this.drawString(this.fontRendererObj, "→ " + request, requestsListX + 5, y + 2, color);
		}

		this.drawString(this.fontRendererObj, "Add friend:", this.width / 2 - 100, this.height - 75, 16777215);
		this.addFriendField.drawTextBox();

		if (statusTimer > 0) {
			this.drawCenteredString(this.fontRendererObj, statusMessage, this.width / 2, this.height - 100, statusColor);
		}

		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	public boolean doesGuiPauseGame() {
		return false;
	}
}

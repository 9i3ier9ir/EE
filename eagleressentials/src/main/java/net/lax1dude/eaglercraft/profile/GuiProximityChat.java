package net.lax1dude.eaglercraft.profile;

import net.lax1dude.eaglercraft.backend.BackendHttpClient;
import net.lax1dude.eaglercraft.backend.BackendAuthSession;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.text.TextFormatting;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;

import java.util.ArrayList;
import java.util.List;

public class GuiProximityChat extends GuiScreen {

	private final GuiScreen parent;
	private final String playerName;
	private final String serverName;
	private final double playerX;
	private final double playerY;
	private final double playerZ;
	private GuiTextField messageField;
	private List<ChatMessage> messages = new ArrayList<>();
	private int scrollOffset = 0;
	private String statusMessage = "";
	private int statusColor = 16777215;
	private int statusTimer = 0;
	private int refreshTimer = 0;

	private static class ChatMessage {
		String from;
		String text;
		long timestamp;

		ChatMessage(String from, String text, long timestamp) {
			this.from = from;
			this.text = text;
			this.timestamp = timestamp;
		}
	}

	public GuiProximityChat(GuiScreen parent, String playerName, String serverName, double x, double y, double z) {
		this.parent = parent;
		this.playerName = playerName;
		this.serverName = serverName;
		this.playerX = x;
		this.playerY = y;
		this.playerZ = z;
	}

	public void initGui() {
		this.buttonList.clear();
		this.buttonList.add(new GuiButton(0, this.width - 100, 10, 90, 20, "Back"));
		this.buttonList.add(new GuiButton(1, this.width - 210, this.height - 30, 100, 20, "Send"));

		this.messageField = new GuiTextField(0, this.fontRendererObj, 10, this.height - 30, this.width - 220, 20);
		this.messageField.setMaxStringLength(256);
		this.messageField.setEnableBackgroundDrawing(true);
		this.messageField.setFocused(true);

		loadMessages();
	}

	private void loadMessages() {
		JSONObject result = BackendHttpClient.getMessages(playerName);
		if (result != null) {
			messages.clear();
			JSONArray messagesArray = result.optJSONArray("messages");
			if (messagesArray != null) {
				for (int i = 0; i < messagesArray.length(); i++) {
					JSONObject msg = messagesArray.getJSONObject(i);
					String from = msg.optString("from", "Unknown");
					String text = msg.optString("text", "");
					long timestamp = msg.optLong("timestamp", 0);
					messages.add(new ChatMessage(from, text, timestamp));
				}
			}
			scrollOffset = Math.max(0, messages.size() - 7);
		}
	}

	public void updateScreen() {
		this.messageField.updateCursorCounter();
		if (statusTimer > 0) {
			statusTimer--;
		}
		refreshTimer++;
		if (refreshTimer >= 40) {
			loadMessages();
			refreshTimer = 0;
		}
	}

	protected void actionPerformed(GuiButton button) {
		if (button.id == 0) {
			this.mc.displayGuiScreen(this.parent);
			return;
		}

		if (button.id == 1) {
			String text = this.messageField.getText().trim();
			if (text.isEmpty()) {
				setStatus(TextFormatting.RED + "Message cannot be empty", 16711680);
				return;
			}
			if (BackendHttpClient.sendProximityMessage(playerName, text)) {
				this.messageField.setText("");
				setStatus(TextFormatting.GREEN + "Message sent", 65280);
				loadMessages();
			} else {
				setStatus(TextFormatting.RED + "Failed to send: " + BackendHttpClient.getLastError(), 16711680);
			}
			return;
		}
	}

	private void setStatus(String message, int color) {
		this.statusMessage = message;
		this.statusColor = color;
		this.statusTimer = 60;
	}

	protected void keyTyped(char typedChar, int keyCode) {
		this.messageField.textboxKeyTyped(typedChar, keyCode);
		if (typedChar == '\r') {
			this.actionPerformed(this.buttonList.get(1));
		}
	}

	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		this.messageField.mouseClicked(mouseX, mouseY, mouseButton);

		if (mouseButton == 4) {
			scrollOffset = Math.max(0, scrollOffset - 1);
		} else if (mouseButton == 5) {
			scrollOffset = Math.min(Math.max(0, messages.size() - 7), scrollOffset + 1);
		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();

		String username = BackendAuthSession.getUsername();
		this.drawCenteredString(this.fontRendererObj, TextFormatting.BOLD + "Proximity Chat with " + playerName, this.width / 2, 10, 16777215);
		this.drawString(this.fontRendererObj, "Server: " + serverName, 10, 25, 8355711);

		int chatBoxY = 40;
		int chatBoxHeight = this.height - 80;
		drawRect(10, chatBoxY, this.width - 10, chatBoxY + chatBoxHeight, -6250336);

		int messageY = chatBoxY + 5;
		int lineHeight = 12;
		int maxMessages = chatBoxHeight / lineHeight;

		int startIdx = Math.max(0, messages.size() - maxMessages - scrollOffset);
		int endIdx = Math.min(messages.size(), startIdx + maxMessages);

		for (int i = startIdx; i < endIdx; i++) {
			ChatMessage msg = messages.get(i);
			String isYou = msg.from.equals(username) ? TextFormatting.BLUE + "" : TextFormatting.GOLD + "";
			String displayText = isYou + msg.from + TextFormatting.RESET + ": " + msg.text;

			List<String> wrappedLines = new ArrayList<>();
			String[] words = displayText.split(" ");
			StringBuilder currentLine = new StringBuilder();

			for (String word : words) {
				if (currentLine.length() + word.length() > 60) {
					wrappedLines.add(currentLine.toString());
					currentLine = new StringBuilder(word);
				} else {
					if (currentLine.length() > 0) currentLine.append(" ");
					currentLine.append(word);
				}
			}
			if (currentLine.length() > 0) {
				wrappedLines.add(currentLine.toString());
			}

			for (String line : wrappedLines) {
				if (messageY >= chatBoxY + chatBoxHeight - lineHeight) break;
				this.drawString(this.fontRendererObj, line, 15, messageY, 16777215);
				messageY += lineHeight;
			}
		}

		this.messageField.drawTextBox();

		if (statusTimer > 0) {
			this.drawString(this.fontRendererObj, statusMessage, 10, this.height - 45, statusColor);
		}

		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	public boolean doesGuiPauseGame() {
		return false;
	}
}

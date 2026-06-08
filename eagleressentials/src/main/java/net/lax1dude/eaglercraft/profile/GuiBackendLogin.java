package net.lax1dude.eaglercraft.profile;

import net.lax1dude.eaglercraft.backend.BackendHttpClient;
import net.lax1dude.eaglercraft.backend.BackendAuthSession;
import net.lax1dude.eaglercraft.EagRuntime;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.text.TextFormatting;
import java.io.IOException;

public class GuiBackendLogin extends GuiScreen {

	private final GuiScreen parent;
	private GuiTextField usernameField;
	private GuiTextField passwordField;
	private String statusMessage = "";
	private int statusColor = 16777215;
	private int statusTimer = 0;
	private String savedUsername = null;

	public GuiBackendLogin(GuiScreen parent) {
		this.parent = parent;
	}

	public void initGui() {
		this.buttonList.clear();
		this.buttonList.add(new GuiButton(0, this.width / 2 - 100, this.height / 6 + 126, 98, 20, "Sign In"));
		this.buttonList.add(new GuiButton(1, this.width / 2 + 2, this.height / 6 + 126, 98, 20, "New Account"));
		this.buttonList.add(new GuiButton(2, this.width / 2 - 100, this.height / 6 + 152, 200, 20, "Back"));

		int fieldWidth = 220;
		int fieldX = this.width / 2 - fieldWidth / 2;
		int fieldY = this.height / 6 + 60;
		this.usernameField = new GuiTextField(0, this.fontRendererObj, fieldX, fieldY, fieldWidth, 20);
		this.usernameField.setMaxStringLength(32);
		this.usernameField.setEnableBackgroundDrawing(true);
		this.passwordField = new GuiTextField(1, this.fontRendererObj, fieldX, fieldY + 28, fieldWidth, 20);
		this.passwordField.setMaxStringLength(64);
		this.passwordField.setEnableBackgroundDrawing(true);
		this.savedUsername = BackendAuthSession.getUsername();
		if (this.savedUsername != null && !this.savedUsername.isEmpty()) {
			this.usernameField.setText(this.savedUsername);
			this.passwordField.setFocused(true);
		} else {
			this.usernameField.setFocused(true);
		}
	}

	public void updateScreen() {
		this.usernameField.updateCursorCounter();
		this.passwordField.updateCursorCounter();
		if (statusTimer > 0) {
			statusTimer--;
		}
	}

	protected void actionPerformed(GuiButton button) {
		if (button.id == 0) {
			String username = this.usernameField.getText().trim();
			String password = this.passwordField.getText();

			if (username.isEmpty()) {
				setStatus(TextFormatting.RED + "Username is required", 16711680);
				return;
			}
			if (username.length() < 3) {
				setStatus(TextFormatting.RED + "Username must be at least 3 characters", 16711680);
				return;
			}
			if (password.isEmpty()) {
				setStatus(TextFormatting.RED + "Password is required", 16711680);
				return;
			}
			if (password.length() < 4) {
				setStatus(TextFormatting.RED + "Password must be at least 4 characters", 16711680);
				return;
			}

			setStatus(TextFormatting.YELLOW + "Logging in...", 16776960);
			boolean success = BackendHttpClient.login(username, password);
			if (!success) {
				setStatus(TextFormatting.RED + "Login failed: " + BackendHttpClient.getLastError(), 16711680);
				return;
			}
			setStatus(TextFormatting.GREEN + "Logged in as " + username, 65280);
			this.mc.displayGuiScreen(new GuiFriendsList(this.parent));
			return;
		}
		if (button.id == 1) {
			this.mc.displayGuiScreen(new GuiSignupScreen(this));
			return;
		}
		if (button.id == 2) {
			this.mc.displayGuiScreen(this.parent);
		}
	}

	private void setStatus(String message, int color) {
		this.statusMessage = message;
		this.statusColor = color;
		this.statusTimer = 60;
	}

	protected void keyTyped(char typedChar, int keyCode) {
		this.usernameField.textboxKeyTyped(typedChar, keyCode);
		this.passwordField.textboxKeyTyped(typedChar, keyCode);
		if (typedChar == '\r') {
			this.actionPerformed(this.buttonList.get(0));
		}
		if (keyCode == 15) {
			if (this.usernameField.isFocused()) {
				this.usernameField.setFocused(false);
				this.passwordField.setFocused(true);
			} else if (this.passwordField.isFocused()) {
				this.passwordField.setFocused(false);
				this.usernameField.setFocused(true);
			}
		}
	}

	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		this.usernameField.mouseClicked(mouseX, mouseY, mouseButton);
		this.passwordField.mouseClicked(mouseX, mouseY, mouseButton);
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		int cardLeft = this.width / 2 - 132;
		int cardTop = this.height / 6 - 48;
		int cardRight = this.width / 2 + 132;
		int cardBottom = this.height / 6 + 186;
		this.drawGradientRect(cardLeft, cardTop, cardRight, cardBottom, 0xD41B2A42, 0xD4091120);
		this.drawGradientRect(cardLeft + 2, cardTop + 2, cardRight - 2, cardBottom - 2, 0xCC242F44, 0xCC11141F);
		this.drawCenteredString(this.fontRendererObj, TextFormatting.BOLD + "EaglerEssentials", this.width / 2, cardTop + 14, 0xFFD66A);
		this.drawCenteredString(this.fontRendererObj, TextFormatting.GRAY + "Backend Login", this.width / 2, cardTop + 32, 0xD0D0D0);
		this.drawHorizontalLine(cardLeft + 16, cardRight - 16, cardTop + 46, 0x33FFFFFF);
		this.drawCenteredString(this.fontRendererObj, "Sign in with your backend account to access online features", this.width / 2, cardTop + 58, 0xA8B8D6);

		int fieldX = this.width / 2 - 110;
		int fieldY = cardTop + 84;
		this.drawString(this.fontRendererObj, "Username", fieldX, fieldY - 18, 0xCCCCCC);
		this.drawString(this.fontRendererObj, "Password", fieldX, fieldY + 10, 0xCCCCCC);
		this.usernameField.drawTextBox();
		this.passwordField.drawTextBox();

		if (this.savedUsername != null && !this.savedUsername.isEmpty()) {
			this.drawCenteredString(this.fontRendererObj, "Saved account: " + this.savedUsername, this.width / 2,
				cardTop + 72, 0x88FF88);
		}
		this.drawCenteredString(this.fontRendererObj, "Your login will persist across browser reloads.", this.width / 2,
			cardBottom - 28, 0xAAAAAA);

		if (statusTimer > 0) {
			this.drawCenteredString(this.fontRendererObj, statusMessage, this.width / 2, cardBottom - 46,
				statusColor);
		}

		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	public boolean doesGuiPauseGame() {
		return false;
	}
}

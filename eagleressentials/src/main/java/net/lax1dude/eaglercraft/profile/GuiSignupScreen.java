package net.lax1dude.eaglercraft.profile;

import net.lax1dude.eaglercraft.backend.BackendHttpClient;
import net.lax1dude.eaglercraft.backend.BackendAuthSession;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.text.TextFormatting;
import java.io.IOException;

public class GuiSignupScreen extends GuiScreen {

	private final GuiScreen parent;
	private GuiTextField usernameField;
	private GuiTextField passwordField;
	private GuiTextField confirmPasswordField;
	private String statusMessage = "";
	private int statusColor = 16777215;
	private int statusTimer = 0;

	public GuiSignupScreen(GuiScreen parent) {
		this.parent = parent;
	}

	public void initGui() {
		this.buttonList.clear();
		this.buttonList.add(new GuiButton(0, this.width / 2 - 100, this.height / 6 + 96, 98, 20, "Sign Up"));
		this.buttonList.add(new GuiButton(1, this.width / 2 + 2, this.height / 6 + 96, 98, 20, "Back"));

		this.usernameField = new GuiTextField(0, this.fontRendererObj, this.width / 2 - 100, this.height / 6 + 20, 200, 20);
		this.usernameField.setMaxStringLength(32);
		this.usernameField.setEnableBackgroundDrawing(true);
		this.passwordField = new GuiTextField(1, this.fontRendererObj, this.width / 2 - 100, this.height / 6 + 44, 200, 20);
		this.passwordField.setMaxStringLength(64);
		this.passwordField.setEnableBackgroundDrawing(true);
		this.confirmPasswordField = new GuiTextField(2, this.fontRendererObj, this.width / 2 - 100, this.height / 6 + 68, 200, 20);
		this.confirmPasswordField.setMaxStringLength(64);
		this.confirmPasswordField.setEnableBackgroundDrawing(true);
		this.usernameField.setFocused(true);
	}

	public void updateScreen() {
		this.usernameField.updateCursorCounter();
		this.passwordField.updateCursorCounter();
		this.confirmPasswordField.updateCursorCounter();
		if (statusTimer > 0) {
			statusTimer--;
		}
	}

	protected void actionPerformed(GuiButton button) {
		if (button.id == 0) {
			String username = this.usernameField.getText().trim();
			String password = this.passwordField.getText();
			String confirmPassword = this.confirmPasswordField.getText();

			if (username.isEmpty()) {
				setStatus(TextFormatting.RED + "Username is required", 16711680);
				return;
			}
			if (username.length() < 3) {
				setStatus(TextFormatting.RED + "Username must be at least 3 characters", 16711680);
				return;
			}
			if (username.length() > 32) {
				setStatus(TextFormatting.RED + "Username must be 32 characters or less", 16711680);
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
			if (!password.equals(confirmPassword)) {
				setStatus(TextFormatting.RED + "Passwords do not match", 16711680);
				return;
			}

			setStatus(TextFormatting.YELLOW + "Creating account...", 16776960);
			boolean success = BackendHttpClient.signup(username, password);
			if (!success) {
				setStatus(TextFormatting.RED + "Signup failed: " + BackendHttpClient.getLastError(), 16711680);
				return;
			}

			setStatus(TextFormatting.YELLOW + "Account created! Logging in...", 16776960);
			boolean loginSuccess = BackendHttpClient.login(username, password);
			if (loginSuccess) {
				setStatus(TextFormatting.GREEN + "Welcome " + username + "!", 65280);
				this.mc.displayGuiScreen(new GuiFriendsList(this.parent));
			} else {
				setStatus(TextFormatting.YELLOW + "Account created. Please log in.", 16776960);
				this.mc.displayGuiScreen(new GuiBackendLogin(this.parent));
			}
			return;
		}

		if (button.id == 1) {
			this.mc.displayGuiScreen(this.parent);
		}
	}

	private void setStatus(String message, int color) {
		this.statusMessage = message;
		this.statusColor = color;
		this.statusTimer = 80;
	}

	protected void keyTyped(char typedChar, int keyCode) {
		this.usernameField.textboxKeyTyped(typedChar, keyCode);
		this.passwordField.textboxKeyTyped(typedChar, keyCode);
		this.confirmPasswordField.textboxKeyTyped(typedChar, keyCode);
		if (typedChar == '\r') {
			this.actionPerformed(this.buttonList.get(0));
		}
		if (keyCode == 15) {
			if (this.usernameField.isFocused()) {
				this.usernameField.setFocused(false);
				this.passwordField.setFocused(true);
			} else if (this.passwordField.isFocused()) {
				this.passwordField.setFocused(false);
				this.confirmPasswordField.setFocused(true);
			} else if (this.confirmPasswordField.isFocused()) {
				this.confirmPasswordField.setFocused(false);
				this.usernameField.setFocused(true);
			}
		}
	}

	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		this.usernameField.mouseClicked(mouseX, mouseY, mouseButton);
		this.passwordField.mouseClicked(mouseX, mouseY, mouseButton);
		this.confirmPasswordField.mouseClicked(mouseX, mouseY, mouseButton);
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		int cardLeft = this.width / 2 - 110;
		int cardTop = this.height / 6 - 30;
		int cardRight = this.width / 2 + 110;
		int cardBottom = this.height / 6 + 170;
		this.drawGradientRect(cardLeft, cardTop, cardRight, cardBottom, 0xAA2A2834, 0xAA14141A);
		this.drawGradientRect(cardLeft + 2, cardTop + 2, cardRight - 2, cardBottom - 2, 0xCC2F2D3B, 0xCC18181F);
		this.drawCenteredString(this.fontRendererObj, TextFormatting.BOLD + "Create Account", this.width / 2, this.height / 6 - 12, 16777215);
		this.drawString(this.fontRendererObj, "Username:", this.width / 2 - 100, this.height / 6 + 20, 16777215);
		this.drawString(this.fontRendererObj, "Password:", this.width / 2 - 100, this.height / 6 + 44, 16777215);
		this.drawString(this.fontRendererObj, "Confirm:", this.width / 2 - 100, this.height / 6 + 68, 16777215);
		this.usernameField.drawTextBox();
		this.passwordField.drawTextBox();
		this.confirmPasswordField.drawTextBox();

		if (statusTimer > 0) {
			this.drawCenteredString(this.fontRendererObj, statusMessage, this.width / 2, this.height / 6 + 150, statusColor);
		}

		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	public boolean doesGuiPauseGame() {
		return false;
	}
}

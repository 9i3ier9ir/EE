package net.lax1dude.eaglercraft.profile;

public class ServerPositionTracker {
	private static String currentServer = null;
	private static double posX = 0;
	private static double posY = 0;
	private static double posZ = 0;
	private static boolean inGame = false;

	public static void setServerPosition(String server, double x, double y, double z) {
		currentServer = server;
		posX = x;
		posY = y;
		posZ = z;
		inGame = true;
	}

	public static void clearServer() {
		currentServer = null;
		inGame = false;
	}

	public static String getCurrentServer() {
		return currentServer;
	}

	public static double getPosX() {
		return posX;
	}

	public static double getPosY() {
		return posY;
	}

	public static double getPosZ() {
		return posZ;
	}

	public static boolean isInGame() {
		return inGame && currentServer != null;
	}
}

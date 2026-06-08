package net.lax1dude.eaglercraft.backend;

import java.nio.charset.StandardCharsets;
import org.json.JSONObject;
import org.teavm.jso.JSBody;
import net.lax1dude.eaglercraft.EagRuntime;

public class BackendAuthSession {
	private static final String DEFAULT_BACKEND_BASE_URL = "http://127.0.0.1:5000";
	private static final String STORAGE_KEY = "backend.auth";
	private static String backendBaseUrl = DEFAULT_BACKEND_BASE_URL;
	private static String authToken;
	private static String username;
	private static boolean loaded = false;

	private static void loadPersistedAuth() {
		if (loaded) {
			return;
		}
		loaded = true;
		try {
			byte[] data = EagRuntime.getStorage(STORAGE_KEY);
			if (data != null && data.length > 0) {
				String json = new String(data, StandardCharsets.UTF_8);
				JSONObject obj = new JSONObject(json);
				String storedToken = obj.optString("authToken", null);
				String storedUser = obj.optString("username", null);
				String storedBackend = obj.optString("backendBaseUrl", null);
				if (storedToken != null && !storedToken.isEmpty()) {
					authToken = storedToken;
				}
				if (storedUser != null && !storedUser.isEmpty()) {
					username = storedUser;
				}
				if (storedBackend != null && !storedBackend.isEmpty()) {
					backendBaseUrl = storedBackend;
				}
			}
		} catch (Throwable ignored) {
		}
	}

	private static void savePersistedAuth() {
		try {
			JSONObject obj = new JSONObject();
			if (authToken != null) {
				obj.put("authToken", authToken);
			}
			if (username != null) {
				obj.put("username", username);
			}
			obj.put("backendBaseUrl", backendBaseUrl);
			EagRuntime.setStorage(STORAGE_KEY, obj.toString().getBytes(StandardCharsets.UTF_8));
		} catch (Throwable ignored) {
		}
	}

	public static String getBackendBaseUrl() {
		loadPersistedAuth();
		if (backendBaseUrl == null || backendBaseUrl.isEmpty() || DEFAULT_BACKEND_BASE_URL.equals(backendBaseUrl)) {
			try {
				String browserOrigin = getBrowserOrigin();
				if (browserOrigin != null && !browserOrigin.isEmpty()) {
					return browserOrigin;
				}
			} catch (Throwable ignored) {
				// Not running in a browser environment.
			}
		}
		return backendBaseUrl;
	}

	public static void setBackendBaseUrl(String backendBaseUrl) {
		BackendAuthSession.backendBaseUrl = backendBaseUrl;
	}

	@JSBody(script = "return (typeof window !== 'undefined' && window.location && window.location.origin) ? window.location.origin : null;")
	private static native String getBrowserOrigin();

	public static String getAuthToken() {
		return authToken;
	}

	public static void setAuthToken(String token) {
		authToken = token;
		savePersistedAuth();
	}

	public static void clearAuth() {
		authToken = null;
		username = null;
		savePersistedAuth();
	}

	public static String getUsername() {
		loadPersistedAuth();
		return username;
	}

	public static void setUsername(String username) {
		BackendAuthSession.username = username;
		savePersistedAuth();
	}

	public static boolean isAuthenticated() {
		loadPersistedAuth();
		return authToken != null && !authToken.isEmpty();
	}
}

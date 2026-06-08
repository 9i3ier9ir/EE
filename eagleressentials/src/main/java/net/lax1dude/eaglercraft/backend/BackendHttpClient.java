package net.lax1dude.eaglercraft.backend;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import org.json.JSONArray;
import org.json.JSONObject;

public class BackendHttpClient {
	private static final int TIMEOUT_MS = 10000;
	private static String lastError;

	public static boolean signup(String username, String password) {
		try {
			JSONObject request = new JSONObject();
			request.put("username", username);
			request.put("password", password);
			JSONObject response = sendJsonRequest("/api/signup", request, false);
			if (response == null) {
				if (lastError == null || lastError.isEmpty()) {
					lastError = "backend server not responding (check backend URL: " + BackendAuthSession.getBackendBaseUrl() + ")";
				}
				return false;
			}
			if (response.has("error")) {
				lastError = response.optString("error");
				return false;
			}
			return response.optBoolean("ok", false);
		} catch (Exception ex) {
			lastError = ex.getMessage();
			return false;
		}
	}

	public static boolean login(String username, String password) {
		try {
			JSONObject request = new JSONObject();
			request.put("username", username);
			request.put("password", password);
			JSONObject response = sendJsonRequest("/api/login", request, false);
			if (response == null) {
				if (lastError == null || lastError.isEmpty()) {
					lastError = "backend server not responding (check backend URL: " + BackendAuthSession.getBackendBaseUrl() + ")";
				}
				return false;
			}
			if (response.has("error")) {
				lastError = response.optString("error", "login failed");
				return false;
			}
			String token = response.optString("token", null);
			if (token == null || token.isEmpty()) {
				lastError = "missing token from backend";
				return false;
			}
			BackendAuthSession.setAuthToken(token);
			BackendAuthSession.setUsername(response.optString("username", username));
			return true;
		} catch (Exception ex) {
			lastError = ex.getMessage();
			return false;
		}
	}

	public static JSONObject getFriendInfo() {
		return sendJsonRequest("/api/friends/list", null, true);
	}

	public static boolean sendFriendRequest(String username) {
		try {
			JSONObject request = new JSONObject();
			request.put("username", username);
			JSONObject response = sendJsonRequest("/api/friends/request", request, true);
			return response != null && response.optBoolean("ok", false);
		} catch (Exception ex) {
			lastError = ex.getMessage();
			return false;
		}
	}

	public static boolean respondToFriendRequest(String username, boolean accept) {
		try {
			JSONObject request = new JSONObject();
			request.put("username", username);
			request.put("accept", accept);
			JSONObject response = sendJsonRequest("/api/friends/respond", request, true);
			return response != null && response.optBoolean("ok", false);
		} catch (Exception ex) {
			lastError = ex.getMessage();
			return false;
		}
	}

	public static boolean removeFriend(String username) {
		try {
			JSONObject request = new JSONObject();
			request.put("username", username);
			JSONObject response = sendJsonRequest("/api/friends/remove", request, true);
			return response != null && response.optBoolean("ok", false);
		} catch (Exception ex) {
			lastError = ex.getMessage();
			return false;
		}
	}

	public static boolean sendMessage(String friendName, String message) {
		try {
			JSONObject request = new JSONObject();
			request.put("message", message);
			JSONObject response = sendJsonRequest("/api/messages/" + friendName, request, true);
			return response != null && response.optBoolean("ok", false);
		} catch (Exception ex) {
			lastError = ex.getMessage();
			return false;
		}
	}

	public static JSONObject getMessages(String friendName) {
		return sendJsonRequest("/api/messages/" + friendName, null, true);
	}

	public static boolean joinServer(String serverName, double x, double y, double z) {
		try {
			JSONObject request = new JSONObject();
			request.put("server", serverName);
			request.put("x", x);
			request.put("y", y);
			request.put("z", z);
			JSONObject response = sendJsonRequest("/api/server/join", request, true);
			return response != null && response.optBoolean("ok", false);
		} catch (Exception ex) {
			lastError = ex.getMessage();
			return false;
		}
	}

	public static boolean leaveServer(String serverName) {
		try {
			JSONObject request = new JSONObject();
			request.put("server", serverName);
			JSONObject response = sendJsonRequest("/api/server/leave", request, true);
			return response != null && response.optBoolean("ok", false);
		} catch (Exception ex) {
			lastError = ex.getMessage();
			return false;
		}
	}

	public static JSONObject getNearbyPlayers(String serverName, double x, double y, double z, double range) {
		try {
			JSONObject request = new JSONObject();
			request.put("server", serverName);
			request.put("x", x);
			request.put("y", y);
			request.put("z", z);
			request.put("range", range);
			return sendJsonRequest("/api/nearby", request, true);
		} catch (Exception ex) {
			lastError = ex.getMessage();
			return null;
		}
	}

	public static boolean sendProximityMessage(String playerName, String message) {
		try {
			JSONObject request = new JSONObject();
			request.put("message", message);
			JSONObject response = sendJsonRequest("/api/proximity-message/" + playerName, request, true);
			return response != null && response.optBoolean("ok", false);
		} catch (Exception ex) {
			lastError = ex.getMessage();
			return false;
		}
	}

	public static boolean serverCleanup() {
		try {
			JSONObject response = sendJsonRequest("/api/server/cleanup", new JSONObject(), true);
			return response != null && response.optBoolean("ok", false);
		} catch (Exception ex) {
			return false;
		}
	}

	public static String getLastError() {
		return lastError;
	}

	private static JSONObject sendJsonRequest(String path, JSONObject body, boolean auth) {
		try {
			String url = BackendAuthSession.getBackendBaseUrl() + path;
			String method = body != null ? "POST" : "GET";
			String authToken = (auth && BackendAuthSession.isAuthenticated()) ? BackendAuthSession.getAuthToken() : null;
			String authHeader = authToken != null ? ("Bearer " + authToken) : null;
			String jsonBody = body != null ? body.toString() : null;
			
			// Use JS interop that returns structured status data so we can give better diagnostics
			String raw = HttpInterop.makeRequestWithStatus(url, method, jsonBody != null ? "application/json; charset=utf-8" : null,
						authHeader, jsonBody);
			if (raw == null || raw.isEmpty()) {
				lastError = "no response from backend (network error or blocked by browser)";
				return null;
			}
			JSONObject rawJson;
			try {
				rawJson = new JSONObject(raw);
			} catch (Exception e) {
				lastError = "invalid response from backend: " + raw;
				return null;
			}
			int status = rawJson.optInt("status", -1);
			String responseText = rawJson.optString("responseText", null);
			String statusText = rawJson.optString("statusText", null);
			if (status < 200 || status >= 400) {
				if (status == 0 && (responseText == null || responseText.isEmpty())) {
					lastError = "HTTP 0: network error or blocked by browser" + (statusText != null && !statusText.isEmpty() ? " (" + statusText + ")" : "");
				} else {
					lastError = "HTTP " + status + ": " + (responseText == null || responseText.isEmpty() ? (statusText != null && !statusText.isEmpty() ? statusText : "(no body)") : responseText);
				}
			}
			if (responseText == null || responseText.isEmpty()) {
				return null;
			}
			JSONObject response = new JSONObject(responseText);
			if (response.has("error")) {
				lastError = response.optString("error");
			}
			return response;
		} catch (Exception ex) {
			lastError = ex.getMessage();
			return null;
		}
	}

	private static String sendJsonRequestJava(String urlStr, String method, String authToken, String jsonBody) {
		try {
			URL url = new URL(urlStr);
			HttpURLConnection connection = (HttpURLConnection) url.openConnection();
			connection.setConnectTimeout(TIMEOUT_MS);
			connection.setReadTimeout(TIMEOUT_MS);
			connection.setUseCaches(false);
			connection.setDoInput(true);
			connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
			connection.setRequestProperty("Accept", "application/json");
			if (authToken != null && !authToken.isEmpty()) {
				connection.setRequestProperty("Authorization", "Bearer " + authToken);
			}
			if (jsonBody != null) {
				byte[] bytes = jsonBody.getBytes(StandardCharsets.UTF_8);
				connection.setDoOutput(true);
				connection.setRequestMethod("POST");
				connection.setFixedLengthStreamingMode(bytes.length);
				try (OutputStream out = connection.getOutputStream()) {
					out.write(bytes);
				}
			} else {
				connection.setRequestMethod("GET");
			}

			int status = connection.getResponseCode();
			InputStream stream = status < 400 ? connection.getInputStream() : connection.getErrorStream();
			StringBuilder responseText = new StringBuilder();
			try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
				String line;
				while ((line = reader.readLine()) != null) {
					responseText.append(line);
				}
			}

			return responseText.toString();
		} catch (Exception ex) {
			lastError = ex.getMessage();
			return null;
		}
	}
}

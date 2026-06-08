package net.lax1dude.eaglercraft.backend;

import org.teavm.jso.JSBody;

/**
 * JavaScript interop for HTTP calls in WASM builds.
 * Uses XMLHttpRequest for synchronous HTTP requests.
 */
public class HttpInterop {

	/**
	 * Make a synchronous XHR request and return raw response text.
	 * @return Response text or null on error
	 */
	@JSBody(params = {"url", "method", "contentType", "authHeader", "body"}, 
			script = "try {" +
				"  var xhr = new XMLHttpRequest();" +
				"  var args = [];" +
				"  for (var i = 0; i < arguments.length; i++) {" +
					"    var a = arguments[i];" +
					"    if (typeof a === 'function' || a == null) continue;" +
					"    var s = String(a);" +
					"    if (!s) continue;" +
					"    args.push(s);" +
				"  }" +
				"  function isMethod(s) { if (!s) return false; var t = s.toUpperCase(); return t === 'GET' || t === 'POST' || t === 'PUT' || t === 'DELETE' || t === 'OPTIONS'; }" +
				"  function isUrl(s) { return typeof s === 'string' && (s.indexOf('http') === 0 || s.indexOf('/') === 0 || s.indexOf('api/') !== -1 || s.indexOf('.com') !== -1); }" +
				"  function isContentType(s) { return typeof s === 'string' && s.indexOf('application/json') !== -1; }" +
				"  function isAuth(s) { return typeof s === 'string' && s.indexOf('Bearer ') === 0; }" +
				"  var method = null, url = null, contentType = null, authHeader = null, body = null;" +
				"  for (var i = 0; i < args.length; i++) {" +
					"    var s = args[i];" +
					"    if (!url && isUrl(s)) { url = s; continue; }" +
					"    if (!method && isMethod(s)) { method = s; continue; }" +
					"    if (!contentType && isContentType(s)) { contentType = s; continue; }" +
					"    if (!authHeader && isAuth(s)) { authHeader = s; continue; }" +
				"  }" +
				"  for (var i = args.length - 1; i >= 0; i--) {" +
					"    var s = args[i];" +
					"    if (s === url || s === method || s === contentType || s === authHeader) continue;" +
					"    body = s; break;" +
				"  }" +
				"  if (!url && args.length > 0) url = args[0];" +
				"  if (!method) method = body ? 'POST' : 'GET';" +
				"  try { xhr.open(method, url, false); } catch(err) { console.error('xhr.open failed, method=', method, 'url=', url, 'err=', err); throw err; }" +
				"  xhr.setRequestHeader('Accept', 'application/json');" +
				"  if (contentType) xhr.setRequestHeader('Content-Type', contentType);" +
				"  if (authHeader) xhr.setRequestHeader('Authorization', authHeader);" +
				"  xhr.send(body);" +
				"  return xhr.responseText;" +
			"} catch(e) { console.error('HTTP error:', e); return null; }")
	public static native String makeRequest(String url, String method, String contentType, String authHeader, String body);

	@JSBody(params = {"url", "method", "contentType", "authHeader", "body"},
			script = "try {" +
				"  var xhr = new XMLHttpRequest();" +
				"  var args = [];" +
				"  for (var i = 0; i < arguments.length; i++) {" +
					"    var a = arguments[i];" +
					"    if (typeof a === 'function' || a == null) continue;" +
					"    var s = String(a);" +
					"    if (!s) continue;" +
					"    args.push(s);" +
				"  }" +
				"  function isMethod(s) { if (!s) return false; var t = s.toUpperCase(); return t === 'GET' || t === 'POST' || t === 'PUT' || t === 'DELETE' || t === 'OPTIONS'; }" +
				"  function isUrl(s) { return typeof s === 'string' && (s.indexOf('http') === 0 || s.indexOf('/') === 0 || s.indexOf('api/') !== -1 || s.indexOf('.com') !== -1); }" +
				"  function isContentType(s) { return typeof s === 'string' && s.indexOf('application/json') !== -1; }" +
				"  function isAuth(s) { return typeof s === 'string' && s.indexOf('Bearer ') === 0; }" +
				"  var method = null, url = null, contentType = null, authHeader = null, body = null;" +
				"  for (var i = 0; i < args.length; i++) {" +
					"    var s = args[i];" +
					"    if (!url && isUrl(s)) { url = s; continue; }" +
					"    if (!method && isMethod(s)) { method = s; continue; }" +
					"    if (!contentType && isContentType(s)) { contentType = s; continue; }" +
					"    if (!authHeader && isAuth(s)) { authHeader = s; continue; }" +
				"  }" +
				"  for (var i = args.length - 1; i >= 0; i--) {" +
					"    var s = args[i];" +
					"    if (s === url || s === method || s === contentType || s === authHeader) continue;" +
					"    body = s; break;" +
				"  }" +
				"  if (!url && args.length > 0) url = args[0];" +
				"  if (!method) method = body ? 'POST' : 'GET';" +
				"  try { xhr.open(method, url, false); } catch(err) { return JSON.stringify({ status: 0, responseText: '', statusText: 'xhr.open failed: ' + err }); }" +
				"  xhr.setRequestHeader('Accept', 'application/json');" +
				"  if (contentType) xhr.setRequestHeader('Content-Type', contentType);" +
				"  if (authHeader) xhr.setRequestHeader('Authorization', authHeader);" +
				"  xhr.send(body);" +
				"  var result = { status: xhr.status, responseText: xhr.responseText || '', statusText: xhr.statusText || '' };" +
				"  return JSON.stringify(result);" +
			"} catch(e) { return JSON.stringify({ status: 0, responseText: '', statusText: (e && e.toString ? e.toString() : String(e)) }); }")
	public static native String makeRequestWithStatus(String url, String method, String contentType, String authHeader, String body);

	// Debug probe to return what the JS side sees for the first two arguments and what it will use as method/url
	@JSBody(params = {"arg0", "arg1"}, script = "try { var raw0 = arg0 == null ? '' : String(arg0); var raw1 = arg1 == null ? '' : String(arg1); var method = raw1; var url = raw0; if (raw0.indexOf('http') === 0) { url = raw0; method = raw1; } else if (raw1.indexOf('http') === 0) { url = raw1; method = raw0; } else if (raw1 === 'GET' || raw1 === 'POST' || raw1 === 'PUT' || raw1 === 'DELETE' || raw1 === 'OPTIONS') { method = raw1; url = raw0; } else if (raw0 === 'GET' || raw0 === 'POST' || raw0 === 'PUT' || raw0 === 'DELETE' || raw0 === 'OPTIONS') { method = raw0; url = raw1; } return JSON.stringify({ raw0: raw0, raw1: raw1, inferredMethod: String(method), inferredUrl: String(url) }); } catch(e) { return JSON.stringify({ error: (e && e.toString?e.toString():String(e)) }); }")
	public static native String makeRequestProbe(String arg0, String arg1);

	/**
	 * Send a POST or GET JSON request via XHR.
	 */
	public static String sendJsonRequest(String url, String method, String authToken, String jsonBody) {
		String contentType = jsonBody != null ? "application/json; charset=utf-8" : null;
		String authHeader = authToken != null ? ("Bearer " + authToken) : null;
		String body = jsonBody;
		return makeRequest(url, method, contentType, authHeader, body);
	}
}

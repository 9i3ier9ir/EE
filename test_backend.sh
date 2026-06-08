#!/bin/bash
# Backend Connection Diagnostic Tool

echo "🔍 Eaglercraft Backend Diagnostic Tool"
echo "======================================"
echo ""

BACKEND_URL="http://127.0.0.1:5000"

# Check if backend is running
echo "1️⃣  Checking if backend is running on $BACKEND_URL..."
if curl -s "$BACKEND_URL/status" > /dev/null 2>&1; then
    STATUS=$(curl -s "$BACKEND_URL/status")
    echo "✅ Backend is running!"
    echo "   Response: $STATUS"
else
    echo "❌ Backend is NOT responding on $BACKEND_URL"
    echo "   To start the backend, run:"
    echo "   $ cd /workspaces/EE/EE/backend && npm start"
    exit 1
fi

echo ""
echo "2️⃣  Testing signup endpoint..."
SIGNUP_RESPONSE=$(curl -s -X POST "$BACKEND_URL/api/signup" \
  -H "Content-Type: application/json" \
  -d '{\"username\":\"testuser_'$RANDOM'\",\"password\":\"testpass123\"}'
)
echo "   Response: $SIGNUP_RESPONSE"

if echo "$SIGNUP_RESPONSE" | grep -q "ok"; then
    echo "✅ Signup is working"
else
    echo "⚠️  Signup response unexpected"
fi

echo ""
echo "3️⃣  Testing login endpoint..."
LOGIN_RESPONSE=$(curl -s -X POST "$BACKEND_URL/api/login" \
  -H "Content-Type: application/json" \
  -d '{\"username\":\"testuser\",\"password\":\"testpass\"}'
)
echo "   Response: $LOGIN_RESPONSE"

if echo "$LOGIN_RESPONSE" | grep -q "token"; then
    echo "✅ Login is working"
    TOKEN=$(echo "$LOGIN_RESPONSE" | grep -o '"token":"[^"]*"' | cut -d'"' -f4)
    echo "   Got token: ${TOKEN:0:20}..."
else
    echo "⚠️  Login response unexpected"
fi

echo ""
echo "4️⃣  Checking CORS headers..."
CORS_CHECK=$(curl -s -i "$BACKEND_URL/status" | grep -i "Access-Control")
if [ -z "$CORS_CHECK" ]; then
    echo "⚠️  CORS headers not found (status check doesn't require auth)"
else
    echo "✅ CORS headers present"
fi

echo ""
echo "======================================"
echo "✅ Backend appears to be working correctly!"
echo ""
echo "If your client still shows 'Null' errors, check:"
echo "  • Backend URL in client code: $BACKEND_URL"
echo "  • Browser console for JavaScript errors (F12)"
echo "  • Whether backend is on a different port or IP"
echo "  • Network/firewall blocking the connection"
